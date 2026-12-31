package com.durus.app.core

/** At most [MAX] different cases a day, each once. */
object DayLimit {
    const val MAX = 5

    /** The new value to store when [case] may be told today, null when it must not. */
    fun add(stored: String?, day: Long, case: String): String? {
        val parts = stored?.split('\n').orEmpty()
        val today = if (parts.firstOrNull() == "$day") parts.drop(1) else emptyList()
        if (case in today || today.size >= MAX) return null
        return (listOf("$day") + today + case).joinToString("\n")
    }
}
