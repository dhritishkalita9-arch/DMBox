package com.dmonly.app.engine

/**
 * Battery-friendly, thread-safe in-memory LRU cache keyed by a 128-bit dual FNV-1a hash
 * over (sender + messageText + 10s_bucket). Avoids per-message SHA-256 provider lookup
 * and ByteArray/String hex allocations while suppressing duplicate notification refreshes.
 */
class NotificationDeduplicator(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
    private val bucketWindowMs: Long = DEFAULT_BUCKET_WINDOW_MS
) {
    private data class DedupeKey(val high: Long, val low: Long, val bucket: Long)

    private val cache = object : LinkedHashMap<DedupeKey, Boolean>(maxEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<DedupeKey, Boolean>?): Boolean {
            return size > maxEntries
        }
    }

    @Synchronized
    fun isDuplicateAndRecord(
        sender: String,
        messageText: String,
        timestampMs: Long
    ): Boolean {
        val key = buildKey(sender, messageText, timestampMs)
        val alreadySeen = cache.containsKey(key)
        cache[key] = true
        return alreadySeen
    }

    @Synchronized
    fun size(): Int = cache.size

    @Synchronized
    fun clear() {
        cache.clear()
    }

    private fun buildKey(sender: String, messageText: String, timestampMs: Long): DedupeKey {
        val bucket = timestampMs / bucketWindowMs
        var h1 = FNV_OFFSET_1
        var h2 = FNV_OFFSET_2

        fun mixChar(c: Char) {
            val code = c.lowercaseChar().code.toLong()
            h1 = (h1 xor code) * FNV_PRIME_1
            h2 = (h2 xor (code + 0x9e3779b9L)) * FNV_PRIME_2
        }

        val sStart = firstNonWhitespace(sender)
        val sEnd = lastNonWhitespace(sender)
        for (i in sStart..sEnd) {
            mixChar(sender[i])
        }
        // Field separator
        h1 = (h1 xor 0xFFL) * FNV_PRIME_1
        h2 = (h2 xor 0x55L) * FNV_PRIME_2

        val tStart = firstNonWhitespace(messageText)
        val tEnd = lastNonWhitespace(messageText)
        for (i in tStart..tEnd) {
            mixChar(messageText[i])
        }

        // Mix bucket directly into key to guarantee strict 10s window partitioning.
        return DedupeKey(high = h1, low = h2, bucket = bucket)
    }

    private fun firstNonWhitespace(text: String): Int {
        var idx = 0
        while (idx < text.length && text[idx].isWhitespace()) idx++
        return idx
    }

    private fun lastNonWhitespace(text: String): Int {
        var idx = text.length - 1
        while (idx >= 0 && text[idx].isWhitespace()) idx--
        return idx
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 256
        const val DEFAULT_BUCKET_WINDOW_MS = 10_000L

        private const val FNV_OFFSET_1 = -3750763034362895579L // 0xcbf29ce484222325
        private const val FNV_PRIME_1 = 1099511628211L          // 0x100000001b3
        private const val FNV_OFFSET_2 = 0x517cc1b727220a95L
        private const val FNV_PRIME_2 = -7046029254386353131L // 0x9e3779b97f4a7c15
    }
}
