package com.darkmodestudio.deadzone.core

enum class GamePhase {
    TITLE,
    PLAYING,
    WAVE_CLEAR,
    PAUSED,
    GAME_OVER
}

enum class WeaponType(
    val displayName: String,
    val damage: Float,
    val fireIntervalSec: Float,
    val magSize: Int,
    val reloadSec: Float,
    val bulletSpeed: Float,
    val pellets: Int,
    val spreadRad: Float,
    val knockback: Float,
    val pierce: Int,
    val shake: Float,
    val unlockWave: Int
) {
    PISTOL(
        displayName = "P9 Tactical",
        damage = 32f,
        fireIntervalSec = 0.24f,
        magSize = 12,
        reloadSec = 0.95f,
        bulletSpeed = 1050f,
        pellets = 1,
        spreadRad = 0.03f,
        knockback = 120f,
        pierce = 0,
        shake = 3.5f,
        unlockWave = 1
    ),
    SHOTGUN(
        displayName = "M870 Riot",
        damage = 22f,
        fireIntervalSec = 0.62f,
        magSize = 6,
        reloadSec = 1.45f,
        bulletSpeed = 920f,
        pellets = 6,
        spreadRad = 0.26f,
        knockback = 240f,
        pierce = 0,
        shake = 9.0f,
        unlockWave = 1
    ),
    SMG(
        displayName = "VZ-99 SMG",
        damage = 19f,
        fireIntervalSec = 0.085f,
        magSize = 32,
        reloadSec = 1.2f,
        bulletSpeed = 1120f,
        pellets = 1,
        spreadRad = 0.09f,
        knockback = 70f,
        pierce = 0,
        shake = 2.8f,
        unlockWave = 2
    ),
    PLASMA(
        displayName = "ARC-7 Rail",
        damage = 68f,
        fireIntervalSec = 0.38f,
        magSize = 8,
        reloadSec = 1.35f,
        bulletSpeed = 1320f,
        pellets = 1,
        spreadRad = 0.01f,
        knockback = 210f,
        pierce = 2,
        shake = 6.5f,
        unlockWave = 3
    )
}

enum class ZombieKind(
    val radius: Float,
    val baseHp: Float,
    val speed: Float,
    val damage: Float,
    val score: Int
) {
    WALKER(radius = 20f, baseHp = 60f, speed = 92f, damage = 14f, score = 100),
    RUNNER(radius = 17f, baseHp = 40f, speed = 178f, damage = 11f, score = 150),
    BRUTE(radius = 30f, baseHp = 220f, speed = 64f, damage = 28f, score = 400),
    BOSS(radius = 40f, baseHp = 680f, speed = 74f, damage = 36f, score = 1200)
}

enum class PickupKind {
    MEDKIT,
    AMMO,
    OVERDRIVE
}

enum class UpgradePerk(
    val title: String,
    val subtitle: String
) {
    DAMAGE("Hollow-Point", "+20% weapon damage"),
    FIRE_RATE("Hair Trigger", "+16% fire rate"),
    MAX_HP("Kevlar Vest", "+25 max HP & full heal"),
    MOVE_SPEED("Adrenaline", "+12% sprint speed"),
    RELOAD("Quick Mag", "25% faster reloads"),
    PIERCE("FMJ Core", "+1 bullet penetration")
}

data class Vec2(val x: Float, val y: Float)

data class Obstacle(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
)

data class Player(
    val x: Float,
    val y: Float,
    val angle: Float = 0f,
    val radius: Float = 19f,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val moveSpeed: Float = 265f,
    val hurtFlash: Float = 0f,
    val muzzleFlash: Float = 0f,
    val weapon: WeaponType = WeaponType.PISTOL,
    val ammoInMag: MutableMap<WeaponType, Int> = WeaponType.entries.associateWith { it.magSize }.toMutableMap(),
    val reloading: Boolean = false,
    val reloadTimer: Float = 0f,
    val fireCooldown: Float = 0f,
    val overdriveTimer: Float = 0f,
    val damageMult: Float = 1f,
    val fireRateMult: Float = 1f,
    val reloadMult: Float = 1f,
    val bonusPierce: Int = 0
)

data class Zombie(
    val id: Int,
    val kind: ZombieKind,
    var x: Float,
    var y: Float,
    var hp: Float,
    var maxHp: Float,
    var angle: Float = 0f,
    var hitFlash: Float = 0f,
    var attackCooldown: Float = 0f,
    var walkPhase: Float = 0f,
    var vxKnock: Float = 0f,
    var vyKnock: Float = 0f
)

data class Bullet(
    var x: Float,
    var y: Float,
    val prevX: Float,
    val prevY: Float,
    val vx: Float,
    val vy: Float,
    val damage: Float,
    val knockback: Float,
    var pierceLeft: Int,
    var life: Float,
    val isPlasma: Boolean,
    val hitIds: MutableSet<Int> = mutableSetOf()
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val colorArgb: Long,
    val isDecal: Boolean = false
)

data class ShellCasing(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angle: Float,
    var spin: Float,
    var life: Float
)

data class Pickup(
    val id: Int,
    val kind: PickupKind,
    val x: Float,
    val y: Float,
    var life: Float = 18f,
    var bobPhase: Float = 0f
)

data class FloatingText(
    val text: String,
    var x: Float,
    var y: Float,
    var life: Float,
    val maxLife: Float,
    val colorArgb: Long,
    val scale: Float = 1f
)

enum class GameEvent {
    SHOT_PISTOL,
    SHOT_SHOTGUN,
    SHOT_SMG,
    SHOT_PLASMA,
    RELOAD_START,
    RELOAD_DONE,
    ZOMBIE_HIT,
    ZOMBIE_DIE,
    PLAYER_HIT,
    PICKUP,
    WAVE_START,
    WAVE_CLEAR,
    GAME_OVER
}

data class HudSnapshot(
    val phase: GamePhase,
    val wave: Int,
    val score: Int,
    val bestScore: Int,
    val kills: Int,
    val combo: Int,
    val hp: Int,
    val maxHp: Int,
    val ammo: Int,
    val magSize: Int,
    val reloading: Boolean,
    val reloadProgress: Float,
    val weapon: WeaponType,
    val unlockedWeapons: List<WeaponType>,
    val zombiesRemaining: Int,
    val overdriveSec: Float,
    val upgradeChoices: List<UpgradePerk>
)
