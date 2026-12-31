package com.durus.app.core

import com.durus.app.data.Compilations
import com.durus.app.data.InTheApp
import com.durus.app.data.InTheCatalogue
import com.durus.app.data.download.DownloadReconciler
import com.durus.app.data.legacy.ChannelNames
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
import com.durus.app.BuildConfig
import com.durus.app.data.PublishedCatalogue
import com.durus.app.data.UserData
import com.durus.app.data.catalogdb.CatalogClient
import com.durus.app.data.catalogdb.CatalogDb
import com.durus.app.data.catalogdb.CatalogFeed
import com.durus.app.data.catalogdb.CatalogStore
import com.durus.app.data.catalogdb.CatalogVisit
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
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

    private val _published = MutableStateFlow<PublishedCatalogue?>(null)
    /** The catalogue made by our server, a moment after the opening. It may hold nothing yet: see [PublishedCatalogue.isHere]. */
    val published: StateFlow<PublishedCatalogue?> = _published.asStateFlow()

    /** The compilations of extracts: from the catalogue when it has some, else those that came with the app. */
    val compilations by lazy {
        Compilations({ published.value?.let { InTheCatalogue(it.db) } }, InTheApp { app.assets.open("compilations.json").bufferedReader().use { it.readText() } })
    }

    fun init(context: Context) {
        app = context.applicationContext
        runCatching { NetworkState.init(app, io) }
        io.launch { gate } // its file is read here, not later by the screen
        val db = Database(context).sql
        kv = KvDao(db)
        newPipe = NewPipeSource()
        scholars = com.durus.app.data.source.ScholarDirectory(context)
        io.launch { scholars.warm() }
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
        io.launch { outcome("titles") { com.durus.app.ui2.data.AppTitles.follow() }.orReport() }
        library = LibraryRepository(ProgressDao(db), ContextDao(db), FavoriteDao(db), io)
        catalog = CatalogRepository(
            WhitelistSource(context), RssSource()::latest, newPipe, ChannelDao(db), VideoDao(db), kv, io,
            context.getString(R.string.several_scholars), context.getString(R.string.quran_recitations),
        ).also { it.scholarNames = scholars::spellings }
        openUserData(db)
        io.launch {
            catalog.published(outcome("catalog_open") { openCatalogue(db) }.orReport())
            outcome("catalog_show") { catalog.showPublished() }.orReport()
        }
    }

    private fun channelIds(old: android.database.sqlite.SQLiteDatabase): (String) -> String? {
        val channels = ChannelDao(old)
        return { url -> catalog.channelByUrl(url)?.id ?: channels.get(url)?.id }
    }

    private suspend fun openCatalogue(old: android.database.sqlite.SQLiteDatabase): PublishedCatalogue {
        val db = CatalogDb.build(app)
        val root = java.io.File(app.filesDir, "catalog")
        val key = CatalogClient.keyOfThisApp(app)
        val store = CatalogStore(db, root, key, BuildConfig.VERSION_CODE)
        val network = app.getSystemService(android.net.ConnectivityManager::class.java)
        val client = CatalogClient(
            db, store, root, key, BuildConfig.VERSION_CODE,
            // "catalog_url" in the settings: another address, to try a catalogue before it is published.
            // The trial app carries its own catalogue and asks for none.
            addresses = { if (Apercu.on) emptyList() else settingsStore.text("catalog_url")?.takeIf { it.startsWith("https://") }?.let { listOf(it.trimEnd('/')) } ?: CatalogClient.addresses(BuildConfig.GITHUB_REPO) },
            http = { http.files },
        )
        val opened = PublishedCatalogue(
            db, store, client, CatalogFeed(db, VideoDao(old), kv, Clock.System), Clock.System,
            freeNetwork = { !network.isActiveNetworkMetered }, followedUrls = library::subscribedChannelUrls, channelIdOf = channelIds(old),
            onError = { BackgroundErrors.note(it) },
        )
        opened.open()
        if (Apercu.on && app.assets.list("")?.contains(com.durus.app.data.catalogdb.CarriedCatalogue.ASSET) == true) outcome("carried_catalogue") {
            val done = com.durus.app.data.catalogdb.CarriedCatalogue.install(store) { app.assets.open(com.durus.app.data.catalogdb.CarriedCatalogue.ASSET) }
            android.util.Log.i("Apercu", "carried catalogue: $done")
        }.orReport()
        _published.value = opened
        return opened
    }

    /** The daily work. */
    suspend fun updateCatalogue(): CatalogVisit? {
        val catalogue = withTimeoutOrNull(30_000) { published.filterNotNull().first() } ?: return null
        val visit = catalogue.visit()
        if (visit is CatalogVisit.Installed) outcome("catalog_show") { catalog.showPublished() }.orReport()
        return visit
    }

    /** Android may stop the app right after this call: the last place is written first. Never more than [SAVE_MS] of waiting. */
    fun saveNow() { runBlocking { withTimeoutOrNull(SAVE_MS) { outcome("save_now") { library.flush() }.orReport() } } }
    private const val SAVE_MS = 800L

    /** Behind the screens: until it is done, and if it fails, everything works on the old database. */
    private fun openUserData(old: android.database.sqlite.SQLiteDatabase) {
        SettingsMirror(kv, settingsStore).start(io)
        val storage = com.durus.app.data.download.DownloadStorage(app)
        val start = UserDataStart(app, io, Clock.System, settingsStore, storage::exists, channelIds(old), onError = { BackgroundErrors.note(it) })
        io.launch {
            val data = outcome("user_data") { start.open(library) }.orReport() ?: return@launch
            _userData.value = data
            io.launch {
                val list = catalog.channels.first { it.isNotEmpty() }.mapNotNull { c -> c.id?.let { ChannelNames.Known(it, c.name, c.url) } }
                outcome("channel_names") { ChannelNames(data.db, channelIds(old)).resolve(list) }.orReport()
            }
            io.launch {
                val files = DownloadReconciler(data.db, downloads::all, downloads::save, storage::size, storage::exists, System::currentTimeMillis)
                downloads.downloads.collect {
                    outcome("downloads_check") { files.run() }.orReport()
                    kotlinx.coroutines.delay(2_000)
                }
            }
            kotlinx.coroutines.delay(60_000)
            outcome("user_backup") { start.backup.daily() }.orReport()
        }
    }
}
