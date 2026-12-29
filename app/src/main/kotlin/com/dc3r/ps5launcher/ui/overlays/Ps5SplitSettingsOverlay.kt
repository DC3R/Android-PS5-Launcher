package com.dc3r.ps5launcher.ui.overlays

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dc3r.ps5launcher.model.AmbientPreset
import com.dc3r.ps5launcher.model.DeviceTelemetry
import com.dc3r.ps5launcher.model.LauncherSettings
import com.dc3r.ps5launcher.model.OrientationMode
import com.dc3r.ps5launcher.model.UpdateStatus
import com.dc3r.ps5launcher.model.UpdateUiState
import com.dc3r.ps5launcher.ui.SystemShortcutTarget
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

private enum class SettingsCategory(
    val label: String,
    val icon: ImageVector
) {
    NETWORK("Network & Internet", Icons.Outlined.Wifi),
    DISPLAY_SOUND("Display & Sound", Icons.AutoMirrored.Outlined.VolumeUp),
    THEMES("Themes & Customization", Icons.Outlined.Palette),
    APPS("Apps & Notifications", Icons.Outlined.Apps),
    UPDATES("App Updates (GitHub)", Icons.Outlined.SystemUpdateAlt),
    STORAGE("Storage & Security", Icons.Outlined.Storage),
    SYSTEM_INFO("System Info", Icons.Outlined.Info)
}

/**
 * Exact two-column split-pane PlayStation 5 Settings screen inspired by frames 00:08–00:09
 * of the reference video: glowing blue outlined active category on the left, live console
 * details over starry blue particles on the right.
 */
