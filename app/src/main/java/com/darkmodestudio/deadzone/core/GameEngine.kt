package com.darkmodestudio.deadzone.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    val worldWidth: Float = 1600f,
    val worldHeight: Float = 960f,
    private val rng: Random = Random.Default
) {
    var phase: GamePhase = GamePhase.TITLE
        private set

    var player: Player = Player(x = worldWidth / 2f, y = worldHeight / 2f)
        private set

    val zombies: MutableList<Zombie> = mutableListOf()
    val bullets: MutableList<Bullet> = mutableListOf()
    val particles: MutableList<Particle> = mutableListOf()
    val decals: MutableList<Particle> = mutableListOf()
    val shells: MutableList<ShellCasing> = mutableListOf()
    val pickups: MutableList<Pickup> = mutableListOf()
    val popups: MutableList<FloatingText> = mutableListOf()

    val obstacles: List<Obstacle> = listOf(
        Obstacle(300f, 220f, 110f, 64f),
        Obstacle(1190f, 220f, 110f, 64f),
        Obstacle(300f, 676f, 110f, 64f),
        Obstacle(1190f, 676f, 110f, 64f),
        Obstacle(736f, 444f, 128f, 72f)
    )

    var wave: Int = 1
        private set
    var score: Int = 0
        private set
    var bestScore: Int = 0
        private set
    var kills: Int = 0
        private set
    var combo: Int = 0
        private set
    private var comboTimer: Float = 0f

    var shakeIntensity: Float = 0f
        private set
    private var hitStopTimer: Float = 0f

    private var zombiesToSpawn: Int = 0
    private var spawnTimer: Float = 0f
    private var nextEntityId: Int = 1
    var upgradeChoices: List<UpgradePerk> = emptyList()
        private set

    var elapsedTime: Float = 0f
        private set

    private val pendingEvents: MutableList<GameEvent> = mutableListOf()

    fun setInitialBestScore(value: Int) {
        if (value > bestScore) bestScore = value
    }

    fun drainEvents(): List<GameEvent> {
        if (pendingEvents.isEmpty()) return emptyList()
        val copy = pendingEvents.toList()
        pendingEvents.clear()
        return copy
    }

    fun startNewGame() {
        zombies.clear()
        bullets.clear()
        particles.clear()
        decals.clear()
        shells.clear()
        pickups.clear()
        popups.clear()
        pendingEvents.clear()

        wave = 1
        score = 0
        kills = 0
        combo = 0
        comboTimer = 0f
        shakeIntensity = 0f
        hitStopTimer = 0f
        elapsedTime = 0f
        upgradeChoices = emptyList()

        player = Player(x = worldWidth / 2f, y = worldHeight / 2f + 110f)
        phase = GamePhase.PLAYING
        beginWave(1)
    }

    fun pause() {
        if (phase == GamePhase.PLAYING) phase = GamePhase.PAUSED
    }

    fun resume() {
        if (phase == GamePhase.PAUSED) phase = GamePhase.PLAYING
    }

    fun selectWeapon(weapon: WeaponType) {
        if (weapon.unlockWave > wave) return
        if (player.weapon == weapon) return
        player = player.copy(weapon = weapon, reloading = false, reloadTimer = 0f)
    }

    fun triggerReload() {
        if (phase != GamePhase.PLAYING) return
        val w = player.weapon
        val cur = player.ammoInMag[w] ?: w.magSize
        if (player.reloading || cur >= w.magSize) return
        player = player.copy(reloading = true, reloadTimer = w.reloadSec * player.reloadMult)
        pendingEvents.add(GameEvent.RELOAD_START)
    }

    fun applyUpgrade(perk: UpgradePerk) {
        if (phase != GamePhase.WAVE_CLEAR) return
        player = when (perk) {
            UpgradePerk.DAMAGE -> player.copy(damageMult = player.damageMult * 1.20f)
            UpgradePerk.FIRE_RATE -> player.copy(fireRateMult = player.fireRateMult * 1.16f)
            UpgradePerk.MAX_HP -> {
                val nextMax = player.maxHp + 25f
                player.copy(maxHp = nextMax, hp = nextMax)
            }
            UpgradePerk.MOVE_SPEED -> player.copy(moveSpeed = player.moveSpeed * 1.12f)
            UpgradePerk.RELOAD -> player.copy(reloadMult = (player.reloadMult * 0.75f).coerceAtLeast(0.4f))
            UpgradePerk.PIERCE -> player.copy(bonusPierce = player.bonusPierce + 1)
        }
        upgradeChoices = emptyList()
        wave += 1
        phase = GamePhase.PLAYING
        beginWave(wave)
    }

    private fun beginWave(w: Int) {
        zombiesToSpawn = 6 + (w * 3) + if (w % 3 == 0) 1 else 0
        spawnTimer = 0.2f
        pendingEvents.add(GameEvent.WAVE_START)
        popups.add(
            FloatingText(
                text = if (w % 3 == 0) "BOSS WAVE $w" else "WAVE $w",
                x = player.x,
                y = player.y - 60f,
                life = 1.6f,
                maxLife = 1.6f,
                colorArgb = if (w % 3 == 0) 0xFFFB7185 else 0xFFFBBF24,
                scale = 1.4f
            )
        )
    }

    fun step(
        rawDt: Float,
        moveX: Float,
        moveY: Float,
        aimX: Float,
        aimY: Float,
        firing: Boolean
    ) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (dt == 0f) return
        elapsedTime += dt

        shakeIntensity = max(0f, shakeIntensity - dt * 28f)

        if (phase != GamePhase.PLAYING) {
            updateParticles(dt * 0.4f)
            return
        }

        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            return
        }

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }

        updatePlayer(dt, moveX, moveY, aimX, aimY, firing)
        updateSpawning(dt)
        updateBullets(dt)
        updateZombies(dt)
        updatePickups(dt)
        updateParticles(dt)
        updateShells(dt)
        updatePopups(dt)

        if (zombiesToSpawn <= 0 && zombies.isEmpty() && phase == GamePhase.PLAYING) {
            phase = GamePhase.WAVE_CLEAR
            upgradeChoices = UpgradePerk.entries.shuffled(rng).take(3)
            pendingEvents.add(GameEvent.WAVE_CLEAR)
        }
    }

    private fun updatePlayer(
        dt: Float,
        moveX: Float,
        moveY: Float,
        aimX: Float,
        aimY: Float,
        firing: Boolean
    ) {
        val mag = hypot(moveX, moveY)
        val nx = if (mag > 1f) moveX / mag else moveX
        val ny = if (mag > 1f) moveY / mag else moveY
        val speedBoost = if (player.overdriveTimer > 0f) 1.25f else 1f

        var px = (player.x + nx * player.moveSpeed * speedBoost * dt)
            .coerceIn(player.radius + 16f, worldWidth - player.radius - 16f)
        var py = (player.y + ny * player.moveSpeed * speedBoost * dt)
            .coerceIn(player.radius + 16f, worldHeight - player.radius - 16f)

        val resolved = resolveCircleObstacles(px, py, player.radius)
        px = resolved.first
        py = resolved.second

        val aimMag = hypot(aimX, aimY)
        val angle = if (aimMag > 0.15f) atan2(aimY, aimX) else player.angle

        var reloadFlag = player.reloading
        var reloadTimer = player.reloadTimer
        val curWeapon = player.weapon
        if (reloadFlag) {
            reloadTimer -= dt
            if (reloadTimer <= 0f) {
                reloadFlag = false
                reloadTimer = 0f
                player.ammoInMag[curWeapon] = curWeapon.magSize
                pendingEvents.add(GameEvent.RELOAD_DONE)
            }
        }

        val overdrive = max(0f, player.overdriveTimer - dt)
        val cooldown = max(0f, player.fireCooldown - dt)
        val hurt = max(0f, player.hurtFlash - dt * 3.5f)
        val flash = max(0f, player.muzzleFlash - dt * 16f)

        player = player.copy(
            x = px,
            y = py,
            angle = angle,
            reloading = reloadFlag,
            reloadTimer = reloadTimer,
            overdriveTimer = overdrive,
            fireCooldown = cooldown,
            hurtFlash = hurt,
            muzzleFlash = flash
        )

        if (firing && !reloadFlag && cooldown <= 0f) {
            fireWeapon()
        }
    }

    private fun fireWeapon() {
        val w = player.weapon
        val ammo = player.ammoInMag[w] ?: w.magSize
        if (ammo <= 0) {
            triggerReload()
            return
        }

        player.ammoInMag[w] = ammo - 1
        val odBoost = if (player.overdriveTimer > 0f) 1.4f else 1f
        val nextCooldown = w.fireIntervalSec / (player.fireRateMult * odBoost)
        val muzzleX = player.x + cos(player.angle) * (player.radius + 14f)
        val muzzleY = player.y + sin(player.angle) * (player.radius + 14f)

        repeat(w.pellets) {
            val spread = (rng.nextFloat() - 0.5f) * 2f * w.spreadRad
            val shotAngle = player.angle + spread
            val speed = w.bulletSpeed * (0.94f + rng.nextFloat() * 0.12f)
            bullets.add(
                Bullet(
                    x = muzzleX,
                    y = muzzleY,
                    prevX = muzzleX,
                    prevY = muzzleY,
                    vx = cos(shotAngle) * speed,
                    vy = sin(shotAngle) * speed,
                    damage = w.damage * player.damageMult * (if (player.overdriveTimer > 0f) 1.3f else 1f),
                    knockback = w.knockback,
                    pierceLeft = w.pierce + player.bonusPierce,
                    life = 1.1f,
                    isPlasma = w == WeaponType.PLASMA
                )
            )
        }

        // Brass shell ejection
        if (w != WeaponType.PLASMA && shells.size < 45) {
            val ejectAngle = player.angle + (PI / 2.0).toFloat() + (rng.nextFloat() - 0.5f) * 0.6f
            val ejectSpeed = 85f + rng.nextFloat() * 75f
            shells.add(
                ShellCasing(
                    x = player.x + cos(player.angle) * 6f,
                    y = player.y + sin(player.angle) * 6f,
                    vx = cos(ejectAngle) * ejectSpeed,
                    vy = sin(ejectAngle) * ejectSpeed,
                    angle = rng.nextFloat() * 6.28f,
                    spin = (rng.nextFloat() - 0.5f) * 18f,
                    life = 3.2f
                )
            )
        }

        // Muzzle sparks
        spawnBurst(muzzleX, muzzleY, 4, 0xFFFDE68A, 150f, 0.14f, 3.2f)
        shakeIntensity = min(14f, shakeIntensity + w.shake)
        player = player.copy(fireCooldown = nextCooldown, muzzleFlash = 1f)

        pendingEvents.add(
            when (w) {
                WeaponType.PISTOL -> GameEvent.SHOT_PISTOL
                WeaponType.SHOTGUN -> GameEvent.SHOT_SHOTGUN
                WeaponType.SMG -> GameEvent.SHOT_SMG
                WeaponType.PLASMA -> GameEvent.SHOT_PLASMA
            }
        )

        if ((player.ammoInMag[w] ?: 0) <= 0) {
            triggerReload()
        }
    }

    private fun updateSpawning(dt: Float) {
        if (zombiesToSpawn <= 0) return
        spawnTimer -= dt
        if (spawnTimer > 0f) return

        val kind = when {
            wave % 3 == 0 && zombiesToSpawn == 1 -> ZombieKind.BOSS
            wave >= 2 && rng.nextFloat() < 0.24f -> ZombieKind.RUNNER
            wave >= 3 && rng.nextFloat() < 0.16f -> ZombieKind.BRUTE
            else -> ZombieKind.WALKER
        }

        val edge = rng.nextInt(4)
        val margin = 28f
        val (sx, sy) = when (edge) {
            0 -> Pair(rng.nextFloat() * worldWidth, margin)
            1 -> Pair(rng.nextFloat() * worldWidth, worldHeight - margin)
            2 -> Pair(margin, rng.nextFloat() * worldHeight)
            else -> Pair(worldWidth - margin, rng.nextFloat() * worldHeight)
        }

        val hpScale = 1f + (wave - 1) * 0.14f
        val hp = kind.baseHp * hpScale
        zombies.add(
            Zombie(
                id = nextEntityId++,
                kind = kind,
                x = sx,
                y = sy,
                hp = hp,
                maxHp = hp,
                walkPhase = rng.nextFloat() * 6.28f
            )
        )
        zombiesToSpawn -= 1
        spawnTimer = max(0.32f, 1.05f - wave * 0.06f)
    }

    private fun updateBullets(dt: Float) {
        val it = bullets.iterator()
        while (it.hasNext()) {
            val b = it.next()
            val px = b.x
            val py = b.y
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.life -= dt

            if (b.life <= 0f || b.x < 0f || b.x > worldWidth || b.y < 0f || b.y > worldHeight ||
                hitsAnyObstacle(b.x, b.y)
            ) {
                spawnBurst(px, py, 3, if (b.isPlasma) 0xFF38BDF8 else 0xFFFCD34D, 140f, 0.18f, 2.5f)
                it.remove()
                continue
            }

            var removeBullet = false
            val zIt = zombies.iterator()
            while (zIt.hasNext()) {
                val z = zIt.next()
                if (z.id in b.hitIds) continue
                val dist = hypot(b.x - z.x, b.y - z.y)
                if (dist <= z.kind.radius + 5f) {
                    b.hitIds.add(z.id)
                    val isCrit = rng.nextFloat() < 0.22f
                    val dmg = if (isCrit) b.damage * 1.65f else b.damage
                    z.hp -= dmg
                    z.hitFlash = 1f

                    val bLen = max(1f, hypot(b.vx, b.vy))
                    val kx = (b.vx / bLen) * b.knockback
                    val ky = (b.vy / bLen) * b.knockback
                    z.vxKnock += kx * (if (z.kind == ZombieKind.BOSS) 0.25f else 1f)
                    z.vyKnock += ky * (if (z.kind == ZombieKind.BOSS) 0.25f else 1f)

                    spawnBurst(
                        b.x,
                        b.y,
                        if (isCrit) 10 else 6,
                        if (b.isPlasma) 0xFF38BDF8 else 0xFFDC2626,
                        190f,
                        0.32f,
                        if (isCrit) 4.5f else 3.4f
                    )
                    popups.add(
                        FloatingText(
                            text = if (isCrit) "${dmg.toInt()}!" else "${dmg.toInt()}",
                            x = z.x + (rng.nextFloat() - 0.5f) * 16f,
                            y = z.y - z.kind.radius - 6f,
                            life = 0.48f,
                            maxLife = 0.48f,
                            colorArgb = if (isCrit) 0xFFFBBF24 else 0xFFF8FAFC,
                            scale = if (isCrit) 1.25f else 0.9f
                        )
                    )
                    pendingEvents.add(GameEvent.ZOMBIE_HIT)

                    if (z.hp <= 0f) {
                        handleZombieDeath(z)
                        zIt.remove()
                    }

                    if (b.pierceLeft > 0) {
                        b.pierceLeft -= 1
                    } else {
                        removeBullet = true
                        break
                    }
                }
            }
            if (removeBullet) it.remove()
        }
    }

    private fun handleZombieDeath(z: Zombie) {
        kills += 1
        combo += 1
        comboTimer = 3.2f
        val mult = (1f + (combo - 1) * 0.1f).coerceAtMost(3.5f)
        score += (z.kind.score * mult).toInt()
        if (score > bestScore) bestScore = score

        // Blood splatter decal on asphalt
        if (decals.size >= 40) decals.removeAt(0)
        decals.add(
            Particle(
                x = z.x,
                y = z.y,
                vx = 0f,
                vy = 0f,
                life = 14f,
                maxLife = 14f,
                size = z.kind.radius * (0.9f + rng.nextFloat() * 0.4f),
                colorArgb = 0x997F1D1D,
                isDecal = true
            )
        )
        spawnBurst(z.x, z.y, if (z.kind == ZombieKind.BOSS) 26 else 14, 0xFFB91C1C, 240f, 0.5f, 5f)
        if (z.kind == ZombieKind.BRUTE || z.kind == ZombieKind.BOSS) {
            hitStopTimer = 0.045f
            shakeIntensity = min(16f, shakeIntensity + 9f)
        }
        pendingEvents.add(GameEvent.ZOMBIE_DIE)

        // Loot drops
        val dropRoll = rng.nextFloat()
        if (z.kind == ZombieKind.BOSS || dropRoll < 0.22f) {
            val kind = when {
                player.hp < player.maxHp * 0.55f && rng.nextFloat() < 0.55f -> PickupKind.MEDKIT
                rng.nextFloat() < 0.35f -> PickupKind.OVERDRIVE
                else -> PickupKind.AMMO
            }
            pickups.add(Pickup(id = nextEntityId++, kind = kind, x = z.x, y = z.y))
        }
    }

    private fun updateZombies(dt: Float) {
        for (i in zombies.indices) {
            val z = zombies[i]
            val dx = player.x - z.x
            val dy = player.y - z.y
            val dist = max(1f, hypot(dx, dy))
            val dirX = dx / dist
            val dirY = dy / dist

            var moveX = dirX * z.kind.speed
            var moveY = dirY * z.kind.speed

            // Soft separation so zombies form readable hordes instead of stacking on 1 pixel
            for (j in zombies.indices) {
                if (i == j) continue
                val o = zombies[j]
                val sdx = z.x - o.x
                val sdy = z.y - o.y
                val sd = hypot(sdx, sdy)
                val minDist = z.kind.radius + o.kind.radius + 4f
                if (sd in 0.1f..minDist) {
                    val push = (minDist - sd) * 3.2f
                    moveX += (sdx / sd) * push
                    moveY += (sdy / sd) * push
                }
            }

            z.x = (z.x + (moveX + z.vxKnock) * dt).coerceIn(z.kind.radius, worldWidth - z.kind.radius)
            z.y = (z.y + (moveY + z.vyKnock) * dt).coerceIn(z.kind.radius, worldHeight - z.kind.radius)
            val resolved = resolveCircleObstacles(z.x, z.y, z.kind.radius)
            z.x = resolved.first
            z.y = resolved.second

            z.vxKnock *= 0.84f
            z.vyKnock *= 0.84f
            z.angle = atan2(dy, dx)
            z.hitFlash = max(0f, z.hitFlash - dt * 6f)
            z.walkPhase += dt * (z.kind.speed / 16f)
            z.attackCooldown = max(0f, z.attackCooldown - dt)

            val pDist = hypot(player.x - z.x, player.y - z.y)
            if (pDist < player.radius + z.kind.radius + 4f && z.attackCooldown <= 0f) {
                z.attackCooldown = 0.85f
                val newHp = (player.hp - z.kind.damage).coerceAtLeast(0f)
                player = player.copy(hp = newHp, hurtFlash = 1f)
                shakeIntensity = min(16f, shakeIntensity + 8f)
                pendingEvents.add(GameEvent.PLAYER_HIT)
                if (newHp <= 0f) {
                    phase = GamePhase.GAME_OVER
                    pendingEvents.add(GameEvent.GAME_OVER)
                    return
                }
            }
        }
    }

    private fun updatePickups(dt: Float) {
        val it = pickups.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            p.bobPhase += dt * 4f
            if (p.life <= 0f) {
                it.remove()
                continue
            }
            if (hypot(player.x - p.x, player.y - p.y) < player.radius + 24f) {
                when (p.kind) {
                    PickupKind.MEDKIT -> {
                        val nextHp = min(player.maxHp, player.hp + 30f)
                        player = player.copy(hp = nextHp)
                        popups.add(FloatingText("+30 HP", p.x, p.y - 20f, 0.8f, 0.8f, 0xFF4ADE80, 1.1f))
                    }
                    PickupKind.AMMO -> {
                        val w = player.weapon
                        player.ammoInMag[w] = w.magSize
                        player = player.copy(reloading = false, reloadTimer = 0f)
                        popups.add(FloatingText("FULL MAG", p.x, p.y - 20f, 0.8f, 0.8f, 0xFFFBBF24, 1.05f))
                    }
                    PickupKind.OVERDRIVE -> {
                        player = player.copy(overdriveTimer = 6.5f)
                        popups.add(FloatingText("OVERDRIVE!", p.x, p.y - 20f, 0.9f, 0.9f, 0xFF38BDF8, 1.2f))
                    }
                }
                pendingEvents.add(GameEvent.PICKUP)
                it.remove()
            }
        }
    }

    private fun updateParticles(dt: Float) {
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.90f
            p.vy *= 0.90f
            p.life -= dt
            if (p.life <= 0f) pIt.remove()
        }
        val dIt = decals.iterator()
        while (dIt.hasNext()) {
            val d = dIt.next()
            d.life -= dt
            if (d.life <= 0f) dIt.remove()
        }
    }

    private fun updateShells(dt: Float) {
        val it = shells.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.vx *= 0.86f
            s.vy *= 0.86f
            s.angle += s.spin * dt
            s.spin *= 0.88f
            s.life -= dt
            if (s.life <= 0f) it.remove()
        }
    }

    private fun updatePopups(dt: Float) {
        val it = popups.iterator()
        while (it.hasNext()) {
            val f = it.next()
            f.y -= 36f * dt
            f.life -= dt
            if (f.life <= 0f) it.remove()
        }
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, color: Long, speed: Float, life: Float, size: Float) {
        if (particles.size > 160) return
        repeat(count) {
            val a = rng.nextFloat() * (2f * PI).toFloat()
            val sp = speed * (0.35f + rng.nextFloat() * 0.75f)
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(a) * sp,
                    vy = sin(a) * sp,
                    life = life * (0.7f + rng.nextFloat() * 0.5f),
                    maxLife = life,
                    size = size * (0.6f + rng.nextFloat() * 0.6f),
                    colorArgb = color
                )
            )
        }
    }

    private fun hitsAnyObstacle(x: Float, y: Float): Boolean {
        return obstacles.any { x >= it.x && x <= it.x + it.w && y >= it.y && y <= it.y + it.h }
    }

    private fun resolveCircleObstacles(x: Float, y: Float, radius: Float): Pair<Float, Float> {
        var rx = x
        var ry = y
        for (o in obstacles) {
            val closestX = rx.coerceIn(o.x, o.x + o.w)
            val closestY = ry.coerceIn(o.y, o.y + o.h)
            val dx = rx - closestX
            val dy = ry - closestY
            val distSq = dx * dx + dy * dy
            if (distSq < radius * radius) {
                val dist = hypot(dx, dy)
                if (dist > 0.001f) {
                    val push = radius - dist
                    rx += (dx / dist) * push
                    ry += (dy / dist) * push
                } else {
                    ry = o.y - radius
                }
            }
        }
        return Pair(rx, ry)
    }

    fun snapshot(): HudSnapshot {
        val w = player.weapon
        val curAmmo = player.ammoInMag[w] ?: w.magSize
        val totalReload = w.reloadSec * player.reloadMult
        val relProgress = if (player.reloading && totalReload > 0f) {
            (1f - player.reloadTimer / totalReload).coerceIn(0f, 1f)
        } else 0f
        return HudSnapshot(
            phase = phase,
            wave = wave,
            score = score,
            bestScore = bestScore,
            kills = kills,
            combo = combo,
            hp = player.hp.toInt(),
            maxHp = player.maxHp.toInt(),
            ammo = curAmmo,
            magSize = w.magSize,
            reloading = player.reloading,
            reloadProgress = relProgress,
            weapon = w,
            unlockedWeapons = WeaponType.entries.filter { it.unlockWave <= wave },
            zombiesRemaining = zombies.size + zombiesToSpawn,
            overdriveSec = player.overdriveTimer,
            upgradeChoices = upgradeChoices
        )
    }
}
