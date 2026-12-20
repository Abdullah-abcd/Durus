package com.durus.app.data.source

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Scholars: every spelling of their name, and (when known) photo and short biography. */
class ScholarDirectory(context: Context) {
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

    private val byName: Map<String, Scholar> = runCatching {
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
    }.getOrDefault(emptyMap())

    fun get(name: String): Scholar? = byName[name]

    /** The scholar's name plus all its variants. */
    fun spellings(name: String): List<String> = listOf(name) + byName[name]?.spellings.orEmpty()

    private fun JSONObject.text(key: String) = if (isNull(key)) null else optString(key).takeIf { it.isNotBlank() }
    private fun JSONObject.list(key: String): List<String> =
        optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it) } }.orEmpty()
}
