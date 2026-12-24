package com.dmonly.app.engine

import com.dmonly.app.data.ExtractedMessage
import com.dmonly.app.data.FilterAction
import com.dmonly.app.data.FilterDecision
import com.dmonly.app.data.FilterRules
import com.dmonly.app.data.MessageCategory

/**
 * 3-tier deterministic notification firewall rule engine.
 * Strict evaluation priority:
 * 1. VIP Whitelist (Always Allow)
 * 2. Allow (Calls, Mentions, Voice Notes, Direct Media, Urgent/Allow Keywords)
 * 3. Quarantine (Reels, Shared Posts/Links, Message Reactions, Custom Quarantine Keywords)
 * 4. Drop (Post likes, new followers, suggested accounts, live, first-time posts, broadcast channels)
 * 5. Default Fallback (Any non-empty DM -> Allow)
 */
class FilterEngine {

    fun evaluate(message: ExtractedMessage, rules: FilterRules): FilterDecision {
        val cleanText = message.text.trim()
        if (cleanText.isEmpty()) {
            return FilterDecision(FilterAction.DROP, MessageCategory.EMPTY, "Empty notification")
        }

        val sender = message.sender.trim()
        val conversation = message.conversationTitle?.trim().orEmpty()

        // 1. VIP Whitelist — exact or partial case-insensitive match bypasses all filters.
        if (matchesVip(sender, conversation, rules.vipContacts)) {
            return FilterDecision(
                action = FilterAction.ALLOW,
                category = MessageCategory.VIP,
                reason = "VIP contact bypass"
            )
        }

        // 2. Allow (High-Priority Alert) — if toggled OFF, explicitly quarantine instead of
        //    falling through to default Allow.
        if (CALL_PATTERN.containsMatchIn(cleanText)) {
            return if (rules.allowCalls) {
                FilterDecision(FilterAction.ALLOW, MessageCategory.CALL, "Incoming or missed call")
            } else {
                FilterDecision(FilterAction.QUARANTINE, MessageCategory.CALL, "Calls silenced by rule")
            }
        }

        if (MENTION_PATTERN.containsMatchIn(cleanText)) {
            return if (rules.allowMentions) {
                FilterDecision(FilterAction.ALLOW, MessageCategory.MENTION, "Mention or tag")
            } else {
                FilterDecision(FilterAction.QUARANTINE, MessageCategory.MENTION, "Mentions silenced by rule")
            }
        }

        if (VOICE_PATTERN.containsMatchIn(cleanText)) {
            return if (rules.allowVoiceNotes) {
                FilterDecision(FilterAction.ALLOW, MessageCategory.VOICE_NOTE, "Direct voice note")
            } else {
                FilterDecision(FilterAction.QUARANTINE, MessageCategory.VOICE_NOTE, "Voice notes silenced by rule")
            }
        }

        if (MEDIA_PATTERN.containsMatchIn(cleanText)) {
            return if (rules.allowMedia) {
                FilterDecision(FilterAction.ALLOW, MessageCategory.MEDIA, "Direct photo/video/attachment")
            } else {
                FilterDecision(FilterAction.QUARANTINE, MessageCategory.MEDIA, "Media silenced by rule")
            }
        }

        val matchedAllowKeyword = findMatchingRule(cleanText, rules.allowKeywords)
        if (matchedAllowKeyword != null) {
            return FilterDecision(
                action = FilterAction.ALLOW,
                category = MessageCategory.URGENT_KEYWORD,
                reason = "Matched urgent keyword: $matchedAllowKeyword"
            )
        }

        // 3. Quarantine (Cancel + Save to Local Digest)
        if (rules.quarantineReels && REEL_PATTERN.containsMatchIn(cleanText)) {
            return FilterDecision(FilterAction.QUARANTINE, MessageCategory.REEL, "Reel quarantined")
        }

        if (rules.quarantinePosts && SHARED_POST_PATTERN.containsMatchIn(cleanText)) {
            return FilterDecision(FilterAction.QUARANTINE, MessageCategory.SHARED_POST, "Shared post quarantined")
        }

        if (rules.quarantineReactions && REACTION_PATTERN.containsMatchIn(cleanText)) {
            return FilterDecision(FilterAction.QUARANTINE, MessageCategory.REACTION, "Reaction quarantined")
        }

        val matchedQuarantineKeyword = findMatchingRule(cleanText, rules.quarantineKeywords)
        if (matchedQuarantineKeyword != null) {
            return FilterDecision(
                action = FilterAction.QUARANTINE,
                category = MessageCategory.CUSTOM_QUARANTINE,
                reason = "Matched mute rule: $matchedQuarantineKeyword"
            )
        }

        // 4. Drop (Cancel + Discard)
        if (rules.blockSocialNoise && SOCIAL_NOISE_PATTERN.containsMatchIn(cleanText)) {
            return FilterDecision(FilterAction.DROP, MessageCategory.SOCIAL_NOISE, "Social spam dropped")
        }

        // 5. Default Fallback — real human text message.
        return FilterDecision(
            action = FilterAction.ALLOW,
            category = MessageCategory.DIRECT_TEXT,
            reason = "Direct human message"
        )
    }

