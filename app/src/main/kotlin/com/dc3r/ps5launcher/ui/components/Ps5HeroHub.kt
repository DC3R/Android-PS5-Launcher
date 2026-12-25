package com.dc3r.ps5launcher.ui.components

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.model.DeviceTelemetry
import com.dc3r.ps5launcher.model.HomeCarouselItem
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.ui.HomeFocusZone
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassCard
import com.dc3r.ps5launcher.ui.theme.Ps5GlassStroke
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextMuted
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import com.dc3r.ps5launcher.ui.theme.Ps5VoidBlack
import java.util.Locale

/**
 * Adaptive Portrait & Landscape PS5 Hero Game/App Showcase Hub, Activity Cards,
 * and Bottom Floating PS Control Center Dock with PlayStation button prompts.
 */
@Composable
fun Ps5HeroHubAndDock(
    focusedItem: HomeCarouselItem?,
    recentApps: List<LauncherApp>,
    telemetry: DeviceTelemetry,
    focusZone: HomeFocusZone,
    heroActionFocusIndex: Int,
    coloredPrompts: Boolean,
    isLandscape: Boolean,
    onPrimaryAction: () -> Unit,
    onOpenOptions: (String) -> Unit,
    onPickCustomArt: () -> Unit,
    onLaunchRecent: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onPromptDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.weight(1f))

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HeroTitleAndActions(
                    focusedItem = focusedItem,
                    focusZone = focusZone,
                    heroActionFocusIndex = heroActionFocusIndex,
                    isLandscape = true,
                    onPrimaryAction = onPrimaryAction,
                    onOpenOptions = onOpenOptions,
                    onPickCustomArt = onPickCustomArt,
                    modifier = Modifier.weight(1.1f)
                )

                Spacer(modifier = Modifier.width(24.dp))

                Ps5ActivityCardsRow(
                    focusedApp = (focusedItem as? HomeCarouselItem.AppTile)?.app,
                    recentApps = recentApps,
                    telemetry = telemetry,
                    isLandscape = true,
                    onLaunchRecent = onLaunchRecent,
                    onPickCustomArt = onPickCustomArt,
                    onOpenLibrary = onOpenLibrary,
                    onPromptDefaultLauncher = onPromptDefaultLauncher,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                HeroTitleAndActions(
                    focusedItem = focusedItem,
                    focusZone = focusZone,
                    heroActionFocusIndex = heroActionFocusIndex,
                    isLandscape = false,
                    onPrimaryAction = onPrimaryAction,
                    onOpenOptions = onOpenOptions,
                    onPickCustomArt = onPickCustomArt,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                Ps5ActivityCardsRow(
                    focusedApp = (focusedItem as? HomeCarouselItem.AppTile)?.app,
                    recentApps = recentApps,
                    telemetry = telemetry,
                    isLandscape = false,
                    onLaunchRecent = onLaunchRecent,
                    onPickCustomArt = onPickCustomArt,
                    onOpenLibrary = onOpenLibrary,
                    onPromptDefaultLauncher = onPromptDefaultLauncher
                )
            }
        }

        Spacer(modifier = Modifier.height(if (isLandscape) 12.dp else 16.dp))

        Ps5BottomConsoleDock(
            focusedApp = (focusedItem as? HomeCarouselItem.AppTile)?.app,
            coloredPrompts = coloredPrompts,
            isLandscape = isLandscape,
            onPrimaryAction = onPrimaryAction,
            onOpenOptions = onOpenOptions,
            onOpenSearch = onOpenSearch,
            onOpenControlCenter = onOpenControlCenter
        )
    }
}

