package com.dmonly.app.data

enum class FilterAction {
    ALLOW,
    QUARANTINE,
    DROP
}

enum class MessageCategory(val label: String) {
    VIP("VIP"),
    DIRECT_TEXT("DM"),
    MEDIA("MEDIA"),
    VOICE_NOTE("VOICE"),
    MENTION("MENTION"),
    CALL("CALL"),
    URGENT_KEYWORD("URGENT"),
    CUSTOM_ALLOW("ALLOW"),
    REEL("REEL"),
    SHARED_POST("POST"),
    REACTION("REACT"),
    CUSTOM_QUARANTINE("MUTED"),
    SOCIAL_NOISE("NOISE"),
    EMPTY("EMPTY")
}

enum class RulePreset(val label: String, val hint: String) {
    BALANCED("Balanced", "DMs, media & calls on"),
    STRICT("Focus", "VIPs, calls & urgent only"),
    MINIMAL("Reels only", "Block reels & spam")
}

enum class DigestFilter(val label: String) {
    ALL("All"),
    REELS("Reels"),
    POSTS("Posts"),
    REACTIONS("Reacts")
}

data class FilterDecision(
    val action: FilterAction,
    val category: MessageCategory,
    val reason: String
)

data class FilterRules(
    val allowMedia: Boolean = true,
    val allowVoiceNotes: Boolean = true,
    val allowMentions: Boolean = true,
    val allowCalls: Boolean = true,
    val quarantineReels: Boolean = true,
    val quarantinePosts: Boolean = true,
    val quarantineReactions: Boolean = true,
    val blockSocialNoise: Boolean = true,
    val vipContacts: Set<String> = emptySet(),
    val allowKeywords: List<String> = DEFAULT_ALLOW_KEYWORDS,
    val quarantineKeywords: List<String> = emptyList()
) {
    companion object {
        val DEFAULT_ALLOW_KEYWORDS = listOf("urgent", "call", "exam", "help")
    }
}

data class ExtractedMessage(
    val sender: String,
    val conversationTitle: String?,
    val text: String,
    val timestampMs: Long
)

data class RawNotificationMessage(
    val sender: String?,
    val text: String?,
    val timestampMs: Long
)

data class QuarantineItem(
    val id: Long,
    val senderName: String,
    val previewText: String,
    val category: MessageCategory,
    val timestampMs: Long
)

data class SenderQuarantineGroup(
    val senderName: String,
    val items: List<QuarantineItem>,
    val latestTimestampMs: Long,
    val reelCount: Int,
    val postCount: Int,
    val otherCount: Int
) {
    val headerSummary: String
        get() {
            val total = items.size
            return when {
                reelCount == total -> "$total ${if (total == 1) "REEL" else "REELS"}"
                postCount == total -> "$total ${if (total == 1) "POST" else "POSTS"}"
                else -> "$total ${if (total == 1) "ITEM" else "ITEMS"}"
            }
        }
}

fun groupQuarantineBySender(items: List<QuarantineItem>): List<SenderQuarantineGroup> {
    if (items.isEmpty()) return emptyList()
    return items
        .groupBy { it.senderName.trim().ifEmpty { "Instagram" }.uppercase() }
        .map { (normalizedKey, groupItems) ->
            val sorted = groupItems.sortedByDescending { it.timestampMs }
            val reelCount = sorted.count { it.category == MessageCategory.REEL }
            val postCount = sorted.count { it.category == MessageCategory.SHARED_POST }
            val otherCount = sorted.size - reelCount - postCount
            SenderQuarantineGroup(
                senderName = normalizedKey,
                items = sorted,
                latestTimestampMs = sorted.maxOf { it.timestampMs },
                reelCount = reelCount,
                postCount = postCount,
                otherCount = otherCount
            )
        }
        .sortedByDescending { it.latestTimestampMs }
}

data class DailyStats(
    val dayKey: String,
    val deliveredCount: Int = 0,
    val quarantinedCount: Int = 0,
    val droppedCount: Int = 0
) {
    val totalBlocked: Int
        get() = quarantinedCount + droppedCount

    val totalProcessed: Int
        get() = deliveredCount + quarantinedCount + droppedCount

    val noiseBlockedPercent: Int
        get() = if (totalProcessed == 0) 0 else ((totalBlocked * 100f) / totalProcessed).toInt()
}

enum class ThemeMode(val label: String) {
    SYSTEM("AUTO"),
    LIGHT("LIGHT"),
    DARK("OLED")
}

data class HealthState(
    val listenerGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val postNotificationsGranted: Boolean = true,
    val igInstalled: Boolean = true,
    val igSilencedConfirmed: Boolean = false,
    val igChannelObservedLoud: Boolean = false,
    val igChannelObservedSilent: Boolean = false
) {
    val isIgSilencedHealthy: Boolean
        get() = if (igChannelObservedLoud) false else (igChannelObservedSilent || igSilencedConfirmed)

    val readyCount: Int
        get() = (if (listenerGranted) 1 else 0) +
            (if (batteryUnrestricted) 1 else 0) +
            (if (isIgSilencedHealthy) 1 else 0)

    val allCoreStepsReady: Boolean
        get() = readyCount == 3
}
