package com.durus.app.ui2.data

import android.app.Activity
import com.durus.app.core.AppGraph
import com.durus.app.core.AppLocale
import com.durus.app.core.orReport
import com.durus.core.util.outcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The languages of the app, each written in itself. */
val appLanguages = listOf("fr" to "Français", "en" to "English", "ar" to "العربية")

/** The same choice as in the present Settings: the whole app, titles included. The screen opens again where it was. */
fun changeLanguage(activity: Activity?, language: String) {
    AppGraph.io.launch {
        outcome("language") {
            AppGraph.settings.setTitleLanguage(language.takeIf { it != "ar" })
            AppGraph.kv.put("app_language", language)
        }.orReport()
        withContext(Dispatchers.Main) { AppLocale.applyTo(AppGraph.app); activity?.recreate() }
    }
}
