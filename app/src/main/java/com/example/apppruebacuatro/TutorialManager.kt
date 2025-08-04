package com.example.apppruebacuatro

import android.content.Context
import android.content.SharedPreferences
import android.preference.PreferenceManager

class TutorialManager(context: Context) {
    private val prefs: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)

    fun shouldShowTutorial(): Boolean {
        return !prefs.getBoolean(PREF_TUTORIAL_SHOWN, false)
    }

    fun markTutorialAsShown() {
        prefs.edit().putBoolean(PREF_TUTORIAL_SHOWN, true).apply()
    }

    companion object {
        private const val PREF_TUTORIAL_SHOWN = "tutorial_shown"
    }
}