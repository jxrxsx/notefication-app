package com.notefication.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Reminder(val id: Long, val text: String)

object ReminderStore {
    private const val DB_NAME = "lembretes.db"
    private const val DB_VERSION = 1
    private const val TABLE = "lembretes"
    private const val OLD_PREFS = "lembretes"
    private const val OLD_KEY_TEXT = "texto"
    private const val OLD_KEY_MIGRATED = "migrado"

    fun getAll(context: Context): List<Reminder> {
        val reminders = ArrayList<Reminder>()
        database(context).query(
            TABLE,
            arrayOf("id", "texto"),
            null,
            null,
            null,
            null,
            "id ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                reminders.add(Reminder(cursor.getLong(0), cursor.getString(1)))
            }
        }
        return reminders
    }

    fun get(context: Context, id: Long): Reminder? {
        database(context).query(
            TABLE,
            arrayOf("id", "texto"),
            "id = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return Reminder(cursor.getLong(0), cursor.getString(1))
            }
        }
        return null
    }

    fun insert(context: Context, text: String): Long {
        val values = ContentValues().apply { put("texto", text) }
        return database(context).insert(TABLE, null, values)
    }

    fun update(context: Context, id: Long, text: String): Boolean {
        val values = ContentValues().apply { put("texto", text) }
        return database(context).update(
            TABLE,
            values,
            "id = ?",
            arrayOf(id.toString())
        ) > 0
    }

    fun delete(context: Context, id: Long) {
        database(context).delete(TABLE, "id = ?", arrayOf(id.toString()))
    }

    /** Move o lembrete único da versão 1.0 para o banco, uma única vez. */
    fun migrateLegacy(context: Context) {
        val prefs = context.applicationContext
            .getSharedPreferences(OLD_PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(OLD_KEY_MIGRATED, false)) return

        val text = prefs.getString(OLD_KEY_TEXT, "")?.trim().orEmpty()
        if (text.isNotEmpty()) {
            insert(context, text)
        }
        prefs.edit().clear().putBoolean(OLD_KEY_MIGRATED, true).apply()
    }

    private fun database(context: Context): SQLiteDatabase =
        Helper(context.applicationContext).writableDatabase

    private class Helper(context: Context) :
        SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE $TABLE (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "texto TEXT NOT NULL)"
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        }
    }
}
