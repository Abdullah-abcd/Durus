package com.durus.app.data

import android.content.Context
import com.durus.app.BuildConfig
import com.durus.app.net.Http
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The list of allowed channels. A copy ships inside the app; a fresher copy is
 * downloaded from the GitHub repo, so channels can be added without an app update.
 */
object Whitelist {
    /** Non-official channels must have been created before ChatGPT existed. */
    private const val CUTOFF = "2022-11-30"

    private fun remoteUrl() =
        "https://raw.githubusercontent.com/${BuildConfig.GITHUB_REPO}/main/data/whitelist.json"

    fun load(context: Context): List<Channel> {
        val cached = File(context.filesDir, "whitelist.json")
        val text = if (cached.exists()) cached.readText()
        else context.assets.open("whitelist.json").bufferedReader().use { it.readText() }
        return parse(text)
    }

    /** Downloads the latest list. Returns true if it changed. */
    fun refresh(context: Context): Boolean = try {
        val text = Http.get(remoteUrl())
        parse(text) // validate before saving
        val cached = File(context.filesDir, "whitelist.json")
        val changed = !cached.exists() || cached.readText() != text
        if (changed) cached.writeText(text)
        changed
    } catch (e: Exception) {
        false
    }

    /** Accepts {"channels": [...]} (Durus) or a plain array (BatchShuyukh output). */
    fun parse(text: String): List<Channel> {
        val trimmed = text.trimStart()
        val arr = if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed).getJSONArray("channels")
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
            Channel(
                url = o.getString("url"),
                name = o.optString("name"),
                official = o.optBoolean("official", false),
                scholars = o.optJSONArray("scholars").strings(),
                createdAt = o.str("created_at"),
                subtitleLanguages = o.optJSONArray("subtitle_languages").strings(),
                id = o.str("channel_id"),
                dedicatedTo = o.str("dedicated_to"),
                category = o.str("category"),
                active = o.optBoolean("active", true),
            )
        }.filter { it.official || it.createdAt == null || it.createdAt < CUTOFF }
            .distinctBy { it.id ?: it.url }
    }

    private fun JSONObject.str(key: String): String? =
        if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { getString(it) }
}
