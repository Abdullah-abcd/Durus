package com.durus.app.data.source

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Scholars: every spelling of their name, and (when known) photo and short biography. */
class ScholarDirectory(context: Context) {
    /** Reads the two files now, off the main thread: a screen that comes first waits for the rest of it only. */
    fun warm() { byName; meta }

    data class Scholar(
        val name: String,
        val spellings: List<String>,
        val nameAr: String?,
        val photo: String?,
        val birth: String?,
        val death: String?,
        val bio: String?,
        val studied: List<String>,
        val teachers: List<String>,
        val ijazat: List<String>,
        val teaches: List<String>,
    )

    private val byName: Map<String, Scholar> by lazy { runCatching {
        val arr = JSONArray(context.assets.open("scholars.json").bufferedReader().use { it.readText() })
        (0 until arr.length()).map { arr.getJSONObject(it) }.map { o ->
            Scholar(
                name = o.getString("name"),
                spellings = o.list("names"),
                nameAr = o.text("name_ar"),
                photo = o.text("photo"),
                birth = o.text("birth"),
                death = o.text("death"),
                bio = o.text("bio"),
                studied = o.list("studied"),
                teachers = o.list("teachers"),
                ijazat = o.list("ijazat"),
                teaches = o.list("teaches"),
            )
        }.associateBy { it.name }
    }.getOrDefault(emptyMap()) }

    fun get(name: String): Scholar? = byName[name]

    /** Country and hidden order (great scholars first) from scholar_meta.json. */
    private val meta: Pair<Map<String, String>, Map<String, Int>> by lazy { runCatching {
        val o = JSONObject(context.assets.open("scholar_meta.json").bufferedReader().use { it.readText() })
        val c = o.getJSONObject("country").let { j -> j.keys().asSequence().associateWith { j.getString(it) } }
        val r = o.getJSONArray("rank").let { a -> (0 until a.length()).associate { a.getString(it) to it } }
        c to r
    }.getOrDefault(emptyMap<String, String>() to emptyMap()) }

    fun country(name: String): String = meta.first[name] ?: "OTHER"
    fun rank(name: String): Int = meta.second[name] ?: 900
    val all: List<String> get() = meta.second.keys.toList()

    /** The scholar's name plus all its variants. */
    fun spellings(name: String): List<String> = listOf(name) + byName[name]?.spellings.orEmpty()

    private fun JSONObject.text(key: String) = if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
    private fun JSONObject.list(key: String): List<String> =
        optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
}
