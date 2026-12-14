package com.kyawzinlinn.sonora.common

/**
 * A small thread-safe in-memory cache that keeps at most [maxSize] entries, dropping the least
 * recently used one first, so long sessions don't keep growing memory.
 */
class BoundedCache<K : Any, V : Any>(private val maxSize: Int) {
    private val map = object : LinkedHashMap<K, V>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > maxSize
    }

    @Synchronized operator fun get(key: K): V? = map[key]

    @Synchronized operator fun set(key: K, value: V) {
        map[key] = value
    }

    @Synchronized fun remove(key: K): V? = map.remove(key)

    @Synchronized fun clear() = map.clear()

    @Synchronized fun removeWhere(predicate: (V) -> Boolean) {
        map.values.removeAll(predicate)
    }

    val size: Int @Synchronized get() = map.size
}
