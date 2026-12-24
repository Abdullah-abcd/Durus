package com.durus.app.core

import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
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
import kotlinx.coroutines.Dispatchers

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

    fun init(context: Context) {
        app = context.applicationContext
        runCatching { NetworkState.init(app, io) }
        io.launch { gate } // its file is read here, not later by the screen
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
    }
}
