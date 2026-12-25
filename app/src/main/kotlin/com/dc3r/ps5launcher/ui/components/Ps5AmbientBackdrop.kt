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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import com.dc3r.ps5launcher.model.AmbientPreset
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.ui.theme.Ps5AmberFlare
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientMote(
    val xSeed: Float,
    val ySeed: Float,
    val radiusDp: Float,
    val speed: Float,
    val baseAlpha: Float,
    val isGolden: Boolean
)

/**
 * Renders the full-screen PlayStation 5 atmospheric backdrop:
 * - Crossfades custom per-app widescreen hero art when available
 * - Dynamically interpolates app-matched vibrant radial aura (or user-selected console preset)
 * - Animates signature PS5 silky light ribbons & drifting golden/cyan bokeh particles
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

    val infiniteTransition = rememberInfiniteTransition(label = "ps5Atmosphere")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    val motes = remember {
        List(28) { idx ->
            AmbientMote(
                xSeed = ((idx * 37) % 100) / 100f,
                ySeed = ((idx * 61 + 13) % 100) / 100f,
                radiusDp = 1.6f + (idx % 5) * 1.15f,
                speed = 0.35f + (idx % 4) * 0.22f,
                baseAlpha = 0.14f + (idx % 5) * 0.06f,
                isGolden = idx % 3 == 0
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Ps5VoidBlack)
    ) {
        // Base dynamic radial color aura
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right primary app glow (just like PS5 hero art illumination)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedPrimary.copy(alpha = 0.50f),
                        animatedSecondary.copy(alpha = 0.65f),
                        Ps5VoidBlack
                    ),
                    center = Offset(w * (0.72f + 0.04f * cos(phase)), h * 0.28f),
                    radius = maxOf(w, h) * 0.85f
                )
            )

            // Signature PS5 subtle golden-amber corner flare
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Ps5AmberFlare.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.92f, h * 0.08f),
                    radius = maxOf(w, h) * 0.48f
                )
            )
        }

        // Optional custom hero background image with smooth crossfade
        Crossfade(
            targetState = customBackdrop,
            animationSpec = tween(durationMillis = 520),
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
                    // Console readability scrim over custom artwork
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Ps5VoidBlack.copy(alpha = 0.52f),
                                    0.38f to Ps5VoidBlack.copy(alpha = 0.24f),
                                    0.78f to Ps5VoidBlack.copy(alpha = 0.74f),
                                    1.0f to Ps5VoidBlack.copy(alpha = 0.93f)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to Ps5VoidBlack.copy(alpha = 0.72f),
                                    0.55f to Ps5VoidBlack.copy(alpha = 0.20f),
                                    1.0f to Ps5VoidBlack.copy(alpha = 0.35f)
                                )
                            )
                    )
                }
            }
        }

        // Animated PS5 light wave ribbons & drifting bokeh particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Silky flowing PlayStation light ribbons
            for (ribbonIdx in 0..2) {
                val offsetPhase = phase + ribbonIdx * 1.15f
                val yBase = h * (0.18f + ribbonIdx * 0.11f)
                val wavePath = Path().apply {
                    moveTo(-w * 0.05f, yBase + sin(offsetPhase) * h * 0.05f)
                    cubicTo(
                        w * 0.30f,
                        yBase - cos(offsetPhase * 0.8f) * h * 0.10f,
                        w * 0.68f,
                        yBase + sin(offsetPhase * 1.1f) * h * 0.11f,
                        w * 1.05f,
                        yBase - sin(offsetPhase) * h * 0.06f
                    )
                }
                val ribbonColor = if (ribbonIdx == 0) {
                    Ps5AmberFlare.copy(alpha = if (customBackdrop == null) 0.11f else 0.05f)
                } else {
                    animatedPrimary.copy(alpha = if (customBackdrop == null) 0.16f else 0.07f)
                }
                drawPath(
                    path = wavePath,
                    color = ribbonColor,
                    style = Stroke(width = (3.5f - ribbonIdx * 0.8f) * density)
                )
            }

            // Drifting luminous bokeh dust particles
            if (particlesEnabled) {
                val normProgress = phase / (2.0 * PI).toFloat()
                for (mote in motes) {
                    val driftX = ((mote.xSeed + normProgress * 0.14f * mote.speed) % 1.0f) * w
                    val driftY = (
                        (mote.ySeed - normProgress * 0.22f * mote.speed + 1.0f) % 1.0f
                        ) * h
                    val twinkle = 0.65f + 0.35f * sin(phase * 2f + mote.xSeed * 10f)
                    val color = if (mote.isGolden) {
                        Ps5AmberFlare.copy(alpha = mote.baseAlpha * twinkle)
                    } else {
                        Ps5GlowCyan.copy(alpha = mote.baseAlpha * twinkle)
                    }
                    drawCircle(
                        color = color,
                        radius = mote.radiusDp * density,
                        center = Offset(driftX, driftY)
                    )
                }
            }
        }

        // Bottom grounding vignette so bottom dock & button prompts remain crystal clear
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Ps5VoidBlack.copy(alpha = 0.32f),
                        0.22f to Color.Transparent,
                        0.76f to Ps5VoidBlack.copy(alpha = 0.45f),
                        1.0f to Ps5VoidBlack.copy(alpha = 0.88f)
                    )
                )
        )
    }
}
