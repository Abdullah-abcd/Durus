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

    private fun read(release: JsonObject): Updater.Update? {
        val code = release.text("tag_name")?.removePrefix("v")?.toIntOrNull() ?: return null
        val apk = release["assets"]?.jsonArray?.map { it.jsonObject }
            ?.firstOrNull { it.text("name").orEmpty().endsWith(".apk") } ?: return null
        val url = apk.text("browser_download_url") ?: return null
        return Updater.Update(code, "1.0.$code", url, apk["size"]?.jsonPrimitive?.longOrNull ?: -1L)
    }

    private fun JsonObject.text(key: String) = this[key]?.jsonPrimitive?.contentOrNull
}
