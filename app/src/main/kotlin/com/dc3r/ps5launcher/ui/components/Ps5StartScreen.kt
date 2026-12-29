package com.dc3r.ps5launcher.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class CosmicParticle(
    val angleRad: Float,
    val distFraction: Float,
    val sizeDp: Float,
    val speed: Float,
    val alpha: Float
)

/**
 * Cosmic PlayStation 5 Boot / "Press screen to start" Screen modeled directly after
 * frames 00:00–00:03 of the reference video: glowing cobalt radial halo, dark eclipse sphere,
 * radiating starry particles, silky horizontal energy wave, and glowing cyan touch ripple transition.
 */
@Composable
fun Ps5StartScreen(
    onStartUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isBursting by remember { mutableStateOf(false) }

    val burstProgress by animateFloatAsState(
        targetValue = if (isBursting) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "ps5StartBurst"
    )

    LaunchedEffect(isBursting) {
        if (isBursting) {
            delay(460L)
            onStartUnlocked()
        }
    }

    val infinite = rememberInfiniteTransition(label = "ps5CosmicBoot")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cosmicSpin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fingerprintPulse"
    )

    val particles = remember {
        List(78) { idx ->
            CosmicParticle(
                angleRad = (idx * 2.39996f) % (2.0 * PI).toFloat(),
                distFraction = 0.24f + ((idx * 37) % 100) / 140f,
                sizeDp = 0.9f + (idx % 4) * 0.75f,
                speed = 0.4f + (idx % 5) * 0.22f,
                alpha = 0.25f + (idx % 5) * 0.14f
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF01030A))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    if (!isBursting) isBursting = true
                }
            )
            .graphicsLayer {
                alpha = 1f - (burstProgress * 0.95f)
                val zoom = 1f + burstProgress * 0.16f
                scaleX = zoom
                scaleY = zoom
            }
    ) {
        // Cosmic cobalt eclipse halo + radiating stars + curved ribbon wave
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.41f)
            val sphereRadius = minOf(w, h) * 0.20f

            // Intense royal blue eclipse outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Ps5GlowCyan.copy(alpha = 0.65f),
                        Ps5ElectricBlue.copy(alpha = 0.48f),
                        Color(0xFF04143D).copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = sphereRadius * (2.65f + burstProgress * 1.4f)
                ),
                center = center,
                radius = sphereRadius * (2.65f + burstProgress * 1.4f)
            )

            // Sweeping silky energy wave cutting across the cosmic sphere
            val wavePath = Path().apply {
                moveTo(-w * 0.1f, center.y + sphereRadius * 0.6f)
                cubicTo(
                    w * 0.25f,
                    center.y - sphereRadius * (0.4f + 0.15f * sin(spin)),
                    w * 0.72f,
                    center.y + sphereRadius * (0.7f + 0.12f * cos(spin)),
                    w * 1.1f,
                    center.y - sphereRadius * 0.25f
                )
            }
            drawPath(
                path = wavePath,
                color = Ps5ElectricBlue.copy(alpha = 0.25f),
                style = Stroke(width = 22f * density, cap = StrokeCap.Round)
            )
            drawPath(
                path = wavePath,
                color = Ps5GlowCyan.copy(alpha = 0.50f),
                style = Stroke(width = 1.6f * density, cap = StrokeCap.Round)
            )

            // Radiating blue & white stardust field
            for (pt in particles) {
                val r = sphereRadius * (0.95f + pt.distFraction * (1.85f + burstProgress * 1.8f))
                val angle = pt.angleRad + spin * 0.12f * pt.speed
                val pos = Offset(
                    x = center.x + cos(angle) * r,
                    y = center.y + sin(angle) * r
                )
                val twinkle = 0.65f + 0.35f * sin(spin * 2.5f + pt.angleRad * 4f)
                drawCircle(
                    color = if (pt.sizeDp > 2.1f) {
                        Color.White.copy(alpha = pt.alpha * twinkle)
                    } else {
                        Ps5GlowCyan.copy(alpha = pt.alpha * twinkle)
                    },
                    radius = pt.sizeDp * density,
                    center = pos
                )
            }

            // Dark cosmic central eclipse sphere
            drawCircle(
                color = Color(0xFF02040D),
                radius = sphereRadius,
                center = center
            )
            // Crisp cyan-blue rim light around sphere
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Ps5GlowCyan.copy(alpha = 0.65f),
                        Color.Transparent,
                        Ps5ElectricBlue.copy(alpha = 0.72f),
                        Ps5GlowCyan.copy(alpha = 0.65f)
                    ),
                    center = center
                ),
                radius = sphereRadius,
                center = center,
                style = Stroke(width = 1.6f * density)
            )

            // Expanding cyan burst rings when tapped
            if (isBursting) {
                val tapCenter = Offset(w * 0.5f, h * 0.74f)
                val ringRadius = minOf(w, h) * (0.10f + burstProgress * 0.95f)
                drawCircle(
                    color = Ps5GlowCyan.copy(alpha = (1f - burstProgress) * 0.85f),
                    radius = ringRadius,
                    center = tapCenter,
                    style = Stroke(width = 4.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = (1f - burstProgress) * 0.65f),
                    radius = ringRadius * 0.68f,
                    center = tapCenter,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Bottom: Glowing touch/fingerprint pulse + PS5 emblem + "Press screen to start"
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        val s = if (isBursting) 1f + burstProgress * 0.5f else pulse
                        scaleX = s
                        scaleY = s
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Ps5GlowCyan.copy(alpha = 0.42f),
                                Color.Transparent
                            )
                        )
                    )
                    drawCircle(
                        color = Ps5GlowCyan.copy(alpha = 0.55f),
                        radius = size.minDimension * 0.44f,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = "Tap to start",
                    tint = Color(0xFF9DE6FF),
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PsConsoleCrestIcon(
                    modifier = Modifier.size(28.dp),
                    tint = Ps5FocusWhite
                )
                Text(
                    text = "Press screen to start",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.6.sp,
                    color = Ps5FocusWhite
                )
            }
        }
    }
}
