package com.darkmodestudio.deadzone

import com.darkmodestudio.deadzone.core.GameEngine
import com.darkmodestudio.deadzone.core.GameEvent
import com.darkmodestudio.deadzone.core.GamePhase
import com.darkmodestudio.deadzone.core.WeaponType
import com.darkmodestudio.deadzone.core.Zombie
import com.darkmodestudio.deadzone.core.ZombieKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    @Test
    fun startNewGameResetsStateAndSpawnsWave() {
        val engine = GameEngine(rng = Random(42))
        engine.startNewGame()
        assertEquals(GamePhase.PLAYING, engine.phase)
        assertEquals(1, engine.wave)
        assertEquals(0, engine.score)
        assertEquals(WeaponType.PISTOL, engine.player.weapon)
        assertTrue(engine.drainEvents().contains(GameEvent.WAVE_START))
    }

    @Test
    fun playerMovesAndClampsWithinArena() {
        val engine = GameEngine(rng = Random(42))
        engine.startNewGame()
        val startX = engine.player.x
        repeat(15) {
            engine.step(0.016f, moveX = 1f, moveY = 0f, aimX = 1f, aimY = 0f, firing = false)
        }
        assertTrue(engine.player.x > startX)
        assertTrue(engine.player.x <= engine.worldWidth)
    }

    @Test
    fun firingConsumesAmmoAndTriggersReloadWhenEmpty() {
        val engine = GameEngine(rng = Random(42))
        engine.startNewGame()
        engine.player.ammoInMag[WeaponType.PISTOL] = 1
        engine.step(0.016f, moveX = 0f, moveY = 0f, aimX = 1f, aimY = 0f, firing = true)
        assertTrue(engine.player.reloading)
        assertEquals(0, engine.player.ammoInMag[WeaponType.PISTOL])
        assertTrue(engine.bullets.isNotEmpty())
        val events = engine.drainEvents()
        assertTrue(events.contains(GameEvent.SHOT_PISTOL))
        assertTrue(events.contains(GameEvent.RELOAD_START))
    }

    @Test
    fun bulletKillsZombieAndAwardsScore() {
        val engine = GameEngine(rng = Random(1))
        engine.startNewGame()
        val z = Zombie(
            id = 999,
            kind = ZombieKind.WALKER,
            x = engine.player.x + 60f,
            y = engine.player.y,
            hp = 10f,
            maxHp = 60f
        )
        engine.zombies.add(z)
        engine.step(0.016f, 0f, 0f, 1f, 0f, firing = true)
        repeat(10) {
            engine.step(0.016f, 0f, 0f, 1f, 0f, firing = false)
        }
        assertTrue(engine.kills >= 1)
        assertTrue(engine.score >= ZombieKind.WALKER.score)
        assertTrue(engine.bestScore >= engine.score)
    }

    @Test
    fun pauseAndResumeFreezeSimulation() {
        val engine = GameEngine(rng = Random(7))
        engine.startNewGame()
        engine.pause()
        assertEquals(GamePhase.PAUSED, engine.phase)
        val px = engine.player.x
        engine.step(0.05f, 1f, 0f, 1f, 0f, firing = true)
        assertEquals(px, engine.player.x, 0.001f)
        engine.resume()
        assertEquals(GamePhase.PLAYING, engine.phase)
    }

    @Test
    fun shotgunUnlockAndFireSpawnsMultiplePellets() {
        val engine = GameEngine(rng = Random(9))
        engine.startNewGame()
        engine.selectWeapon(WeaponType.SHOTGUN)
        assertEquals(WeaponType.SHOTGUN, engine.player.weapon)
        engine.step(0.016f, 0f, 0f, 0f, -1f, firing = true)
        assertEquals(WeaponType.SHOTGUN.pellets, engine.bullets.size)
    }
}
