package com.durus.app.data.source

import android.content.Context
import com.durus.app.BuildConfig
import com.durus.app.core.Http
import com.durus.app.data.model.Channel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The list of allowed channels. A copy ships inside the app; a fresher copy is
 * downloaded from the GitHub repo, so channels can be added without an app update.
 */
class WhitelistSource(private val context: Context) {
    private val cached get() = File(context.filesDir, "whitelist.json")
    private val remoteUrl get() =
        "https://raw.githubusercontent.com/${BuildConfig.GITHUB_REPO}/main/data/whitelist.json"

    fun load(): List<Channel> {
        // The saved copy may be damaged, or a bad list accepted by an older version of the app.
        val saved = if (cached.exists()) runCatching { parse(cached.readText()) }.getOrNull() else null
        if (saved != null && saved.size >= WhitelistGuard.MIN_CHANNELS) return saved
        return parse(context.assets.open("whitelist.json").bufferedReader().use { it.readText() })
    }

    /** Downloads the latest list. Returns true if it changed. */
    fun refresh(): Boolean = try {
        val text = Http.get(remoteUrl)
        val changed = !cached.exists() || cached.readText() != text
        if (!changed) false
        else {
            fun keys(list: List<Channel>) = list.map { it.id ?: it.url }
            val old = keys(load())
            val new = keys(parse(text))
            if (!WhitelistGuard.accepts(old, new)) {
                com.durus.app.core.Telemetry.daily("list", "channel list refused: ${old.size} -> ${new.size}", max = 1)
                false
            } else {
                // Written apart, then renamed: never half a file.
                val part = File(cached.path + ".part")
                part.writeText(text)
                if (!part.renameTo(cached)) throw java.io.IOException("cannot save the list")
                true
            }
        }
    } catch (e: Exception) {
        false
    }

    companion object {
        /** Non-official channels must have been created before ChatGPT existed. */
        const val CUTOFF = "2022-11-30"

        /** Accepts {"channels": [...]} or a plain array (BatchShuyukh output). */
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
                    avatar = o.str("avatar"),
                    dedicatedTo = o.str("dedicated_to"),
                    category = o.str("category"),
                    active = o.optBoolean("active", true),
                    videoCount = o.optLong("video_count", 0),
                )
            }.filter { it.official || it.createdAt == null || it.createdAt < CUTOFF }
                .distinctBy { it.id ?: it.url }
        }

        private fun JSONObject.str(key: String): String? =
            if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() && it != "null" }

        private fun JSONArray?.strings(): List<String> =
            if (this == null) emptyList() else (0 until length()).map { getString(it) }
    }
}
