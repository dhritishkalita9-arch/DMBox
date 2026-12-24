package com.dmonly.app.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class QuarantineRepository(
    private val dbHelper: DmOnlyDatabaseHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _quarantineItems = MutableStateFlow<List<QuarantineItem>>(emptyList())
    val quarantineItems: StateFlow<List<QuarantineItem>> = _quarantineItems.asStateFlow()

    private val _todayStats = MutableStateFlow(DailyStats(DmOnlyDatabaseHelper.todayKey()))
    val todayStats: StateFlow<DailyStats> = _todayStats.asStateFlow()

    private val _lastDismissed = MutableStateFlow<QuarantineItem?>(null)
    val lastDismissed: StateFlow<QuarantineItem?> = _lastDismissed.asStateFlow()

    init {
        refreshAsync()
    }

    fun refreshAsync() {
        scope.launch { refreshBlocking() }
    }

    fun refreshBlocking() {
        val now = System.currentTimeMillis()
        val dayKey = DmOnlyDatabaseHelper.formatDayKey(now)
        _quarantineItems.value = dbHelper.getQuarantineItems(now)
        _todayStats.value = dbHelper.getDailyStats(dayKey)
    }

    /**
     * Persists an entire notification burst in a single SQLite transaction and
     * updates in-memory StateFlows incrementally without re-reading 500 rows.
     */
    fun recordBatchBlocking(
        quarantined: List<Pair<ExtractedMessage, MessageCategory>>,
        deliveredDelta: Int = 0,
        droppedDelta: Int = 0
    ) {
        if (quarantined.isEmpty() && deliveredDelta <= 0 && droppedDelta <= 0) return
        val now = System.currentTimeMillis()
        val todayKey = DmOnlyDatabaseHelper.formatDayKey(now)
        val inserted = dbHelper.recordBatchTransaction(
            quarantined = quarantined,
            deliveredDelta = deliveredDelta,
            droppedDelta = droppedDelta,
            nowMs = now
        )

        if (inserted.isNotEmpty()) {
            _quarantineItems.update { current ->
                (inserted + current)
                    .sortedByDescending { it.timestampMs }
                    .take(500)
            }
        }

        _todayStats.update { current ->
            val base = if (current.dayKey == todayKey) current else DailyStats(todayKey)
            base.copy(
                deliveredCount = base.deliveredCount + deliveredDelta,
                quarantinedCount = base.quarantinedCount + quarantined.size,
                droppedCount = base.droppedCount + droppedDelta
            )
        }
    }

    fun recordBatchAsync(
        quarantined: List<Pair<ExtractedMessage, MessageCategory>>,
        deliveredDelta: Int = 0,
        droppedDelta: Int = 0
    ) {
        if (quarantined.isEmpty() && deliveredDelta <= 0 && droppedDelta <= 0) return
        scope.launch {
            recordBatchBlocking(
                quarantined = quarantined,
                deliveredDelta = deliveredDelta,
                droppedDelta = droppedDelta
            )
        }
    }

    fun dismissItem(id: Long) {
        val snapshot = _quarantineItems.value.firstOrNull { it.id == id }
        _lastDismissed.value = snapshot
        _quarantineItems.update { current -> current.filterNot { it.id == id } }
        scope.launch {
            dbHelper.deleteQuarantineItem(id)
        }
    }

    fun undoLastDismiss() {
        val item = _lastDismissed.value ?: return
        _lastDismissed.value = null
        scope.launch {
            val newId = dbHelper.restoreQuarantineItem(item)
            if (newId > 0L) {
                val restored = item.copy(id = newId)
                _quarantineItems.update { current ->
                    (listOf(restored) + current).sortedByDescending { it.timestampMs }
                }
            }
        }
    }

    fun clearUndoBanner() {
        _lastDismissed.value = null
    }

    fun clearAll() {
        _lastDismissed.value = null
        _quarantineItems.value = emptyList()
        scope.launch {
            dbHelper.clearAllQuarantine()
        }
    }
}
