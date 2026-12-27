package com.darkmodestudio.deadzone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.darkmodestudio.deadzone.audio.HapticsManager
import com.darkmodestudio.deadzone.audio.ScoreStore
import com.darkmodestudio.deadzone.audio.SoundEngine
import com.darkmodestudio.deadzone.core.GameEngine
import com.darkmodestudio.deadzone.core.GameEvent
import com.darkmodestudio.deadzone.ui.GameCanvas
import com.darkmodestudio.deadzone.ui.GameHud

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val scoreStore = ScoreStore(this)
        val soundEngine = SoundEngine().apply { enabled = scoreStore.isSoundEnabled() }
        val haptics = HapticsManager(this).apply { enabled = scoreStore.isHapticsEnabled() }
        val engine = GameEngine().apply { setInitialBestScore(scoreStore.loadBestScore()) }

        setContent {
            var frameTick by remember { mutableLongStateOf(0L) }
            var hud by remember { mutableStateOf(engine.snapshot()) }
            var soundEnabled by remember { mutableStateOf(soundEngine.enabled) }
            var hapticsEnabled by remember { mutableStateOf(haptics.enabled) }

            var moveX by remember { mutableStateOf(0f) }
            var moveY by remember { mutableStateOf(0f) }
            var aimX by remember { mutableStateOf(0f) }
            var aimY by remember { mutableStateOf(0f) }
            var firing by remember { mutableStateOf(false) }

            DisposableEffect(Unit) {
                onDispose { soundEngine.release() }
            }

            LaunchedEffect(Unit) {
                var lastNanos = 0L
                while (true) {
                    withFrameNanos { now ->
                        val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f)
                        lastNanos = now
                        engine.step(dt, moveX, moveY, aimX, aimY, firing)
                        val events = engine.drainEvents()
                        for (ev in events) {
                            soundEngine.play(ev)
                            haptics.trigger(ev)
                            if (ev == GameEvent.GAME_OVER || ev == GameEvent.WAVE_CLEAR) {
                                scoreStore.saveBestScore(engine.bestScore)
                            }
                        }
                        hud = engine.snapshot()
                        frameTick = now
                    }
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                GameCanvas(engine = engine, frameTick = frameTick)
                GameHud(
                    hud = hud,
                    soundEnabled = soundEnabled,
                    hapticsEnabled = hapticsEnabled,
                    onMoveChange = { dx, dy ->
                        moveX = dx
                        moveY = dy
                    },
                    onAimChange = { dx, dy, active ->
                        aimX = dx
                        aimY = dy
                        firing = active
                    },
                    onSelectWeapon = { engine.selectWeapon(it) },
                    onReload = { engine.triggerReload() },
                    onStart = {
                        engine.startNewGame()
                        hud = engine.snapshot()
                    },
                    onPause = {
                        engine.pause()
                        hud = engine.snapshot()
                    },
                    onResume = {
                        engine.resume()
                        hud = engine.snapshot()
                    },
                    onToggleSound = {
                        soundEnabled = !soundEnabled
                        soundEngine.enabled = soundEnabled
                        scoreStore.setSoundEnabled(soundEnabled)
                    },
                    onToggleHaptics = {
                        hapticsEnabled = !hapticsEnabled
                        haptics.enabled = hapticsEnabled
                        scoreStore.setHapticsEnabled(hapticsEnabled)
                    },
                    onSelectUpgrade = {
                        engine.applyUpgrade(it)
                        hud = engine.snapshot()
                    }
                )
            }
        }
    }
}
