package com.gunturaa.pocketcare.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class PocketCareDb(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE finance_entries (
                id TEXT PRIMARY KEY,
                timestamp TEXT NOT NULL,
                direction TEXT NOT NULL,
                amount INTEGER NOT NULL,
                merchant TEXT NOT NULL,
                source_app TEXT NOT NULL,
                category TEXT NOT NULL,
                raw_note TEXT NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE security_alerts (
                id TEXT PRIMARY KEY,
                timestamp TEXT NOT NULL,
                severity TEXT NOT NULL,
                source_app TEXT NOT NULL,
                reason TEXT NOT NULL,
                snippet TEXT NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE activity_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp TEXT NOT NULL,
                module TEXT NOT NULL,
                title TEXT NOT NULL,
                detail TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema v1 initial release.
    }

    fun insertFinance(entry: FinanceEntry) {
        val cv = ContentValues().apply {
            put("id", entry.id)
            put("timestamp", entry.timestamp)
            put("direction", entry.direction)
            put("amount", entry.amount)
            put("merchant", entry.merchant)
            put("source_app", entry.sourceApp)
            put("category", entry.category)
            put("raw_note", entry.rawNote)
            put("synced", if (entry.synced) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("finance_entries", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun listFinance(limit: Int = 50): List<FinanceEntry> {
        val list = mutableListOf<FinanceEntry>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp, direction, amount, merchant, source_app, category, raw_note, synced FROM finance_entries ORDER BY timestamp DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += FinanceEntry(
                    id = c.getString(0),
                    timestamp = c.getString(1),
                    direction = c.getString(2),
                    amount = c.getLong(3),
                    merchant = c.getString(4),
                    sourceApp = c.getString(5),
                    category = c.getString(6),
                    rawNote = c.getString(7),
                    synced = c.getInt(8) == 1
                )
            }
        }
        return list
    }

    fun listUnsyncedFinance(limit: Int = 50): List<FinanceEntry> {
        val list = mutableListOf<FinanceEntry>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp, direction, amount, merchant, source_app, category, raw_note, synced FROM finance_entries WHERE synced = 0 ORDER BY timestamp ASC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += FinanceEntry(
                    id = c.getString(0),
                    timestamp = c.getString(1),
                    direction = c.getString(2),
                    amount = c.getLong(3),
                    merchant = c.getString(4),
                    sourceApp = c.getString(5),
                    category = c.getString(6),
                    rawNote = c.getString(7),
                    synced = false
                )
            }
        }
        return list
    }

    fun markFinanceSynced(ids: List<String>) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            val cv = ContentValues().apply { put("synced", 1) }
            for (id in ids) {
                db.update("finance_entries", cv, "id = ?", arrayOf(id))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun insertSecurityAlert(alert: SecurityAlert) {
        val cv = ContentValues().apply {
            put("id", alert.id)
            put("timestamp", alert.timestamp)
            put("severity", alert.severity)
            put("source_app", alert.sourceApp)
            put("reason", alert.reason)
            put("snippet", alert.snippet)
            put("synced", if (alert.synced) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("security_alerts", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun listSecurityAlerts(limit: Int = 30): List<SecurityAlert> {
        val list = mutableListOf<SecurityAlert>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp, severity, source_app, reason, snippet, synced FROM security_alerts ORDER BY timestamp DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += SecurityAlert(
                    id = c.getString(0),
                    timestamp = c.getString(1),
                    severity = c.getString(2),
                    sourceApp = c.getString(3),
                    reason = c.getString(4),
                    snippet = c.getString(5),
                    synced = c.getInt(6) == 1
                )
            }
        }
        return list
    }

    fun listUnsyncedSecurityAlerts(limit: Int = 20): List<SecurityAlert> {
        val list = mutableListOf<SecurityAlert>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp, severity, source_app, reason, snippet, synced FROM security_alerts WHERE synced = 0 ORDER BY timestamp ASC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += SecurityAlert(
                    id = c.getString(0),
                    timestamp = c.getString(1),
                    severity = c.getString(2),
                    sourceApp = c.getString(3),
                    reason = c.getString(4),
                    snippet = c.getString(5),
                    synced = false
                )
            }
        }
        return list
    }

    fun markSecurityAlertSynced(id: String) {
        val cv = ContentValues().apply { put("synced", 1) }
        writableDatabase.update("security_alerts", cv, "id = ?", arrayOf(id))
    }

    fun pendingSyncCount(): Int {
        var total = 0
        readableDatabase.rawQuery("SELECT COUNT(*) FROM finance_entries WHERE synced = 0", null).use { c ->
            if (c.moveToFirst()) total += c.getInt(0)
        }
        readableDatabase.rawQuery("SELECT COUNT(*) FROM security_alerts WHERE synced = 0", null).use { c ->
            if (c.moveToFirst()) total += c.getInt(0)
        }
        return total
    }

    fun logActivity(timestamp: String, module: String, title: String, detail: String) {
        val cv = ContentValues().apply {
            put("timestamp", timestamp)
            put("module", module)
            put("title", title)
            put("detail", detail)
        }
        writableDatabase.insert("activity_logs", null, cv)
        // Keep only latest 100 entries so local DB never grows unbounded on 32GB phones.
        writableDatabase.execSQL(
            "DELETE FROM activity_logs WHERE id NOT IN (SELECT id FROM activity_logs ORDER BY id DESC LIMIT 100)"
        )
    }

    fun listActivityLogs(limit: Int = 20): List<ActivityLogEntry> {
        val list = mutableListOf<ActivityLogEntry>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp, module, title, detail FROM activity_logs ORDER BY id DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += ActivityLogEntry(
                    id = c.getLong(0),
                    timestamp = c.getString(1),
                    module = c.getString(2),
                    title = c.getString(3),
                    detail = c.getString(4)
                )
            }
        }
        return list
    }

    companion object {
        private const val DB_NAME = "pocketcare.db"
        private const val DB_VERSION = 1
    }
}
