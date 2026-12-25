package com.dc3r.ps5launcher.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Extracts vibrant PlayStation-style ambient colors from an app icon's pixels.
 * Designed as pure Kotlin pixel math so it runs fast with zero external dependencies
 * and can be unit tested directly on the JVM.
 */
object AppColorExtractor {

    private val fallbackPalettes: List<Pair<Int, Int>> = listOf(
        0xFF0072CE.toInt() to 0xFF071636.toInt(), // PlayStation Blue
        0xFF3B82F6.toInt() to 0xFF0B1938.toInt(), // Electric Cobalt
        0xFF6366F1.toInt() to 0xFF121036.toInt(), // Cosmic Indigo
        0xFF0EA5E9.toInt() to 0xFF071E33.toInt(), // Astro Cyan
        0xFF8B5CF6.toInt() to 0xFF1A0E36.toInt(), // DualSense Violet
        0xFF14B8A6.toInt() to 0xFF062528.toInt(), // Emerald Teal
        0xFFF59E0B.toInt() to 0xFF241608.toInt(), // Prospero Amber
        0xFFEC4899.toInt() to 0xFF260A1E.toInt()  // Neon Rose
    )

    fun renderDrawableToBitmap(drawable: Drawable, sizePx: Int = 192): Bitmap {
        val width = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
        val height = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
        val targetW = max(width, sizePx)
        val targetH = max(height, sizePx)
        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    fun extractFromBitmap(bitmap: Bitmap, fallbackSeed: String): Pair<Int, Int> {
        val sampleSize = 32
        val scaled = if (bitmap.width > sampleSize || bitmap.height > sampleSize) {
            Bitmap.createScaledBitmap(bitmap, sampleSize, sampleSize, true)
        } else {
            bitmap
        }
        val pixels = IntArray(scaled.width * scaled.height)
        scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return extractPaletteFromPixels(pixels, fallbackSeed)
    }

    fun extractPaletteFromPixels(pixels: IntArray, fallbackSeed: String): Pair<Int, Int> {
        if (pixels.isEmpty()) return fallbackForSeed(fallbackSeed)

        // 12 hue buckets (30 degrees each)
        val bucketWeights = FloatArray(12)
        val bucketSumR = FloatArray(12)
        val bucketSumG = FloatArray(12)
        val bucketSumB = FloatArray(12)

        for (argb in pixels) {
            val alpha = (argb ushr 24) and 0xFF
            if (alpha < 140) continue

            val r = ((argb ushr 16) and 0xFF) / 255f
            val g = ((argb ushr 8) and 0xFF) / 255f
            val b = (argb and 0xFF) / 255f

            val cMax = max(r, max(g, b))
            val cMin = min(r, min(g, b))
            val delta = cMax - cMin

            // Skip near-black, near-white, and flat grays so background glow stays rich
            val saturation = if (cMax == 0f) 0f else delta / cMax
            if (saturation < 0.22f || cMax < 0.16f || (cMax > 0.94f && saturation < 0.30f)) {
                continue
            }

            val hue = computeHueDegrees(r, g, b, cMax, delta)
            val bucket = ((hue / 30f).toInt()).coerceIn(0, 11)
            // Favor vivid, mid-bright colors
            val weight = saturation * saturation * (0.4f + 0.6f * cMax)
            bucketWeights[bucket] += weight
            bucketSumR[bucket] += r * weight
            bucketSumG[bucket] += g * weight
            bucketSumB[bucket] += b * weight
        }

        var bestBucket = -1
        var bestWeight = 0f
        for (i in bucketWeights.indices) {
            if (bucketWeights[i] > bestWeight) {
                bestWeight = bucketWeights[i]
                bestBucket = i
            }
        }

        if (bestBucket == -1 || bestWeight <= 0.05f) {
            return fallbackForSeed(fallbackSeed)
        }

        val avgR = (bucketSumR[bestBucket] / bestWeight).coerceIn(0f, 1f)
        val avgG = (bucketSumG[bestBucket] / bestWeight).coerceIn(0f, 1f)
        val avgB = (bucketSumB[bestBucket] / bestWeight).coerceIn(0f, 1f)

        val cMax = max(avgR, max(avgG, avgB))
        val cMin = min(avgR, min(avgG, avgB))
        val delta = cMax - cMin
        val hue = computeHueDegrees(avgR, avgG, avgB, cMax, delta)
        val sat = (if (cMax == 0f) 0f else delta / cMax).coerceIn(0.58f, 0.92f)
        val value = cMax.coerceIn(0.68f, 0.94f)

        val primaryArgb = hsvToArgb(hue, sat, value)
        // Shift hue slightly toward deep midnight blue/violet for PS5 atmospheric depth
        val secondaryHue = (hue + 24f) % 360f
        val secondaryArgb = hsvToArgb(secondaryHue, (sat * 0.85f).coerceIn(0.45f, 0.85f), 0.22f)

        return primaryArgb to secondaryArgb
    }

    fun fallbackForSeed(seed: String): Pair<Int, Int> {
        val index = abs(seed.hashCode()) % fallbackPalettes.size
        return fallbackPalettes[index]
    }

    private fun computeHueDegrees(r: Float, g: Float, b: Float, cMax: Float, delta: Float): Float {
        if (delta == 0f) return 0f
        val raw = when (cMax) {
            r -> 60f * (((g - b) / delta) % 6f)
            g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }
        return if (raw < 0f) raw + 360f else raw
    }

    private fun hsvToArgb(h: Float, s: Float, v: Float): Int {
        val c = v * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = v - c
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val rInt = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val gInt = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val bInt = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (rInt shl 16) or (gInt shl 8) or bInt
    }
}
