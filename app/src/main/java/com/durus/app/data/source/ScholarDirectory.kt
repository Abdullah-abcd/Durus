package com.durus.app.data.source

import android.content.Context
import org.json.JSONArray

/** All known spellings of each scholar's name (Arabic, French, English, common variants). */
class ScholarDirectory(context: Context) {
    private val names: Map<String, List<String>> = runCatching {
        val arr = JSONArray(context.assets.open("scholars.json").bufferedReader().use { it.readText() })
        (0 until arr.length()).map { arr.getJSONObject(it) }.associate { o ->
            val list = o.getJSONArray("names")
            o.getString("name") to (0 until list.length()).map { list.getString(it) }
        }
    }.getOrDefault(emptyMap())

    /** The scholar's name plus all its variants. */
    fun spellings(name: String): List<String> = listOf(name) + names[name].orEmpty()
}
