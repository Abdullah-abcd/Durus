package com.durus.app.core

import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import android.content.Context
import com.durus.app.R
import com.durus.app.data.db.ChannelDao
import com.durus.app.data.db.ContextDao
import com.durus.app.data.db.Database
import com.durus.app.data.db.FavoriteDao
import com.durus.app.data.db.KvDao
import com.durus.app.data.db.ProgressDao
import com.durus.app.data.db.VideoDao
import com.durus.app.data.repo.CatalogRepository
import com.durus.app.data.repo.LibraryRepository
import com.durus.app.data.repo.SettingsRepository
import com.durus.app.data.source.NewPipeSource
import com.durus.app.data.source.RssSource
import com.durus.app.data.source.SponsorBlockSource
import com.durus.app.data.source.WhitelistSource
import com.durus.app.net.GateFile
import com.durus.app.net.HttpClients
import com.durus.core.gate.YoutubeGate
import com.durus.core.util.Clock
import com.durus.app.data.UserData
import com.durus.app.data.UserDataStart
import com.durus.app.data.settings.SettingsMirror
import com.durus.app.data.settings.SettingsStore
import com.durus.core.util.outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Creates and holds the single instance of everything (simple manual dependency injection). */
object AppGraph {
    lateinit var settings: SettingsRepository private set
    lateinit var library: LibraryRepository private set
    lateinit var catalog: CatalogRepository private set
    lateinit var newPipe: NewPipeSource private set
    lateinit var sponsorBlock: SponsorBlockSource private set
    lateinit var kv: KvDao private set
    val subtitles = com.durus.app.data.source.SubtitleSource()
    lateinit var downloads: com.durus.app.data.repo.DownloadRepository private set
    lateinit var scholars: com.durus.app.data.source.ScholarDirectory private set

    /** Background scope for repositories (database and network work). */
    val io = BackgroundErrors.scope(Dispatchers.IO)

    /** The only door to YouTube, and the only network clients. */
    val gate by lazy { YoutubeGate(Clock.System, GateFile(java.io.File(app.filesDir, "youtube_gate.json"), io)) }
    val http by lazy { HttpClients(gate) }

    /** The player: one for the whole process. First used on the main thread. */
    val playerParts by lazy { com.durus.app.player.PlayerParts(app, gate).also { it.start() } }
    val player get() = playerParts.controller

    lateinit var app: Context private set

    /** The settings of the rebuild. They follow what today's screens write; the new screens read and write them here. */
    val settingsStore by lazy { SettingsStore.open(app, io) { BackgroundErrors.note(it) } }

    private val _userData = MutableStateFlow<UserData?>(null)
    /** `user.db`, a moment after the opening of the app. Null until then, and for the whole session when it cannot be used. */
    val userData: StateFlow<UserData?> = _userData.asStateFlow()

    fun init(context: Context) {
        app = context.applicationContext
        runCatching { NetworkState.init(app, io) }
        val db = Database(context).sql
        kv = KvDao(db)
        newPipe = NewPipeSource()
        scholars = com.durus.app.data.source.ScholarDirectory(context)
        sponsorBlock = SponsorBlockSource()
        settings = SettingsRepository(kv)
        downloads = com.durus.app.data.repo.DownloadRepository(
            context, com.durus.app.data.db.DownloadDao(db), com.durus.app.data.download.DownloadStorage(context), io
        )
        // Another network: downloads refused on the previous one start again at once.
        io.launch {
            NetworkState.changes.drop(1).collect {
                kotlinx.coroutines.delay(3_000) // let the new network settle
                downloads.kick(now = true)
            }
        }
        // Reports that could not leave (no network) leave when it is back.
        io.launch { NetworkState.returns.drop(1).collect { Telemetry.flush() } }
        io.launch {
            kotlinx.coroutines.delay(60_000) // never while the app is opening
            com.durus.app.data.db.CacheCleaner(db).clean()
        }
        com.durus.app.data.translate.TitleTranslator.init(db, io, settings.current.titleLanguage)
        library = LibraryRepository(ProgressDao(db), ContextDao(db), FavoriteDao(db), io)
        catalog = CatalogRepository(
            WhitelistSource(context), RssSource(), newPipe, ChannelDao(db), VideoDao(db), kv, io,
            context.getString(R.string.several_scholars), context.getString(R.string.quran_recitations),
        ).also { it.scholarNames = scholars::spellings }
        openUserData(db)
    }

    /** Android may stop the app right after this call: the last place is written first. Never more than [SAVE_MS] of waiting. */
    fun saveNow() { runBlocking { withTimeoutOrNull(SAVE_MS) { outcome("save_now") { library.flush() }.orReport() } } }
    private const val SAVE_MS = 800L

    /** Behind the screens: until it is done, and if it fails, everything works on the old database. */
    private fun openUserData(old: android.database.sqlite.SQLiteDatabase) {
        SettingsMirror(kv, settingsStore).start(io)
        val storage = com.durus.app.data.download.DownloadStorage(app)
        val channels = ChannelDao(old)
        val start = UserDataStart(
            app, io, Clock.System, settingsStore, storage::exists,
            channelIdOf = { url -> catalog.channelByUrl(url)?.id ?: channels.get(url)?.id }, onError = { BackgroundErrors.note(it) },
        )
        io.launch {
            _userData.value = outcome("user_data") { start.open(library) }.orReport() ?: return@launch
            kotlinx.coroutines.delay(60_000)
            outcome("user_backup") { start.backup.daily() }.orReport()
        }
    }
}
