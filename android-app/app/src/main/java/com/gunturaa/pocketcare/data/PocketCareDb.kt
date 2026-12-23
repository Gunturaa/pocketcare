package com.gunturaa.pocketcare.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.gunturaa.pocketcare.core.ByteFormatter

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
        createMealTable(db)
        createWeightTable(db)
        createNotesTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createMealTable(db)
        }
        if (oldVersion < 3) {
            createWeightTable(db)
        }
        if (oldVersion < 4) {
            createNotesTable(db)
        }
    }

    private fun createNotesTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS pita_notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                timestamp TEXT NOT NULL,
                content TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createWeightTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS weight_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date_iso TEXT NOT NULL,
                weight_kg REAL NOT NULL
            )
            """.trimIndent()
        )
    }

    private fun createMealTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS meal_entries (
                id TEXT PRIMARY KEY,
                date_iso TEXT NOT NULL,
                timestamp TEXT NOT NULL,
                slot_id TEXT NOT NULL,
                food_name TEXT NOT NULL,
                calories INTEGER NOT NULL,
                protein_g INTEGER NOT NULL,
                cost_rp INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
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

    fun insertMeal(entry: MealEntry) {
        val cv = ContentValues().apply {
            put("id", entry.id)
            put("date_iso", entry.dateIso)
            put("timestamp", entry.timestamp)
            put("slot_id", entry.slotId)
            put("food_name", entry.foodName)
            put("calories", entry.calories)
            put("protein_g", entry.proteinG)
            put("cost_rp", entry.costRp)
        }
        writableDatabase.insertWithOnConflict("meal_entries", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun listMealsForDate(dateIso: String): List<MealEntry> {
        val list = mutableListOf<MealEntry>()
        readableDatabase.rawQuery(
            "SELECT id, date_iso, timestamp, slot_id, food_name, calories, protein_g, cost_rp FROM meal_entries WHERE date_iso = ? ORDER BY timestamp DESC",
            arrayOf(dateIso)
        ).use { c ->
            while (c.moveToNext()) {
                list += MealEntry(
                    id = c.getString(0),
                    dateIso = c.getString(1),
                    timestamp = c.getString(2),
                    slotId = c.getString(3),
                    foodName = c.getString(4),
                    calories = c.getInt(5),
                    proteinG = c.getInt(6),
                    costRp = c.getLong(7)
                )
            }
        }
        return list
    }

    fun deleteMeal(id: String) {
        writableDatabase.delete("meal_entries", "id = ?", arrayOf(id))
    }

    fun listRecentMeals(limit: Int = 60): List<MealEntry> {
        val list = mutableListOf<MealEntry>()
        readableDatabase.rawQuery(
            "SELECT id, date_iso, timestamp, slot_id, food_name, calories, protein_g, cost_rp FROM meal_entries ORDER BY timestamp DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += MealEntry(
                    id = c.getString(0),
                    dateIso = c.getString(1),
                    timestamp = c.getString(2),
                    slotId = c.getString(3),
                    foodName = c.getString(4),
                    calories = c.getInt(5),
                    proteinG = c.getInt(6),
                    costRp = c.getLong(7)
                )
            }
        }
        return list
    }

    fun insertWeightLog(dateIso: String, weightKg: Float) {
        writableDatabase.delete("weight_logs", "date_iso = ?", arrayOf(dateIso))
        val cv = ContentValues().apply {
            put("date_iso", dateIso)
            put("weight_kg", weightKg)
        }
        writableDatabase.insert("weight_logs", null, cv)
    }

    fun listWeightLogs(limit: Int = 14): List<WeightLogEntry> {
        val list = mutableListOf<WeightLogEntry>()
        readableDatabase.rawQuery(
            "SELECT id, date_iso, weight_kg FROM weight_logs ORDER BY date_iso ASC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += WeightLogEntry(
                    id = c.getLong(0),
                    dateIso = c.getString(1),
                    weightKg = c.getFloat(2)
                )
            }
        }
        return list
    }

    fun insertNote(timestamp: String, content: String): Long {
        val cv = ContentValues().apply {
            put("timestamp", timestamp)
            put("content", content.trim())
        }
        return writableDatabase.insert("pita_notes", null, cv)
    }

    fun listNotes(limit: Int = 20): List<Pair<Long, String>> {
        val list = mutableListOf<Pair<Long, String>>()
        readableDatabase.rawQuery(
            "SELECT id, content FROM pita_notes ORDER BY id DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += c.getLong(0) to c.getString(1)
            }
        }
        return list
    }

    fun listNoteEntries(limit: Int = 40): List<PitaNoteEntry> {
        val list = mutableListOf<PitaNoteEntry>()
        readableDatabase.rawQuery(
            "SELECT id, timestamp, content FROM pita_notes ORDER BY id DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list += PitaNoteEntry(
                    id = c.getLong(0),
                    timestamp = c.getString(1),
                    content = c.getString(2)
                )
            }
        }
        return list
    }

    fun mergeRestoredNotes(notes: List<PitaNoteEntry>) {
        if (notes.isEmpty()) return
        val existing = listNotes(200).map { it.second.trim().lowercase() }.toMutableSet()
        for (n in notes) {
            val clean = n.content.trim()
            if (clean.isBlank()) continue
            if (existing.add(clean.lowercase())) {
                insertNote(n.timestamp.ifBlank { ByteFormatter.formatIsoNow() }, clean)
            }
        }
    }

    fun deleteNoteByQuery(query: String): Int {
        val q = query.trim()
        if (q.isBlank()) return 0
        return writableDatabase.delete("pita_notes", "LOWER(content) LIKE ?", arrayOf("%${q.lowercase()}%"))
    }

    companion object {
        private const val DB_NAME = "pocketcare.db"
        private const val DB_VERSION = 4
    }
}
