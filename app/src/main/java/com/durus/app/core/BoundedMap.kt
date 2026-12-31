package com.durus.app.core

/** A small memory with a maximum size: the entries not used for the longest time leave first. Thread safe. */
class BoundedMap<K : Any, V : Any>(private val max: Int) {
    private val map = object : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?) = size > max
    }

    @Synchronized operator fun get(key: K): V? = map[key]
    @Synchronized operator fun set(key: K, value: V) { map[key] = value }
    @Synchronized fun containsKey(key: K) = map.containsKey(key)
    @Synchronized fun remove(key: K): V? = map.remove(key)
    @Synchronized fun clear() = map.clear()
    @get:Synchronized val size: Int get() = map.size
}
