package com.durus.app.data.db

/**
 * "Read, change, write back" as one step: two parts of the app adding to the same list at the same time
 * both keep their addition.
 */
class TextStore(private val read: (String) -> String?, private val write: (String, String) -> Unit) {
    fun get(key: String): String? = read(key)

    @Synchronized fun put(key: String, value: String) = write(key, value)

    /** [change] gets the present value and returns the new one (null: leave it). Quick, no other lock inside. */
    @Synchronized fun update(key: String, change: (String?) -> String?) {
        change(read(key))?.let { write(key, it) }
    }
}
