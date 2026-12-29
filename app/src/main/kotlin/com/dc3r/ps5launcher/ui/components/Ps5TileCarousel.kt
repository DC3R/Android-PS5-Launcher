package com.dc3r.ps5launcher.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.model.HomeCarouselItem
import com.dc3r.ps5launcher.ui.HomeFocusZone
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassCard
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextMuted
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Centered hero PS5 app carousel matching frames 00:04–00:07 of the reference video:
 * - Active tile zooms large right in the center with a luminous white-cyan outer glow frame
 * - Neighboring tiles smoothly step down in size with crisp labels underneath
 * - Centered pagination dots sit cleanly below the row
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Ps5TileCarousel(
    items: List<HomeCarouselItem>,
    selectedIndex: Int,
    focusZone: HomeFocusZone,
    isLandscape: Boolean,
    onSelectTile: (index: Int, launchIfFocused: Boolean) -> Unit,
    onLongPressApp: (packageName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    val infinite = rememberInfiniteTransition(label = "ps5FocusGlow")
    val ringAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringAngle"
    )

    val focusedSize = if (isLandscape) 142.dp else 148.dp
    val neighborSize = if (isLandscape) 92.dp else 94.dp
    val farSize = if (isLandscape) 78.dp else 78.dp

    LaunchedEffect(selectedIndex, items.size) {
        if (items.isNotEmpty() && selectedIndex in items.indices) {
            listState.animateScrollToItem(index = selectedIndex)
        }
    }

    val totalDots by remember(items.size) {
        derivedStateOf { items.size.coerceAtMost(9) }
    }
    val activeDot = if (items.size <= 1) {
        0
    } else {
        ((selectedIndex.toFloat() / (items.size - 1).toFloat()) * (totalDots - 1)).toInt()
            .coerceIn(0, totalDots - 1)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sidePadding = ((maxWidth - focusedSize) / 2f).coerceAtLeast(16.dp)

            LazyRow(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(focusedSize + 44.dp),
                contentPadding = PaddingValues(horizontal = sidePadding),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 18.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(
                    items = items,
                    key = { _, item -> item.key }
                ) { index, item ->
                    val distance = abs(index - selectedIndex)
                    val isSelected = distance == 0
                    val targetSize = when (distance) {
                        0 -> focusedSize
                        1 -> neighborSize
                        else -> farSize
                    }
                    val tileSize by animateDpAsState(
                        targetValue = targetSize,
                        animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
                        label = "carouselTileSize"
                    )
                    val cornerRadius = if (isSelected) 24.dp else 18.dp
                    val tileShape = RoundedCornerShape(cornerRadius)
                    val isActivelyGlowing = isSelected && focusZone == HomeFocusZone.CAROUSEL

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(tileSize + 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(tileSize)
                                .shadow(
                                    elevation = if (isSelected) 24.dp else 6.dp,
                                    shape = tileShape,
                                    ambientColor = if (isSelected) Ps5GlowCyan else Color.Black,
                                    spotColor = if (isSelected) Ps5ElectricBlue else Color.Black
                                )
                                .clip(tileShape)
                                .combinedClickable(
                                    onClick = { onSelectTile(index, true) },
                                    onLongClick = {
                                        if (item is HomeCarouselItem.AppTile) {
                                            onSelectTile(index, false)
                                            onLongPressApp(item.app.packageName)
                                        }
                                    }
                                )
                                .drawWithContent {
                                    drawContent()
                                    val radPx = cornerRadius.toPx()
                                    if (isSelected) {
                                        val cx = size.width * (0.5f + 0.5f * cos(ringAngle))
                                        val cy = size.height * (0.5f + 0.5f * sin(ringAngle))
                                        val brush = Brush.radialGradient(
                                            colors = if (isActivelyGlowing) {
                                                listOf(Ps5FocusWhite, Ps5GlowCyan, Ps5FocusWhite.copy(alpha = 0.72f))
                                            } else {
                                                listOf(Ps5FocusWhite.copy(alpha = 0.7f), Ps5GlowCyan.copy(alpha = 0.45f))
                                            },
                                            center = Offset(cx, cy),
                                            radius = size.maxDimension
                                        )
                                        drawRoundRect(
                                            brush = brush,
                                            cornerRadius = CornerRadius(radPx, radPx),
                                            style = Stroke(width = 3.2.dp.toPx())
                                        )
                                    } else {
                                        drawRoundRect(
                                            color = Color(0x36FFFFFF),
                                            cornerRadius = CornerRadius(radPx, radPx),
                                            style = Stroke(width = 1.dp.toPx())
                                        )
                                    }
                                }
                        ) {
                            when (item) {
                                is HomeCarouselItem.AppTile -> {
                                    Ps5AppCoverVisual(
                                        app = item.app,
                                        iconFraction = 0.90f,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (item.app.isPinned) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xCC060C1B)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PushPin,
                                                contentDescription = "Pinned",
                                                tint = Ps5GlowCyan,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }

                                is HomeCarouselItem.LibraryTile -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        Color(0xEE182B54),
                                                        Ps5GlassCard
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Ps5LibraryGridIcon(
                                                modifier = Modifier.size(if (isSelected) 46.dp else 28.dp),
                                                tint = Ps5FocusWhite
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = "${item.totalInstalledApps} Total",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Ps5TextSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val label = when (item) {
                            is HomeCarouselItem.AppTile -> item.app.label
                            is HomeCarouselItem.LibraryTile -> "App Library"
                        }
                        Text(
                            text = label,
                            fontSize = if (isSelected) 15.sp else 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) Ps5FocusWhite else Ps5TextSecondary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Centered PlayStation pagination dots directly beneath the carousel
        if (totalDots > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (dot in 0 until totalDots) {
                    val isActive = dot == activeDot
                    val size by animateDpAsState(
                        targetValue = if (isActive) 8.dp else 6.dp,
                        label = "carouselDot"
                    )
                    Box(
                        modifier = Modifier
                            .size(size)
                            .clip(CircleShape)
                            .background(
                                if (isActive) Ps5FocusWhite else Ps5TextMuted.copy(alpha = 0.45f)
                            )
                            .clickable {
                                val mappedIndex = if (totalDots <= 1) 0 else {
                                    ((dot.toFloat() / (totalDots - 1)) * (items.size - 1)).toInt()
                                }
                                onSelectTile(mappedIndex, false)
                            }
                    )
                }
            }
        }
    }
}
