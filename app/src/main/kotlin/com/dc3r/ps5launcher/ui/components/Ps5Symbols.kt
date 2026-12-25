package com.dc3r.ps5launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassStroke
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import com.dc3r.ps5launcher.ui.theme.PsCircleRed
import com.dc3r.ps5launcher.ui.theme.PsCrossBlue
import com.dc3r.ps5launcher.ui.theme.PsSquarePink
import com.dc3r.ps5launcher.ui.theme.PsTriangleTeal

enum class PsFaceButton {
    CROSS,
    CIRCLE,
    SQUARE,
    TRIANGLE
}

@Composable
fun PsFaceButtonIcon(
    button: PsFaceButton,
    colored: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    val symbolColor = if (colored) {
        when (button) {
            PsFaceButton.CROSS -> PsCrossBlue
            PsFaceButton.CIRCLE -> PsCircleRed
            PsFaceButton.SQUARE -> PsSquarePink
            PsFaceButton.TRIANGLE -> PsTriangleTeal
        }
    } else {
        Ps5FocusWhite
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xCC131B2E))
            .border(1.dp, Color(0x45FFFFFF), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val stroke = Stroke(
                width = this.size.minDimension * 0.16f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val w = this.size.width
            val h = this.size.height
            when (button) {
                PsFaceButton.CROSS -> {
                    val inset = w * 0.14f
                    drawLine(
                        color = symbolColor,
                        start = Offset(inset, inset),
                        end = Offset(w - inset, h - inset),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = symbolColor,
                        start = Offset(w - inset, inset),
                        end = Offset(inset, h - inset),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                }
                PsFaceButton.CIRCLE -> {
                    drawCircle(
                        color = symbolColor,
                        radius = (this.size.minDimension / 2f) * 0.78f,
                        style = stroke
                    )
                }
                PsFaceButton.SQUARE -> {
                    val inset = w * 0.15f
                    drawRoundRect(
                        color = symbolColor,
                        topLeft = Offset(inset, inset),
                        size = Size(w - inset * 2f, h - inset * 2f),
                        cornerRadius = CornerRadius(2f, 2f),
                        style = stroke
                    )
                }
                PsFaceButton.TRIANGLE -> {
                    val path = Path().apply {
                        moveTo(w * 0.5f, h * 0.12f)
                        lineTo(w * 0.88f, h * 0.84f)
                        lineTo(w * 0.12f, h * 0.84f)
                        close()
                    }
                    drawPath(path = path, color = symbolColor, style = stroke)
                }
            }
        }
    }
}

@Composable
fun PsButtonPrompt(
    button: PsFaceButton,
    label: String,
    colored: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickableMod = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    } else {
        Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    }

    Row(
        modifier = modifier.then(clickableMod),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PsFaceButtonIcon(button = button, colored = colored, size = 21.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Ps5TextSecondary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun PsShoulderBadge(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 5.dp, bottomEnd = 5.dp))
            .background(Color(0x881A2540))
            .border(
                width = 1.dp,
                color = Ps5GlassStroke,
                shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 5.dp, bottomEnd = 5.dp)
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = Ps5TextSecondary
        )
    }
}

/**
 * Custom vector PS5 Console Crest emblem for the bottom Control Center dock button.
 */
@Composable
fun PsConsoleCrestIcon(
    modifier: Modifier = Modifier,
    tint: Color = Ps5FocusWhite
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = size.minDimension * 0.105f

        // Vertical flagship spire + curved top P-crest
        val spirePath = Path().apply {
            moveTo(w * 0.42f, h * 0.86f)
            lineTo(w * 0.42f, h * 0.16f)
            cubicTo(
                w * 0.76f, h * 0.14f,
                w * 0.80f, h * 0.46f,
                w * 0.44f, h * 0.50f
            )
        }
        drawPath(
            path = spirePath,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Sweeping horizontal S-ribbon base
        val baseWave = Path().apply {
            moveTo(w * 0.14f, h * 0.74f)
            cubicTo(
                w * 0.28f, h * 0.60f,
                w * 0.72f, h * 0.88f,
                w * 0.88f, h * 0.68f
            )
        }
        drawPath(
            path = baseWave,
            color = Ps5GlowCyan,
            style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round)
        )
    }
}

/**
 * Signature 6-square PS5 Game Library grid emblem shown on the end-of-row Library tile.
 */
@Composable
fun Ps5LibraryGridIcon(
    modifier: Modifier = Modifier,
    tint: Color = Ps5FocusWhite
) {
    Canvas(modifier = modifier) {
        val cols = 3
        val rows = 2
        val gap = size.minDimension * 0.12f
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val radius = CornerRadius(cellW * 0.26f, cellW * 0.26f)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val alpha = if (r == 1 && c == 2) 0.55f else 0.92f
                drawRoundRect(
                    color = tint.copy(alpha = alpha),
                    topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                    size = Size(cellW, cellH),
                    cornerRadius = radius
                )
            }
        }
    }
}

/**
 * Renders an app's icon inside a rich PS5 cover-art surface with subtle top-left studio sheen.
 */
@Composable
fun Ps5AppCoverVisual(
    app: LauncherApp,
    modifier: Modifier = Modifier,
    iconFraction: Float = 0.76f
) {
    val primary = Color(app.primaryColorArgb)
    val secondary = Color(app.secondaryColorArgb)

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.85f),
                        secondary.copy(alpha = 0.96f)
                    ),
                    start = Offset.Zero,
                    end = Offset(240f, 240f)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (app.iconBitmap != null) {
            Image(
                bitmap = app.iconBitmap,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(iconFraction)
            )
        } else {
            Text(
                text = app.label.take(2).uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = Ps5FocusWhite,
                fontWeight = FontWeight.Bold
            )
        }

        // Subtle PlayStation cover glass highlight sheen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.28f)
                        ),
                        start = Offset.Zero,
                        end = Offset(300f, 320f)
                    )
                )
        )
    }
}
