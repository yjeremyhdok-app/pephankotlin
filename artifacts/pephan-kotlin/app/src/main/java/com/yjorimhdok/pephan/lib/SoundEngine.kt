package com.yjorimhdok.pephan.lib

import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/**
 * Port 1:1 từ: artifacts/pephan/src/lib/sound.ts
 *
 * Dùng AudioTrack để phát đúng tần số, waveform, duration và volume như Web Audio API bản gốc.
 */
class SoundEngine(private val prefs: SharedPreferences) {
    private var enabled: Boolean = try {
        prefs.getString(KEYS.soundEnabled, null) == "true"
    } catch (_: Throwable) {
        false
    }

    fun isEnabled(): Boolean = enabled

    fun toggle(): Boolean {
        enabled = !enabled
        prefs.edit().putString(KEYS.soundEnabled, enabled.toString()).apply()
        return enabled
    }

    private fun playTone(
        freq1: Double,
        freq2: Double?,
        sawtooth: Boolean,
        durationSec: Double,
        vol: Double,
    ) {
        if (!enabled) return
        thread(isDaemon = true) {
            try {
                val sampleRate = 44100
                val numSamples = (durationSec * sampleRate).toInt().coerceAtLeast(1)
                val samples = ShortArray(numSamples)
                var phase = 0.0

                for (i in 0 until numSamples) {
                    val progress = i.toDouble() / numSamples
                    val freq = if (freq2 != null && freq2 > 0.0) {
                        freq1 * (freq2 / freq1).pow(progress)
                    } else {
                        freq1
                    }
                    // Exponential gain ramp from vol down to 0.01
                    val amp = vol * (0.01 / vol.coerceAtLeast(0.01)).pow(progress)
                    phase += freq / sampleRate
                    val frac = phase - phase.toLong()
                    val wave = if (sawtooth) {
                        2.0 * frac - 1.0
                    } else {
                        sin(2.0 * PI * frac)
                    }
                    samples[i] = (wave * amp * Short.MAX_VALUE).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep((durationSec * 1000).toLong() + 40L)
                track.release()
            } catch (_: Throwable) {}
        }
    }

    fun tap() = playTone(440.0, null, sawtooth = false, durationSec = 0.015, vol = 0.1)
    fun success() = playTone(600.0, 800.0, sawtooth = false, durationSec = 0.1, vol = 0.15)
    fun error() = playTone(100.0, null, sawtooth = true, durationSec = 0.08, vol = 0.1)
    fun select() = playTone(520.0, null, sawtooth = false, durationSec = 0.02, vol = 0.15)
    fun pop() = playTone(700.0, 400.0, sawtooth = false, durationSec = 0.04, vol = 0.15)
}
