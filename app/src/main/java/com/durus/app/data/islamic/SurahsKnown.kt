package com.durus.app.data.islamic

/**
 * Which surahs were found for each reciter when we measured (scripts/dispo_sourates.py writes the asset). A hint only:
 * it orders the reciters, dims a surah and lets the chain skip it. A reciter who is not in it: nothing is known.
 */
object SurahsKnown {
    const val ASSET = "quran_dispo.tsv"

    /** One line per reciter: his Arabic name, a tab, 114 characters « 0 » or « 1 ». */
    fun parse(text: String): Map<String, Set<Int>> = text.lineSequence().mapNotNull { line ->
        val (name, bits) = line.split('\t').takeIf { it.size == 2 && it[1].length == Surahs.names.size } ?: return@mapNotNull null
        name to (1..bits.length).filterTo(HashSet()) { bits[it - 1] == '1' }
    }.toMap()

    private val all by lazy {
        runCatching { parse(com.durus.app.core.AppGraph.app.assets.open(ASSET).bufferedReader().use { it.readText() }) }.getOrDefault(emptyMap())
    }

    fun of(arabicName: String?): Set<Int>? = arabicName?.let { all[it.trim()] }
}
