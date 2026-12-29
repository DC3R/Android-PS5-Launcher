package com.dc3r.ps5launcher.ui.components

import android.text.format.DateFormat
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Wifi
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

/**
 * Clean minimal PS5 top bar matching frame 00:04 of the reference video:
 * [PS Crest]   Games   Media   Apps   Settings             [Wi-Fi] [Battery] [10:00 AM]
 */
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
                horizontal = if (isCompactPortrait) 16.dp else 28.dp,
                vertical = if (isCompactPortrait) 10.dp else 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Glowing PS Crest (Control Center) + Games | Media | Apps | Settings
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 10.dp else 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompactPortrait) 34.dp else 38.dp)
                    .clip(CircleShape)
                    .background(Color(0x5512264D))
                    .border(1.dp, Ps5GlowCyan.copy(alpha = 0.55f), CircleShape)
                    .clickable(onClick = onOpenControlCenter),
                contentAlignment = Alignment.Center
            ) {
                PsConsoleCrestIcon(
                    modifier = Modifier.size(if (isCompactPortrait) 19.dp else 22.dp),
                    tint = Ps5FocusWhite
                )
            }

            Ps5Tab.entries.forEachIndexed { index, tab ->
                Ps5NavTabItem(
                    title = tab.title,
                    isSelected = activeTab == tab,
                    isControllerFocused = focusZone == HomeFocusZone.TOP_BAR && topBarFocusIndex == index,
                    isCompact = isCompactPortrait,
                    showUpdateDot = false,
                    onClick = { onSelectTab(tab) }
                )
            }

            Ps5NavTabItem(
                title = "Settings",
                isSelected = false,
                isControllerFocused = focusZone == HomeFocusZone.TOP_BAR && topBarFocusIndex == 3,
                isCompact = isCompactPortrait,
                showUpdateDot = hasUpdateAvailable,
                onClick = onOpenSettings
            )
        }

        // Right: Minimal console telemetry (Controller, Wi-Fi, Battery, Clock)
        if (!isCompactPortrait) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (controllerInfo.isConnected) {
                    Icon(
                        imageVector = Icons.Outlined.SportsEsports,
                        contentDescription = controllerInfo.name,
                        tint = Ps5GlowCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = "Network",
                    tint = Ps5TextSecondary,
                    modifier = Modifier.size(17.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = if (telemetry.isCharging) {
                            Icons.Outlined.BatteryChargingFull
                        } else {
                            Icons.Outlined.BatteryStd
                        },
                        contentDescription = "Battery",
                        tint = if (telemetry.isCharging) PsOnlineGreen else Ps5TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "${telemetry.batteryPercent}%",
                        fontSize = 13.sp,
                        color = Ps5TextSecondary
                    )
                }

                Text(
                    text = formattedClock,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.4.sp,
                    color = Ps5TextPrimary
                )
            }
        }
    }
}

@Composable
private fun Ps5NavTabItem(
    title: String,
    isSelected: Boolean,
    isControllerFocused: Boolean,
    isCompact: Boolean,
    showUpdateDot: Boolean,
    onClick: () -> Unit
) {
    val textColor by animateColorAsState(
        targetValue = if (isSelected || isControllerFocused) Ps5FocusWhite else Ps5TextMuted,
        label = "ps5TabTextColor"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (isControllerFocused) {
                    Modifier.border(1.2.dp, Ps5GlowCyan, RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (isCompact) 4.dp else 6.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                fontSize = if (isCompact) 15.sp else 17.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor,
                letterSpacing = 0.2.sp
            )
            if (showUpdateDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Ps5GlowCyan)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .width(if (isSelected) 32.dp else 0.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(if (isSelected) Ps5FocusWhite else Color.Transparent)
        )
    }
}

private fun formatCurrentTime(context: android.content.Context): String {
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    return DateFormat.format(pattern, Date()).toString()
}
