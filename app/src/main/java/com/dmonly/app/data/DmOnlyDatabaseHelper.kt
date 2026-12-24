package com.dmonly.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class DmOnlyDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    @Volatile
    private var lastPruneMs: Long = 0L

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_QUARANTINE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_SENDER TEXT NOT NULL,
                $COL_PREVIEW TEXT NOT NULL,
                $COL_CATEGORY TEXT NOT NULL,
                $COL_TIMESTAMP INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX idx_quarantine_ts ON $TABLE_QUARANTINE($COL_TIMESTAMP DESC)"
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_DAILY_STATS (
                $COL_DAY_KEY TEXT PRIMARY KEY,
                $COL_DELIVERED INTEGER NOT NULL DEFAULT 0,
                $COL_QUARANTINED INTEGER NOT NULL DEFAULT 0,
                $COL_DROPPED INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema v1; preserve user history across future migrations.
    }

    /**
     * Inserts a burst of quarantined items and updates daily stats in ONE SQLite transaction
     * to minimize flash wakeups and battery drain.
     */
    @Synchronized
    fun recordBatchTransaction(
        quarantined: List<Pair<ExtractedMessage, MessageCategory>>,
        deliveredDelta: Int = 0,
        droppedDelta: Int = 0,
        nowMs: Long = System.currentTimeMillis()
    ): List<QuarantineItem> {
        val db = writableDatabase
        val inserted = ArrayList<QuarantineItem>(quarantined.size)
        val todayKey = formatDayKey(nowMs)

        db.beginTransaction()
        try {
            maybePruneExpired(db, nowMs, force = false)

            for ((msg, category) in quarantined) {
                val sender = msg.sender.trim().ifEmpty { "Instagram" }
                val preview = msg.text.trim().take(280)
                val values = ContentValues().apply {
                    put(COL_SENDER, sender)
                    put(COL_PREVIEW, preview)
                    put(COL_CATEGORY, category.name)
                    put(COL_TIMESTAMP, msg.timestampMs)
                }
                val id = db.insert(TABLE_QUARANTINE, null, values)
                if (id > 0L) {
                    inserted.add(
                        QuarantineItem(
                            id = id,
                            senderName = sender,
                            previewText = preview,
                            category = category,
                            timestampMs = msg.timestampMs
                        )
                    )
                }
            }

            if (deliveredDelta > 0 || quarantined.isNotEmpty() || droppedDelta > 0) {
                db.execSQL(
                    """
                    INSERT INTO $TABLE_DAILY_STATS ($COL_DAY_KEY, $COL_DELIVERED, $COL_QUARANTINED, $COL_DROPPED)
                    VALUES (?, ?, ?, ?)
                    ON CONFLICT($COL_DAY_KEY) DO UPDATE SET
                        $COL_DELIVERED = $COL_DELIVERED + excluded.$COL_DELIVERED,
                        $COL_QUARANTINED = $COL_QUARANTINED + excluded.$COL_QUARANTINED,
                        $COL_DROPPED = $COL_DROPPED + excluded.$COL_DROPPED
                    """.trimIndent(),
                    arrayOf(todayKey, deliveredDelta, quarantined.size, droppedDelta)
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    @Synchronized
    fun restoreQuarantineItem(item: QuarantineItem): Long {
        val values = ContentValues().apply {
            put(COL_SENDER, item.senderName)
            put(COL_PREVIEW, item.previewText)
            put(COL_CATEGORY, item.category.name)
            put(COL_TIMESTAMP, item.timestampMs)
        }
        return writableDatabase.insert(TABLE_QUARANTINE, null, values)
    }

    @Synchronized
    fun getQuarantineItems(nowMs: Long = System.currentTimeMillis()): List<QuarantineItem> {
        val db = writableDatabase
        maybePruneExpired(db, nowMs, force = true)
        val results = mutableListOf<QuarantineItem>()
        db.query(
            TABLE_QUARANTINE,
            arrayOf(COL_ID, COL_SENDER, COL_PREVIEW, COL_CATEGORY, COL_TIMESTAMP),
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP DESC",
            MAX_DIGEST_ROWS.toString()
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(COL_ID)
            val senderIdx = cursor.getColumnIndexOrThrow(COL_SENDER)
            val previewIdx = cursor.getColumnIndexOrThrow(COL_PREVIEW)
            val categoryIdx = cursor.getColumnIndexOrThrow(COL_CATEGORY)
            val tsIdx = cursor.getColumnIndexOrThrow(COL_TIMESTAMP)
            while (cursor.moveToNext()) {
                val categoryName = cursor.getString(categoryIdx)
                val category = MessageCategory.entries.firstOrNull { it.name == categoryName }
                    ?: MessageCategory.REEL
                results.add(
                    QuarantineItem(
                        id = cursor.getLong(idIdx),
                        senderName = cursor.getString(senderIdx),
                        previewText = cursor.getString(previewIdx),
                        category = category,
                        timestampMs = cursor.getLong(tsIdx)
                    )
                )
            }
        }
        return results
    }

    @Synchronized
    fun deleteQuarantineItem(id: Long): Int {
        return writableDatabase.delete(TABLE_QUARANTINE, "$COL_ID = ?", arrayOf(id.toString()))
    }

    @Synchronized
    fun clearAllQuarantine(): Int {
        return writableDatabase.delete(TABLE_QUARANTINE, null, null)
    }

    @Synchronized
    fun getDailyStats(dayKey: String): DailyStats {
        val db = readableDatabase
        db.query(
            TABLE_DAILY_STATS,
            arrayOf(COL_DAY_KEY, COL_DELIVERED, COL_QUARANTINED, COL_DROPPED),
            "$COL_DAY_KEY = ?",
            arrayOf(dayKey),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return DailyStats(
                    dayKey = cursor.getString(0),
                    deliveredCount = cursor.getInt(1),
                    quarantinedCount = cursor.getInt(2),
                    droppedCount = cursor.getInt(3)
                )
            }
        }
        return DailyStats(dayKey = dayKey)
    }

    private fun maybePruneExpired(db: SQLiteDatabase, nowMs: Long, force: Boolean) {
        // Throttle background pruning to at most once per hour to save battery and I/O.
        if (!force && nowMs - lastPruneMs < PRUNE_INTERVAL_MS) return
        val cutoffMs = nowMs - SEVEN_DAYS_MS
        db.delete(TABLE_QUARANTINE, "$COL_TIMESTAMP < ?", arrayOf(cutoffMs.toString()))
        val statsCutoffKey = formatDayKey(nowMs - THIRTY_DAYS_MS)
        db.delete(TABLE_DAILY_STATS, "$COL_DAY_KEY < ?", arrayOf(statsCutoffKey))
        lastPruneMs = nowMs
    }

    companion object {
        private const val DB_NAME = "dmonly.db"
        private const val DB_VERSION = 1

        private const val TABLE_QUARANTINE = "quarantine_items"
        private const val COL_ID = "id"
        private const val COL_SENDER = "sender_name"
        private const val COL_PREVIEW = "preview_text"
        private const val COL_CATEGORY = "category"
        private const val COL_TIMESTAMP = "timestamp"

        private const val TABLE_DAILY_STATS = "daily_stats"
        private const val COL_DAY_KEY = "day_key"
        private const val COL_DELIVERED = "delivered_count"
        private const val COL_QUARANTINED = "quarantined_count"
        private const val COL_DROPPED = "dropped_count"

        private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L
        private const val THIRTY_DAYS_MS = 30L * 24L * 60L * 60L * 1000L
        private const val PRUNE_INTERVAL_MS = 60L * 60L * 1000L
        private const val MAX_DIGEST_ROWS = 500

        fun formatDayKey(timestampMs: Long = System.currentTimeMillis()): String {
            return Instant.ofEpochMilli(timestampMs)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .toString()
        }

        fun todayKey(): String = LocalDate.now().toString()
    }
}
