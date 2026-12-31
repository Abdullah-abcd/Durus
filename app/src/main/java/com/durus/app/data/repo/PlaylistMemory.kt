package com.durus.app.data.repo

/** What we remember about "which playlist holds this video". A "none" is asked again after 7 days. */
object PlaylistMemory {
    sealed interface Known {
        data class Found(val url: String, val name: String) : Known
        data object None : Known
    }

    private const val NONE_MS = 7 * 86_400_000L

    fun write(url: String?, name: String?, now: Long): String = if (url == null) "-$now" else "$url\t${name.orEmpty()}"

    /** Null: nothing known, look. Old "-" notes have no date: they may come from a network failure, look again. */
    fun read(text: String?, now: Long): Known? {
        if (text.isNullOrEmpty()) return null
        if (text.startsWith("-")) return Known.None.takeIf { now - (text.drop(1).toLongOrNull() ?: 0L) in 0 until NONE_MS }
        if ('\t' !in text) return null
        return Known.Found(text.substringBefore('\t'), text.substringAfter('\t'))
    }
}
