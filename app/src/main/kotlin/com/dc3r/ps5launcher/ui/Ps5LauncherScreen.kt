package com.dc3r.ps5launcher.ui

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.dc3r.ps5launcher.ui.components.Ps5AmbientBackdrop
import com.dc3r.ps5launcher.ui.components.Ps5StartScreen
import com.dc3r.ps5launcher.ui.components.Ps5TileCarousel
import com.dc3r.ps5launcher.ui.components.Ps5TopBar
import com.dc3r.ps5launcher.ui.components.PsButtonPrompt
import com.dc3r.ps5launcher.ui.components.PsFaceButton
import com.dc3r.ps5launcher.ui.overlays.Ps5AppLibraryOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5AppOptionsOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5ControlCenterOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5SearchOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5SettingsOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5UpdateBanner
import com.dc3r.ps5launcher.ui.overlays.Ps5UpdateOverlay
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan
import com.dc3r.ps5launcher.ui.theme.Ps5TextSecondary
import com.dc3r.ps5launcher.model.LibraryFilter

@Composable
fun Ps5LauncherScreen(
    uiState: LauncherUiState,
    viewModel: LauncherViewModel,
    onSearchFieldFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        config.screenWidthDp >= 640
    val libraryColumns = if (isLandscape) 6 else 4

    BackHandler(
        enabled = !uiState.showStartScreen &&
            (uiState.overlay !is Ps5Overlay.None || uiState.focusZone != HomeFocusZone.CAROUSEL)
    ) {
        if (uiState.overlay !is Ps5Overlay.None) {
            viewModel.dismissOverlay()
        } else {
            viewModel.selectCarouselIndex(uiState.selectedCarouselIndex, playTick = false)
        }
    }

    var verticalDragAccumulator by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(uiState.overlay, uiState.showStartScreen) {
                if (!uiState.showStartScreen && uiState.overlay is Ps5Overlay.None) {
                    detectVerticalDragGestures(
                        onDragStart = { verticalDragAccumulator = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            verticalDragAccumulator += dragAmount
                        },
                        onDragEnd = {
                            if (verticalDragAccumulator < -110f) {
                                viewModel.toggleControlCenter()
                            } else if (verticalDragAccumulator > 120f) {
                                viewModel.openSearch()
                            }
                            verticalDragAccumulator = 0f
                        }
                    )
                }
            }
    ) {
        // Layer 1: Full-screen luminous PS5 blue/indigo/violet wave backdrop + twinkling stars
        Ps5AmbientBackdrop(
            focusedApp = uiState.focusedApp,
            customBackdrop = uiState.focusedCustomBackdrop,
            ambientPreset = uiState.settings.ambientPreset,
            particlesEnabled = uiState.settings.particleEffectsEnabled
        )

        // Layer 2: Pure PS5 Console Home Layout (Top Bar + Centered Zoom Carousel + Minimal Bottom Prompts)
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Ps5GlowCyan)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Ps5TopBar(
                    activeTab = uiState.activeTab,
                    focusZone = uiState.focusZone,
                    topBarFocusIndex = uiState.topBarFocusIndex,
                    telemetry = uiState.telemetry,
                    controllerInfo = uiState.controllerInfo,
                    hasUpdateAvailable = uiState.updateState.hasUpdateAvailable,
                    isCompactPortrait = !isLandscape,
                    onSelectTab = viewModel::selectTab,
                    onOpenSettings = viewModel::openSettings,
                    onOpenControlCenter = viewModel::toggleControlCenter
                )

                // Centered Hero App Carousel (matching frames 00:04–00:07 of reference video)
                Ps5TileCarousel(
                    items = uiState.carouselItems,
                    selectedIndex = uiState.selectedCarouselIndex,
                    focusZone = uiState.focusZone,
                    isLandscape = isLandscape,
                    onSelectTile = { idx, launchIfFocused ->
                        viewModel.selectCarouselIndex(idx, launchIfAlreadyFocused = launchIfFocused)
                    },
                    onLongPressApp = viewModel::openAppOptions,
                    modifier = Modifier.weight(1f)
                )

                // Minimal Bottom Bar: Search / Back on left, Options / Open on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isLandscape) 28.dp else 18.dp,
                            vertical = if (isLandscape) 10.dp else 14.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = viewModel::openSearch)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = Ps5TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Ps5TextSecondary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 2.dp)
                    ) {
                        val focusedApp = uiState.focusedApp
                        if (focusedApp != null) {
                            PsButtonPrompt(
                                button = PsFaceButton.SQUARE,
                                label = "Options",
                                colored = uiState.settings.coloredButtonPrompts,
                                onClick = { viewModel.openAppOptions(focusedApp.packageName) }
                            )
                        }
                        PsButtonPrompt(
                            button = PsFaceButton.CROSS,
                            label = focusedApp?.actionLabel ?: "Open",
                            colored = uiState.settings.coloredButtonPrompts,
                            onClick = viewModel::activateFocusedCarouselItem
                        )
                    }
                }
            }
        }

        // Layer 3: Full-screen App Library Overlay
        val libraryOverlay = uiState.overlay as? Ps5Overlay.AppLibrary
        AnimatedVisibility(
            visible = libraryOverlay != null,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180))
        ) {
            if (libraryOverlay != null) {
                val filteredApps = remember(uiState.allApps, libraryOverlay.filter, libraryOverlay.sort) {
                    uiState.filteredLibraryApps(libraryOverlay.filter, libraryOverlay.sort)
                }
                Ps5AppLibraryOverlay(
                    apps = filteredApps,
                    activeFilter = libraryOverlay.filter,
                    activeSort = libraryOverlay.sort,
                    selectedIndex = libraryOverlay.selectedIndex,
                    columns = libraryColumns,
                    coloredPrompts = uiState.settings.coloredButtonPrompts,
                    isLandscape = isLandscape,
                    onSelectFilter = viewModel::updateLibraryFilter,
                    onCycleSort = viewModel::cycleLibrarySort,
                    onOpenSearch = viewModel::openSearch,
                    onLaunchApp = viewModel::launchApp,
                    onOpenOptions = viewModel::openAppOptions,
                    onDismiss = viewModel::dismissOverlay
                )
            }
        }

        // Layer 4: Instant PS5 Search Overlay
        val searchOverlay = uiState.overlay as? Ps5Overlay.Search
        AnimatedVisibility(
            visible = searchOverlay != null,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(160))
        ) {
            if (searchOverlay != null) {
                val results = remember(uiState.allApps, uiState.recentApps, searchOverlay.query) {
                    uiState.searchApps(searchOverlay.query)
                }
                Ps5SearchOverlay(
                    query = searchOverlay.query,
                    results = results,
                    selectedIndex = searchOverlay.selectedIndex,
                    coloredPrompts = uiState.settings.coloredButtonPrompts,
                    isLandscape = isLandscape,
                    onQueryChange = viewModel::updateSearchQuery,
                    onSearchFieldFocusChanged = onSearchFieldFocusChanged,
                    onLaunchApp = viewModel::launchApp,
                    onOpenOptions = viewModel::openAppOptions,
                    onDismiss = {
                        onSearchFieldFocusChanged(false)
                        viewModel.dismissOverlay()
                    }
                )
            }
        }

        // Layer 5: PS5 Control Center Bottom Dock
        val controlCenterOverlay = uiState.overlay as? Ps5Overlay.ControlCenter
        AnimatedVisibility(
            visible = controlCenterOverlay != null,
            enter = fadeIn(tween(200)) + slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = tween(240)
            ),
            exit = fadeOut(tween(160)) + slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = tween(180)
            )
        ) {
            if (controlCenterOverlay != null) {
                Ps5ControlCenterOverlay(
                    recentApps = uiState.recentApps,
                    settings = uiState.settings,
                    telemetry = uiState.telemetry,
                    controllerInfo = uiState.controllerInfo,
                    selectedCardIndex = controlCenterOverlay.selectedCardIndex,
                    onJumpHome = {
                        viewModel.dismissOverlay()
                        viewModel.selectCarouselIndex(0, playTick = false)
                    },
                    onLaunchApp = viewModel::launchApp,
                    onOpenLibrary = viewModel::openLibrary,
                    onToggleSound = viewModel::setSoundEnabled,
                    onToggleHaptics = viewModel::setHapticsEnabled,
                    onCycleAmbientPreset = viewModel::cycleAmbientPreset,
                    onSystemShortcut = viewModel::triggerSystemShortcut,
                    onOpenSettings = viewModel::openSettings,
                    onRefreshApps = {
                        viewModel.refreshInstalledApps()
                        viewModel.dismissOverlay()
                    },
                    onDismiss = viewModel::dismissOverlay
                )
            }
        }

        // Layer 6: Two-Column Split-Pane PS5 Settings (matching frames 00:08–00:09)
        AnimatedVisibility(
            visible = uiState.overlay is Ps5Overlay.Settings,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.98f, animationSpec = tween(200)),
            exit = fadeOut(tween(160))
        ) {
            if (uiState.overlay is Ps5Overlay.Settings) {
                val hiddenCount = remember(uiState.allApps) {
                    uiState.allApps.count { it.isHidden }
                }
                Ps5SettingsOverlay(
                    settings = uiState.settings,
                    telemetry = uiState.telemetry,
                    updateState = uiState.updateState,
                    hiddenCount = hiddenCount,
                    onSetDefaultHome = {
                        viewModel.triggerSystemShortcut(SystemShortcutTarget.DEFAULT_HOME)
                    },
                    onSystemShortcut = viewModel::triggerSystemShortcut,
                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                    onOpenUpdateDialog = viewModel::openUpdateDialog,
                    onAutoCheckUpdatesChanged = viewModel::setAutoCheckUpdates,
                    onSaveGitHubToken = viewModel::saveGitHubToken,
                    onSoundChanged = viewModel::setSoundEnabled,
                    onHapticsChanged = viewModel::setHapticsEnabled,
                    onParticlesChanged = viewModel::setParticleEffectsEnabled,
                    onColoredPromptsChanged = viewModel::setColoredButtonPrompts,
                    onShowStartScreenChanged = viewModel::setShowStartScreenOnLaunch,
                    onPresetSelected = viewModel::setAmbientPreset,
                    onOrientationSelected = viewModel::setOrientationMode,
                    onOpenHiddenApps = { viewModel.openLibrary(LibraryFilter.HIDDEN) },
                    onReloadApps = viewModel::refreshInstalledApps,
                    onResetCustomizations = viewModel::resetCustomizations,
                    onDismiss = viewModel::dismissOverlay
                )
            }
        }

        // Layer 7: PS5 App Options Context Sheet
        val optionsOverlay = uiState.overlay as? Ps5Overlay.AppOptions
        AnimatedVisibility(
            visible = optionsOverlay != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.95f, animationSpec = tween(180)),
            exit = fadeOut(tween(140))
        ) {
            if (optionsOverlay != null) {
                val targetApp = uiState.allApps.find { it.packageName == optionsOverlay.targetPackage }
                if (targetApp != null) {
                    val entries = remember(targetApp) { uiState.optionsForApp(targetApp) }
                    Ps5AppOptionsOverlay(
                        app = targetApp,
                        options = entries,
                        selectedIndex = optionsOverlay.selectedIndex,
                        coloredPrompts = uiState.settings.coloredButtonPrompts,
                        onSelectOption = { action ->
                            viewModel.executeAppOption(targetApp.packageName, action)
                        },
                        onDismiss = viewModel::dismissOverlay
                    )
                }
            }
        }

        // Layer 8: Floating Update Available Notification Banner
        AnimatedVisibility(
            visible = !uiState.showStartScreen &&
                uiState.overlay is Ps5Overlay.None &&
                uiState.updateState.showBanner &&
                uiState.updateState.hasUpdateAvailable,
            enter = fadeIn(tween(240)) + slideInVertically(
                initialOffsetY = { -it },
                animationSpec = tween(280)
            ),
            exit = fadeOut(tween(180)) + slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = tween(220)
            ),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 58.dp)
        ) {
            Ps5UpdateBanner(
                updateState = uiState.updateState,
                onOpenUpdate = viewModel::openUpdateDialog,
                onDismiss = viewModel::dismissUpdateBanner
            )
        }

        // Layer 9: PS5 Launcher Software Update Modal
        AnimatedVisibility(
            visible = uiState.overlay is Ps5Overlay.UpdateDialog,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.95f, animationSpec = tween(200)),
            exit = fadeOut(tween(150))
        ) {
            if (uiState.overlay is Ps5Overlay.UpdateDialog) {
                Ps5UpdateOverlay(
                    updateState = uiState.updateState,
                    coloredPrompts = uiState.settings.coloredButtonPrompts,
                    onCheckAgain = { viewModel.checkForUpdates(manual = true) },
                    onDownload = viewModel::downloadAvailableUpdate,
                    onInstall = viewModel::installDownloadedUpdate,
                    onOpenInBrowser = viewModel::openUpdateInBrowser,
                    onOpenSettings = viewModel::openSettings,
                    onDismiss = viewModel::dismissOverlay
                )
            }
        }

        // Layer 10: Cosmic PS5 Start / Unlock Screen (frames 00:00–00:03 of reference video)
        AnimatedVisibility(
            visible = uiState.showStartScreen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(420))
        ) {
            Ps5StartScreen(
                onStartUnlocked = viewModel::dismissStartScreen
            )
        }
    }
}
