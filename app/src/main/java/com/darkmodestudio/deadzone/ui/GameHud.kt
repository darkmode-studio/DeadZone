package com.darkmodestudio.deadzone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.darkmodestudio.deadzone.core.GamePhase
import com.darkmodestudio.deadzone.core.HudSnapshot
import com.darkmodestudio.deadzone.core.UpgradePerk
import com.darkmodestudio.deadzone.core.WeaponType
import kotlin.math.hypot

@Composable
fun GameHud(
    hud: HudSnapshot,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onMoveChange: (Float, Float) -> Unit,
    onAimChange: (Float, Float, Boolean) -> Unit,
    onSelectWeapon: (WeaponType) -> Unit,
    onReload: () -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onSelectUpgrade: (UpgradePerk) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (hud.phase == GamePhase.PLAYING) {
            // Top HUD bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // HP & Wave
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BadgePill(text = "WAVE ${hud.wave}", bg = Color(0xCC0F172A), fg = Color(0xFFFBBF24))
                        BadgePill(text = "${hud.zombiesRemaining} LEFT", bg = Color(0xCC0F172A), fg = Color(0xFFFB7185))
                        if (hud.overdriveSec > 0f) {
                            BadgePill(text = "OVERDRIVE ${hud.overdriveSec.toInt()}s", bg = Color(0xCC0284C7), fg = Color.White)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(
                            progress = { (hud.hp.toFloat() / hud.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .width(150.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = if (hud.hp < hud.maxHp * 0.3f) Color(0xFFEF4444) else Color(0xFF22C55E),
                            trackColor = Color(0x990F172A)
                        )
                        Text(
                            text = "${hud.hp}/${hud.maxHp}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Score, Combo & Pause
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (hud.combo >= 2) {
                        BadgePill(text = "x${hud.combo}", bg = Color(0xFFE11D48), fg = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${hud.score}",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "BEST ${hud.bestScore}",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC0F172A))
                            .border(1.dp, Color(0xFF334155), CircleShape)
                            .clickable { onPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("||", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            // Virtual Twin Sticks (bottom left move, bottom right aim + fire)
            VirtualStick(
                label = "MOVE",
                accent = Color(0xFF38BDF8),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 26.dp, bottom = 22.dp),
                onInput = { dx, dy, _ -> onMoveChange(dx, dy) }
            )

            VirtualStick(
                label = "FIRE",
                accent = Color(0xFFFB7185),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 26.dp, bottom = 22.dp),
                onInput = { dx, dy, active -> onAimChange(dx, dy, active) }
            )

            // Bottom center weapon bar & reload
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (hud.reloading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("RELOADING", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { hud.reloadProgress },
                            modifier = Modifier.width(96.dp).height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFFFBBF24),
                            trackColor = Color(0x990F172A)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (w in hud.unlockedWeapons) {
                        val selected = w == hud.weapon
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFFE11D48) else Color(0xCC0F172A))
                                .border(
                                    1.dp,
                                    if (selected) Color(0xFFFB7185) else Color(0xFF334155),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelectWeapon(w) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (selected) "${w.name} ${hud.ammo}/${hud.magSize}" else w.name,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xCC1E293B))
                            .border(1.dp, Color(0xFFFBBF24), RoundedCornerShape(10.dp))
                            .clickable { onReload() }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text("R", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Title overlay
        if (hud.phase == GamePhase.TITLE) {
            OverlayCard {
                Text("DEADZONE", color = Color(0xFFFB7185), fontSize = 38.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                Text("TWIN-STICK ZOMBIE SURVIVAL", color = Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.height(14.dp))
                Text("BEST SCORE: ${hud.bestScore}", color = Color(0xFFFBBF24), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onStart,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.width(200.dp).height(48.dp)
                ) {
                    Text("DEPLOY", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp, letterSpacing = 2.sp)
                }
            }
        }

        // Wave clear upgrade overlay
        if (hud.phase == GamePhase.WAVE_CLEAR) {
            OverlayCard {
                Text("WAVE ${hud.wave} CLEARED", color = Color(0xFF4ADE80), fontSize = 24.sp, fontWeight = FontWeight.Black)
                Text("SELECT A TACTICAL UPGRADE", color = Color(0xFFCBD5E1), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (perk in hud.upgradeChoices) {
                        Column(
                            modifier = Modifier
                                .width(155.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1E293B))
                                .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(14.dp))
                                .clickable { onSelectUpgrade(perk) }
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(perk.title, color = Color(0xFF38BDF8), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(perk.subtitle, color = Color(0xFFE2E8F0), fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Pause overlay
        if (hud.phase == GamePhase.PAUSED) {
            OverlayCard {
                Text("PAUSED", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TogglePill("SFX: ${if (soundEnabled) "ON" else "OFF"}", soundEnabled, onToggleSound)
                    TogglePill("HAPTICS: ${if (hapticsEnabled) "ON" else "OFF"}", hapticsEnabled, onToggleHaptics)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("RESUME", color = Color.Black, fontWeight = FontWeight.Black)
                    }
                    Button(
                        onClick = onStart,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("RESTART", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Game Over overlay
        if (hud.phase == GamePhase.GAME_OVER) {
            OverlayCard {
                Text("OVERRUN", color = Color(0xFFEF4444), fontSize = 32.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    StatBlock("WAVE", "${hud.wave}")
                    StatBlock("KILLS", "${hud.kills}")
                    StatBlock("SCORE", "${hud.score}")
                    StatBlock("BEST", "${hud.bestScore}")
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onStart,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.width(200.dp).height(46.dp)
                ) {
                    Text("PLAY AGAIN", color = Color.White, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                }
            }
        }
    }
}

@Composable
private fun OverlayCard(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA020617)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xEE0F172A))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(20.dp))
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

@Composable
private fun BadgePill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun TogglePill(text: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color(0xFF0EA5E9) else Color(0xFF1E293B))
            .border(1.dp, Color(0xFF475569), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color(0xFF94A3B8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun VirtualStick(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onInput: (Float, Float, Boolean) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 46f

    Box(
        modifier = modifier
            .size(120.dp)
            .clip(CircleShape)
            .background(Color(0x330F172A))
            .border(2.dp, accent.copy(alpha = 0.45f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun update(pos: Offset) {
                        val d = pos - center
                        val dist = hypot(d.x, d.y)
                        val clamped = if (dist > maxRadius) {
                            Offset(d.x / dist * maxRadius, d.y / dist * maxRadius)
                        } else d
                        knobOffset = clamped
                        onInput(clamped.x / maxRadius, clamped.y / maxRadius, true)
                    }
                    update(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && change.pressed) {
                            change.consume()
                            update(change.position)
                        } else {
                            break
                        }
                    } while (true)
                    knobOffset = Offset.Zero
                    onInput(0f, 0f, false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.45f))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
    }
}
