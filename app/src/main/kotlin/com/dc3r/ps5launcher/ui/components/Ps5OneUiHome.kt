package com.dc3r.ps5launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.input.ConnectedControllerInfo
import com.dc3r.ps5launcher.model.DeviceTelemetry
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.model.LibraryFilter
import com.dc3r.ps5launcher.ui.LauncherUiState
import com.dc3r.ps5launcher.ui.theme.Ps5AmberFlare
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassStroke
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextMuted
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import com.dc3r.ps5launcher.ui.theme.PsOnlineGreen
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val OneUiSquircleShape = RoundedCornerShape(percent = 30)

/**
 * One UI × PlayStation 5 Hybrid Home Screen:
 * - Frosted One UI Brief card + PS5 Blue & Quick-Resume Pill Widgets
 * - Clean 4-column One UI squircle app grids across Home, Games & Media pages
 * - One UI page dots (⌂ • •) + 4-app Favorites Bottom Dock
 * - Powered by PS5 glow rings, ambient aura, console SFX, haptics & Control Center
 */
@Composable
fun Ps5OneUiHomeContent(
    uiState: LauncherUiState,
    isLandscape: Boolean,
    onSelectPage: (Int) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenOptions: (String) -> Unit,
    onOpenLibrary: (LibraryFilter) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onPromptDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(
        initialPage = uiState.activeHomePage.coerceIn(0, 2),
        pageCount = { 3 }
    )
    val coroutineScope = rememberCoroutineScope()

    // Sync external page selection (top bar taps or L1/R1 controller) -> Pager
    LaunchedEffect(uiState.activeHomePage) {
        val target = uiState.activeHomePage.coerceIn(0, 2)
        if (pagerState.currentPage != target) {
            pagerState.animateScrollToPage(target)
        }
    }

    // Sync user swipe on Pager -> ViewModel
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (settled != uiState.activeHomePage) {
                    onSelectPage(settled)
                }
            }
    }

    val infinite = rememberInfiniteTransition(label = "oneUiPs5Glow")
    val ringAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "oneUiRingAngle"
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Sleek PS5 Console Header Bar
        OneUiPs5TopHeader(
            activePage = pagerState.currentPage,
            controllerInfo = uiState.controllerInfo,
            hasUpdateAvailable = uiState.updateState.hasUpdateAvailable,
            isLandscape = isLandscape,
            onSelectPage = { page ->
                coroutineScope.launch { pagerState.animateScrollToPage(page) }
                onSelectPage(page)
            },
            onOpenSearch = onOpenSearch,
            onOpenSettings = onOpenSettings,
            onOpenControlCenter = onOpenControlCenter
        )

        // Swipeable One UI Pages: 0 = Home, 1 = Games, 2 = Media & Apps
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> OneUiHomeMainPage(
                    uiState = uiState,
                    isLandscape = isLandscape,
                    ringAngle = ringAngle,
                    onLaunchApp = onLaunchApp,
                    onOpenOptions = onOpenOptions,
                    onOpenLibrary = onOpenLibrary,
                    onOpenControlCenter = onOpenControlCenter,
                    onPromptDefaultLauncher = onPromptDefaultLauncher
                )

                1 -> OneUiCategoryGridPage(
                    title = "Games",
                    subtitle = "${uiState.gamesApps.size} installed titles • Long-press any app to customize",
                    apps = uiState.gamesApps,
                    selectedIndex = if (uiState.controllerInfo.isConnected && uiState.activeHomePage == 1) {
                        uiState.oneUiSelectedIndex
                    } else {
                        -1
                    },
                    columns = if (isLandscape) 6 else 4,
                    ringAngle = ringAngle,
                    emptyHint = "No games detected yet. Long-press any app and choose \"Move to Games\" to organize it here.",
                    onLaunchApp = onLaunchApp,
                    onOpenOptions = onOpenOptions,
                    onOpenAllLibrary = { onOpenLibrary(LibraryFilter.GAMES) }
                )

                else -> OneUiCategoryGridPage(
                    title = "Media & Apps",
                    subtitle = "${uiState.mediaApps.size} installed apps • Swipe up for full Library",
                    apps = uiState.mediaApps,
                    selectedIndex = if (uiState.controllerInfo.isConnected && uiState.activeHomePage == 2) {
                        uiState.oneUiSelectedIndex
                    } else {
                        -1
                    },
                    columns = if (isLandscape) 6 else 4,
                    ringAngle = ringAngle,
                    emptyHint = "All apps are currently in Games or Hidden.",
                    onLaunchApp = onLaunchApp,
                    onOpenOptions = onOpenOptions,
                    onOpenAllLibrary = { onOpenLibrary(LibraryFilter.MEDIA) }
                )
            }
        }

        // One UI Page Indicator Strip (= ⌂ • •) + PS5 Control Center Pill
        OneUiPageIndicatorRow(
            currentPage = pagerState.currentPage,
            onSelectPage = { page ->
                coroutineScope.launch { pagerState.animateScrollToPage(page) }
                onSelectPage(page)
            },
            onOpenLibrary = { onOpenLibrary(LibraryFilter.ALL) },
            onOpenControlCenter = onOpenControlCenter
        )

        // Bottom 4-Slot One UI Favorites Dock (Messages, Browser/Edge, Phone, Camera)
        OneUiBottomFavoritesDock(
            dockApps = uiState.dockApps,
            isLandscape = isLandscape,
            onLaunchApp = onLaunchApp,
            onOpenOptions = onOpenOptions
        )
    }
}

