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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.dc3r.ps5launcher.model.LayoutStyle
import com.dc3r.ps5launcher.model.LibraryFilter
import com.dc3r.ps5launcher.ui.components.Ps5AmbientBackdrop
import com.dc3r.ps5launcher.ui.components.Ps5HeroHubAndDock
import com.dc3r.ps5launcher.ui.components.Ps5OneUiHomeContent
import com.dc3r.ps5launcher.ui.components.Ps5TileCarousel
import com.dc3r.ps5launcher.ui.components.Ps5TopBar
import com.dc3r.ps5launcher.ui.overlays.Ps5AppLibraryOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5AppOptionsOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5ControlCenterOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5SearchOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5SettingsOverlay
import com.dc3r.ps5launcher.ui.overlays.Ps5UpdateBanner
import com.dc3r.ps5launcher.ui.overlays.Ps5UpdateOverlay
import com.dc3r.ps5launcher.ui.theme.Ps5GlowCyan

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
    val isOneUiStyle = uiState.settings.layoutStyle == LayoutStyle.ONE_UI_PS5

    // Intercept system Back button/gesture when an overlay is open, on a secondary One UI page, or non-default zone
    BackHandler(
        enabled = uiState.overlay !is Ps5Overlay.None ||
            (isOneUiStyle && uiState.activeHomePage != 0) ||
            (!isOneUiStyle && uiState.focusZone != HomeFocusZone.CAROUSEL)
    ) {
        when {
            uiState.overlay !is Ps5Overlay.None -> viewModel.dismissOverlay()
            isOneUiStyle && uiState.activeHomePage != 0 -> viewModel.selectHomePage(0)
            else -> viewModel.selectCarouselIndex(uiState.selectedCarouselIndex)
        }
    }

    var verticalDragAccumulator by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(uiState.overlay, isOneUiStyle) {
                if (uiState.overlay is Ps5Overlay.None) {
                    detectVerticalDragGestures(
                        onDragStart = { verticalDragAccumulator = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            verticalDragAccumulator += dragAmount
                        },
                        onDragEnd = {
                            if (verticalDragAccumulator < -110f) {
                                // One UI feel: Swipe Up -> App Library Drawer; Classic PS5: Swipe Up -> Control Center
                                if (isOneUiStyle) {
                                    viewModel.openLibrary(LibraryFilter.ALL)
                                } else {
                                    viewModel.toggleControlCenter()
                                }
                            } else if (verticalDragAccumulator > 120f) {
                                // Swipe Down -> Open Instant Search
                                viewModel.openSearch()
                            }
                            verticalDragAccumulator = 0f
                        }
                    )
                }
            }
    ) {
        // Layer 1: Full-screen PS5 Dynamic Aura, Custom Hero Artwork, Light Ribbons & Bokeh Particles
        Ps5AmbientBackdrop(
            focusedApp = uiState.focusedApp,
            customBackdrop = uiState.focusedCustomBackdrop,
            ambientPreset = uiState.settings.ambientPreset,
            particlesEnabled = uiState.settings.particleEffectsEnabled
        )

        // Layer 2: Main Home Layout (One UI × PS5 Hybrid OR Classic PS5 Console)
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Ps5GlowCyan)
            }
        } else if (isOneUiStyle) {
            Ps5OneUiHomeContent(
                uiState = uiState,
                isLandscape = isLandscape,
                onSelectPage = viewModel::selectHomePage,
                onLaunchApp = viewModel::launchApp,
                onOpenOptions = viewModel::openAppOptions,
                onOpenLibrary = viewModel::openLibrary,
                onOpenSearch = viewModel::openSearch,
                onOpenSettings = viewModel::openSettings,
                onOpenControlCenter = viewModel::toggleControlCenter,
                onPromptDefaultLauncher = {
                    viewModel.triggerSystemShortcut(SystemShortcutTarget.DEFAULT_HOME)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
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
                    onOpenSearch = viewModel::openSearch,
                    onOpenSettings = viewModel::openSettings,
                    onOpenControlCenter = viewModel::toggleControlCenter
                )

                Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 14.dp))

                Ps5TileCarousel(
                    items = uiState.carouselItems,
                    selectedIndex = uiState.selectedCarouselIndex,
                    focusZone = uiState.focusZone,
                    isLandscape = isLandscape,
                    onSelectTile = viewModel::selectCarouselIndex,
                    onLongPressApp = viewModel::openAppOptions
                )

                Ps5HeroHubAndDock(
                    focusedItem = uiState.focusedItem,
                    recentApps = uiState.recentApps,
                    telemetry = uiState.telemetry,
                    focusZone = uiState.focusZone,
                    heroActionFocusIndex = uiState.heroActionFocusIndex,
                    coloredPrompts = uiState.settings.coloredButtonPrompts,
                    isLandscape = isLandscape,
                    onPrimaryAction = viewModel::activateFocusedCarouselItem,
                    onOpenOptions = viewModel::openAppOptions,
                    onPickCustomArt = viewModel::requestPickCustomBackdropForFocused,
                    onLaunchRecent = viewModel::launchApp,
                    onOpenLibrary = { viewModel.openLibrary(LibraryFilter.ALL) },
                    onOpenSearch = viewModel::openSearch,
                    onOpenControlCenter = viewModel::toggleControlCenter,
                    onPromptDefaultLauncher = {
                        viewModel.triggerSystemShortcut(SystemShortcutTarget.DEFAULT_HOME)
                    },
                    modifier = Modifier.weight(1f)
                )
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

        // Layer 5: PS5 Control Center Bottom Slide-Up Dock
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
                        if (isOneUiStyle) {
                            viewModel.selectHomePage(0, playFeedback = false)
                        } else {
                            viewModel.selectCarouselIndex(0)
                        }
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

        // Layer 6: PS5 Settings Modal
        AnimatedVisibility(
            visible = uiState.overlay is Ps5Overlay.Settings,
            enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(220)),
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
                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                    onOpenUpdateDialog = viewModel::openUpdateDialog,
                    onAutoCheckUpdatesChanged = viewModel::setAutoCheckUpdates,
                    onSaveGitHubToken = viewModel::saveGitHubToken,
                    onSoundChanged = viewModel::setSoundEnabled,
                    onHapticsChanged = viewModel::setHapticsEnabled,
                    onParticlesChanged = viewModel::setParticleEffectsEnabled,
                    onColoredPromptsChanged = viewModel::setColoredButtonPrompts,
                    onPresetSelected = viewModel::setAmbientPreset,
                    onOrientationSelected = viewModel::setOrientationMode,
                    onLayoutStyleSelected = viewModel::setLayoutStyle,
                    onOpenHiddenApps = { viewModel.openLibrary(LibraryFilter.HIDDEN) },
                    onReloadApps = viewModel::refreshInstalledApps,
                    onResetCustomizations = viewModel::resetCustomizations,
                    onDismiss = viewModel::dismissOverlay
                )
            }
        }

        // Layer 7: PS5 App Options Context Sheet (□ Options)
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

        // Layer 8: Floating Update Available Notification Banner on the Home Screen
        AnimatedVisibility(
            visible = uiState.overlay is Ps5Overlay.None &&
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
                .padding(horizontal = 16.dp, vertical = 56.dp)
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
    }
}
