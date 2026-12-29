package com.dc3r.ps5launcher.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import com.dc3r.ps5launcher.model.AmbientPreset
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarMote(
    val xSeed: Float,
    val ySeed: Float,
    val radiusDp: Float,
    val speed: Float,
    val baseAlpha: Float,
    val hueKind: Int
)

/**
 * Authentic PlayStation 5 luminous blue/indigo/violet wave backdrop inspired directly
 * by the reference video: silky multi-layered flowing light ribbons + twinkling starry bokeh.
 */
@Composable
fun Ps5AmbientBackdrop(
    focusedApp: LauncherApp?,
    customBackdrop: ImageBitmap?,
    ambientPreset: AmbientPreset,
    particlesEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val targetPrimary = when {
        ambientPreset != AmbientPreset.DYNAMIC_APP -> Color(ambientPreset.primaryArgb)
        focusedApp != null -> Color(focusedApp.primaryColorArgb)
        else -> Color(AmbientPreset.ASTRO_BLUE.primaryArgb)
    }
    val targetSecondary = when {
        ambientPreset != AmbientPreset.DYNAMIC_APP -> Color(ambientPreset.secondaryArgb)
        focusedApp != null -> Color(focusedApp.secondaryColorArgb)
        else -> Color(AmbientPreset.ASTRO_BLUE.secondaryArgb)
    }
    val targetRibbonAccent = Color(ambientPreset.ribbonAccentArgb)

    val animatedPrimary by animateColorAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 680),
        label = "ps5PrimaryAura"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = targetSecondary,
        animationSpec = tween(durationMillis = 680),
        label = "ps5SecondaryAura"
    )
    val animatedAccent by animateColorAsState(
        targetValue = targetRibbonAccent,
        animationSpec = tween(durationMillis = 680),
        label = "ps5RibbonAccent"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "ps5Waves")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val stars = remember {
        List(58) { idx ->
            StarMote(
                xSeed = ((idx * 37 + 11) % 100) / 100f,
                ySeed = ((idx * 61 + 29) % 100) / 100f,
                radiusDp = 0.8f + (idx % 5) * 0.65f,
                speed = 0.25f + (idx % 4) * 0.20f,
                baseAlpha = 0.18f + (idx % 6) * 0.10f,
                hueKind = idx % 3
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030612))
    ) {
        // Base deep cobalt radial illumination
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to Color(0xFF02040D),
                    0.50f to animatedSecondary.copy(alpha = 0.92f),
                    1.0f to Color(0xFF02030A)
                )
            )

            // Broad center-right royal blue luminous halo
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.44f),
                        animatedSecondary.copy(alpha = 0.55f),
                        Color.Transparent
                    ),
                    center = Offset(w * (0.58f + 0.05f * cos(phase)), h * 0.54f),
                    radius = maxOf(w, h) * 0.78f
                )
            )

            // Violet-indigo atmospheric sweep on right edge
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedAccent.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.42f),
                    radius = maxOf(w, h) * 0.56f
                )
            )
        }

        // Optional custom per-app background artwork with smooth crossfade
        Crossfade(
            targetState = customBackdrop,
            animationSpec = tween(durationMillis = 480),
            label = "customHeroCrossfade"
        ) { bitmap ->
            if (bitmap != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Ps5VoidBlack.copy(alpha = 0.62f),
                                    0.5f to Ps5VoidBlack.copy(alpha = 0.36f),
                                    1.0f to Ps5VoidBlack.copy(alpha = 0.78f)
                                )
                            )
                    )
                }
            }
        }

        // Signature multi-layered silky flowing PS5 light ribbons + twinkling starry particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val overlayScale = if (customBackdrop == null) 1f else 0.38f

            // Broad glowing silk wave curtains (soft thick strokes behind crisp edges)
            for (band in 0..4) {
                val p = phase + band * 0.72f
                val yMid = h * (0.44f + (band - 2) * 0.085f)
                val wavePath = Path().apply {
                    moveTo(-w * 0.12f, yMid + sin(p) * h * 0.16f)
                    cubicTo(
                        w * 0.24f,
                        yMid - cos(p * 0.9f) * h * 0.22f,
                        w * 0.62f,
                        yMid + sin(p * 1.15f) * h * 0.26f,
                        w * 1.12f,
                        yMid - sin(p * 0.85f) * h * 0.14f
                    )
                }

                val baseColor = when (band % 3) {
                    0 -> animatedPrimary
                    1 -> Ps5GlowCyan
                    else -> animatedAccent
                }

                // Soft wide atmospheric glow stroke
                drawPath(
                    path = wavePath,
                    color = baseColor.copy(alpha = 0.11f * overlayScale),
                    style = Stroke(width = (34f - band * 3f) * density, cap = StrokeCap.Round)
                )
                // Crisp luminous silk filament edge
                drawPath(
                    path = wavePath,
                    color = baseColor.copy(alpha = 0.34f * overlayScale),
                    style = Stroke(width = (2.6f - band * 0.25f).coerceAtLeast(1f) * density, cap = StrokeCap.Round)
                )
                // Ultra-fine white specular highlight strand on top 2 ribbons
                if (band < 2) {
                    drawPath(
                        path = wavePath,
                        color = Color.White.copy(alpha = 0.24f * overlayScale),
                        style = Stroke(width = 0.9f * density, cap = StrokeCap.Round)
                    )
                }
            }

            // Starry luminous dust particles
            if (particlesEnabled) {
                val norm = phase / (2.0 * PI).toFloat()
                for (star in stars) {
                    val x = ((star.xSeed + norm * 0.08f * star.speed) % 1.0f) * w
                    val y = ((star.ySeed - norm * 0.12f * star.speed + 1.0f) % 1.0f) * h
                    val twinkle = 0.55f + 0.45f * sin(phase * 2.5f + star.xSeed * 19f)
                    val color = when (star.hueKind) {
                        0 -> Color.White.copy(alpha = star.baseAlpha * twinkle)
                        1 -> Ps5GlowCyan.copy(alpha = star.baseAlpha * twinkle * 0.95f)
                        else -> animatedAccent.copy(alpha = star.baseAlpha * twinkle * 0.8f)
                    }
                    drawCircle(
                        color = color,
                        radius = star.radiusDp * density,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}
