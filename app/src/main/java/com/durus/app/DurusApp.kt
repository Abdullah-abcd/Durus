package com.durus.app

import android.app.Application
import com.durus.app.core.AppGraph
import com.durus.app.core.Http
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class DurusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NewPipe.init(Http.Downloader, Localization("en", "GB"), ContentCountry("GB"))
        AppGraph.init(this)
    }
}
