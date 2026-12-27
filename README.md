# DeadZone

Native **Kotlin + Jetpack Compose** top-down twin-stick zombie shooter built for crisp 60 fps mobile play.

## Features
- **Dynamic Lighting & Juice:** Tactical flashlight cone, radial night vignette, muzzle flash bloom, brass shell casings, bullet tracers, knockback, hit-stop, and screen shake.
- **Procedural PCM Audio & Haptics:** Synthesized gunshots, shotgun booms, reload clicks, zombie hits/deaths, pickup chimes, wave horns, and low-health heartbeat.
- **4 Weapons & 4 Zombie Archetypes:** Pistol, Pump Shotgun, SMG, and Plasma Rifle vs. Walkers, Runners, Spitters, and Brute Bosses.
- **Wave Progression & Upgrades:** Level up between waves with 1-tap tactical perk cards.
- **Pure Kotlin Game Engine:** Deterministic, fixed-timestep simulation covered by JUnit unit tests.

## Modular Branches
- `feat/project-setup-ci` — Gradle Kotlin DSL, Compose BOM, manifest, GitHub Actions CI APK release
- `feat/core-game-engine` — `GameModels.kt`, `GameEngine.kt`, `GameEngineTest.kt`
- `feat/audio-and-haptics` — `SoundEngine.kt`, `HapticsManager.kt`, `ScoreStore.kt`
- `feat/compose-renderer-and-hud` — `GameCanvas.kt`, `GameHud.kt`, `MainActivity.kt`
