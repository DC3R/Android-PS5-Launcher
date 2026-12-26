package com.dc3r.ps5launcher.ui.overlays

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.model.LibraryFilter
import com.dc3r.ps5launcher.model.LibrarySort
import com.dc3r.ps5launcher.model.Ps5Tab
import com.dc3r.ps5launcher.ui.components.Ps5AppCoverVisual
import com.dc3r.ps5launcher.ui.components.PsButtonPrompt
import com.dc3r.ps5launcher.ui.components.PsFaceButton
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassCard
import com.dc3r.ps5launcher.ui.theme.Ps5GlassStroke
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextMuted
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Ps5AppLibraryOverlay(
    apps: List<LauncherApp>,
    activeFilter: LibraryFilter,
    activeSort: LibrarySort,
    selectedIndex: Int,
    columns: Int,
    coloredPrompts: Boolean,
    isLandscape: Boolean,
    onSelectFilter: (LibraryFilter) -> Unit,
    onCycleSort: () -> Unit,
    onOpenSearch: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenOptions: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val gridState = rememberLazyGridState()

    LaunchedEffect(selectedIndex, apps.size) {
        if (apps.isNotEmpty() && selectedIndex in apps.indices) {
            gridState.animateScrollToItem(selectedIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF0050916))
            .systemBarsPadding()
            .padding(horizontal = if (isLandscape) 32.dp else 18.dp, vertical = 12.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "App Library",
                    style = MaterialTheme.typography.displaySmall,
                    color = Ps5TextPrimary
                )
                Text(
                    text = "${apps.size} items in ${activeFilter.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ps5TextSecondary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Sort Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Ps5GlassCard)
                        .border(1.dp, Ps5GlassStroke, RoundedCornerShape(50))
                        .clickable(onClick = onCycleSort)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = "Sort",
                        tint = Ps5GlowCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = activeSort.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = Ps5TextPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Ps5GlassCard)
                        .border(1.dp, Ps5GlassStroke, CircleShape)
                        .clickable(onClick = onOpenSearch),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = Ps5FocusWhite,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Ps5GlassCard)
                        .border(1.dp, Ps5GlassStroke, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Library",
                        tint = Ps5FocusWhite,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Filter Pills (L1 / R1 or Touch)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LibraryFilter.entries.forEach { filter ->
                val selected = filter == activeFilter
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) Ps5FocusWhite else Color(0x6615223C)
                        )
                        .border(
                            width = 1.dp,
                            color = if (selected) Ps5FocusWhite else Ps5GlassStroke,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onSelectFilter(filter) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) Color(0xFF050914) else Ps5TextSecondary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Grid Body
        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No apps in ${activeFilter.label}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ps5TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Long-press or press □ Options on any app to move categories, pin, or unhide.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ps5TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(
                    items = apps,
                    key = { _, app -> app.packageName }
                ) { index, app ->
                    val isFocused = index == selectedIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { onOpenOptions(app.packageName) }
                            )
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(percent = 30))
                                .border(
                                    width = if (isFocused) 2.8.dp else 1.dp,
                                    color = if (isFocused) Ps5FocusWhite else Color(0x30FFFFFF),
                                    shape = RoundedCornerShape(percent = 30)
                                )
                        ) {
                            Ps5AppCoverVisual(
                                app = app,
                                iconFraction = 1f,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (app.isPinned) {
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
                            if (app.effectiveTab == Ps5Tab.GAMES) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Ps5ElectricBlue.copy(alpha = 0.85f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "GAME",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Ps5FocusWhite
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isFocused) Ps5FocusWhite else Ps5TextSecondary,
                            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bottom DualSense Prompts Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val selectedApp = apps.getOrNull(selectedIndex)
            if (selectedApp != null) {
                PsButtonPrompt(
                    button = PsFaceButton.CROSS,
                    label = selectedApp.actionLabel,
                    colored = coloredPrompts,
                    onClick = { onLaunchApp(selectedApp.packageName) }
                )
                PsButtonPrompt(
                    button = PsFaceButton.SQUARE,
                    label = "Options",
                    colored = coloredPrompts,
                    onClick = { onOpenOptions(selectedApp.packageName) }
                )
            }
            PsButtonPrompt(
                button = PsFaceButton.CIRCLE,
                label = "Back",
                colored = coloredPrompts,
                onClick = onDismiss
            )
        }
    }
}
