package com.darkmodestudio.deadzone.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.darkmodestudio.deadzone.core.GameEngine
import com.darkmodestudio.deadzone.core.PickupKind
import com.darkmodestudio.deadzone.core.ZombieKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameCanvas(
    engine: GameEngine,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    val _tick = frameTick // triggers redraw per frame
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val zoom = max(w / 1180f, h / 660f)

        val shakeX = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * 2f * engine.shakeIntensity else 0f
        val shakeY = if (engine.shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * 2f * engine.shakeIntensity else 0f

        val p = engine.player
        val camX = (p.x - (w / 2f) / zoom).coerceIn(0f, (engine.worldWidth - w / zoom).coerceAtLeast(0f))
        val camY = (p.y - (h / 2f) / zoom).coerceIn(0f, (engine.worldHeight - h / zoom).coerceAtLeast(0f))

        // Asphalt night background
        drawRect(Color(0xFF0E1319))

        withTransform({
            translate(left = shakeX, top = shakeY)
            scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
            translate(left = -camX, top = -camY)
        }) {
            // Arena floor
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1E2630), Color(0xFF11161D)),
                    center = Offset(engine.worldWidth / 2f, engine.worldHeight / 2f),
                    radius = 980f
                ),
                topLeft = Offset.Zero,
                size = Size(engine.worldWidth, engine.worldHeight)
            )

            // Tactical grid lines
            val grid = 80f
            val gridColor = Color(0x1894A3B8)
            var gx = 0f
            while (gx <= engine.worldWidth) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, engine.worldHeight), strokeWidth = 1f)
                gx += grid
            }
            var gy = 0f
            while (gy <= engine.worldHeight) {
                drawLine(gridColor, Offset(0f, gy), Offset(engine.worldWidth, gy), strokeWidth = 1f)
                gy += grid
            }

            // Road lane markings
            val midY = engine.worldHeight / 2f
            var lx = 40f
            while (lx < engine.worldWidth - 40f) {
                drawRect(
                    color = Color(0x30F59E0B),
                    topLeft = Offset(lx, midY - 4f),
                    size = Size(48f, 8f)
                )
                lx += 110f
            }

            // Arena hazard border
            drawRect(
                color = Color(0xFF334155),
                topLeft = Offset(0f, 0f),
                size = Size(engine.worldWidth, engine.worldHeight),
                style = Stroke(width = 16f)
            )
            drawRect(
                color = Color(0x88E11D48),
                topLeft = Offset(10f, 10f),
                size = Size(engine.worldWidth - 20f, engine.worldHeight - 20f),
                style = Stroke(width = 3f)
            )

            // Blood decals on floor
            for (d in engine.decals) {
                val alpha = (d.life / d.maxLife).coerceIn(0f, 1f) * 0.55f
                drawCircle(
                    color = Color(0xFF7F1D1D).copy(alpha = alpha),
                    radius = d.size,
                    center = Offset(d.x, d.y)
                )
            }

            // Brass shell casings
            for (s in engine.shells) {
                val alpha = (s.life / 3.2f).coerceIn(0f, 1f)
                rotate(degrees = Math.toDegrees(s.angle.toDouble()).toFloat(), pivot = Offset(s.x, s.y)) {
                    drawRect(
                        color = Color(0xFFFBBF24).copy(alpha = alpha),
                        topLeft = Offset(s.x - 4f, s.y - 1.6f),
                        size = Size(8f, 3.2f)
                    )
                }
            }

            // Concrete barriers / cover crates with drop shadow
            for (o in engine.obstacles) {
                drawRoundRect(
                    color = Color(0x66000000),
                    topLeft = Offset(o.x + 8f, o.y + 10f),
                    size = Size(o.w, o.h),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color(0xFF28323F),
                    topLeft = Offset(o.x, o.y),
                    size = Size(o.w, o.h),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color(0xFF475569),
                    topLeft = Offset(o.x + 4f, o.y + 4f),
                    size = Size(o.w - 8f, o.h - 14f),
                    cornerRadius = CornerRadius(7f, 7f)
                )
                drawRect(
                    color = Color(0xCCF59E0B),
                    topLeft = Offset(o.x + 10f, o.y + o.h - 10f),
                    size = Size(o.w - 20f, 4f)
                )
            }

            // Tactical flashlight cone
            val coneLen = 430f
            val spread = 0.42f
            val conePath = Path().apply {
                moveTo(p.x, p.y)
                lineTo(p.x + cos(p.angle - spread) * coneLen, p.y + sin(p.angle - spread) * coneLen)
                lineTo(p.x + cos(p.angle) * (coneLen * 1.12f), p.y + sin(p.angle) * (coneLen * 1.12f))
                lineTo(p.x + cos(p.angle + spread) * coneLen, p.y + sin(p.angle + spread) * coneLen)
                close()
            }
            drawPath(
                path = conePath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x45FEF3C7), Color(0x18FDE68A), Color.Transparent),
                    center = Offset(p.x, p.y),
                    radius = coneLen * 1.1f
                )
            )

            // Pickups with bobbing glow
            for (pk in engine.pickups) {
                val bob = sin(pk.bobPhase) * 3.5f
                val color = when (pk.kind) {
                    PickupKind.MEDKIT -> Color(0xFF4ADE80)
                    PickupKind.AMMO -> Color(0xFFFBBF24)
                    PickupKind.OVERDRIVE -> Color(0xFF38BDF8)
                }
                drawCircle(color.copy(alpha = 0.22f), radius = 24f + bob * 0.5f, center = Offset(pk.x, pk.y + bob))
                drawCircle(Color(0xFF0F172A), radius = 14f, center = Offset(pk.x, pk.y + bob))
                drawCircle(color, radius = 14f, center = Offset(pk.x, pk.y + bob), style = Stroke(width = 3f))
                when (pk.kind) {
                    PickupKind.MEDKIT -> {
                        drawRect(color, Offset(pk.x - 2.5f, pk.y + bob - 7f), Size(5f, 14f))
                        drawRect(color, Offset(pk.x - 7f, pk.y + bob - 2.5f), Size(14f, 5f))
                    }
                    PickupKind.AMMO -> {
                        drawRect(color, Offset(pk.x - 6f, pk.y + bob - 5f), Size(12f, 10f))
                    }
                    PickupKind.OVERDRIVE -> {
                        drawCircle(color, radius = 5f, center = Offset(pk.x, pk.y + bob))
                    }
                }
            }

            // Zombies
            for (z in engine.zombies) {
                val baseColor = when {
                    z.hitFlash > 0.2f -> Color(0xFFFFFFFF)
                    z.kind == ZombieKind.RUNNER -> Color(0xFF84CC16)
                    z.kind == ZombieKind.BRUTE -> Color(0xFF9333EA)
                    z.kind == ZombieKind.BOSS -> Color(0xFFE11D48)
                    else -> Color(0xFF4D7C0F)
                }
                val r = z.kind.radius
                // Shadow
                drawCircle(Color(0x66000000), radius = r * 1.05f, center = Offset(z.x + 4f, z.y + 5f))

                rotate(degrees = Math.toDegrees(z.angle.toDouble()).toFloat(), pivot = Offset(z.x, z.y)) {
                    val swing = sin(z.walkPhase) * 4.5f
                    // Arms reaching forward
                    drawRoundRect(
                        color = baseColor.copy(alpha = 0.9f),
                        topLeft = Offset(z.x + r * 0.1f, z.y - r * 0.85f + swing),
                        size = Size(r * 0.95f, r * 0.36f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = baseColor.copy(alpha = 0.9f),
                        topLeft = Offset(z.x + r * 0.1f, z.y + r * 0.49f - swing),
                        size = Size(r * 0.95f, r * 0.36f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Torso / head
                    drawCircle(baseColor, radius = r, center = Offset(z.x, z.y))
                    drawCircle(Color(0xFF1A2E05), radius = r, center = Offset(z.x, z.y), style = Stroke(width = 2.5f))
                    // Glowing infected eyes
                    val eyeColor = if (z.kind == ZombieKind.BOSS) Color(0xFFFDE047) else Color(0xFFFB7185)
                    drawCircle(eyeColor, radius = r * 0.14f, center = Offset(z.x + r * 0.48f, z.y - r * 0.25f))
                    drawCircle(eyeColor, radius = r * 0.14f, center = Offset(z.x + r * 0.48f, z.y + r * 0.25f))
                }

                // HP bar for damaged zombies
                if (z.hp < z.maxHp) {
                    val bw = r * 1.8f
                    val ratio = (z.hp / z.maxHp).coerceIn(0f, 1f)
                    drawRect(Color(0xAA0F172A), Offset(z.x - bw / 2f, z.y - r - 11f), Size(bw, 5f))
                    drawRect(Color(0xFFEF4444), Offset(z.x - bw / 2f, z.y - r - 11f), Size(bw * ratio, 5f))
                }
            }

            // Bullets & tracers
            for (b in engine.bullets) {
                val tailX = b.x - b.vx * 0.022f
                val tailY = b.y - b.vy * 0.022f
                val c = if (b.isPlasma) Color(0xFF38BDF8) else Color(0xFFFDE68A)
                drawLine(c.copy(alpha = 0.55f), Offset(tailX, tailY), Offset(b.x, b.y), strokeWidth = if (b.isPlasma) 8f else 4f)
                drawCircle(Color.White, radius = if (b.isPlasma) 5f else 3f, center = Offset(b.x, b.y))
            }

            // Player shadow
            drawCircle(Color(0x70000000), radius = p.radius * 1.1f, center = Offset(p.x + 4f, p.y + 5f))

            // Player body
            if (p.overdriveTimer > 0f) {
                drawCircle(Color(0x5538BDF8), radius = p.radius + 10f, center = Offset(p.x, p.y))
            }
            rotate(degrees = Math.toDegrees(p.angle.toDouble()).toFloat(), pivot = Offset(p.x, p.y)) {
                // Shoulders
                drawRoundRect(
                    color = if (p.hurtFlash > 0.1f) Color(0xFFEF4444) else Color(0xFF0EA5E9),
                    topLeft = Offset(p.x - 10f, p.y - 20f),
                    size = Size(20f, 40f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Weapon barrel
                drawRoundRect(
                    color = Color(0xFFCBD5E1),
                    topLeft = Offset(p.x + 4f, p.y + 3f),
                    size = Size(26f, 6f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                // Muzzle flash bloom
                if (p.muzzleFlash > 0.1f) {
                    val mx = p.x + 34f
                    val my = p.y + 6f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xCCFBBF24), Color.Transparent),
                            center = Offset(mx, my),
                            radius = 28f * p.muzzleFlash + 10f
                        ),
                        radius = 28f * p.muzzleFlash + 10f,
                        center = Offset(mx, my)
                    )
                }
                // Helmet / head
                drawCircle(Color(0xFF1E293B), radius = 12f, center = Offset(p.x, p.y))
                drawCircle(Color(0xFF38BDF8), radius = 5f, center = Offset(p.x + 7f, p.y))
            }

            // Particles
            for (pt in engine.particles) {
                val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = Color(pt.colorArgb).copy(alpha = a),
                    radius = pt.size * (0.4f + a * 0.6f),
                    center = Offset(pt.x, pt.y)
                )
            }

            // Floating combat text
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                textAlign = android.graphics.Paint.Align.CENTER
                isFakeBoldText = true
            }
            for (ft in engine.popups) {
                val a = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                paint.textSize = 20f * ft.scale
                paint.color = android.graphics.Color.argb(
                    (a * 255).toInt(),
                    ((ft.colorArgb shr 16) and 0xFF).toInt(),
                    ((ft.colorArgb shr 8) and 0xFF).toInt(),
                    (ft.colorArgb and 0xFF).toInt()
                )
                drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, paint)
            }
        }

        // Subtle atmospheric night vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color(0x88020617)),
                center = Offset(w / 2f, h / 2f),
                radius = max(w, h) * 0.68f
            )
        )

        // Red hurt vignette flash
        if (p.hurtFlash > 0.05f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xAAEF4444).copy(alpha = p.hurtFlash * 0.7f)),
                    center = Offset(w / 2f, h / 2f),
                    radius = max(w, h) * 0.58f
                )
            )
        }
    }
}
