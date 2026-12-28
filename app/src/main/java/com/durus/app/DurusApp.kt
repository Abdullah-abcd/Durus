package com.durus.app

import android.app.Application
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.durus.app.core.AppGraph
import com.durus.app.net.Http
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class DurusApp : Application(), Configuration.Provider, ImageLoaderFactory {
    /** WorkManager opens its own database: when it is first used, behind the screens, not before the first picture (see the manifest). */
    override val workManagerConfiguration: Configuration get() = Configuration.Builder().build()

    /** The pictures of the lessons. An address of YouTube always gives the same one: it is not asked again, and is there without network. */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.15).build() }
        .diskCache { DiskCache.Builder().directory(cacheDir.resolve("image_cache")).maxSizeBytes(IMAGES_BYTES).build() }
        .respectCacheHeaders(false)
        .build()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.STRICT) com.durus.app.core.StrictChecks.install()
        com.durus.app.core.CrashReporter.install(this)
        NewPipe.init(Http.Downloader, Localization("en", "GB"), ContentCountry("GB"))
        AppGraph.init(this)
        com.durus.app.core.Apercu.openOnNewInterface()
        AppGraph.io.launch { com.durus.app.core.CrashReporter.collect(this@DurusApp); com.durus.app.core.Telemetry.flush() }
        // Downloads left waiting (job dropped by Android) start again.
        AppGraph.downloads.kick()
        com.durus.app.core.AppLocale.applyTo(this)
        com.durus.app.work.Notifier.createChannels(this)
        // Nothing below is needed by the first picture.
        AppGraph.io.launch { com.durus.app.update.Updater.cleanStaleSessions(this@DurusApp); com.durus.app.update.Updater.reportVersionChange(this@DurusApp) }
        AppGraph.io.launch { com.durus.app.work.RefreshWorker.schedule(this@DurusApp); com.durus.app.work.CatalogWorker.schedule(this@DurusApp) }
    }

    private companion object { const val IMAGES_BYTES = 60L * 1024 * 1024 }
}
