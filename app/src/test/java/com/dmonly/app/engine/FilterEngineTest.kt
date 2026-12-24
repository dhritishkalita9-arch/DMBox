package com.dmonly.app.engine

import com.dmonly.app.data.ExtractedMessage
import com.dmonly.app.data.FilterAction
import com.dmonly.app.data.FilterRules
import com.dmonly.app.data.MessageCategory
import com.dmonly.app.data.RawNotificationMessage
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterEngineTest {

    private val engine = FilterEngine()
    private val defaultRules = FilterRules()

    private fun eval(
        text: String,
        sender: String = "Rohan",
        conversationTitle: String? = null,
        rules: FilterRules = defaultRules
    ) = engine.evaluate(
        message = ExtractedMessage(
            sender = sender,
            conversationTitle = conversationTitle,
            text = text,
            timestampMs = 1_700_000_000_000L
        ),
        rules = rules
    )

    @Test
    fun reelShared_isQuarantined() {
        val d1 = eval("Sent a reel")
        assertEquals(FilterAction.QUARANTINE, d1.action)
        assertEquals(MessageCategory.REEL, d1.category)

        val d2 = eval("Rohan shared a reel by @minimal.ui")
        assertEquals(FilterAction.QUARANTINE, d2.action)
        assertEquals(MessageCategory.REEL, d2.category)
    }

    @Test
    fun humanMessageMentioningReel_isStillAllowed() {
        val decision = eval("bro that reel you sent was actually hilarious")
        assertEquals(FilterAction.ALLOW, decision.action)
        assertEquals(MessageCategory.DIRECT_TEXT, decision.category)
    }

    @Test
    fun disablingQuarantineReels_allowsReelThrough() {
        val rules = defaultRules.copy(quarantineReels = false)
        val decision = eval("Sent a reel", rules = rules)
        assertEquals(FilterAction.ALLOW, decision.action)
    }

    @Test
    fun directPhotosVideosAndAttachments_areAllowed() {
        listOf(
            "Sent a photo",
            "Sent a video",
            "Sent an attachment",
            "Shared a photo"
        ).forEach { msg ->
            val decision = eval(msg)
            assertEquals("Expected ALLOW for '$msg'", FilterAction.ALLOW, decision.action)
            assertEquals(MessageCategory.MEDIA, decision.category)
        }
    }

    @Test
    fun disablingMediaToggle_quarantinesMediaInsteadOfFallingThrough() {
        val rules = defaultRules.copy(allowMedia = false)
        val decision = eval("Sent a photo", rules = rules)
        assertEquals(FilterAction.QUARANTINE, decision.action)
        assertEquals(MessageCategory.MEDIA, decision.category)
    }

    @Test
    fun voiceNotes_respectToggle() {
        val allowed = eval("Sent a voice message")
        assertEquals(FilterAction.ALLOW, allowed.action)
        assertEquals(MessageCategory.VOICE_NOTE, allowed.category)

        val muted = eval("Sent a voice message", rules = defaultRules.copy(allowVoiceNotes = false))
        assertEquals(FilterAction.QUARANTINE, muted.action)
    }

    @Test
    fun mentionsAndTags_areAllowedOrMutedByToggle() {
        val d1 = eval("mentioned you in their story")
        assertEquals(FilterAction.ALLOW, d1.action)
        assertEquals(MessageCategory.MENTION, d1.category)

        val d2 = eval("tagged you in a post")
        assertEquals(FilterAction.ALLOW, d2.action)

        val muted = eval("mentioned you in a comment", rules = defaultRules.copy(allowMentions = false))
        assertEquals(FilterAction.QUARANTINE, muted.action)
    }

    @Test
    fun calls_areAllowedWithHighPriority() {
        listOf(
            "Maya is calling",
            "Maya started a video chat",
            "Missed a video chat from Maya"
        ).forEach { msg ->
            val decision = eval(msg, sender = "Maya")
            assertEquals("Expected ALLOW for '$msg'", FilterAction.ALLOW, decision.action)
            assertEquals(MessageCategory.CALL, decision.category)
        }

        val muted = eval("Maya is calling", rules = defaultRules.copy(allowCalls = false))
        assertEquals(FilterAction.QUARANTINE, muted.action)
    }

    @Test
    fun vipWhitelist_overridesReelsReactionsNoiseAndDisabledToggles() {
        val rules = defaultRules.copy(
            vipContacts = setOf("Mom", "maya"),
            allowMedia = false,
            quarantineReels = true,
            blockSocialNoise = true
        )

        val reelFromVip = eval("Sent a reel", sender = "maya_patel", rules = rules)
        assertEquals(FilterAction.ALLOW, reelFromVip.action)
        assertEquals(MessageCategory.VIP, reelFromVip.category)

        val noiseFromVip = eval("liked your photo", sender = "Mom ❤️", rules = rules)
        assertEquals(FilterAction.ALLOW, noiseFromVip.action)
        assertEquals(MessageCategory.VIP, noiseFromVip.category)

        val mediaFromVip = eval("Sent a photo", sender = "Mom", rules = rules)
        assertEquals(FilterAction.ALLOW, mediaFromVip.action)
        assertEquals(MessageCategory.VIP, mediaFromVip.category)

        val groupChatVip = eval("Sent a reel", sender = "Stranger", conversationTitle = "Mom & Family", rules = rules)
        assertEquals(FilterAction.ALLOW, groupChatVip.action)
        assertEquals(MessageCategory.VIP, groupChatVip.category)
    }

    @Test
    fun sharedPostsAndReactions_areQuarantined() {
        val post = eval("Sent a post by @archdigest")
        assertEquals(FilterAction.QUARANTINE, post.action)
        assertEquals(MessageCategory.SHARED_POST, post.category)

        val reaction1 = eval("Liked a message")
        assertEquals(FilterAction.QUARANTINE, reaction1.action)
        assertEquals(MessageCategory.REACTION, reaction1.category)

        val reaction2 = eval("Reacted 😂 to your message")
        assertEquals(FilterAction.QUARANTINE, reaction2.action)
        assertEquals(MessageCategory.REACTION, reaction2.category)

        val laughed = eval("Laughed at your message")
        assertEquals(FilterAction.QUARANTINE, laughed.action)
    }

    @Test
    fun socialNoise_isDropped() {
        listOf(
            "rohan liked your photo",
            "alex started following you",
            "Suggested for you: @coolpage",
            "design.club is live now",
            "maya posted for the first time in a while",
            "New message in Study Club broadcast channel"
        ).forEach { msg ->
            val decision = eval(msg, sender = "Instagram")
            assertEquals("Expected DROP for '$msg'", FilterAction.DROP, decision.action)
            assertEquals(MessageCategory.SOCIAL_NOISE, decision.category)
        }
    }

    @Test
    fun urgentKeyword_overridesQuarantineAndMatchesCaseInsensitively() {
        val urgent = eval("Sent a reel — URGENT watch before tomorrow")
        assertEquals(FilterAction.ALLOW, urgent.action)
        assertEquals(MessageCategory.URGENT_KEYWORD, urgent.category)

        val exam = eval("Do we have the exam room number?")
        assertEquals(FilterAction.ALLOW, exam.action)
        assertEquals(MessageCategory.URGENT_KEYWORD, exam.category)
    }

    @Test
    fun customRegexAndMalformedRegex_areHandledSafely() {
        val rules = defaultRules.copy(
            allowKeywords = listOf("""code\s+\d{4}""", "[unclosed(regex"),
            quarantineKeywords = listOf("giveaway")
        )
        assertEquals(FilterAction.ALLOW, eval("Your login code 4821", rules = rules).action)
        assertEquals(FilterAction.ALLOW, eval("literal [unclosed(regex test", rules = rules).action)
        assertEquals(FilterAction.QUARANTINE, eval("Check out this Giveaway!", rules = rules).action)
    }

    @Test
    fun emptyOrWhitespaceMessage_isDropped() {
        assertEquals(FilterAction.DROP, eval("").action)
        assertEquals(FilterAction.DROP, eval("   \n\t  ").action)
        assertEquals(MessageCategory.EMPTY, eval("   ").category)
    }

    @Test
    fun messagingStyleBurst_reelFollowedByText_splitsDecisions() {
        val burst = MessageExtractor.extractBurstMessages(
            rawMessages = listOf(
                RawNotificationMessage("Rohan", "Sent a reel", 1_700_000_000_000L),
                RawNotificationMessage("Rohan", "bro check this", 1_700_000_002_000L)
            ),
            fallbackTitle = "Rohan"
        )
        assertEquals(2, burst.size)

        val decisions = burst.map { engine.evaluate(it, defaultRules) }
        assertEquals(FilterAction.QUARANTINE, decisions[0].action)
        assertEquals(MessageCategory.REEL, decisions[0].category)
        assertEquals(FilterAction.ALLOW, decisions[1].action)
        assertEquals(MessageCategory.DIRECT_TEXT, decisions[1].category)
    }
}