@Composable
private fun HeroTitleAndActions(
    focusedItem: HomeCarouselItem?,
    focusZone: HomeFocusZone,
    heroActionFocusIndex: Int,
    isLandscape: Boolean,
    onPrimaryAction: () -> Unit,
    onOpenOptions: (String) -> Unit,
    onPickCustomArt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHeroFocused = focusZone == HomeFocusZone.HERO_ACTIONS

    Column(modifier = modifier) {
        when (focusedItem) {
            is HomeCarouselItem.AppTile -> {
                val app = focusedItem.app
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x40FFFFFF))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = app.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Ps5FocusWhite
                        )
                    }
                    if (app.isPinned) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Ps5ElectricBlue.copy(alpha = 0.45f))
                                .border(1.dp, Ps5GlowCyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "PINNED",
                                style = MaterialTheme.typography.labelSmall,
                                color = Ps5FocusWhite
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = app.label,
                    style = if (isLandscape) {
                        MaterialTheme.typography.displayMedium
                    } else {
                        MaterialTheme.typography.displaySmall
                    },
                    color = Ps5TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = buildUsageSubtitle(app),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ps5TextSecondary
                )

                Spacer(modifier = Modifier.height(if (isLandscape) 16.dp else 18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Iconic PS5 Glowing "Play" / "Launch" Pill Button
                    val playFocused = isHeroFocused && heroActionFocusIndex == 0
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .widthIn(min = if (isLandscape) 168.dp else 160.dp)
                            .shadow(
                                elevation = if (playFocused) 18.dp else 8.dp,
                                shape = RoundedCornerShape(50),
                                ambientColor = Ps5GlowCyan,
                                spotColor = Ps5ElectricBlue
                            )
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (playFocused) {
                                    Brush.horizontalGradient(listOf(Ps5FocusWhite, Color(0xFFDCEBFF)))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0xEEFFFFFF), Color(0xCCDAE6FA)))
                                }
                            )
                            .then(
                                if (playFocused) {
                                    Modifier.border(2.dp, Ps5GlowCyan, RoundedCornerShape(50))
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(onClick = onPrimaryAction)
                            .padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.actionLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Ps5VoidBlack
                        )
                    }

                    // Circular PS5 "•••" Options Button
                    val optionsFocused = isHeroFocused && heroActionFocusIndex == 1
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA19243E))
                            .border(
                                width = if (optionsFocused) 2.dp else 1.dp,
                                color = if (optionsFocused) Ps5FocusWhite else Ps5GlassStroke,
                                shape = CircleShape
                            )
                            .clickable { onOpenOptions(app.packageName) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = "App options",
                            tint = Ps5FocusWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Custom Hero Art Quick Button
                    val artFocused = isHeroFocused && heroActionFocusIndex == 2
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xAA19243E))
                            .border(
                                width = if (artFocused) 2.dp else 1.dp,
                                color = if (artFocused) Ps5FocusWhite else Ps5GlassStroke,
                                shape = CircleShape
                            )
                            .clickable(onClick = onPickCustomArt),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Wallpaper,
                            contentDescription = "Set custom hero background",
                            tint = if (app.customBackdropUri != null) Ps5GlowCyan else Ps5FocusWhite,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            is HomeCarouselItem.LibraryTile -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x40FFFFFF))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "YOUR COLLECTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ps5FocusWhite
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "App Library",
                    style = if (isLandscape) {
                        MaterialTheme.typography.displayMedium
                    } else {
                        MaterialTheme.typography.displaySmall
                    },
                    color = Ps5TextPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${focusedItem.totalInstalledApps} installed apps • Browse Games, Media, Pinned & Hidden",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ps5TextSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Ps5FocusWhite)
                        .clickable(onClick = onPrimaryAction)
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Open Library",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Ps5VoidBlack
                    )
                }
            }

            null -> Unit
        }
    }
}

