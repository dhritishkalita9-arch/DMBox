package com.dmonly.app.engine

import android.app.Notification
import androidx.core.app.NotificationCompat
import com.dmonly.app.data.ExtractedMessage
import com.dmonly.app.data.RawNotificationMessage

object MessageExtractor {

    fun extractFromNotification(
        notification: Notification,
        defaultTimestampMs: Long = System.currentTimeMillis()
    ): List<ExtractedMessage> {
        val extras = notification.extras
        val fallbackTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val bigText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val plainText = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val fallbackText = when {
            !bigText.isNullOrBlank() && bigText.length >= (plainText?.length ?: 0) -> bigText
            else -> plainText
        }

        val messagingStyle = NotificationCompat.MessagingStyle
            .extractMessagingStyleFromNotification(notification)

        val rawMessages = if (messagingStyle != null && messagingStyle.messages.isNotEmpty()) {
            messagingStyle.messages.map { msg ->
                RawNotificationMessage(
                    sender = msg.person?.name?.toString(),
                    text = msg.text?.toString(),
                    timestampMs = msg.timestamp
                )
            }
        } else {
            emptyList()
        }

        val conversationTitle = messagingStyle?.conversationTitle?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()

        val textLines = extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString() }
            .orEmpty()

        return extractBurstMessages(
            rawMessages = rawMessages,
            conversationTitle = conversationTitle,
            fallbackTitle = fallbackTitle,
            fallbackText = fallbackText,
            fallbackTextLines = textLines,
            defaultTimestampMs = defaultTimestampMs
        )
    }

    /**
     * Pure JVM burst extractor used by both live service and unit tests.
     * Preserves every message line in a MessagingStyle burst so a reel followed by
     * "bro check this" evaluates both independently.
     */
    fun extractBurstMessages(
        rawMessages: List<RawNotificationMessage>,
        conversationTitle: String? = null,
        fallbackTitle: String? = null,
        fallbackText: String? = null,
        fallbackTextLines: List<String> = emptyList(),
        defaultTimestampMs: Long = 0L
    ): List<ExtractedMessage> {
        val cleanConversation = conversationTitle?.trim()?.takeIf { it.isNotEmpty() }
        val cleanFallbackTitle = fallbackTitle?.trim()?.takeIf { it.isNotEmpty() }

        if (rawMessages.isNotEmpty()) {
            val extracted = rawMessages.mapNotNull { raw ->
                val text = raw.text?.trim().orEmpty()
                if (text.isEmpty()) return@mapNotNull null
                val sender = raw.sender?.trim()?.takeIf { it.isNotEmpty() }
                    ?: cleanFallbackTitle
                    ?: cleanConversation
                    ?: "Instagram"
                val timestamp = if (raw.timestampMs > 0L) raw.timestampMs else defaultTimestampMs
                ExtractedMessage(
                    sender = sender,
                    conversationTitle = cleanConversation?.takeIf { !it.equals(sender, ignoreCase = true) },
                    text = text,
                    timestampMs = timestamp
                )
            }
            if (extracted.isNotEmpty()) return extracted
        }

        val cleanFallbackText = fallbackText?.trim().orEmpty()
        if (cleanFallbackText.isNotEmpty()) {
            return listOf(
                ExtractedMessage(
                    sender = cleanFallbackTitle ?: cleanConversation ?: "Instagram",
                    conversationTitle = cleanConversation,
                    text = cleanFallbackText,
                    timestampMs = defaultTimestampMs
                )
            )
        }

        val nonEmptyLines = fallbackTextLines.map { it.trim() }.filter { it.isNotEmpty() }
        if (nonEmptyLines.isNotEmpty()) {
            return nonEmptyLines.map { line ->
                ExtractedMessage(
                    sender = cleanFallbackTitle ?: cleanConversation ?: "Instagram",
                    conversationTitle = cleanConversation,
                    text = line,
                    timestampMs = defaultTimestampMs
                )
            }
        }

        return emptyList()
    }
}
