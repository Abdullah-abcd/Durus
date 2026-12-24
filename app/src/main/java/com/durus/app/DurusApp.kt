package com.durus.app

import android.app.Application
import com.durus.app.core.AppGraph
import com.durus.app.net.Http
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class DurusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.STRICT) com.durus.app.core.StrictChecks.install()
        com.durus.app.core.CrashReporter.install(this)
        NewPipe.init(Http.Downloader, Localization("en", "GB"), ContentCountry("GB"))
        AppGraph.init(this)
        AppGraph.io.launch { com.durus.app.core.CrashReporter.collect(this@DurusApp); com.durus.app.core.Telemetry.flush() }
        // Downloads left waiting (job dropped by Android) start again.
        AppGraph.downloads.kick()
        com.durus.app.core.AppLocale.applyTo(this)
        com.durus.app.work.Notifier.createChannels(this)
        com.durus.app.work.RefreshWorker.schedule(this)
        com.durus.app.work.CatalogWorker.schedule(this)
        com.durus.app.update.Updater.cleanStaleSessions(this)
        AppGraph.io.launch { com.durus.app.update.Updater.reportVersionChange(this@DurusApp) }
    }
}