@Composable
fun Ps5SettingsOverlay(
    settings: LauncherSettings,
    telemetry: DeviceTelemetry,
    updateState: UpdateUiState,
    hiddenCount: Int,
    onSetDefaultHome: () -> Unit,
    onSystemShortcut: (SystemShortcutTarget) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onAutoCheckUpdatesChanged: (Boolean) -> Unit,
    onSaveGitHubToken: (String) -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onParticlesChanged: (Boolean) -> Unit,
    onColoredPromptsChanged: (Boolean) -> Unit,
    onShowStartScreenChanged: (Boolean) -> Unit,
    onPresetSelected: (AmbientPreset) -> Unit,
    onOrientationSelected: (OrientationMode) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onReloadApps: () -> Unit,
    onResetCustomizations: () -> Unit,
    onDismiss: () -> Unit
) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp >= 640

    var selectedCategory by remember {
        mutableStateOf(
            if (updateState.hasUpdateAvailable) SettingsCategory.UPDATES else SettingsCategory.NETWORK
        )
    }
    var confirmReset by remember { mutableStateOf(false) }
    var showTokenEditor by remember { mutableStateOf(false) }
    var tokenDraft by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xF5050811),
                        Color(0xE0060D21),
                        Color(0xEA081430)
                    )
                )
            )
            .systemBarsPadding()
    ) {
        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left Sidebar Category Menu
                Column(
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight()
                        .background(Color(0xAA040812))
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsBackHeader(onDismiss = onDismiss)
                    Spacer(modifier = Modifier.height(10.dp))

                    SettingsCategory.entries.forEach { category ->
                        SettingsCategoryRow(
                            category = category,
                            isSelected = selectedCategory == category,
                            showBadge = category == SettingsCategory.UPDATES && updateState.hasUpdateAvailable,
                            onClick = { selectedCategory = category }
                        )
                    }
                }

                // Vertical Hairline Divider
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color(0x28FFFFFF))
                )

                // Right Detail Content Pane
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 28.dp, vertical = 22.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = selectedCategory.label,
                        style = MaterialTheme.typography.displaySmall,
                        color = Ps5FocusWhite
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    SettingsDetailContent(
                        category = selectedCategory,
                        settings = settings,
                        telemetry = telemetry,
                        updateState = updateState,
                        hiddenCount = hiddenCount,
                        confirmReset = confirmReset,
                        showTokenEditor = showTokenEditor,
                        tokenDraft = tokenDraft,
                        onSetDefaultHome = onSetDefaultHome,
                        onSystemShortcut = onSystemShortcut,
                        onCheckForUpdates = onCheckForUpdates,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onAutoCheckUpdatesChanged = onAutoCheckUpdatesChanged,
                        onToggleTokenEditor = { showTokenEditor = !showTokenEditor },
                        onTokenDraftChange = { tokenDraft = it },
                        onSaveGitHubToken = {
                            onSaveGitHubToken(tokenDraft)
                            tokenDraft = ""
                            showTokenEditor = false
                        },
                        onClearGitHubToken = {
                            onSaveGitHubToken("")
                            tokenDraft = ""
                            showTokenEditor = false
                        },
                        onSoundChanged = onSoundChanged,
                        onHapticsChanged = onHapticsChanged,
                        onParticlesChanged = onParticlesChanged,
                        onColoredPromptsChanged = onColoredPromptsChanged,
                        onShowStartScreenChanged = onShowStartScreenChanged,
                        onPresetSelected = onPresetSelected,
                        onOrientationSelected = onOrientationSelected,
                        onOpenHiddenApps = onOpenHiddenApps,
                        onReloadApps = onReloadApps,
                        onResetTap = {
                            if (confirmReset) {
                                confirmReset = false
                                onResetCustomizations()
                            } else {
                                confirmReset = true
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        PsButtonPrompt(
                            button = PsFaceButton.CIRCLE,
                            label = "Back",
                            colored = settings.coloredButtonPrompts,
                            onClick = onDismiss
                        )
                    }
                }
            }
        } else {
            // Portrait Adaptive PS5 Split Settings: Horizontal category chips on top + detail pane below
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                SettingsBackHeader(onDismiss = onDismiss)

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsCategory.entries.forEach { category ->
                        val active = selectedCategory == category
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) Ps5ElectricBlue.copy(alpha = 0.28f) else Color(0x55121B30)
                                )
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) Ps5GlowCyan else Color(0x28FFFFFF),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedCategory = category }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = if (active) Ps5FocusWhite else Ps5TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = category.label.substringBefore(" &").substringBefore(" ("),
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) Ps5FocusWhite else Ps5TextSecondary
                            )
                            if (category == SettingsCategory.UPDATES && updateState.hasUpdateAvailable) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Ps5GlowCyan)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = selectedCategory.label,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ps5FocusWhite
                    )
                    SettingsDetailContent(
                        category = selectedCategory,
                        settings = settings,
                        telemetry = telemetry,
                        updateState = updateState,
                        hiddenCount = hiddenCount,
                        confirmReset = confirmReset,
                        showTokenEditor = showTokenEditor,
                        tokenDraft = tokenDraft,
                        onSetDefaultHome = onSetDefaultHome,
                        onSystemShortcut = onSystemShortcut,
                        onCheckForUpdates = onCheckForUpdates,
                        onOpenUpdateDialog = onOpenUpdateDialog,
                        onAutoCheckUpdatesChanged = onAutoCheckUpdatesChanged,
                        onToggleTokenEditor = { showTokenEditor = !showTokenEditor },
                        onTokenDraftChange = { tokenDraft = it },
                        onSaveGitHubToken = {
                            onSaveGitHubToken(tokenDraft)
                            tokenDraft = ""
                            showTokenEditor = false
                        },
                        onClearGitHubToken = {
                            onSaveGitHubToken("")
                            tokenDraft = ""
                            showTokenEditor = false
                        },
                        onSoundChanged = onSoundChanged,
                        onHapticsChanged = onHapticsChanged,
                        onParticlesChanged = onParticlesChanged,
                        onColoredPromptsChanged = onColoredPromptsChanged,
                        onShowStartScreenChanged = onShowStartScreenChanged,
                        onPresetSelected = onPresetSelected,
                        onOrientationSelected = onOrientationSelected,
                        onOpenHiddenApps = onOpenHiddenApps,
                        onReloadApps = onReloadApps,
                        onResetTap = {
                            if (confirmReset) {
                                confirmReset = false
                                onResetCustomizations()
                            } else {
                                confirmReset = true
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    PsButtonPrompt(
                        button = PsFaceButton.CIRCLE,
                        label = "Back",
                        colored = settings.coloredButtonPrompts,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsBackHeader(onDismiss: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onDismiss)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = Ps5FocusWhite,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineSmall,
            color = Ps5FocusWhite
        )
    }
}

@Composable
private fun SettingsCategoryRow(
    category: SettingsCategory,
    isSelected: Boolean,
    showBadge: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isSelected) Color(0x380072CE) else Color.Transparent
            )
            .then(
                if (isSelected) {
                    Modifier.border(1.5.dp, Ps5GlowCyan, RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                tint = if (isSelected) Ps5FocusWhite else Ps5TextSecondary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = category.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) Ps5FocusWhite else Ps5TextSecondary
            )
        }
        if (isSelected) {
            PsConsoleCrestIcon(
                modifier = Modifier.size(18.dp),
                tint = Ps5GlowCyan
            )
        } else if (showBadge) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Ps5GlowCyan)
            )
        }
    }
}

