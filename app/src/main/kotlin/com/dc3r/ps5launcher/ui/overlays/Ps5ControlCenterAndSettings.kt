package com.dc3r.ps5launcher.ui.overlays

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.input.ConnectedControllerInfo
import com.dc3r.ps5launcher.model.DeviceTelemetry
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.model.LauncherSettings
import com.dc3r.ps5launcher.model.LibraryFilter
import com.dc3r.ps5launcher.ui.SystemShortcutTarget
import com.dc3r.ps5launcher.ui.components.Ps5AppCoverVisual
import com.dc3r.ps5launcher.ui.components.PsButtonPrompt
import com.dc3r.ps5launcher.ui.components.PsConsoleCrestIcon
import com.dc3r.ps5launcher.ui.components.PsFaceButton
import com.dc3r.ps5launcher.ui.theme.Ps5ElectricBlue
import com.dc3r.ps5launcher.ui.theme.Ps5FocusWhite
import com.dc3r.ps5launcher.ui.theme.Ps5GlassCard
import com.dc3r.ps5launcher.ui.theme.Ps5GlassStroke
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextMuted
import com.dc3r.ps5launcher.ui.theme.Ps5TextPrimary
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import com.dc3r.ps5launcher.ui.theme.PsCircleRed
import com.dc3r.ps5launcher.ui.theme.PsOnlineGreen
import java.util.Locale

/**
 * Authentic PS5 Control Center bottom dock overlay triggered by the PS Button.
 * Features quick-access sculpted PS5 cards + bottom console system strip.
 */
