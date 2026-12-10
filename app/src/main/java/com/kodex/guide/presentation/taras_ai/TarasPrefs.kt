package com.kodex.guide.presentation.taras_ai


import android.content.Context

private const val PREFS_NAME = "taras_prefs"
private const val KEY_DONT_SHOW_AGAIN = "dont_show_again"

class TarasPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var dontShowAgain: Boolean
        get() = prefs.getBoolean(KEY_DONT_SHOW_AGAIN, false)
        set(value) = prefs.edit().putBoolean(KEY_DONT_SHOW_AGAIN, value).apply()

    fun shouldShow(): Boolean = !dontShowAgain
}