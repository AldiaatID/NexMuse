package com.museai.container

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray

internal class LocalSpaceHistory(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "nexfora-space.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                room TEXT NOT NULL,
                sender TEXT NOT NULL,
                role TEXT NOT NULL,
                body TEXT NOT NULL,
                mentions TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX messages_by_room ON messages(room, id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun read(room: String): List<SpaceMessage> {
        return readableDatabase.query(
            "messages", arrayOf("id", "sender", "role", "body", "mentions", "created_at"),
            "room = ?", arrayOf(room), null, null, "id DESC", "200"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val mentions = JSONArray(cursor.getString(4))
                    add(SpaceMessage(
                        id = cursor.getLong(0),
                        sender = cursor.getString(1),
                        role = cursor.getString(2),
                        text = cursor.getString(3),
                        mentions = List(mentions.length()) { mentions.getString(it) },
                        createdAt = cursor.getLong(5)
                    ))
                }
            }.asReversed()
        }
    }

    fun insert(room: String, sender: String, role: String, text: String, mentions: List<String>): SpaceMessage {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("room", room)
            put("sender", sender)
            put("role", role)
            put("body", text)
            put("mentions", JSONArray(mentions).toString())
            put("created_at", now)
        }
        val id = writableDatabase.insertOrThrow("messages", null, values)
        return SpaceMessage(id, sender, role, text, mentions, now)
    }

    fun delete(room: String, id: Long) {
        writableDatabase.delete("messages", "room = ? AND id = ?", arrayOf(room, id.toString()))
    }

    fun clear(room: String) {
        writableDatabase.delete("messages", "room = ?", arrayOf(room))
    }
}
