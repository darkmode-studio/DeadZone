package com.darkmodestudio.deadzone.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.darkmodestudio.deadzone.core.GameEvent
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine {
    @Volatile
    var enabled: Boolean = true

    private val sampleRate = 22050
    private val executor = Executors.newSingleThreadExecutor()
    private val cache: MutableMap<GameEvent, ShortArray> = mutableMapOf()

    init {
        executor.execute {
            cache[GameEvent.SHOT_PISTOL] = synthGunshot(durationMs = 110, punchHz = 180f, noiseMix = 0.72f, decay = 18f)
            cache[GameEvent.SHOT_SHOTGUN] = synthGunshot(durationMs = 240, punchHz = 95f, noiseMix = 0.85f, decay = 9.5f)
            cache[GameEvent.SHOT_SMG] = synthGunshot(durationMs = 70, punchHz = 240f, noiseMix = 0.68f, decay = 26f)
            cache[GameEvent.SHOT_PLASMA] = synthSweep(durationMs = 180, startHz = 980f, endHz = 220f, gain = 0.55f)
            cache[GameEvent.RELOAD_START] = synthClick(freqHz = 620f, durationMs = 55)
            cache[GameEvent.RELOAD_DONE] = synthDoubleClick()
            cache[GameEvent.ZOMBIE_HIT] = synthThud(durationMs = 65, freqHz = 140f, gain = 0.35f)
            cache[GameEvent.ZOMBIE_DIE] = synthSweep(durationMs = 220, startHz = 165f, endHz = 62f, gain = 0.48f)
            cache[GameEvent.PLAYER_HIT] = synthThud(durationMs = 160, freqHz = 90f, gain = 0.7f)
            cache[GameEvent.PICKUP] = synthChime(durationMs = 190, f1 = 587f, f2 = 880f)
            cache[GameEvent.WAVE_START] = synthSweep(durationMs = 360, startHz = 110f, endHz = 165f, gain = 0.45f)
            cache[GameEvent.WAVE_CLEAR] = synthChime(durationMs = 320, f1 = 523f, f2 = 784f)
            cache[GameEvent.GAME_OVER] = synthSweep(durationMs = 460, startHz = 220f, endHz = 72f, gain = 0.55f)
        }
    }

    fun play(event: GameEvent) {
        if (!enabled) return
        val pcm = cache[event] ?: return
        executor.execute {
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = ((pcm.size.toLong() * 1000L) / sampleRate) + 25L
                Thread.sleep(sleepMs.coerceAtMost(600L))
                track.release()
            }
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun synthGunshot(durationMs: Int, punchHz: Float, noiseMix: Float, decay: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp((-decay * t).toDouble()).toFloat()
            val freq = punchHz * exp((-10.0 * t).toDouble()).toFloat() + 45f
            phase += 2.0 * PI * freq / sampleRate
            val tone = sin(phase).toFloat()
            val noise = Random.nextFloat() * 2f - 1f
            val sample = (tone * (1f - noiseMix) + noise * noiseMix) * env * 0.72f
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthSweep(durationMs: Int, startHz: Float, endHz: Float, gain: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val env = (1f - u) * (1f - u * 0.3f)
            val freq = startHz + (endHz - startHz) * u
            phase += 2.0 * PI * freq / sampleRate
            val wave = (sin(phase) * 0.75 + sin(phase * 2.0) * 0.25).toFloat()
            out[i] = ((wave * env * gain).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthThud(durationMs: Int, freqHz: Float, gain: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp((-22.0 * t).toDouble()).toFloat()
            val s = sin(2.0 * PI * freqHz * t).toFloat() * env * gain
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthClick(freqHz: Float, durationMs: Int): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp((-55.0 * t).toDouble()).toFloat()
            val s = sin(2.0 * PI * freqHz * t).toFloat() * env * 0.45f
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthDoubleClick(): ShortArray {
        val a = synthClick(520f, 45)
        val b = synthClick(860f, 65)
        val gap = ShortArray((sampleRate * 45) / 1000)
        return a + gap + b
    }

    private fun synthChime(durationMs: Int, f1: Float, f2: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val u = i.toFloat() / count
            val t = i.toFloat() / sampleRate
            val freq = if (u < 0.45f) f1 else f2
            val env = exp((-6.5 * t).toDouble()).toFloat()
            val s = sin(2.0 * PI * freq * t).toFloat() * env * 0.48f
            out[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
