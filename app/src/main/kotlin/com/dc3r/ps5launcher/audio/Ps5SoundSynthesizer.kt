package com.dc3r.ps5launcher.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

enum class Ps5Sfx {
    NAV_TICK,
    TAB_SWITCH,
    LAUNCH_APP,
    MENU_OPEN,
    MENU_CLOSE,
    PIN_TOGGLE
}

/**
 * Procedurally synthesizes crystalline PS5-inspired console UI sound effects as 16-bit 44.1 kHz
 * PCM WAV buffers so SoundPool can play them at <5ms latency without external binary assets.
 */
object Ps5SoundSynthesizer {

    const val SAMPLE_RATE = 44_100

    fun synthesizeWavBytes(sfx: Ps5Sfx): ByteArray {
        val samples = when (sfx) {
            Ps5Sfx.NAV_TICK -> generateNavTick()
            Ps5Sfx.TAB_SWITCH -> generateTabSwitch()
            Ps5Sfx.LAUNCH_APP -> generateLaunchChime()
            Ps5Sfx.MENU_OPEN -> generateTwoTonePluck(739.99, 987.77, durationSec = 0.11)
            Ps5Sfx.MENU_CLOSE -> generateTwoTonePluck(659.25, 440.00, durationSec = 0.10)
            Ps5Sfx.PIN_TOGGLE -> generateTwoTonePluck(880.00, 1318.51, durationSec = 0.13)
        }
        return encodePcm16MonoWav(samples, SAMPLE_RATE)
    }

    private fun generateNavTick(): FloatArray {
        val durationSec = 0.046
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = smoothAttack(t, 0.0025)
            // Soft console sub-body + airy crystalline glass harmonic
            val lowBody = sin(2.0 * PI * 245.0 * t) * exp(-t * 95.0) * 0.48
            val glassMain = sin(2.0 * PI * 1820.0 * t) * exp(-t * 135.0) * 0.34
            val glassAir = sin(2.0 * PI * 2730.0 * t) * exp(-t * 180.0) * 0.18
            out[i] = (attack * (lowBody + glassMain + glassAir) * 0.55).toFloat()
        }
        return out
    }

    private fun generateTabSwitch(): FloatArray {
        val durationSec = 0.135
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val blend = (t / 0.045).coerceIn(0.0, 1.0)
            val attack1 = smoothAttack(t, 0.005)
            val note1 = sin(2.0 * PI * 659.25 * t) * exp(-t * 26.0) * (1.0 - 0.45 * blend)
            val t2 = (t - 0.028).coerceAtLeast(0.0)
            val attack2 = smoothAttack(t2, 0.006)
            val note2 = attack2 * (
                sin(2.0 * PI * 987.77 * t2) * 0.75 +
                    sin(2.0 * PI * 1975.53 * t2) * 0.22
                ) * exp(-t2 * 24.0)
            out[i] = ((attack1 * note1 * 0.45 + note2 * 0.50) * 0.55).toFloat()
        }
        return out
    }

    private fun generateLaunchChime(): FloatArray {
        val durationSec = 0.44
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        // Ethereal Aadd9 chord swell (A4, E5, B5, C#6) with subtle chorus shimmer
        val freqs = doubleArrayOf(440.0, 659.25, 987.77, 1108.73)
        val weights = doubleArrayOf(0.34, 0.28, 0.22, 0.16)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = smoothAttack(t, 0.032)
            val envelope = attack * exp(-t * 6.2)
            var sum = 0.0
            for (k in freqs.indices) {
                val f = freqs[k]
                val main = sin(2.0 * PI * f * t)
                val chorus = sin(2.0 * PI * (f * 1.0035) * t)
                sum += (main * 0.65 + chorus * 0.35) * weights[k]
            }
            // Subtle low octave warmth
            val sub = sin(2.0 * PI * 220.0 * t) * exp(-t * 9.0) * 0.22
            out[i] = ((sum + sub) * envelope * 0.62).toFloat()
        }
        return out
    }

    private fun generateTwoTonePluck(
        firstHz: Double,
        secondHz: Double,
        durationSec: Double
    ): FloatArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val a1 = smoothAttack(t, 0.004)
            val n1 = a1 * sin(2.0 * PI * firstHz * t) * exp(-t * 34.0)
            val t2 = (t - 0.026).coerceAtLeast(0.0)
            val a2 = smoothAttack(t2, 0.005)
            val n2 = a2 * (
                sin(2.0 * PI * secondHz * t2) * 0.8 +
                    sin(2.0 * PI * secondHz * 2.0 * t2) * 0.2
                ) * exp(-t2 * 30.0)
            out[i] = ((n1 * 0.45 + n2 * 0.55) * 0.52).toFloat()
        }
        return out
    }

    private fun smoothAttack(t: Double, riseSec: Double): Double {
        if (t <= 0.0) return 0.0
        if (t >= riseSec) return 1.0
        // Raised-cosine ramp eliminates click artifacts
        return 0.5 * (1.0 - cos(PI * (t / riseSec)))
    }

    fun encodePcm16MonoWav(samples: FloatArray, sampleRate: Int): ByteArray {
        val dataBytes = samples.size * 2
        val totalSize = 44 + dataBytes
        val buffer = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN)

        // RIFF chunk descriptor
        buffer.put('R'.code.toByte())
        buffer.put('I'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.putInt(36 + dataBytes)
        buffer.put('W'.code.toByte())
        buffer.put('A'.code.toByte())
        buffer.put('V'.code.toByte())
        buffer.put('E'.code.toByte())

        // fmt sub-chunk
        buffer.put('f'.code.toByte())
        buffer.put('m'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put(' '.code.toByte())
        buffer.putInt(16) // PCM subchunk size
        buffer.putShort(1) // AudioFormat = 1 (PCM)
        buffer.putShort(1) // NumChannels = 1 (Mono)
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2) // ByteRate = SampleRate * NumChannels * BitsPerSample/8
        buffer.putShort(2) // BlockAlign = NumChannels * BitsPerSample/8
        buffer.putShort(16) // BitsPerSample = 16

        // data sub-chunk
        buffer.put('d'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.putInt(dataBytes)

        for (sample in samples) {
            val clamped = sample.coerceIn(-1f, 1f)
            val pcm16 = (clamped * 32767f).toInt().toShort()
            buffer.putShort(pcm16)
        }

        return buffer.array()
    }
}
