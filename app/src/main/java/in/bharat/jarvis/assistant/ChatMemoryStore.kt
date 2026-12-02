package com.bharat.jarvis.assistant

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ChatMessage(val id: Long, val speaker: String, val text: String, val createdAt: Long)
data class AgentTaskRecord(val id: Long, val request: String, val status: String, val result: String, val updatedAt: Long)

class ChatMemoryStore(context: Context) : SQLiteOpenHelper(context, "bharat_jarvis.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                speaker TEXT NOT NULL,
                body TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        createAgentTasksTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createAgentTasksTable(db)
    }

    private fun createAgentTasksTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS agent_tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                request TEXT NOT NULL,
                status TEXT NOT NULL,
                result TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
        """.trimIndent())
    }

    fun startAgentTask(request: String): Long {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("request", request)
            put("status", "running")
            put("result", "")
            put("created_at", now)
            put("updated_at", now)
        }
        return writableDatabase.insert("agent_tasks", null, values)
    }

    fun cancelAgentTask(id: Long) {
        val values = ContentValues().apply {
            put("status", "cancelled")
            put("result", "यूज़र ने यह काम बीच में रोक दिया।")
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("agent_tasks", values, "id = ? AND status = ?", arrayOf(id.toString(), "running"))
    }

    fun finishAgentTask(id: Long, result: String, failed: Boolean = false) {
        val values = ContentValues().apply {
            put("status", if (failed) "failed" else "completed")
            put("result", result.take(12000))
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("agent_tasks", values, "id = ?", arrayOf(id.toString()))
    }

    fun recentAgentTasks(limit: Int = 20): List<AgentTaskRecord> {
        val tasks = mutableListOf<AgentTaskRecord>()
        readableDatabase.query(
            "agent_tasks",
            arrayOf("id", "request", "status", "result", "updated_at"),
            null, null, null, null, "id DESC", limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                tasks += AgentTaskRecord(
                    cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                    cursor.getString(3), cursor.getLong(4)
                )
            }
        }
        return tasks
    }

    fun add(speaker: String, body: String): Long {
        val values = ContentValues().apply {
            put("speaker", speaker)
            put("body", body)
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("messages", null, values)
    }

    fun latest(limit: Int = 100): List<ChatMessage> {
        val result = mutableListOf<ChatMessage>()
        readableDatabase.query(
            "messages", arrayOf("id", "speaker", "body", "created_at"),
            null, null, null, null, "id DESC", limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += ChatMessage(
                    cursor.getLong(0), cursor.getString(1),
                    cursor.getString(2), cursor.getLong(3)
                )
            }
        }
        return result.reversed()
    }


    /** Lightweight on-device keyword retrieval over saved conversations. */
    fun search(query: String, limit: Int = 8): List<ChatMessage> {
        val terms = query.lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 3 }
            .distinct()
            .take(6)
        if (terms.isEmpty()) return emptyList()

        val selection = terms.joinToString(" OR ") { "LOWER(body) LIKE ?" }
        val args = terms.map { "%$it%" }.toTypedArray()
        val result = mutableListOf<ChatMessage>()
        readableDatabase.query(
            "messages",
            arrayOf("id", "speaker", "body", "created_at"),
            selection,
            args,
            null,
            null,
            "id DESC",
            limit.toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += ChatMessage(
                    cursor.getLong(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getLong(3)
                )
            }
        }
        return result.reversed()
    }

    /** Mark tasks left running by a process kill/reboot as interrupted on next launch. */
    fun markInterruptedAgentTasks() {
        val values = ContentValues().apply {
            put("status", "interrupted")
            put("result", "ऐप बंद होने या प्रक्रिया रुकने के कारण यह काम बीच में रुक गया। इसे फिर से चलाया जा सकता है।")
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("agent_tasks", values, "status = ?", arrayOf("running"))
    }

    fun clearAll() {
        writableDatabase.delete("messages", null, null)
        writableDatabase.delete("agent_tasks", null, null)
    }
}
