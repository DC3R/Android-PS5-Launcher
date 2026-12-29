package com.dc3r.ps5launcher.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.input.ConnectedControllerInfo
import com.dc3r.ps5launcher.model.DeviceTelemetry
import com.dc3r.ps5launcher.model.Ps5Tab
import com.dc3r.ps5launcher.ui.HomeFocusZone
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextMuted
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import com.dc3r.ps5launcher.ui.theme.PsOnlineGreen
import kotlinx.coroutines.delay
import java.util.Date

@Composable
fun Ps5TopBar(
    activeTab: Ps5Tab,
    focusZone: HomeFocusZone,
    topBarFocusIndex: Int,
    telemetry: DeviceTelemetry,
    controllerInfo: ConnectedControllerInfo,
    hasUpdateAvailable: Boolean = false,
    isCompactPortrait: Boolean,
    onSelectTab: (Ps5Tab) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControlCenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var formattedClock by remember { mutableStateOf(formatCurrentTime(context)) }

    LaunchedEffect(context) {
        while (true) {
            formattedClock = formatCurrentTime(context)
            delay(15_000L)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (isCompactPortrait) 18.dp else 32.dp,
                vertical = if (isCompactPortrait) 8.dp else 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: L1 / Games | Media / R1 PS5 Tab Switcher
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 12.dp else 18.dp)
        ) {
            if (!isCompactPortrait || controllerInfo.isConnected) {
                PsShoulderBadge(
                    label = "L1",
                    onClick = { onSelectTab(Ps5Tab.GAMES) }
                )
            }

            Ps5TabLabel(
                title = Ps5Tab.GAMES.title,
                isSelected = activeTab == Ps5Tab.GAMES,
                isControllerFocused = focusZone == HomeFocusZone.TOP_BAR && topBarFocusIndex == 0,
                isCompact = isCompactPortrait,
                onClick = { onSelectTab(Ps5Tab.GAMES) }
            )

            Ps5TabLabel(
                title = Ps5Tab.MEDIA.title,
                isSelected = activeTab == Ps5Tab.MEDIA,
                isControllerFocused = focusZone == HomeFocusZone.TOP_BAR && topBarFocusIndex == 1,
                isCompact = isCompactPortrait,
                onClick = { onSelectTab(Ps5Tab.MEDIA) }
            )

            if (!isCompactPortrait || controllerInfo.isConnected) {
                PsShoulderBadge(
                    label = "R1",
                    onClick = { onSelectTab(Ps5Tab.MEDIA) }
                )
            }
        }

        // Right: Search, Settings, Gamepad badge, Profile Online Avatar & Clock
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 8.dp else 14.dp)
        ) {
            if (controllerInfo.isConnected && !isCompactPortrait) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x66162440))
                        .border(1.dp, Ps5GlowCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = controllerInfo.name,
                        tint = Ps5GlowCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (controllerInfo.isPlayStationController) "DualSense" else "Controller",
                        style = MaterialTheme.typography.labelSmall,
                        color = Ps5TextPrimary
                    )
                }
            }

            TopBarIconButton(
                icon = Icons.Outlined.Search,
                contentDescription = "Search apps",
                isFocused = focusZone == HomeFocusZone.TOP_BAR && topBarFocusIndex == 2,
                onClick = onOpenSearch
            )

            TopBarIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Launcher settings",
                isFocused = focusZone == HomeFocusZone.TOP_BAR && topBarFocusIndex == 3,
                showBadge = hasUpdateAvailable,
                onClick = onOpenSettings
            )

            // PS5 Profile Avatar with Online Status Dot -> opens Control Center
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0x991C2A48))
                    .border(1.dp, Color(0x40FFFFFF), CircleShape)
                    .clickable(onClick = onOpenControlCenter),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = "Profile & Control Center",
                    tint = Ps5FocusWhite,
                    modifier = Modifier.size(19.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(PsOnlineGreen)
                        .border(1.5.dp, Color(0xFF070C1A), CircleShape)
                )
            }

            if (!isCompactPortrait) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (telemetry.isCharging) {
                            Icons.Outlined.BatteryChargingFull
                        } else {
                            Icons.Outlined.BatteryStd
                        },
                        contentDescription = "Battery",
                        tint = if (telemetry.isCharging) PsOnlineGreen else Ps5TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ps5TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            Text(
                text = formattedClock,
                fontSize = if (isCompactPortrait) 15.sp else 17.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 0.5.sp,
                color = Ps5TextPrimary
            )
        }
    }
}

@Composable
private fun Ps5TabLabel(
    title: String,
    isSelected: Boolean,
    isControllerFocused: Boolean,
    isCompact: Boolean,
    onClick: () -> Unit
) {
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Ps5FocusWhite else Ps5TextMuted,
        label = "tabTextColor"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .then(
                if (isControllerFocused) {
                    Modifier.border(1.5.dp, Ps5FocusWhite, RoundedCornerShape(50))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (isCompact) 8.dp else 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = title,
            fontSize = if (isCompact) 18.sp else 21.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            letterSpacing = 0.2.sp
        )
    }
}

@Composable
private fun TopBarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    isFocused: Boolean,
    showBadge: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (isFocused) Color(0x44FFFFFF) else Color(0x33141E36))
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = when {
                    isFocused -> Ps5FocusWhite
                    showBadge -> Ps5GlowCyan
                    else -> Color(0x28FFFFFF)
                },
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Ps5FocusWhite,
            modifier = Modifier.size(18.dp)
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

private fun formatCurrentTime(context: android.content.Context): String {
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    return DateFormat.format(pattern, Date()).toString()
}
