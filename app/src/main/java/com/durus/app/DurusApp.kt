package com.durus.app

import android.app.Application
import com.durus.app.data.Store
import com.durus.app.net.Http
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization

class DurusApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        NewPipe.init(Http.Downloader, Localization("en", "GB"), ContentCountry("GB"))
        Store.init(this)
    }

    companion object {
        lateinit var instance: DurusApp
            private set
    }
}
