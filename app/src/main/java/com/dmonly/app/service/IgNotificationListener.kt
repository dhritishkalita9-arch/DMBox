package com.dmonly.app.service

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.dmonly.app.DmOnlyApp
import com.dmonly.app.data.ExtractedMessage
import com.dmonly.app.data.FilterAction
import com.dmonly.app.data.MessageCategory
import com.dmonly.app.engine.MessageExtractor

class IgNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        // Ultra-cheap fast-reject before touching application container or notification extras.
        val pkg = sbn?.packageName ?: return
        if (pkg != SystemHealthChecker.INSTAGRAM_PACKAGE) return
        if (sbn.isOngoing) return

        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val app = applicationContext as? DmOnlyApp ?: return
        val container = app.container
        if (!container.rulesPreferences.firewallEnabled.value) return

        observeInstagramChannelSilence(sbn.key, rankingMap, container)

        val messages = MessageExtractor.extractFromNotification(
            notification = notification,
            defaultTimestampMs = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
        if (messages.isEmpty()) return

        // Cancel Instagram's notification immediately after extracting payload.
        try {
            cancelNotification(sbn.key)
        } catch (_: SecurityException) {
            return
        }

        val rules = container.rulesPreferences.rules.value
        val allowedBurst = ArrayList<ExtractedMessage>(messages.size)
        val quarantined = ArrayList<Pair<ExtractedMessage, MessageCategory>>(messages.size)
        var droppedCount = 0

        for (msg in messages) {
            if (container.deduplicator.isDuplicateAndRecord(msg.sender, msg.text, msg.timestampMs)) {
                continue
            }
            val decision = container.filterEngine.evaluate(msg, rules)
            when (decision.action) {
                FilterAction.ALLOW -> allowedBurst.add(msg)
                FilterAction.QUARANTINE -> quarantined.add(msg to decision.category)
                FilterAction.DROP -> droppedCount++
            }
        }

        var deliveredCount = 0
        if (allowedBurst.isNotEmpty()) {
            val posted = container.alertDispatcher.dispatchAllowedBurst(
                sourceNotification = notification,
                allowedMessages = allowedBurst,
                threadKey = sbn.key
            )
            if (posted) deliveredCount = allowedBurst.size
        }

        // Single batched SQLite transaction for the entire burst (minimal flash wakeups).
        if (quarantined.isNotEmpty() || deliveredCount > 0 || droppedCount > 0) {
            container.quarantineRepository.recordBatchAsync(
                quarantined = quarantined,
                deliveredDelta = deliveredCount,
                droppedDelta = droppedCount
            )
        }
    }

    private fun observeInstagramChannelSilence(
        key: String,
        rankingMap: RankingMap?,
        container: com.dmonly.app.AppContainer
    ) {
        if (rankingMap == null) return
        val ranking = Ranking()
        if (!rankingMap.getRanking(key, ranking)) return
        val channel = ranking.channel
        val isSilent = if (channel != null) {
            channel.importance <= NotificationManager.IMPORTANCE_LOW ||
                (channel.sound == null && !channel.shouldVibrate())
        } else {
            ranking.importance <= NotificationManager.IMPORTANCE_LOW
        }
        container.rulesPreferences.recordObservedIgChannelSilence(isSilent)
    }
}
