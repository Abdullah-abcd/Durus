package com.durus.core.search

import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** The scholars as the phone knows them: three names each, chosen as `scholars_legacy` (catalog/durus_catalog/adapters.py) writes them. */
internal object PhoneNames {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "data/scholars.json").exists() }
    private val file: List<JsonObject> = Json.parseToJsonElement(File(root, "data/scholars.json").readText()).jsonArray.map { it.jsonObject }
    private fun JsonObject.text(key: String) = this[key]?.jsonPrimitive?.contentOrNull
    private fun written(s: JsonObject) = s["names"]!!.jsonArray.map { it.jsonPrimitive.content }

    val scholars: List<ScholarName> = file.map { s ->
        val fr = s.text("name")!!
        val en = written(s).firstOrNull { n -> n != fr && (n.all { it.code < 128 } || "'" in n) }
        ScholarName(fr, listOfNotNull(fr, en, s.text("name_ar")))
    }
    /** Every way the file writes him, most of which the phone never gets: what people may type. */
    val usual: Map<String, List<String>> = file.associate { it.text("name")!! to written(it) }
}
