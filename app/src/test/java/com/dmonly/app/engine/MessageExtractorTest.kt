package com.dmonly.app.engine

import com.dmonly.app.data.MessageCategory
import com.dmonly.app.data.QuarantineItem
import com.dmonly.app.data.RawNotificationMessage
import com.dmonly.app.data.groupQuarantineBySender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageExtractorTest {

    @Test
    fun extractBurstMessages_prefersMessagingStyleAndSkipsBlanks() {
        val result = MessageExtractor.extractBurstMessages(
            rawMessages = listOf(
                RawNotificationMessage("Rohan", "   ", 1000L),
                RawNotificationMessage("Rohan", "Sent a reel", 2000L),
                RawNotificationMessage(null, "bro check this", 0L)
            ),
            conversationTitle = "Rohan",
            fallbackTitle = "Rohan",
            fallbackText = "Ignored fallback",
            defaultTimestampMs = 9999L
        )
        assertEquals(2, result.size)
        assertEquals("Sent a reel", result[0].text)
        assertEquals(2000L, result[0].timestampMs)
        assertNull(result[0].conversationTitle)
        assertEquals("Rohan", result[1].sender)
        assertEquals("bro check this", result[1].text)
        assertEquals(9999L, result[1].timestampMs)
    }

    @Test
    fun extractBurstMessages_preservesDistinctGroupConversationTitle() {
        val result = MessageExtractor.extractBurstMessages(
            rawMessages = listOf(
                RawNotificationMessage("Maya", "On my way", 5000L)
            ),
            conversationTitle = "Weekend Crew",
            fallbackTitle = "Weekend Crew"
        )
        assertEquals(1, result.size)
        assertEquals("Maya", result[0].sender)
        assertEquals("Weekend Crew", result[0].conversationTitle)
    }

    @Test
    fun extractBurstMessages_fallsBackToExtraTextThenTextLines() {
        val fromText = MessageExtractor.extractBurstMessages(
            rawMessages = emptyList(),
            fallbackTitle = "Arjun",
            fallbackText = "Sent a photo",
            defaultTimestampMs = 1234L
        )
        assertEquals(1, fromText.size)
        assertEquals("Arjun", fromText[0].sender)
        assertEquals("Sent a photo", fromText[0].text)

        val fromLines = MessageExtractor.extractBurstMessages(
            rawMessages = emptyList(),
            fallbackTitle = "Arjun",
            fallbackText = "",
            fallbackTextLines = listOf("Sent a reel", "   ", "yo"),
            defaultTimestampMs = 1234L
        )
        assertEquals(2, fromLines.size)
        assertEquals("Sent a reel", fromLines[0].text)
        assertEquals("yo", fromLines[1].text)
    }

    @Test
    fun extractBurstMessages_returnsEmptyWhenNothingPresent() {
        val result = MessageExtractor.extractBurstMessages(
            rawMessages = emptyList(),
            fallbackTitle = null,
            fallbackText = "  "
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun groupQuarantineBySender_groupsCaseInsensitivelyAndFormatsHeader() {
        val items = listOf(
            QuarantineItem(1, "rohan", "Sent a reel", MessageCategory.REEL, 100L),
            QuarantineItem(2, "ROHAN", "Sent a reel", MessageCategory.REEL, 300L),
            QuarantineItem(3, "Maya", "Sent a post", MessageCategory.SHARED_POST, 500L),
            QuarantineItem(4, "Dev", "Sent a reel", MessageCategory.REEL, 200L),
            QuarantineItem(5, "Dev", "Liked a message", MessageCategory.REACTION, 250L)
        )
        val groups = groupQuarantineBySender(items)
        assertEquals(3, groups.size)
        assertEquals("MAYA", groups[0].senderName)
        assertEquals("1 POST", groups[0].headerSummary)
        assertEquals("ROHAN", groups[1].senderName)
        assertEquals("2 REELS", groups[1].headerSummary)
        assertEquals("DEV", groups[2].senderName)
        assertEquals("2 ITEMS", groups[2].headerSummary)
    }

    @Test
    fun dailyStats_computesNoiseBlockedPercentSafely() {
        val empty = com.dmonly.app.data.DailyStats(dayKey = "2026-12-24")
        assertEquals(0, empty.noiseBlockedPercent)
        assertEquals(0, empty.totalBlocked)

        val active = com.dmonly.app.data.DailyStats(
            dayKey = "2026-12-24",
            deliveredCount = 2,
            quarantinedCount = 5,
            droppedCount = 3
        )
        assertEquals(8, active.totalBlocked)
        assertEquals(80, active.noiseBlockedPercent)
    }
}
