package com.dmonly.app.engine

import com.dmonly.app.data.ExtractedMessage
import com.dmonly.app.data.FilterAction
import com.dmonly.app.data.MessageCategory
import com.dmonly.app.data.QuarantineRepository
import com.dmonly.app.data.RulesPreferences
import com.dmonly.app.service.AlertDispatcher

enum class TestScenario(val label: String) {
    REEL("Reel"),
    HUMAN_DM("Real DM"),
    BURST("Burst")
}

data class SimulationResult(
    val summary: String,
    val deliveredCount: Int,
    val quarantinedCount: Int,
    val droppedCount: Int
)

/**
 * Feeds realistic Instagram notification payloads directly through the live
 * FilterEngine -> AlertDispatcher / QuarantineRepository pipeline.
 */
class DebugNotificationSimulator(
    private val filterEngine: FilterEngine,
    private val quarantineRepository: QuarantineRepository,
    private val alertDispatcher: AlertDispatcher,
    private val rulesPreferences: RulesPreferences
) {
    fun run(scenario: TestScenario): SimulationResult {
        val now = System.currentTimeMillis()
        val messages = when (scenario) {
            TestScenario.REEL -> listOf(
                ExtractedMessage("Rohan", null, "Sent a reel by @daily.design", now)
            )
            TestScenario.HUMAN_DM -> listOf(
                ExtractedMessage("Maya", null, "Are we still on for coffee at 6?", now)
            )
            TestScenario.BURST -> listOf(
                ExtractedMessage("Rohan", null, "Sent a reel", now - 2_000L),
                ExtractedMessage("Rohan", null, "bro check this", now)
            )
        }

        val rules = rulesPreferences.rules.value
        val allowed = mutableListOf<ExtractedMessage>()
        val quarantined = mutableListOf<Pair<ExtractedMessage, MessageCategory>>()
        var dropped = 0

        for (msg in messages) {
            val decision = filterEngine.evaluate(msg, rules)
            when (decision.action) {
                FilterAction.ALLOW -> allowed.add(msg)
                FilterAction.QUARANTINE -> quarantined.add(msg to decision.category)
                FilterAction.DROP -> dropped++
            }
        }

        var delivered = 0
        var notifyFailed = false
        if (allowed.isNotEmpty()) {
            val posted = alertDispatcher.dispatchAllowedBurst(
                sourceNotification = null,
                allowedMessages = allowed,
                threadKey = "sim_${scenario.name}_$now"
            )
            if (posted) delivered = allowed.size else notifyFailed = true
        }

        if (quarantined.isNotEmpty() || delivered > 0 || dropped > 0) {
            quarantineRepository.recordBatchAsync(
                quarantined = quarantined,
                deliveredDelta = delivered,
                droppedDelta = dropped
            )
        }

        val qCount = quarantined.size
        val summary = when {
            notifyFailed && qCount > 0 ->
                "Saved $qCount reel. Allow DMbox alerts to test pop-ups."
            notifyFailed ->
                "Allow notifications for DMbox to see the test DM alert."
            delivered > 0 && qCount > 0 ->
                "Burst split: $qCount reel muted, $delivered DM alerted."
            delivered > 0 ->
                "Alerted $delivered real DM via DMbox."
            qCount > 0 ->
                "Muted & saved $qCount reel to Inbox."
            else ->
                "Dropped $dropped noisy alert."
        }

        return SimulationResult(
            summary = summary,
            deliveredCount = delivered,
            quarantinedCount = qCount,
            droppedCount = dropped
        )
    }
}
