package com.dmonly.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationDeduplicatorTest {

    @Test
    fun duplicateWithinSame10SecondBucket_isSuppressed() {
        val dedup = NotificationDeduplicator(maxEntries = 16)
        assertFalse(dedup.isDuplicateAndRecord("Rohan", "Sent a reel", 10_000L))
        assertTrue(dedup.isDuplicateAndRecord("  rohan ", "sent a reel  ", 19_500L))
    }

    @Test
    fun sameMessageInNext10SecondBucket_isAllowed() {
        val dedup = NotificationDeduplicator(maxEntries = 16)
        assertFalse(dedup.isDuplicateAndRecord("Rohan", "ok", 10_000L))
        assertFalse(dedup.isDuplicateAndRecord("Rohan", "ok", 20_000L))
    }

    @Test
    fun differentSenderOrMessageInSameBucket_isAllowed() {
        val dedup = NotificationDeduplicator(maxEntries = 16)
        assertFalse(dedup.isDuplicateAndRecord("Rohan", "hey", 10_000L))
        assertFalse(dedup.isDuplicateAndRecord("Maya", "hey", 10_000L))
        assertFalse(dedup.isDuplicateAndRecord("Rohan", "yo", 10_000L))
    }

    @Test
    fun lruCache_capsEntriesAndEvictsLeastRecentlyUsed() {
        val dedup = NotificationDeduplicator(maxEntries = 2)
        assertFalse(dedup.isDuplicateAndRecord("A", "msg1", 10_000L))
        assertFalse(dedup.isDuplicateAndRecord("B", "msg2", 10_000L))
        // Touch A so B becomes least-recently-used.
        assertTrue(dedup.isDuplicateAndRecord("A", "msg1", 10_000L))
        // Insert C -> B should be evicted, A remains.
        assertFalse(dedup.isDuplicateAndRecord("C", "msg3", 10_000L))
        assertEquals(2, dedup.size())
        assertTrue(dedup.isDuplicateAndRecord("A", "msg1", 10_000L))
        assertFalse(dedup.isDuplicateAndRecord("B", "msg2", 10_000L))
    }
}
