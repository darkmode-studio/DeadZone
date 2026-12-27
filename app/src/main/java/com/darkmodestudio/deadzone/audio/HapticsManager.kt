package com.darkmodestudio.deadzone.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.darkmodestudio.deadzone.core.GameEvent

class HapticsManager(context: Context) {
    @Volatile
    var enabled: Boolean = true

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun trigger(event: GameEvent) {
        if (!enabled) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val (ms, amp) = when (event) {
            GameEvent.SHOT_SHOTGUN -> 28L to 170
            GameEvent.SHOT_PLASMA -> 20L to 140
            GameEvent.SHOT_PISTOL -> 12L to 90
            GameEvent.SHOT_SMG -> 8L to 60
            GameEvent.PLAYER_HIT -> 65L to 230
            GameEvent.GAME_OVER -> 120L to 255
            GameEvent.ZOMBIE_DIE -> 16L to 110
            GameEvent.PICKUP -> 22L to 120
            else -> return
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        }
    }
}