@Composable
private fun Ps5ActivityCardsRow(
    focusedApp: LauncherApp?,
    recentApps: List<LauncherApp>,
    telemetry: DeviceTelemetry,
    isLandscape: Boolean,
    onLaunchRecent: (String) -> Unit,
    onPickCustomArt: () -> Unit,
    onOpenLibrary: () -> Unit,
    onPromptDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollMod = if (isLandscape) {
        modifier
    } else {
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    }

    Row(
        modifier = scrollMod,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Card 1: Quick Resume / Recent Switcher OR Default Home Setup Card
        if (!telemetry.isDefaultLauncher) {
            Ps5ActivityGlassCard(
                eyebrow = "CONSOLE SETUP",
                title = "Set as Default Home",
                subtitle = "Press Home anytime for your PS5 screen",
                onClick = onPromptDefaultLauncher,
                modifier = if (isLandscape) Modifier.weight(1f) else Modifier.width(225.dp),
                trailingContent = {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Ps5ElectricBlue.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = null,
                            tint = Ps5GlowCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            )
        } else if (recentApps.isNotEmpty()) {
            val switcherApps = recentApps.filter { it.packageName != focusedApp?.packageName }.take(3)
                .ifEmpty { recentApps.take(3) }
            Column(
                modifier = (if (isLandscape) Modifier.weight(1f) else Modifier.width(235.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Ps5GlassCard)
                    .border(1.dp, Ps5GlassStroke, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "QUICK SWITCHER",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ps5GlowCyan
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    switcherApps.forEach { recent ->
                        Ps5AppCoverVisual(
                            app = recent,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(11.dp))
                                .clickable { onLaunchRecent(recent.packageName) }
                        )
                    }
                }
                Text(
                    text = "Tap to resume recent apps",
                    fontSize = 11.sp,
                    color = Ps5TextMuted
                )
            }
        } else {
            Ps5ActivityGlassCard(
                eyebrow = "COLLECTION",
                title = "Explore All Apps",
                subtitle = "Pin favorites or organize Games & Media",
                onClick = onOpenLibrary,
                modifier = if (isLandscape) Modifier.weight(1f) else Modifier.width(225.dp)
            )
        }

        // Card 2: Console Storage & Memory Telemetry (styled like PS5 Console Storage card)
        Column(
            modifier = (if (isLandscape) Modifier.weight(1f) else Modifier.width(230.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Ps5GlassCard)
                .border(1.dp, Ps5GlassStroke, RoundedCornerShape(18.dp))
                .then(
                    if (focusedApp != null) Modifier.clickable(onClick = onPickCustomArt) else Modifier
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CONSOLE STORAGE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ps5TextSecondary
                )
                Text(
                    text = String.format(Locale.US, "%.0f GB Free", telemetry.storageFreeGb),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ps5FocusWhite
                )
            }
            LinearProgressIndicator(
                progress = { telemetry.storageFraction },
                color = Ps5GlowCyan,
                trackColor = Color(0x33FFFFFF),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )
            Text(
                text = String.format(
                    Locale.US,
                    "RAM %.1f / %.1f GB • Battery %d%%",
                    telemetry.ramUsedGb,
                    telemetry.ramTotalGb,
                    telemetry.batteryPercent
                ),
                fontSize = 11.sp,
                color = Ps5TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun Ps5ActivityGlassCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Ps5GlassCard)
            .border(1.dp, Ps5GlassStroke, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall,
                color = Ps5GlowCyan
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Ps5TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = Ps5TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}

@Composable
private fun Ps5BottomConsoleDock(
    focusedApp: LauncherApp?,
    coloredPrompts: Boolean,
    isLandscape: Boolean,
    onPrimaryAction: () -> Unit,
    onOpenOptions: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenControlCenter: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isLandscape) 32.dp else 16.dp,
                vertical = if (isLandscape) 6.dp else 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Floating Glowing PS Button Control Center Pill
        Row(
            modifier = Modifier
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = Ps5ElectricBlue,
                    spotColor = Ps5GlowCyan
                )
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xE6101B34), Color(0xD817284B))
                    )
                )
                .border(1.dp, Ps5GlowCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
                .clickable(onClick = onOpenControlCenter)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PsConsoleCrestIcon(modifier = Modifier.size(20.dp))
            Text(
                text = if (isLandscape) "Control Center" else "PS Menu",
                style = MaterialTheme.typography.labelLarge,
                color = Ps5FocusWhite
            )
        }

        // Right: PlayStation DualSense Button Prompts
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 2.dp)
        ) {
            PsButtonPrompt(
                button = PsFaceButton.CROSS,
                label = focusedApp?.actionLabel ?: "Open",
                colored = coloredPrompts,
                onClick = onPrimaryAction
            )
            if (focusedApp != null) {
                PsButtonPrompt(
                    button = PsFaceButton.SQUARE,
                    label = "Options",
                    colored = coloredPrompts,
                    onClick = { onOpenOptions(focusedApp.packageName) }
                )
            }
            PsButtonPrompt(
                button = PsFaceButton.TRIANGLE,
                label = "Search",
                colored = coloredPrompts,
                onClick = onOpenSearch
            )
        }
    }
}

private fun buildUsageSubtitle(app: LauncherApp): String {
    val lastPlayedPart = if (app.lastLaunchedMillis > 0L) {
        val rel = DateUtils.getRelativeTimeSpanString(
            app.lastLaunchedMillis,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        )
        "Last opened $rel"
    } else {
        "Ready to ${app.actionLabel.lowercase()}"
    }

    val countPart = when (app.launchCount) {
        0 -> "v${app.versionName}"
        1 -> "1 session"
        else -> "${app.launchCount} sessions"
    }
    return "$lastPlayedPart  •  $countPart"
}
