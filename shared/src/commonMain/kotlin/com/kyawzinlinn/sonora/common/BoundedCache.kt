package com.kyawzinlinn.sonora.common

/**
 * A small thread-safe in-memory cache that keeps at most [maxSize] entries, dropping the least
 * recently used one first, so long sessions don't keep growing memory.
 */
class BoundedCache<K : Any, V : Any>(private val maxSize: Int) {
    private val lock = SimpleLock()
    // Insertion order = recency: a read or write moves the entry to the end.
    private val map = LinkedHashMap<K, V>()

    operator fun get(key: K): V? = lock.withLock {
        val value = map.remove(key)
        if (value != null) map[key] = value
        value
    }

    operator fun set(key: K, value: V) {
        lock.withLock {
            map.remove(key)
            map[key] = value
            while (map.size > maxSize) {
                val oldest = map.keys.iterator()
                oldest.next()
                oldest.remove()
            }
        }
    }

    fun remove(key: K): V? = lock.withLock { map.remove(key) }

    fun clear() {
        lock.withLock { map.clear() }
    }

    fun removeWhere(predicate: (V) -> Boolean) {
        lock.withLock { map.values.removeAll { predicate(it) } }
    }

    val size: Int get() = lock.withLock { map.size }
}
