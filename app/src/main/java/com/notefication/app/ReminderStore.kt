package com.notefication.app

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences

object ReminderStore {
    private const val PREFS_NAME = "lembretes"
    private const val KEY_TEXT = "texto"

    fun getText(context: Context): String = prefs(context).getString(KEY_TEXT, "") ?: ""

    @SuppressLint("ApplySharedPref")
    fun save(context: Context, text: String) {
        prefs(context).edit().putString(KEY_TEXT, text).commit()
    }

    @SuppressLint("ApplySharedPref")
    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_TEXT).commit()
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
