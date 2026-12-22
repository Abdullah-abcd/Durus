package com.durus.app.core

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * The whole app in the language chosen in Settings (French, English or Arabic) — menus, sections,
 * descriptions — as if the phone itself were in that language.
 */
object AppLocale {
    fun chosen(): String? = runCatching {
        AppGraph.kv.get("app_language")?.takeIf { it in setOf("fr", "en", "ar") }
            ?: AppGraph.kv.get("title_language")?.takeIf { it == "fr" || it == "en" }
    }.getOrNull()

    fun wrap(base: Context): Context {
        val lang = chosen() ?: return base
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val c = Configuration(base.resources.configuration)
        c.setLocale(locale)
        c.setLayoutDirection(locale)
        return base.createConfigurationContext(c)
    }

    /** Also for texts made outside a screen (notifications, short messages). */
    @Suppress("DEPRECATION")
    fun applyTo(context: Context) {
        val lang = chosen() ?: return
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val c = Configuration(context.resources.configuration)
        c.setLocale(locale)
        context.resources.updateConfiguration(c, context.resources.displayMetrics)
    }
}
