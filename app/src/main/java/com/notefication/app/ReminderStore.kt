package com.notefication.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Reminder(val id: Long, val text: String, val persistent: Boolean)

object ReminderStore {
    private const val DB_NAME = "lembretes.db"
    private const val DB_VERSION = 2
    private const val TABLE = "lembretes"
    private const val COL_ID = "id"
    private const val COL_TEXT = "texto"
    private const val COL_PERSISTENT = "fixo"
    private const val OLD_PREFS = "lembretes"
    private const val OLD_KEY_TEXT = "texto"
    private const val OLD_KEY_MIGRATED = "migrado"

    fun getAll(context: Context): List<Reminder> {
        val reminders = ArrayList<Reminder>()
        database(context).query(
            TABLE,
            arrayOf(COL_ID, COL_TEXT, COL_PERSISTENT),
            null,
            null,
            null,
            null,
            "$COL_ID ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                reminders.add(read(cursor))
            }
        }
        return reminders
    }

    fun get(context: Context, id: Long): Reminder? {
        database(context).query(
            TABLE,
            arrayOf(COL_ID, COL_TEXT, COL_PERSISTENT),
            "$COL_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return read(cursor)
            }
        }
        return null
    }

    fun insert(context: Context, text: String, persistent: Boolean): Long {
        val values = ContentValues().apply {
            put(COL_TEXT, text)
            put(COL_PERSISTENT, if (persistent) 1 else 0)
        }
        return database(context).insert(TABLE, null, values)
    }

    fun update(context: Context, id: Long, text: String, persistent: Boolean): Boolean {
        val values = ContentValues().apply {
            put(COL_TEXT, text)
            put(COL_PERSISTENT, if (persistent) 1 else 0)
        }
        return database(context).update(
            TABLE,
            values,
            "$COL_ID = ?",
            arrayOf(id.toString())
        ) > 0
    }

    fun delete(context: Context, id: Long) {
        database(context).delete(TABLE, "$COL_ID = ?", arrayOf(id.toString()))
    }

    /** Move o lembrete único da versão 1.0 para o banco, uma única vez. */
    fun migrateLegacy(context: Context) {
        val prefs = context.applicationContext
            .getSharedPreferences(OLD_PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(OLD_KEY_MIGRATED, false)) return

        val text = prefs.getString(OLD_KEY_TEXT, "")?.trim().orEmpty()
        if (text.isNotEmpty()) {
            insert(context, text, persistent = true)
        }
        prefs.edit().clear().putBoolean(OLD_KEY_MIGRATED, true).apply()
    }

    private fun read(cursor: android.database.Cursor): Reminder =
        Reminder(
            id = cursor.getLong(0),
            text = cursor.getString(1),
            persistent = cursor.getInt(2) != 0
        )

    private fun database(context: Context): SQLiteDatabase =
        Helper(context.applicationContext).writableDatabase

    private class Helper(context: Context) :
        SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE $TABLE (" +
                    "$COL_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_TEXT TEXT NOT NULL, " +
                    "$COL_PERSISTENT INTEGER NOT NULL DEFAULT 1)"
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) {
                db.execSQL(
                    "ALTER TABLE $TABLE ADD COLUMN " +
                        "$COL_PERSISTENT INTEGER NOT NULL DEFAULT 1"
                )
            }
        }
    }
}
