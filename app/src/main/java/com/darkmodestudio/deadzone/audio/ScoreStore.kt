package com.darkmodestudio.deadzone.audio

import android.content.Context

class ScoreStore(context: Context) {
    private val prefs = context.getSharedPreferences("deadzone_prefs", Context.MODE_PRIVATE)

    fun loadBestScore(): Int = prefs.getInt("best_score", 0)
    fun saveBestScore(value: Int) {
        if (value > loadBestScore()) {
            prefs.edit().putInt("best_score", value).apply()
        }
    }

    fun isSoundEnabled(): Boolean = prefs.getBoolean("sound_enabled", true)
    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
    }

    fun isHapticsEnabled(): Boolean = prefs.getBoolean("haptics_enabled", true)
    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("haptics_enabled", enabled).apply()
    }
}
