package com.bharat.jarvis.assistant

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class ChatMessage(val id: Long, val speaker: String, val text: String, val createdAt: Long)

class ChatMemoryStore(context: Context) : SQLiteOpenHelper(context, "bharat_jarvis.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                speaker TEXT NOT NULL,
                body TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Migrations will be added when the schema changes.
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

    fun clearAll() {
        writableDatabase.delete("messages", null, null)
    }
}