@Composable
fun Ps5ControlCenterOverlay(
    recentApps: List<LauncherApp>,
    settings: LauncherSettings,
    telemetry: DeviceTelemetry,
    controllerInfo: ConnectedControllerInfo,
    selectedCardIndex: Int,
    onJumpHome: () -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenLibrary: (LibraryFilter) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onCycleAmbientPreset: () -> Unit,
    onSystemShortcut: (SystemShortcutTarget) -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshApps: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    val maxVolume = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }
    var volumeFraction by remember(audioManager) {
        val current = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: (maxVolume / 2)
        mutableFloatStateOf(current.toFloat() / maxVolume.toFloat())
    }

    val scrimInteraction = remember { MutableInteractionSource() }
    val contentInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC030611))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onDismiss
            )
            .systemBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = contentInteraction,
                    indication = null,
                    onClick = {}
                )
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Horizontal Row of Sculpted PS5 Control Center Cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Card 0: Switcher / Home
                ControlCenterCard(
                    eyebrow = "SWITCHER",
                    title = "Quick Resume",
                    isFocused = selectedCardIndex == 0,
                    onClick = onJumpHome
                ) {
                    if (recentApps.isEmpty()) {
                        Text(
                            text = "Launch apps to see recent sessions here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ps5TextMuted
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentApps.take(4).forEach { app ->
                                Ps5AppCoverVisual(
                                    app = app,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, Color(0x45FFFFFF), RoundedCornerShape(10.dp))
                                        .clickable { onLaunchApp(app.packageName) }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap Home to jump to front of row",
                        fontSize = 11.sp,
                        color = Ps5TextSecondary
                    )
                }

                // Card 1: Collection / App Library
                ControlCenterCard(
                    eyebrow = "YOUR COLLECTION",
                    title = "App Library",
                    isFocused = selectedCardIndex == 1,
                    onClick = { onOpenLibrary(LibraryFilter.ALL) }
                ) {
                    Text(
                        text = "Browse all Games, Media, Pinned & Hidden packages.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ps5TextSecondary
                    )
                }

                // Card 2: Sound & Haptics
                ControlCenterCard(
                    eyebrow = "SOUND & HAPTICS",
                    title = "Console Audio",
                    isFocused = selectedCardIndex == 2,
                    onClick = { onToggleSound(!settings.soundEnabled) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = "Media Volume",
                            tint = Ps5FocusWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Slider(
                            value = volumeFraction,
                            onValueChange = { next ->
                                volumeFraction = next
                                val targetVol = (next * maxVolume).toInt().coerceIn(0, maxVolume)
                                runCatching {
                                    audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Ps5FocusWhite,
                                activeTrackColor = Ps5GlowCyan,
                                inactiveTrackColor = Color(0x33FFFFFF)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MiniToggleChip(
                            label = if (settings.soundEnabled) "UI SFX On" else "UI SFX Off",
                            active = settings.soundEnabled,
                            onClick = { onToggleSound(!settings.soundEnabled) }
                        )
                        MiniToggleChip(
                            label = if (settings.hapticsEnabled) "Haptics On" else "Haptics Off",
                            active = settings.hapticsEnabled,
                            onClick = { onToggleHaptics(!settings.hapticsEnabled) }
                        )
                    }
                }

                // Card 3: Network, Bluetooth & DualSense
                ControlCenterCard(
                    eyebrow = "ACCESSORIES & NETWORK",
                    title = if (controllerInfo.isConnected) controllerInfo.name else "Wireless & Display",
                    isFocused = selectedCardIndex == 3,
                    onClick = { onSystemShortcut(SystemShortcutTarget.BLUETOOTH) }
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniIconAction(
                            icon = Icons.Outlined.Wifi,
                            label = "Wi-Fi",
                            onClick = { onSystemShortcut(SystemShortcutTarget.WIFI) }
                        )
                        MiniIconAction(
                            icon = Icons.Outlined.Bluetooth,
                            label = "DualSense",
                            onClick = { onSystemShortcut(SystemShortcutTarget.BLUETOOTH) }
                        )
                        MiniIconAction(
                            icon = Icons.Outlined.Brightness6,
                            label = "Display",
                            onClick = { onSystemShortcut(SystemShortcutTarget.DISPLAY) }
                        )
                    }
                }

                // Card 4: Ambient Theme Aura
                ControlCenterCard(
                    eyebrow = "CONSOLE AURA",
                    title = settings.ambientPreset.displayName,
                    isFocused = selectedCardIndex == 4,
                    onClick = onCycleAmbientPreset
                ) {
                    Text(
                        text = "Tap to cycle PS5 background light aura preset.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ps5TextSecondary
                    )
                }

                // Card 5: Console Status & Launcher Settings
                ControlCenterCard(
                    eyebrow = "SYSTEM TELEMETRY",
                    title = "Battery ${telemetry.batteryPercent}%",
                    isFocused = selectedCardIndex == 5,
                    onClick = onOpenSettings
                ) {
                    LinearProgressIndicator(
                        progress = { telemetry.storageFraction },
                        color = Ps5GlowCyan,
                        trackColor = Color(0x33FFFFFF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.0f GB Free • Open PS5 Settings",
                            telemetry.storageFreeGb
                        ),
                        fontSize = 11.sp,
                        color = Ps5TextSecondary
                    )
                }
            }

            // Bottom Floating PS5 Icon Dock Strip (just like real PS5 Control Center bottom bar!)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xEE111B32))
                    .border(1.dp, Ps5GlassStroke, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockStripButton(icon = Icons.Outlined.Home, description = "Home", onClick = onJumpHome)
                DockStripButton(
                    icon = Icons.Outlined.Apps,
                    description = "App Library",
                    onClick = { onOpenLibrary(LibraryFilter.ALL) }
                )
                DockStripButton(
                    icon = Icons.Outlined.Bluetooth,
                    description = "Controllers",
                    onClick = { onSystemShortcut(SystemShortcutTarget.BLUETOOTH) }
                )
                DockStripButton(
                    icon = Icons.Outlined.Palette,
                    description = "Cycle Aura",
                    onClick = onCycleAmbientPreset
                )
                DockStripButton(
                    icon = Icons.Outlined.Refresh,
                    description = "Reload Apps",
                    onClick = onRefreshApps
                )
                DockStripButton(
                    icon = Icons.Outlined.Settings,
                    description = "Launcher Settings",
                    onClick = onOpenSettings
                )
                DockStripButton(
                    icon = Icons.Outlined.PowerSettingsNew,
                    description = "Android System Settings",
                    onClick = { onSystemShortcut(SystemShortcutTarget.SYSTEM_SETTINGS) }
                )

                // Center/End PS Button to dismiss Control Center
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Ps5ElectricBlue.copy(alpha = 0.45f))
                        .border(1.dp, Ps5GlowCyan, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    PsConsoleCrestIcon(modifier = Modifier.size(21.dp))
                }
            }
        }
    }
}

@Composable
private fun ControlCenterCard(
    eyebrow: String,
    title: String,
    isFocused: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .width(245.dp)
            .height(166.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xF2121C34))
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = if (isFocused) Ps5FocusWhite else Ps5GlassStroke,
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall,
                color = Ps5GlowCyan
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Ps5TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column {
            content()
        }
    }
}

@Composable
private fun MiniToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) Ps5ElectricBlue.copy(alpha = 0.45f) else Color(0x33FFFFFF))
            .border(
                width = 1.dp,
                color = if (active) Ps5GlowCyan else Ps5GlassStroke,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ps5FocusWhite
        )
    }
}

@Composable
private fun MiniIconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x28FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Ps5FocusWhite,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = label, fontSize = 10.sp, color = Ps5TextSecondary)
    }
}

@Composable
private fun DockStripButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0x26FFFFFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Ps5FocusWhite,
            modifier = Modifier.size(20.dp)
        )
    }
}

