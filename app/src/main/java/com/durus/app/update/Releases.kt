package com.durus.app.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Reads GitHub's answer. Family phones ask for `releases/latest`, where a trial version (a "prerelease")
 * never appears; a trial phone asks for the whole list, `releases`.
 */
object Releases {
    /** The newest version above [installed] that has an APK, or null. */
    fun newest(json: String, installed: Int): Updater.Update? {
        val root = Json.parseToJsonElement(json)
        val all = if (root is JsonArray) root.map { it.jsonObject } else listOf(root.jsonObject)
        return all.filter { it.text("draft") != "true" }.mapNotNull(::read)
            .filter { it.versionCode > installed }.maxByOrNull { it.versionCode }
    }

    /** The text of one release, as GitHub answers it. */
    fun body(json: String) = Json.parseToJsonElement(json).jsonObject.text("body").orEmpty()

    /**
     * The "what is new" lines of a release, in [language] (else English): under a `[fr]` / `[ar]` / `[en]` line,
     * the lines that start with "- ". Any other text of the release is not shown to the family.
     */
    fun news(notes: String, language: String): List<String> {
        val sections = HashMap<String, MutableList<String>>()
        var current: MutableList<String>? = null
        for (line in notes.lines().map { it.trim() }) when {
            line.length == 4 && line.first() == '[' && line.last() == ']' -> current = sections.getOrPut(line.substring(1, 3)) { ArrayList() }
            line.startsWith("- ") -> current?.add(line.removePrefix("- ").trim())
            line.isNotEmpty() -> current = null
        }
        return (sections[language]?.takeIf { it.isNotEmpty() } ?: sections["en"].orEmpty()).take(3)
    }

    private fun read(release: JsonObject): Updater.Update? {
        val code = release.text("tag_name")?.removePrefix("v")?.toIntOrNull() ?: return null
        val apk = release["assets"]?.jsonArray?.map { it.jsonObject }
            ?.firstOrNull { it.text("name").orEmpty().endsWith(".apk") } ?: return null
        val url = apk.text("browser_download_url") ?: return null
        return Updater.Update(code, "1.0.$code", url, apk["size"]?.jsonPrimitive?.longOrNull ?: -1L, release.text("body").orEmpty())
    }

    private fun JsonObject.text(key: String) = this[key]?.jsonPrimitive?.contentOrNull
}