@Composable
private fun SettingsDetailContent(
    category: SettingsCategory,
    settings: LauncherSettings,
    telemetry: DeviceTelemetry,
    updateState: UpdateUiState,
    hiddenCount: Int,
    confirmReset: Boolean,
    showTokenEditor: Boolean,
    tokenDraft: String,
    onSetDefaultHome: () -> Unit,
    onSystemShortcut: (SystemShortcutTarget) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onAutoCheckUpdatesChanged: (Boolean) -> Unit,
    onToggleTokenEditor: () -> Unit,
    onTokenDraftChange: (String) -> Unit,
    onSaveGitHubToken: () -> Unit,
    onClearGitHubToken: () -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onParticlesChanged: (Boolean) -> Unit,
    onColoredPromptsChanged: (Boolean) -> Unit,
    onShowStartScreenChanged: (Boolean) -> Unit,
    onPresetSelected: (AmbientPreset) -> Unit,
    onOrientationSelected: (OrientationMode) -> Unit,
    onOpenHiddenApps: () -> Unit,
    onReloadApps: () -> Unit,
    onResetTap: () -> Unit
) {
    when (category) {
        SettingsCategory.NETWORK -> {
            DetailCard {
                DetailActionRow("Wi-Fi Settings", "Manage wireless networks", onClick = { onSystemShortcut(SystemShortcutTarget.WIFI) })
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailActionRow("Bluetooth & DualSense", "Pair PlayStation controllers & audio", onClick = { onSystemShortcut(SystemShortcutTarget.BLUETOOTH) })
            }
        }

        SettingsCategory.DISPLAY_SOUND -> {
            DetailCard {
                DetailSwitchRow(
                    title = "Console UI Sound Effects",
                    subtitle = "PS5 glass navigation ticks, tab chimes & start chord",
                    checked = settings.soundEnabled,
                    onCheckedChange = onSoundChanged
                )
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailSwitchRow(
                    title = "Tactile Haptic Ticks",
                    subtitle = "Crisp micro-vibrations when scrolling & launching",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onHapticsChanged
                )
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailActionRow("Android Display Settings", "Brightness, refresh rate & dark mode", onClick = { onSystemShortcut(SystemShortcutTarget.DISPLAY) })
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailActionRow("Android Sound Settings", "Media, ring & system volume", onClick = { onSystemShortcut(SystemShortcutTarget.SOUND) })
            }
            DetailCard {
                Text("SCREEN ORIENTATION", style = MaterialTheme.typography.labelSmall, color = Ps5GlowCyan)
                OrientationMode.entries.forEach { mode ->
                    val active = settings.orientationMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Ps5ElectricBlue.copy(alpha = 0.35f) else Color.Transparent)
                            .clickable { onOrientationSelected(mode) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(mode.displayName, color = if (active) Ps5FocusWhite else Ps5TextSecondary)
                        if (active) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = Ps5GlowCyan)
                    }
                }
            }
        }

        SettingsCategory.THEMES -> {
            DetailCard {
                Text("WAVE AURA THEME", style = MaterialTheme.typography.labelSmall, color = Ps5GlowCyan)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AmbientPreset.entries.forEach { preset ->
                        val selected = settings.ambientPreset == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Ps5FocusWhite else Color(0x331B2A4A))
                                .border(1.dp, if (selected) Ps5FocusWhite else Ps5GlassStroke, RoundedCornerShape(50))
                                .clickable { onPresetSelected(preset) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color(0xFF050914) else Ps5TextSecondary
                            )
                        }
                    }
                }
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailSwitchRow(
                    title = "Starry Light Particles",
                    subtitle = "Animate twinkling PlayStation dust particles",
                    checked = settings.particleEffectsEnabled,
                    onCheckedChange = onParticlesChanged
                )
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailSwitchRow(
                    title = "Show PS5 Start Screen on Launch",
                    subtitle = "Cosmic \"Press screen to start\" unlock transition",
                    checked = settings.showStartScreenOnLaunch,
                    onCheckedChange = onShowStartScreenChanged
                )
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailSwitchRow(
                    title = "Colored PlayStation Symbols",
                    subtitle = "Tint ✕ ○ □ △ prompts in classic colors",
                    checked = settings.coloredButtonPrompts,
                    onCheckedChange = onColoredPromptsChanged
                )
            }
        }

        SettingsCategory.APPS -> {
            DetailCard {
                DetailActionRow(
                    title = if (telemetry.isDefaultLauncher) "Default Home App (Active)" else "Set as Default Home App",
                    subtitle = "Press Home anytime to return to your PS5 Launcher",
                    onClick = onSetDefaultHome
                )
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailActionRow(
                    title = "Manage Hidden Apps",
                    subtitle = "$hiddenCount hidden packages",
                    onClick = onOpenHiddenApps
                )
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailActionRow(
                    title = "Rescan Installed Apps",
                    subtitle = "Refresh app icons, names & categories",
                    onClick = onReloadApps
                )
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailActionRow(
                    title = if (confirmReset) "Tap Again to Confirm Reset" else "Reset Pins, Categories & Custom Art",
                    subtitle = "Restore default tabs & visual preferences",
                    isDestructive = true,
                    onClick = onResetTap
                )
            }
        }

        SettingsCategory.UPDATES -> {
            DetailCard {
                val statusText = when (updateState.status) {
                    UpdateStatus.CHECKING -> "Checking GitHub for new releases…"
                    UpdateStatus.UP_TO_DATE -> "You're up to date (v${updateState.currentVersionName})"
                    UpdateStatus.AVAILABLE -> "Update v${updateState.availableUpdate?.versionName} available!"
                    UpdateStatus.DOWNLOADING -> "Downloading… ${(updateState.downloadProgress * 100).toInt()}%"
                    UpdateStatus.READY_TO_INSTALL -> "Ready to install"
                    UpdateStatus.ERROR -> updateState.errorMessage ?: "Could not check for updates"
                    UpdateStatus.IDLE -> "Installed version v${updateState.currentVersionName}"
                }
                val statusColor = when (updateState.status) {
                    UpdateStatus.AVAILABLE, UpdateStatus.DOWNLOADING, UpdateStatus.READY_TO_INSTALL -> Ps5GlowCyan
                    UpdateStatus.UP_TO_DATE -> PsOnlineGreen
                    UpdateStatus.ERROR -> PsCircleRed
                    else -> Ps5TextPrimary
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (updateState.hasUpdateAvailable) onOpenUpdateDialog() else onCheckForUpdates()
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(statusText, style = MaterialTheme.typography.titleMedium, color = statusColor)
                        Text("DC3R/Android-PS5-Launcher • v${updateState.currentVersionName}", style = MaterialTheme.typography.bodyMedium, color = Ps5TextMuted)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (updateState.hasUpdateAvailable) Ps5FocusWhite else Ps5ElectricBlue.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = when {
                                updateState.status == UpdateStatus.CHECKING -> "Checking"
                                updateState.status == UpdateStatus.READY_TO_INSTALL -> "Install"
                                updateState.hasUpdateAvailable -> "Update"
                                else -> "Check"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (updateState.hasUpdateAvailable) Color(0xFF050914) else Ps5FocusWhite
                        )
                    }
                }

                HorizontalDivider(color = Color(0x1FFFFFFF))

                DetailSwitchRow(
                    title = "Auto-Check on Launcher Start",
                    subtitle = "Notify you on Home when a new GitHub release is posted",
                    checked = settings.autoCheckUpdates,
                    onCheckedChange = onAutoCheckUpdatesChanged
                )

                HorizontalDivider(color = Color(0x1FFFFFFF))

                DetailActionRow(
                    title = "Private Repo GitHub Token",
                    subtitle = if (updateState.hasTokenConfigured) "Token saved on device" else "Optional — needed only while repo is private",
                    onClick = onToggleTokenEditor
                )

                if (showTokenEditor) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF090F1E))
                            .border(1.dp, Ps5GlassStroke, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (tokenDraft.isEmpty()) {
                            Text("Paste read-only GitHub token", style = MaterialTheme.typography.bodyMedium, color = Ps5TextMuted)
                        }
                        BasicTextField(
                            value = tokenDraft,
                            onValueChange = onTokenDraftChange,
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ps5TextPrimary),
                            cursorBrush = SolidColor(Ps5GlowCyan),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Ps5ElectricBlue)
                                .clickable(onClick = onSaveGitHubToken)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Save & Check", style = MaterialTheme.typography.labelLarge, color = Ps5FocusWhite)
                        }
                        if (updateState.hasTokenConfigured) {
                            Text(
                                text = "Clear Token",
                                style = MaterialTheme.typography.labelLarge,
                                color = PsCircleRed,
                                modifier = Modifier.clickable(onClick = onClearGitHubToken).padding(8.dp)
                            )
                        }
                    }
                }
            }
        }

        SettingsCategory.STORAGE -> {
            DetailCard {
                Text("CONSOLE STORAGE", style = MaterialTheme.typography.labelSmall, color = Ps5GlowCyan)
                Text(
                    text = String.format(Locale.US, "%.1f GB Free of %.1f GB", telemetry.storageFreeGb, telemetry.storageTotalGb),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Ps5FocusWhite
                )
                LinearProgressIndicator(
                    progress = { telemetry.storageFraction },
                    color = Ps5GlowCyan,
                    trackColor = Color(0x33FFFFFF),
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = String.format(Locale.US, "RAM Used: %.1f / %.1f GB", telemetry.ramUsedGb, telemetry.ramTotalGb),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ps5TextSecondary
                )
                HorizontalDivider(color = Color(0x1FFFFFFF))
                DetailActionRow("Android System Settings", "Security, biometrics & permissions", onClick = { onSystemShortcut(SystemShortcutTarget.SYSTEM_SETTINGS) })
            }
        }

        SettingsCategory.SYSTEM_INFO -> {
            DetailCard {
                Text("SYSTEM SOFTWARE", style = MaterialTheme.typography.labelSmall, color = Ps5GlowCyan)
                Text("PS5 Android Launcher v${updateState.currentVersionName}", style = MaterialTheme.typography.headlineSmall, color = Ps5FocusWhite)
                Text("Battery: ${telemetry.batteryPercent}% ${if (telemetry.isCharging) "(Charging)" else ""}", style = MaterialTheme.typography.bodyLarge, color = Ps5TextSecondary)
                Text("Default Home: ${if (telemetry.isDefaultLauncher) "Active" else "Not set"}", style = MaterialTheme.typography.bodyLarge, color = Ps5TextSecondary)
                Text("Repository: DC3R/Android-PS5-Launcher", style = MaterialTheme.typography.bodyMedium, color = Ps5TextMuted)
            }
        }
    }
}

@Composable
private fun DetailCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Ps5GlassCard)
            .border(1.dp, Ps5GlassStroke, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        content()
    }
}

@Composable
private fun DetailActionRow(
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isDestructive) PsCircleRed else Ps5TextPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Ps5TextMuted
        )
    }
}

@Composable
private fun DetailSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ps5TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Ps5TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ps5FocusWhite,
                checkedTrackColor = Ps5ElectricBlue,
                uncheckedThumbColor = Ps5TextSecondary,
                uncheckedTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}
