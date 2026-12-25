package com.dc3r.ps5launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dc3r.ps5launcher.model.HomeCarouselItem
import com.dc3r.ps5launcher.ui.HomeFocusZone
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassCard
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Authentic PlayStation 5 top-aligned horizontal app tile ribbon.
 * Unfocused tiles stay compact while the focused tile expands smoothly with an animated
 * glowing white-cyan PS5 light sweep border and inline title caption.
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

    val infinite = rememberInfiniteTransition(label = "ps5FocusSweep")
    val ringAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ringAngle"
    )

    LaunchedEffect(selectedIndex, items.size) {
        if (items.isNotEmpty() && selectedIndex in items.indices) {
            listState.animateScrollToItem(
                index = (selectedIndex - 1).coerceAtLeast(0)
            )
        }
    }

    val unfocusedSize = if (isLandscape) 72.dp else 68.dp
    val focusedSize = if (isLandscape) 114.dp else 106.dp
    val rowHeight = if (isLandscape) 128.dp else 120.dp

    LazyRow(
        state = listState,
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight),
        contentPadding = PaddingValues(horizontal = if (isLandscape) 36.dp else 20.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 14.dp else 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        itemsIndexed(
            items = items,
            key = { _, item -> item.key }
        ) { index, item ->
            val isSelected = index == selectedIndex
            val tileSize by animateDpAsState(
                targetValue = if (isSelected) focusedSize else unfocusedSize,
                animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing),
                label = "ps5TileSize"
            )
            val cornerRadius = if (isSelected) 22.dp else 16.dp
            val tileShape = RoundedCornerShape(cornerRadius)
            val isActivelyRinged = isSelected && focusZone == HomeFocusZone.CAROUSEL

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(tileSize)
                        .shadow(
                            elevation = if (isSelected) 18.dp else 4.dp,
                            shape = tileShape,
                            ambientColor = Ps5GlowCyan,
                            spotColor = Ps5ElectricBlue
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
                            if (isSelected) {
                                val cx = size.width * (0.5f + 0.5f * cos(ringAngle))
                                val cy = size.height * (0.5f + 0.5f * sin(ringAngle))
                                val borderBrush = Brush.radialGradient(
                                    colors = if (isActivelyRinged) {
                                        listOf(Ps5FocusWhite, Ps5GlowCyan, Ps5FocusWhite.copy(alpha = 0.65f))
                                    } else {
                                        listOf(Ps5FocusWhite.copy(alpha = 0.8f), Ps5GlowCyan.copy(alpha = 0.45f))
                                    },
                                    center = Offset(cx, cy),
                                    radius = size.maxDimension * 0.95f
                                )
                                val strokePx = if (isActivelyRinged) 3.2.dp.toPx() else 2.dp.toPx()
                                val radPx = cornerRadius.toPx()
                                drawRoundRect(
                                    brush = borderBrush,
                                    cornerRadius = CornerRadius(radPx, radPx),
                                    style = Stroke(width = strokePx)
                                )
                            } else {
                                val radPx = cornerRadius.toPx()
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
                                modifier = Modifier.fillMaxSize()
                            )
                            if (item.app.isPinned) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xBB070E1F)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = "Pinned",
                                        tint = Ps5FocusWhite,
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
                                                Color(0xEE182644),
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
                                        modifier = Modifier.size(if (isSelected) 40.dp else 26.dp),
                                        tint = Ps5FocusWhite
                                    )
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "${item.totalInstalledApps} Apps",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Ps5TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline active tile caption right next to expanded tile (signature PS5 detail in landscape)
                AnimatedVisibility(
                    visible = isSelected && isLandscape,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(120))
                ) {
                    val caption = when (item) {
                        is HomeCarouselItem.AppTile -> item.app.label
                        is HomeCarouselItem.LibraryTile -> "App Library"
                    }
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ps5TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .widthIn(max = 170.dp)
                            .padding(bottom = 8.dp, end = 6.dp)
                    )
                }
            }
        }
    }
}