@Composable
private fun OneUiPs5TopHeader(
    activePage: Int,
    controllerInfo: ConnectedControllerInfo,
    hasUpdateAvailable: Boolean,
    isLandscape: Boolean,
    onSelectPage: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControlCenter: () -> Unit
) {
    val pages = listOf("Home", "Games", "Media")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isLandscape) 28.dp else 18.dp,
                vertical = if (isLandscape) 6.dp else 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 14.dp else 10.dp)
        ) {
            if (controllerInfo.isConnected || isLandscape) {
                PsShoulderBadge(
                    label = "L1",
                    onClick = { onSelectPage((activePage - 1 + 3) % 3) }
                )
            }

            pages.forEachIndexed { idx, label ->
                val selected = activePage == idx
                val textColor by animateColorAsState(
                    targetValue = if (selected) Ps5FocusWhite else Ps5TextMuted,
                    label = "oneUiTabColor"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectPage(idx) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = if (isLandscape) 18.sp else 16.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor
                    )
                }
            }

            if (controllerInfo.isConnected || isLandscape) {
                PsShoulderBadge(
                    label = "R1",
                    onClick = { onSelectPage((activePage + 1) % 3) }
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (controllerInfo.isConnected) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x66162440))
                        .border(1.dp, Ps5GlowCyan.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = controllerInfo.name,
                        tint = Ps5GlowCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HeaderCircleButton(
                icon = Icons.Outlined.Search,
                contentDescription = "Search apps",
                onClick = onOpenSearch
            )

            HeaderCircleButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Launcher settings",
                showBadge = hasUpdateAvailable,
                onClick = onOpenSettings
            )

            // PS5 Online Profile Dot -> Control Center
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0x991C2A48))
                    .border(1.dp, Color(0x45FFFFFF), CircleShape)
                    .clickable(onClick = onOpenControlCenter),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "PS5 Control Center",
                    tint = Ps5FocusWhite,
                    modifier = Modifier.size(17.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PsOnlineGreen)
                        .border(1.5.dp, Color(0xFF070C1A), CircleShape)
                )
            }
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    showBadge: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color(0x40141E36))
            .border(
                width = if (showBadge) 1.2.dp else 1.dp,
                color = if (showBadge) Ps5GlowCyan else Color(0x2AFFFFFF),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Ps5FocusWhite,
            modifier = Modifier.size(17.dp)
        )
        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Ps5GlowCyan)
            )
        }
    }
}