    private fun matchesVip(sender: String, conversation: String, vips: Set<String>): Boolean {
        if (vips.isEmpty()) return false
        for (rawVip in vips) {
            val vip = rawVip.trim()
            if (vip.isEmpty()) continue
            if (sender.contains(vip, ignoreCase = true)) return true
            if (conversation.isNotEmpty() && conversation.contains(vip, ignoreCase = true)) return true
        }
        return false
    }

    private fun findMatchingRule(text: String, rules: List<String>): String? {
        for (raw in rules) {
            val entry = raw.trim()
            if (entry.isEmpty()) continue
            if (matchesKeywordOrRegex(text, entry)) return entry
        }
        return null
    }

    internal fun matchesKeywordOrRegex(text: String, rule: String): Boolean {
        if (looksLikeRegex(rule)) {
            return try {
                Regex(rule, RegexOption.IGNORE_CASE).containsMatchIn(text)
            } catch (_: IllegalArgumentException) {
                text.contains(rule, ignoreCase = true)
            }
        }
        val firstIsWord = rule.first().isLetterOrDigit()
        return if (firstIsWord) {
            Regex("\\b${Regex.escape(rule)}", RegexOption.IGNORE_CASE).containsMatchIn(text)
        } else {
            text.contains(rule, ignoreCase = true)
        }
    }

    private fun looksLikeRegex(pattern: String): Boolean {
        return REGEX_META_CHARS.any { it in pattern }
    }

    companion object {
        private val REGEX_META_CHARS = charArrayOf('\\', '^', '$', '[', ']', '(', ')', '|', '*', '+', '?')

        private val CALL_PATTERN = Regex(
            pattern = """\b(is calling|calling you|started a video chat|missed a video chat|missed a? ?video call|started an? audio call|missed an? audio call|missed call|incoming call|video chat)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val MENTION_PATTERN = Regex(
            pattern = """\b(mentioned you|tagged you)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val VOICE_PATTERN = Regex(
            pattern = """\b((sent|shared) a voice (message|note)|voice message|voice note|sent an audio message)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val MEDIA_PATTERN = Regex(
            pattern = """\b((sent|shared) a photo|(sent|shared) a video|(sent|shared) an attachment|(sent|shared) photos|(sent|shared) videos)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val REEL_PATTERN = Regex(
            pattern = """\b((sent|shared) a reel|(sent|shared) .*reel by|a reel by)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val SHARED_POST_PATTERN = Regex(
            pattern = """\b((sent|shared) a post|(sent|shared) a link|(sent|shared) a story|(sent|shared) .*post by|shared a profile)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val REACTION_PATTERN = Regex(
            pattern = """\b(liked a message|reacted|laughed at|loved a message|emphasized a message|questioned a message)\b""",
            option = RegexOption.IGNORE_CASE
        )

        private val SOCIAL_NOISE_PATTERN = Regex(
            pattern = """\b(liked your (photo|post|reel|video|comment|story)|started following you|requested to follow you|accepted your follow request|suggested for you|is on instagram|people you may know|is live now|started a live video|posted for the first time|broadcast channel|new message in .*channel|sent a message in .*channel|invited you to .*channel|commented on your|new post from|posted a new|added to their story)\b""",
            option = RegexOption.IGNORE_CASE
        )
    }
}