@Composable
private fun OneUiHomeMainPage(
    uiState: LauncherUiState,
    isLandscape: Boolean,
    ringAngle: Float,
    onLaunchApp: (String) -> Unit,
    onOpenOptions: (String) -> Unit,
    onOpenLibrary: (LibraryFilter) -> Unit,
    onOpenControlCenter: () -> Unit,
    onPromptDefaultLauncher: () -> Unit
) {
    val homeApps = uiState.homeGridApps
    val showControllerFocus = uiState.controllerInfo.isConnected && uiState.activeHomePage == 0

    if (isLandscape) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Ps5OneUiBriefCard(
                    telemetry = uiState.telemetry,
                    gamesCount = uiState.gamesCount,
                    mediaCount = uiState.mediaCount,
                    onClick = {
                        if (!uiState.telemetry.isDefaultLauncher) {
                            onPromptDefaultLauncher()
                        } else {
                            onOpenControlCenter()
                        }
                    }
                )
                OneUiPs5PillWidgetsRow(
                    telemetry = uiState.telemetry,
                    controllerInfo = uiState.controllerInfo,
                    quickResumeApp = uiState.quickResumeApp,
                    onOpenControlCenter = onOpenControlCenter,
                    onQuickResume = { app ->
                        if (app != null) onLaunchApp(app.packageName) else onOpenLibrary(LibraryFilter.ALL)
                    }
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight(),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(
                    items = homeApps,
                    key = { _, app -> app.packageName }
                ) { idx, app ->
                    OneUiPs5AppGridItem(
                        app = app,
                        isFocused = showControllerFocus && idx == uiState.oneUiSelectedIndex,
                        ringAngle = ringAngle,
                        iconSize = 56.dp,
                        onClick = { onLaunchApp(app.packageName) },
                        onLongClick = { onOpenOptions(app.packageName) }
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Spacer(modifier = Modifier.weight(1f, fill = true))

            // 1. One UI Frosted Glass "Evening / Session Brief" Card (PS5 Edition)
            Ps5OneUiBriefCard(
                telemetry = uiState.telemetry,
                gamesCount = uiState.gamesCount,
                mediaCount = uiState.mediaCount,
                onClick = {
                    if (!uiState.telemetry.isDefaultLauncher) {
                        onPromptDefaultLauncher()
                    } else {
                        onOpenControlCenter()
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2. One UI Dual Frosted Pill Widgets (PS5 Blue Status Pill + Glowing Quick Play Pill)
            OneUiPs5PillWidgetsRow(
                telemetry = uiState.telemetry,
                controllerInfo = uiState.controllerInfo,
                quickResumeApp = uiState.quickResumeApp,
                onOpenControlCenter = onOpenControlCenter,
                onQuickResume = { app ->
                    if (app != null) onLaunchApp(app.packageName) else onOpenLibrary(LibraryFilter.ALL)
                }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Clean 4-Column One UI Squircle App Grid (2+ rows)
            val rows = remember(homeApps) { homeApps.chunked(4) }
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rows.forEachIndexed { rowIdx, rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (col in 0 until 4) {
                            val app = rowApps.getOrNull(col)
                            val flatIndex = rowIdx * 4 + col
                            if (app != null) {
                                OneUiPs5AppGridItem(
                                    app = app,
                                    isFocused = showControllerFocus && flatIndex == uiState.oneUiSelectedIndex,
                                    ringAngle = ringAngle,
                                    iconSize = 62.dp,
                                    onClick = { onLaunchApp(app.packageName) },
                                    onLongClick = { onOpenOptions(app.packageName) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

/**
 * Frosted glass card inspired by Samsung One UI 7's "Evening brief" widget,
 * styled with PlayStation 5 midnight glass, glowing PS orb emblem, and live console brief.
 */
@Composable
private fun Ps5OneUiBriefCard(
    telemetry: DeviceTelemetry,
    gamesCount: Int,
    mediaCount: Int,
    onClick: () -> Unit
) {
    val (briefTitle, isEveningOrNight) = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour in 5..11 -> "Morning brief" to false
            hour in 12..16 -> "Afternoon brief" to false
            hour in 17..21 -> "Evening brief" to true
            else -> "Night session" to true
        }
    }

    val briefBody = if (!telemetry.isDefaultLauncher) {
        "Welcome to PS5 Launcher. Tap here to set it as your default Home screen and enjoy full console navigation."
    } else {
        val storageText = String.format(Locale.US, "%.0f GB", telemetry.storageFreeGb)
        "Ready to jump in. $gamesCount games & $mediaCount apps ready • Battery ${telemetry.batteryPercent}% • $storageText storage free."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xC81A2236),
                        Color(0xB8111728),
                        Color(0xC2172038)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(720f, 420f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x45FFFFFF),
                        Color(0x18FFFFFF),
                        Color(0x2856B4FF)
                    )
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        // Luminous PlayStation Orb Badge (echoing the top-left sunrise orb in One UI Brief)
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = if (isEveningOrNight) {
                            listOf(Ps5GlowCyan, Ps5ElectricBlue, Color(0xFF4F46E5))
                        } else {
                            listOf(Ps5AmberFlare, Ps5GlowCyan, Ps5ElectricBlue)
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            PsConsoleCrestIcon(
                modifier = Modifier.size(19.dp),
                tint = Ps5FocusWhite
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = briefTitle,
            fontSize = 23.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            color = Ps5FocusWhite
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = briefBody,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            color = Ps5TextSecondary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Dual One UI-style rounded pill widgets:
 * - Left: PlayStation Blue frosted pill -> opens PS5 Control Center (with live battery/controller)
 * - Right: Dark glass pill with glowing PS5 aura ring -> 1-tap Quick Play / Resume
 */
@Composable
private fun OneUiPs5PillWidgetsRow(
    telemetry: DeviceTelemetry,
    controllerInfo: ConnectedControllerInfo,
    quickResumeApp: LauncherApp?,
    onOpenControlCenter: () -> Unit,
    onQuickResume: (LauncherApp?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Pill: PlayStation Blue Control Center & Console Telemetry Pill
        Row(
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xDE163B7A),
                            Color(0xD80E2758)
                        )
                    )
                )
                .border(1.dp, Ps5GlowCyan.copy(alpha = 0.35f), CircleShape)
                .clickable(onClick = onOpenControlCenter)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0x33FFFFFF)),
                contentAlignment = Alignment.Center
            ) {
                PsConsoleCrestIcon(
                    modifier = Modifier.size(22.dp),
                    tint = Ps5FocusWhite
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${telemetry.batteryPercent}%",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ps5FocusWhite,
                    maxLines = 1
                )
                Text(
                    text = if (controllerInfo.isConnected) "DualSense" else "PS5 Center",
                    fontSize = 11.sp,
                    color = Color(0xFFD2E4FF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right Pill: One UI "Start / Play" Dark Glass Pill with Glowing PS5 Ring
        Row(
            modifier = Modifier
                .weight(1f)
                .height(68.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xE0131929),
                            Color(0xEC0C1222)
                        )
                    )
                )
                .border(1.dp, Ps5GlassStroke, CircleShape)
                .clickable { onQuickResume(quickResumeApp) }
                .padding(start = 18.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = quickResumeApp?.actionLabel ?: "Play",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ps5FocusWhite,
                    maxLines = 1
                )
                Text(
                    text = quickResumeApp?.label ?: "App Library",
                    fontSize = 11.sp,
                    color = Ps5TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Glowing concentric PS5 ring holding the app icon
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.sweepGradient(
                            colors = listOf(
                                Ps5GlowCyan,
                                Ps5ElectricBlue,
                                Color(0xFF7C3AED),
                                Ps5GlowCyan
                            )
                        )
                    )
                    .padding(3.dp),
                contentAlignment = Alignment.Center
            ) {
                if (quickResumeApp != null) {
                    OneUiPs5SquircleIcon(
                        app = quickResumeApp,
                        size = 46.dp,
                        shape = CircleShape
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFF0A1328)),
                        contentAlignment = Alignment.Center
                    ) {
                        Ps5LibraryGridIcon(modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiCategoryGridPage(
    title: String,
    subtitle: String,
    apps: List<LauncherApp>,
    selectedIndex: Int,
    columns: Int,
    ringAngle: Float,
    emptyHint: String,
    onLaunchApp: (String) -> Unit,
    onOpenOptions: (String) -> Unit,
    onOpenAllLibrary: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Ps5TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ps5TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x55182848))
                    .border(1.dp, Ps5GlassStroke, RoundedCornerShape(50))
                    .clickable(onClick = onOpenAllLibrary)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.labelLarge,
                    color = Ps5GlowCyan
                )
            }
        }

        if (apps.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emptyHint,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Ps5TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(
                    items = apps,
                    key = { _, app -> app.packageName }
                ) { idx, app ->
                    OneUiPs5AppGridItem(
                        app = app,
                        isFocused = idx == selectedIndex,
                        ringAngle = ringAngle,
                        iconSize = 60.dp,
                        onClick = { onLaunchApp(app.packageName) },
                        onLongClick = { onOpenOptions(app.packageName) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OneUiPs5AppGridItem(
    app: LauncherApp,
    isFocused: Boolean,
    ringAngle: Float,
    iconSize: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .shadow(
                    elevation = if (isFocused) 16.dp else 6.dp,
                    shape = OneUiSquircleShape,
                    ambientColor = if (isFocused) Ps5GlowCyan else Color.Black,
                    spotColor = if (isFocused) Ps5ElectricBlue else Color.Black
                )
                .clip(OneUiSquircleShape)
                .drawWithContent {
                    drawContent()
                    val rad = size.minDimension * 0.30f
                    if (isFocused) {
                        val cx = size.width * (0.5f + 0.5f * cos(ringAngle))
                        val cy = size.height * (0.5f + 0.5f * sin(ringAngle))
                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Ps5FocusWhite, Ps5GlowCyan, Ps5FocusWhite.copy(alpha = 0.7f)),
                                center = Offset(cx, cy),
                                radius = size.maxDimension
                            ),
                            cornerRadius = CornerRadius(rad, rad),
                            style = Stroke(width = 2.8.dp.toPx())
                        )
                    } else {
                        drawRoundRect(
                            color = Color(0x2EFFFFFF),
                            cornerRadius = CornerRadius(rad, rad),
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    }
                }
        ) {
            OneUiPs5SquircleIcon(
                app = app,
                size = iconSize,
                shape = OneUiSquircleShape
            )

            if (app.isPinned) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC060C1B)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PushPin,
                        contentDescription = "Pinned",
                        tint = Ps5GlowCyan,
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = app.label,
            fontSize = 12.sp,
            fontWeight = if (isFocused) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isFocused) Ps5FocusWhite else Ps5TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OneUiPs5SquircleIcon(
    app: LauncherApp,
    size: Dp,
    shape: androidx.compose.ui.graphics.Shape = OneUiSquircleShape
) {
    val primary = Color(app.primaryColorArgb)
    val secondary = Color(app.secondaryColorArgb)

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.75f),
                        secondary.copy(alpha = 0.95f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (app.iconBitmap != null) {
            Image(
                bitmap = app.iconBitmap,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = app.label.take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = Ps5FocusWhite,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * One UI-style page indicator strip (`Apps ⌂ • • PS`) sitting directly above the bottom dock.
 */
@Composable
private fun OneUiPageIndicatorRow(
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenControlCenter: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left micro drawer button (echoes the "=" icon on the left of One UI page dots)
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenLibrary)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Apps,
                contentDescription = "Open App Library",
                tint = Ps5TextMuted,
                modifier = Modifier.size(14.dp)
            )
        }

        // Home house indicator (Page 0)
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable { onSelectPage(0) }
                .padding(horizontal = 5.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Home,
                contentDescription = "Home page",
                tint = if (currentPage == 0) Ps5FocusWhite else Ps5TextMuted.copy(alpha = 0.65f),
                modifier = Modifier.size(if (currentPage == 0) 14.dp else 12.dp)
            )
        }

        // Games (Page 1) & Media (Page 2) dots
        for (page in 1..2) {
            val active = currentPage == page
            val dotSize by animateDpAsState(
                targetValue = if (active) 8.dp else 6.dp,
                label = "pageDotSize"
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelectPage(page) }
                    .padding(horizontal = 5.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(
                            if (active) Ps5FocusWhite else Ps5TextMuted.copy(alpha = 0.55f)
                        )
                )
            }
        }

        // Subtle glowing PS Crest button to pop open PS5 Control Center
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenControlCenter)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            PsConsoleCrestIcon(
                modifier = Modifier.size(14.dp),
                tint = Ps5GlowCyan
            )
        }
    }
}

/**
 * 4-Slot Samsung One UI Bottom Favorites Dock (large squircle icons, zero text labels)
 * with subtle PS5 edge polish. Long-press any icon to swap or customize.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OneUiBottomFavoritesDock(
    dockApps: List<LauncherApp>,
    isLandscape: Boolean,
    onLaunchApp: (String) -> Unit,
    onOpenOptions: (String) -> Unit
) {
    val iconSize = if (isLandscape) 52.dp else 62.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isLandscape) 72.dp else 22.dp,
                vertical = if (isLandscape) 6.dp else 12.dp
            ),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        dockApps.take(4).forEach { app ->
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .shadow(
                        elevation = 10.dp,
                        shape = OneUiSquircleShape,
                        ambientColor = Color(app.primaryColorArgb),
                        spotColor = Color.Black
                    )
                    .clip(OneUiSquircleShape)
                    .border(1.dp, Color(0x36FFFFFF), OneUiSquircleShape)
                    .combinedClickable(
                        onClick = { onLaunchApp(app.packageName) },
                        onLongClick = { onOpenOptions(app.packageName) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                OneUiPs5SquircleIcon(
                    app = app,
                    size = iconSize,
                    shape = OneUiSquircleShape
                )
            }
        }
    }
}
