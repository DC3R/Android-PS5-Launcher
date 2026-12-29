package com.dc3r.ps5launcher.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dc3r.ps5launcher.audio.NoOpPs5Feedback
import com.dc3r.ps5launcher.audio.Ps5Feedback
import com.dc3r.ps5launcher.data.AppCatalogDataSource
import com.dc3r.ps5launcher.data.AppUpdaterDataSource
import com.dc3r.ps5launcher.data.LauncherStateStore
import com.dc3r.ps5launcher.data.OneUiDockSelector
import com.dc3r.ps5launcher.data.UpdateCheckResult
import com.dc3r.ps5launcher.input.ConnectedControllerInfo
import com.dc3r.ps5launcher.input.Ps5ControllerInput
import com.dc3r.ps5launcher.input.Ps5InputAction
import com.dc3r.ps5launcher.model.AmbientPreset
import com.dc3r.ps5launcher.model.AppUsageRecord
import com.dc3r.ps5launcher.model.DeviceTelemetry
import com.dc3r.ps5launcher.model.HomeCarouselItem
import com.dc3r.ps5launcher.model.LauncherApp
import com.dc3r.ps5launcher.model.LauncherPersistedState
import com.dc3r.ps5launcher.model.LauncherSettings
import com.dc3r.ps5launcher.model.LayoutStyle
import com.dc3r.ps5launcher.model.LibraryFilter
import com.dc3r.ps5launcher.model.LibrarySort
import com.dc3r.ps5launcher.model.OrientationMode
import com.dc3r.ps5launcher.model.Ps5Tab
import com.dc3r.ps5launcher.model.RawInstalledApp
import com.dc3r.ps5launcher.model.UpdateStatus
import com.dc3r.ps5launcher.model.UpdateUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.max

enum class HomeFocusZone {
    TOP_BAR,
    CAROUSEL,
    HERO_ACTIONS
}

enum class SystemShortcutTarget {
    WIFI,
    BLUETOOTH,
    DISPLAY,
    SOUND,
    DEFAULT_HOME,
    SYSTEM_SETTINGS
}

sealed interface Ps5Overlay {
    data object None : Ps5Overlay
    data class AppLibrary(
        val filter: LibraryFilter = LibraryFilter.ALL,
        val sort: LibrarySort = LibrarySort.ALPHABETICAL,
        val selectedIndex: Int = 0
    ) : Ps5Overlay

    data class Search(
        val query: String = "",
        val selectedIndex: Int = 0
    ) : Ps5Overlay

    data class AppOptions(
        val targetPackage: String,
        val returnOverlay: Ps5Overlay = None,
        val selectedIndex: Int = 0
    ) : Ps5Overlay

    data class ControlCenter(
        val selectedCardIndex: Int = 0
    ) : Ps5Overlay

    data object Settings : Ps5Overlay

    data object UpdateDialog : Ps5Overlay
}

enum class AppOptionAction {
    LAUNCH,
    TOGGLE_PIN,
    TOGGLE_DOCK,
    SWITCH_CATEGORY,
    SET_CUSTOM_ART,
    CLEAR_CUSTOM_ART,
    APP_INFO,
    TOGGLE_HIDE,
    UNINSTALL
}

data class AppOptionEntry(
    val action: AppOptionAction,
    val label: String,
    val subtitle: String? = null,
    val isDestructive: Boolean = false
)

sealed interface LauncherEffect {
    data class LaunchPackage(val packageName: String) : LauncherEffect
    data class OpenAppInfo(val packageName: String) : LauncherEffect
    data class RequestUninstall(val packageName: String) : LauncherEffect
    data class PickCustomBackdrop(val packageName: String) : LauncherEffect
    data class OpenSystemShortcut(val target: SystemShortcutTarget) : LauncherEffect
    data class InstallApk(val filePath: String) : LauncherEffect
    data class OpenUrl(val url: String) : LauncherEffect
}

data class LauncherUiState(
    val isLoading: Boolean = true,
    val activeTab: Ps5Tab = Ps5Tab.GAMES,
    val activeHomePage: Int = 0, // 0 = Home, 1 = Games, 2 = Media
    val oneUiSelectedIndex: Int = 0,
    val allApps: List<LauncherApp> = emptyList(),
    val dockApps: List<LauncherApp> = emptyList(),
    val homeGridApps: List<LauncherApp> = emptyList(),
    val gamesApps: List<LauncherApp> = emptyList(),
    val mediaApps: List<LauncherApp> = emptyList(),
    val carouselItems: List<HomeCarouselItem> = emptyList(),
    val selectedCarouselIndex: Int = 0,
    val focusZone: HomeFocusZone = HomeFocusZone.CAROUSEL,
    val topBarFocusIndex: Int = 0,
    val heroActionFocusIndex: Int = 0,
    val recentApps: List<LauncherApp> = emptyList(),
    val focusedCustomBackdrop: ImageBitmap? = null,
    val settings: LauncherSettings = LauncherSettings(),
    val telemetry: DeviceTelemetry = DeviceTelemetry(),
    val controllerInfo: ConnectedControllerInfo = ConnectedControllerInfo(),
    val updateState: UpdateUiState = UpdateUiState(),
    val overlay: Ps5Overlay = Ps5Overlay.None
) {
    val focusedItem: HomeCarouselItem?
        get() = carouselItems.getOrNull(selectedCarouselIndex)

    val activeOneUiPageApps: List<LauncherApp>
        get() = when (activeHomePage) {
            0 -> homeGridApps
            1 -> gamesApps
            else -> mediaApps
        }

    val focusedApp: LauncherApp?
        get() = if (settings.layoutStyle == LayoutStyle.ONE_UI_PS5) {
            activeOneUiPageApps.getOrNull(oneUiSelectedIndex)
                ?: recentApps.firstOrNull()
                ?: gamesApps.firstOrNull()
                ?: mediaApps.firstOrNull()
        } else {
            (focusedItem as? HomeCarouselItem.AppTile)?.app
        }

    val quickResumeApp: LauncherApp?
        get() = recentApps.firstOrNull()
            ?: gamesApps.firstOrNull()
            ?: homeGridApps.firstOrNull()

    val gamesCount: Int
        get() = gamesApps.size

    val mediaCount: Int
        get() = mediaApps.size

    fun filteredLibraryApps(filter: LibraryFilter, sort: LibrarySort): List<LauncherApp> {
        val base = when (filter) {
            LibraryFilter.ALL -> allApps.filter { !it.isHidden }
            LibraryFilter.GAMES -> allApps.filter { !it.isHidden && it.effectiveTab == Ps5Tab.GAMES }
            LibraryFilter.MEDIA -> allApps.filter { !it.isHidden && it.effectiveTab == Ps5Tab.MEDIA }
            LibraryFilter.PINNED -> allApps.filter { !it.isHidden && it.isPinned }.sortedBy { it.pinOrder }
            LibraryFilter.HIDDEN -> allApps.filter { it.isHidden }
        }
        if (filter == LibraryFilter.PINNED) return base
        return when (sort) {
            LibrarySort.ALPHABETICAL -> base.sortedBy { it.label.lowercase() }
            LibrarySort.RECENTLY_PLAYED -> base.sortedWith(
                compareByDescending<LauncherApp> { it.lastLaunchedMillis }
                    .thenBy { it.label.lowercase() }
            )
            LibrarySort.MOST_PLAYED -> base.sortedWith(
                compareByDescending<LauncherApp> { it.launchCount }
                    .thenByDescending { it.lastLaunchedMillis }
                    .thenBy { it.label.lowercase() }
            )
        }
    }

    fun searchApps(query: String): List<LauncherApp> {
        val trimmed = query.trim()
        val visible = allApps.filter { !it.isHidden }
        if (trimmed.isEmpty()) {
            return recentApps.ifEmpty { visible.take(12) }
        }
        return visible
            .filter {
                it.label.contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<LauncherApp> { it.label.startsWith(trimmed, ignoreCase = true) }
                    .thenByDescending { it.isPinned }
                    .thenByDescending { it.lastLaunchedMillis }
                    .thenBy { it.label.lowercase() }
            )
    }

    fun optionsForApp(app: LauncherApp): List<AppOptionEntry> {
        return buildList {
            add(AppOptionEntry(AppOptionAction.LAUNCH, app.actionLabel, "Start ${app.label}"))
            add(
                AppOptionEntry(
                    action = AppOptionAction.TOGGLE_PIN,
                    label = if (app.isPinned) "Unpin from Home" else "Pin to Home Screen",
                    subtitle = if (app.isPinned) "Remove from Home favorites grid" else "Keep on your main Home screen & front of ${app.effectiveTab.title}"
                )
            )
            add(
                AppOptionEntry(
                    action = AppOptionAction.TOGGLE_DOCK,
                    label = if (app.isDocked) "Remove from Bottom Dock" else "Pin to Bottom Dock",
                    subtitle = if (app.isDocked) "Remove from your quick-access phone dock" else "Keep in your bottom One UI dock bar (up to 4 apps)"
                )
            )
            val targetTab = if (app.effectiveTab == Ps5Tab.GAMES) Ps5Tab.MEDIA else Ps5Tab.GAMES
            add(
                AppOptionEntry(
                    action = AppOptionAction.SWITCH_CATEGORY,
                    label = "Move to ${targetTab.title}",
                    subtitle = "Currently in ${app.effectiveTab.title}"
                )
            )
            add(
                AppOptionEntry(
                    action = AppOptionAction.SET_CUSTOM_ART,
                    label = if (app.customBackdropUri != null) "Change Hero Background Art" else "Set Custom Hero Background Art",
                    subtitle = "Display widescreen artwork when highlighted"
                )
            )
            if (app.customBackdropUri != null) {
                add(
                    AppOptionEntry(
                        action = AppOptionAction.CLEAR_CUSTOM_ART,
                        label = "Reset Hero Background Art",
                        subtitle = "Revert to dynamic PS5 color aura"
                    )
                )
            }
            add(
                AppOptionEntry(
                    action = AppOptionAction.TOGGLE_HIDE,
                    label = if (app.isHidden) "Unhide App" else "Hide from Home & Library",
                    subtitle = if (app.isHidden) "Restore to ${app.effectiveTab.title}" else "Viewable anytime under Library → Hidden"
                )
            )
            add(
                AppOptionEntry(
                    action = AppOptionAction.APP_INFO,
                    label = "System App Info",
                    subtitle = "${app.packageName} • v${app.versionName}"
                )
            )
            if (!app.isSystemApp) {
                add(
                    AppOptionEntry(
                        action = AppOptionAction.UNINSTALL,
                        label = "Delete / Uninstall",
                        subtitle = "Remove package from device",
                        isDestructive = true
                    )
                )
            }
        }
    }
}

class LauncherViewModel(
    private val catalogDataSource: AppCatalogDataSource,
    private val stateStore: LauncherStateStore,
    private val feedback: Ps5Feedback = NoOpPs5Feedback,
    private val updaterDataSource: AppUpdaterDataSource? = null,
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val mainDispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            settings = stateStore.state.value.settings,
            updateState = UpdateUiState(
                currentVersionName = updaterDataSource?.currentVersionName ?: "1.2.0",
                lastCheckedMillis = stateStore.state.value.lastUpdateCheckMillis,
                hasTokenConfigured = stateStore.state.value.githubToken.isNotBlank()
            )
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<LauncherEffect>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val effects: SharedFlow<LauncherEffect> = _effects.asSharedFlow()

    private var rawApps: List<RawInstalledApp> = emptyList()
    private var hasAutoSelectedInitialTab = false
    private val tabSelectionMemory = mutableMapOf(
        Ps5Tab.GAMES to 0,
        Ps5Tab.MEDIA to 0
    )
    private var lastLoadedBackdropUri: String? = null

    init {
        viewModelScope.launch(mainDispatcher) {
            stateStore.state.collectLatest { persisted ->
                rebuildState(persisted)
            }
        }
        refreshInstalledApps()
        refreshSystemStatus()
        maybeAutoCheckForUpdates()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch(mainDispatcher) {
            val loaded = catalogDataSource.loadInstalledApps()
            rawApps = loaded
            rebuildState(stateStore.state.value, markLoaded = true)
        }
    }

    fun refreshSystemStatus() {
        viewModelScope.launch(mainDispatcher) {
            val telemetry = catalogDataSource.readDeviceTelemetry()
            val controller = Ps5ControllerInput.detectConnectedController()
            _uiState.value = _uiState.value.copy(
                telemetry = telemetry,
                controllerInfo = controller
            )
        }
    }

    private fun rebuildState(
        persisted: LauncherPersistedState,
        markLoaded: Boolean = !_uiState.value.isLoading
    ) {
        val current = _uiState.value
        val pinIndexMap = persisted.pinnedPackages.withIndex().associate { it.value to it.index }
        val customDockIndexMap = persisted.dockPackages.withIndex().associate { it.value to it.index }

        val preliminaryApps = rawApps.map { raw ->
            val usage = persisted.usageRecords[raw.packageName]
            val pinIdx = pinIndexMap[raw.packageName]
            val dockIdx = customDockIndexMap[raw.packageName]
            LauncherApp(
                packageName = raw.packageName,
                activityName = raw.activityName,
                label = raw.label,
                isDetectedGame = raw.isDetectedGame,
                isSystemApp = raw.isSystemApp,
                categoryOverride = persisted.categoryOverrides[raw.packageName],
                isPinned = pinIdx != null,
                pinOrder = pinIdx ?: Int.MAX_VALUE,
                isDocked = persisted.hasCustomizedDock && dockIdx != null,
                dockOrder = if (persisted.hasCustomizedDock) dockIdx ?: Int.MAX_VALUE else Int.MAX_VALUE,
                isHidden = raw.packageName in persisted.hiddenPackages,
                customBackdropUri = persisted.customBackdropUris[raw.packageName],
                versionName = raw.versionName,
                installedAtMillis = raw.installedAtMillis,
                lastLaunchedMillis = usage?.lastLaunchedMillis ?: 0L,
                launchCount = usage?.launchCount ?: 0,
                primaryColorArgb = raw.primaryColorArgb,
                secondaryColorArgb = raw.secondaryColorArgb,
                iconBitmap = raw.iconBitmap
            )
        }

        val visiblePreliminary = preliminaryApps.filter { !it.isHidden }
        val resolvedDockPackages = if (persisted.hasCustomizedDock) {
            persisted.dockPackages.filter { pkg -> visiblePreliminary.any { it.packageName == pkg } }
        } else {
            OneUiDockSelector.selectDefaultDockApps(visiblePreliminary, maxCount = 4)
                .map { it.packageName }
        }
        val finalDockIndexMap = resolvedDockPackages.withIndex().associate { it.value to it.index }

        val mergedApps = preliminaryApps.map { app ->
            val dockIdx = finalDockIndexMap[app.packageName]
            app.copy(
                isDocked = dockIdx != null,
                dockOrder = dockIdx ?: Int.MAX_VALUE
            )
        }

        val visibleApps = mergedApps.filter { !it.isHidden }
        val dockApps = visibleApps
            .filter { it.isDocked }
            .sortedBy { it.dockOrder }

        val gamesApps = visibleApps
            .filter { it.effectiveTab == Ps5Tab.GAMES }
            .sortedWith(
                compareByDescending<LauncherApp> { it.isPinned }
                    .thenBy { it.pinOrder }
                    .thenByDescending { it.lastLaunchedMillis }
                    .thenBy { it.label.lowercase() }
            )

        val mediaApps = visibleApps
            .filter { it.effectiveTab == Ps5Tab.MEDIA }
            .sortedWith(
                compareByDescending<LauncherApp> { it.isPinned }
                    .thenBy { it.pinOrder }
                    .thenByDescending { it.lastLaunchedMillis }
                    .thenBy { it.label.lowercase() }
            )

        val nonDockedVisible = visibleApps.filter { !it.isDocked }
        val pinnedHome = nonDockedVisible
            .filter { it.isPinned }
            .sortedBy { it.pinOrder }
        val autoFillHome = nonDockedVisible
            .filter { !it.isPinned }
            .sortedWith(
                compareByDescending<LauncherApp> { it.lastLaunchedMillis }
                    .thenByDescending { it.launchCount }
                    .thenByDescending { it.effectiveTab == Ps5Tab.GAMES }
                    .thenBy { it.label.lowercase() }
            )
        val homeGridApps = (pinnedHome + autoFillHome).take(max(8, pinnedHome.size))

        var targetTab = current.activeTab
        if (markLoaded && !hasAutoSelectedInitialTab && mergedApps.isNotEmpty()) {
            hasAutoSelectedInitialTab = true
            val hasGames = gamesApps.isNotEmpty()
            val hasMedia = mediaApps.isNotEmpty()
            if (!hasGames && hasMedia) {
                targetTab = Ps5Tab.MEDIA
            }
        }

        val carousel = buildCarouselForTab(mergedApps, targetTab, persisted.settings.maxHomeRowApps)
        val rememberedIdx = if (targetTab == current.activeTab) {
            current.selectedCarouselIndex
        } else {
            tabSelectionMemory[targetTab] ?: 0
        }
        val clampedIdx = rememberedIdx.coerceIn(0, (carousel.size - 1).coerceAtLeast(0))
        tabSelectionMemory[targetTab] = clampedIdx

        val recent = visibleApps
            .filter { it.lastLaunchedMillis > 0L }
            .sortedByDescending { it.lastLaunchedMillis }
            .take(6)

        val pageAppsCount = when (current.activeHomePage) {
            0 -> homeGridApps.size
            1 -> gamesApps.size
            else -> mediaApps.size
        }
        val clampedOneUiIdx = current.oneUiSelectedIndex.coerceIn(0, (pageAppsCount - 1).coerceAtLeast(0))

        val nextState = current.copy(
            isLoading = !markLoaded,
            activeTab = targetTab,
            oneUiSelectedIndex = clampedOneUiIdx,
            allApps = mergedApps,
            dockApps = dockApps,
            homeGridApps = homeGridApps,
            gamesApps = gamesApps,
            mediaApps = mediaApps,
            carouselItems = carousel,
            selectedCarouselIndex = clampedIdx,
            recentApps = recent,
            settings = persisted.settings
        )
        _uiState.value = nextState
        syncFocusedBackdrop(nextState.focusedApp?.customBackdropUri)
    }

    private fun buildCarouselForTab(
        apps: List<LauncherApp>,
        tab: Ps5Tab,
        maxHomeApps: Int
    ): List<HomeCarouselItem> {
        val visibleApps = apps.filter { !it.isHidden }
        val tabApps = visibleApps
            .filter { it.effectiveTab == tab }
            .sortedWith(
                compareByDescending<LauncherApp> { it.isPinned }
                    .thenBy { it.pinOrder }
                    .thenByDescending { it.lastLaunchedMillis }
                    .thenBy { it.label.lowercase() }
            )

        val pinnedCount = tabApps.count { it.isPinned }
        val limit = max(maxHomeApps, pinnedCount)
        val rowApps = tabApps.take(limit).map { HomeCarouselItem.AppTile(it) }

        return rowApps + HomeCarouselItem.LibraryTile(
            tab = tab,
            totalAppsInTab = tabApps.size,
            totalInstalledApps = visibleApps.size
        )
    }

    private fun syncFocusedBackdrop(uriString: String?) {
        if (uriString == null) {
            lastLoadedBackdropUri = null
            if (_uiState.value.focusedCustomBackdrop != null) {
                _uiState.value = _uiState.value.copy(focusedCustomBackdrop = null)
            }
            return
        }
        if (uriString == lastLoadedBackdropUri && _uiState.value.focusedCustomBackdrop != null) {
            return
        }
        lastLoadedBackdropUri = uriString
        viewModelScope.launch(mainDispatcher) {
            val bitmap = catalogDataSource.loadCustomBackdrop(uriString)
            if (_uiState.value.focusedApp?.customBackdropUri == uriString) {
                _uiState.value = _uiState.value.copy(focusedCustomBackdrop = bitmap)
            }
        }
    }

    fun selectTab(tab: Ps5Tab) {
        val current = _uiState.value
        if (current.activeTab == tab && current.overlay is Ps5Overlay.None) return
        tabSelectionMemory[current.activeTab] = current.selectedCarouselIndex

        val carousel = buildCarouselForTab(current.allApps, tab, current.settings.maxHomeRowApps)
        val restoredIdx = (tabSelectionMemory[tab] ?: 0).coerceIn(0, (carousel.size - 1).coerceAtLeast(0))
        val next = current.copy(
            activeTab = tab,
            carouselItems = carousel,
            selectedCarouselIndex = restoredIdx,
            topBarFocusIndex = if (tab == Ps5Tab.GAMES) 0 else 1,
            heroActionFocusIndex = 0,
            overlay = Ps5Overlay.None
        )
        _uiState.value = next
        feedback.onTabSwitch()
        syncFocusedBackdrop(next.focusedApp?.customBackdropUri)
    }

    fun selectCarouselIndex(index: Int, launchIfAlreadyFocused: Boolean = false) {
        val current = _uiState.value
        if (current.carouselItems.isEmpty()) return
        val clamped = index.coerceIn(0, current.carouselItems.lastIndex)

        if (launchIfAlreadyFocused && clamped == current.selectedCarouselIndex) {
            activateCarouselItem(current.carouselItems[clamped])
            return
        }

        if (clamped != current.selectedCarouselIndex || current.focusZone != HomeFocusZone.CAROUSEL) {
            tabSelectionMemory[current.activeTab] = clamped
            val next = current.copy(
                selectedCarouselIndex = clamped,
                focusZone = HomeFocusZone.CAROUSEL,
                heroActionFocusIndex = 0
            )
            _uiState.value = next
            feedback.onNavigate()
            syncFocusedBackdrop(next.focusedApp?.customBackdropUri)
        }
    }

    fun activateFocusedCarouselItem() {
        val item = _uiState.value.focusedItem ?: return
        activateCarouselItem(item)
    }

    private fun activateCarouselItem(item: HomeCarouselItem) {
        when (item) {
            is HomeCarouselItem.AppTile -> launchApp(item.app.packageName)
            is HomeCarouselItem.LibraryTile -> openLibrary(
                initialFilter = if (item.tab == Ps5Tab.GAMES) LibraryFilter.GAMES else LibraryFilter.MEDIA
            )
        }
    }

    fun launchApp(packageName: String) {
        val now = clockMillis()
        stateStore.update { persisted ->
            val prev = persisted.usageRecords[packageName] ?: AppUsageRecord()
            persisted.copy(
                usageRecords = persisted.usageRecords + (
                    packageName to AppUsageRecord(
                        lastLaunchedMillis = now,
                        launchCount = prev.launchCount + 1
                    )
                    )
            )
        }
        _uiState.value = _uiState.value.copy(overlay = Ps5Overlay.None)
        feedback.onLaunch()
        _effects.tryEmit(LauncherEffect.LaunchPackage(packageName))
    }

    fun openLibrary(initialFilter: LibraryFilter = LibraryFilter.ALL) {
        _uiState.value = _uiState.value.copy(
            overlay = Ps5Overlay.AppLibrary(filter = initialFilter, selectedIndex = 0)
        )
        feedback.onMenuOpen()
    }

    fun updateLibraryFilter(filter: LibraryFilter) {
        val overlay = _uiState.value.overlay as? Ps5Overlay.AppLibrary ?: return
        if (overlay.filter == filter) return
        _uiState.value = _uiState.value.copy(
            overlay = overlay.copy(filter = filter, selectedIndex = 0)
        )
        feedback.onTabSwitch()
    }

    fun cycleLibrarySort() {
        val overlay = _uiState.value.overlay as? Ps5Overlay.AppLibrary ?: return
        val values = LibrarySort.entries
        val nextSort = values[(overlay.sort.ordinal + 1) % values.size]
        _uiState.value = _uiState.value.copy(
            overlay = overlay.copy(sort = nextSort, selectedIndex = 0)
        )
        feedback.onNavigate()
    }

    fun openSearch() {
        _uiState.value = _uiState.value.copy(
            overlay = Ps5Overlay.Search(query = "", selectedIndex = 0)
        )
        feedback.onMenuOpen()
    }

    fun updateSearchQuery(query: String) {
        val overlay = _uiState.value.overlay as? Ps5Overlay.Search ?: return
        _uiState.value = _uiState.value.copy(
            overlay = overlay.copy(query = query, selectedIndex = 0)
        )
    }

    fun openAppOptions(packageName: String) {
        val currentOverlay = _uiState.value.overlay
        val returnTo = if (currentOverlay is Ps5Overlay.AppOptions) {
            currentOverlay.returnOverlay
        } else {
            currentOverlay
        }
        _uiState.value = _uiState.value.copy(
            overlay = Ps5Overlay.AppOptions(
                targetPackage = packageName,
                returnOverlay = returnTo,
                selectedIndex = 0
            )
        )
        feedback.onMenuOpen()
    }

    fun toggleControlCenter() {
        val current = _uiState.value.overlay
        if (current is Ps5Overlay.ControlCenter) {
            _uiState.value = _uiState.value.copy(overlay = Ps5Overlay.None)
            feedback.onMenuClose()
        } else {
            refreshSystemStatus()
            _uiState.value = _uiState.value.copy(
                overlay = Ps5Overlay.ControlCenter(selectedCardIndex = 0)
            )
            feedback.onMenuOpen()
        }
    }

    fun openSettings() {
        refreshSystemStatus()
        _uiState.value = _uiState.value.copy(overlay = Ps5Overlay.Settings)
        feedback.onMenuOpen()
    }

    fun dismissOverlay() {
        val current = _uiState.value.overlay
        if (current is Ps5Overlay.None) return
        val nextOverlay = if (current is Ps5Overlay.AppOptions) {
            current.returnOverlay
        } else {
            Ps5Overlay.None
        }
        _uiState.value = _uiState.value.copy(overlay = nextOverlay)
        feedback.onMenuClose()
    }

    fun executeAppOption(packageName: String, action: AppOptionAction) {
        val app = _uiState.value.allApps.find { it.packageName == packageName } ?: return
        when (action) {
            AppOptionAction.LAUNCH -> launchApp(packageName)
            AppOptionAction.TOGGLE_PIN -> {
                togglePin(packageName)
                dismissOverlay()
            }
            AppOptionAction.TOGGLE_DOCK -> {
                toggleDock(packageName)
                dismissOverlay()
            }
            AppOptionAction.SWITCH_CATEGORY -> {
                val target = if (app.effectiveTab == Ps5Tab.GAMES) Ps5Tab.MEDIA else Ps5Tab.GAMES
                setCategoryOverride(packageName, target)
                dismissOverlay()
            }
            AppOptionAction.SET_CUSTOM_ART -> {
                dismissOverlay()
                _effects.tryEmit(LauncherEffect.PickCustomBackdrop(packageName))
            }
            AppOptionAction.CLEAR_CUSTOM_ART -> {
                setCustomBackdrop(packageName, null)
                dismissOverlay()
            }
            AppOptionAction.TOGGLE_HIDE -> {
                toggleHidden(packageName)
                dismissOverlay()
            }
            AppOptionAction.APP_INFO -> {
                dismissOverlay()
                _effects.tryEmit(LauncherEffect.OpenAppInfo(packageName))
            }
            AppOptionAction.UNINSTALL -> {
                dismissOverlay()
                _effects.tryEmit(LauncherEffect.RequestUninstall(packageName))
            }
        }
    }

    fun selectHomePage(page: Int, playFeedback: Boolean = true) {
        val clamped = page.coerceIn(0, 2)
        val current = _uiState.value
        if (current.activeHomePage == clamped && current.overlay is Ps5Overlay.None) return
        val nextTab = if (clamped == 2) Ps5Tab.MEDIA else Ps5Tab.GAMES
        val next = current.copy(
            activeHomePage = clamped,
            activeTab = nextTab,
            oneUiSelectedIndex = 0,
            overlay = Ps5Overlay.None
        )
        _uiState.value = next
        if (playFeedback) feedback.onTabSwitch()
        syncFocusedBackdrop(next.focusedApp?.customBackdropUri)
    }

    fun togglePin(packageName: String) {
        stateStore.update { persisted ->
            val updatedPins = if (packageName in persisted.pinnedPackages) {
                persisted.pinnedPackages - packageName
            } else {
                persisted.pinnedPackages + packageName
            }
            persisted.copy(pinnedPackages = updatedPins)
        }
        feedback.onPinToggle()
    }

    fun toggleDock(packageName: String) {
        val currentDock = _uiState.value.dockApps.map { it.packageName }
        stateStore.update { persisted ->
            val base = if (persisted.hasCustomizedDock) persisted.dockPackages else currentDock
            val updatedDock = if (packageName in base) {
                base - packageName
            } else {
                (base + packageName).takeLast(4)
            }
            persisted.copy(
                dockPackages = updatedDock,
                hasCustomizedDock = true
            )
        }
        feedback.onPinToggle()
    }

    fun setCategoryOverride(packageName: String, targetTab: Ps5Tab) {
        stateStore.update { persisted ->
            persisted.copy(
                categoryOverrides = persisted.categoryOverrides + (packageName to targetTab)
            )
        }
        feedback.onTabSwitch()
    }

    fun toggleHidden(packageName: String) {
        stateStore.update { persisted ->
            val updatedHidden = if (packageName in persisted.hiddenPackages) {
                persisted.hiddenPackages - packageName
            } else {
                persisted.hiddenPackages + packageName
            }
            persisted.copy(hiddenPackages = updatedHidden)
        }
        feedback.onMenuClose()
    }

    fun setCustomBackdrop(packageName: String, uriString: String?) {
        lastLoadedBackdropUri = null
        stateStore.update { persisted ->
            val updated = if (uriString.isNullOrBlank()) {
                persisted.customBackdropUris - packageName
            } else {
                persisted.customBackdropUris + (packageName to uriString)
            }
            persisted.copy(customBackdropUris = updated)
        }
        feedback.onPinToggle()
    }

    fun requestPickCustomBackdropForFocused() {
        val pkg = _uiState.value.focusedApp?.packageName ?: return
        _effects.tryEmit(LauncherEffect.PickCustomBackdrop(pkg))
    }

    fun triggerSystemShortcut(target: SystemShortcutTarget) {
        _uiState.value = _uiState.value.copy(overlay = Ps5Overlay.None)
        feedback.onMenuOpen()
        _effects.tryEmit(LauncherEffect.OpenSystemShortcut(target))
    }

    // Settings updates
    fun setSoundEnabled(enabled: Boolean) {
        updateSettings { it.copy(soundEnabled = enabled) }
        if (enabled) feedback.onNavigate()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        updateSettings { it.copy(hapticsEnabled = enabled) }
        if (enabled) feedback.onNavigate()
    }

    fun setParticleEffectsEnabled(enabled: Boolean) {
        updateSettings { it.copy(particleEffectsEnabled = enabled) }
        feedback.onNavigate()
    }

    fun setColoredButtonPrompts(enabled: Boolean) {
        updateSettings { it.copy(coloredButtonPrompts = enabled) }
        feedback.onNavigate()
    }

    fun setAmbientPreset(preset: AmbientPreset) {
        updateSettings { it.copy(ambientPreset = preset) }
        feedback.onTabSwitch()
    }

    fun cycleAmbientPreset() {
        val presets = AmbientPreset.entries
        val current = _uiState.value.settings.ambientPreset
        val next = presets[(current.ordinal + 1) % presets.size]
        setAmbientPreset(next)
    }

    fun setOrientationMode(mode: OrientationMode) {
        updateSettings { it.copy(orientationMode = mode) }
        feedback.onTabSwitch()
    }

    fun setLayoutStyle(style: LayoutStyle) {
        updateSettings { it.copy(layoutStyle = style) }
        feedback.onTabSwitch()
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        updateSettings { it.copy(autoCheckUpdates = enabled) }
        feedback.onNavigate()
        if (enabled) maybeAutoCheckForUpdates(force = true)
    }

    fun saveGitHubToken(token: String) {
        val trimmed = token.trim()
        stateStore.update { persisted ->
            persisted.copy(githubToken = trimmed)
        }
        val current = _uiState.value.updateState
        _uiState.value = _uiState.value.copy(
            updateState = current.copy(
                hasTokenConfigured = trimmed.isNotEmpty(),
                requiresAuthToken = false,
                errorMessage = null
            )
        )
        feedback.onPinToggle()
        checkForUpdates(manual = true)
    }

    fun maybeAutoCheckForUpdates(force: Boolean = false) {
        val updater = updaterDataSource ?: return
        val persisted = stateStore.state.value
        if (!force && !persisted.settings.autoCheckUpdates) return
        val sixHoursMillis = 6L * 60L * 60L * 1000L
        val now = clockMillis()
        if (!force && persisted.lastUpdateCheckMillis > 0L && (now - persisted.lastUpdateCheckMillis) < sixHoursMillis) {
            return
        }
        checkForUpdates(manual = false)
    }

    fun checkForUpdates(manual: Boolean = true) {
        val updater = updaterDataSource ?: return
        val currentUpdate = _uiState.value.updateState
        if (currentUpdate.status == UpdateStatus.CHECKING ||
            currentUpdate.status == UpdateStatus.DOWNLOADING
        ) {
            return
        }

        _uiState.value = _uiState.value.copy(
            updateState = currentUpdate.copy(
                currentVersionName = updater.currentVersionName,
                status = UpdateStatus.CHECKING,
                errorMessage = null,
                requiresAuthToken = false
            )
        )

        viewModelScope.launch(mainDispatcher) {
            val token = stateStore.state.value.githubToken
            val result = updater.checkForUpdate(token)
            val now = clockMillis()
            stateStore.update { it.copy(lastUpdateCheckMillis = now) }

            val dismissedTag = stateStore.state.value.dismissedUpdateTag
            val prev = _uiState.value.updateState
            val nextUpdateState = when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    val shouldShowBanner = manual || result.update.tagName != dismissedTag
                    prev.copy(
                        status = UpdateStatus.AVAILABLE,
                        availableUpdate = result.update,
                        lastCheckedMillis = now,
                        errorMessage = null,
                        requiresAuthToken = false,
                        hasTokenConfigured = token.isNotBlank(),
                        showBanner = shouldShowBanner
                    )
                }
                UpdateCheckResult.UpToDate -> prev.copy(
                    status = UpdateStatus.UP_TO_DATE,
                    availableUpdate = null,
                    lastCheckedMillis = now,
                    errorMessage = null,
                    requiresAuthToken = false,
                    hasTokenConfigured = token.isNotBlank(),
                    showBanner = false
                )
                is UpdateCheckResult.AuthRequired -> prev.copy(
                    status = UpdateStatus.ERROR,
                    lastCheckedMillis = now,
                    errorMessage = result.message,
                    requiresAuthToken = true,
                    hasTokenConfigured = token.isNotBlank(),
                    showBanner = false
                )
                is UpdateCheckResult.Failure -> prev.copy(
                    status = UpdateStatus.ERROR,
                    lastCheckedMillis = now,
                    errorMessage = if (manual) result.message else prev.errorMessage,
                    requiresAuthToken = false,
                    hasTokenConfigured = token.isNotBlank(),
                    showBanner = false
                )
            }

            _uiState.value = _uiState.value.copy(updateState = nextUpdateState)
            if (result is UpdateCheckResult.UpdateAvailable && manual) {
                feedback.onPinToggle()
            } else if (manual && result is UpdateCheckResult.UpToDate) {
                feedback.onNavigate()
            }
        }
    }

    fun openUpdateDialog() {
        _uiState.value = _uiState.value.copy(overlay = Ps5Overlay.UpdateDialog)
        feedback.onMenuOpen()
    }

    fun dismissUpdateBanner() {
        val tag = _uiState.value.updateState.availableUpdate?.tagName ?: return
        stateStore.update { it.copy(dismissedUpdateTag = tag) }
        _uiState.value = _uiState.value.copy(
            updateState = _uiState.value.updateState.copy(showBanner = false)
        )
        feedback.onMenuClose()
    }

    fun downloadAvailableUpdate() {
        val updater = updaterDataSource ?: return
        val update = _uiState.value.updateState.availableUpdate ?: return
        if (_uiState.value.updateState.status == UpdateStatus.DOWNLOADING) return

        _uiState.value = _uiState.value.copy(
            updateState = _uiState.value.updateState.copy(
                status = UpdateStatus.DOWNLOADING,
                downloadProgress = 0f,
                downloadedBytes = 0L,
                totalBytes = 0L,
                errorMessage = null
            )
        )
        feedback.onLaunch()

        viewModelScope.launch(mainDispatcher) {
            val token = stateStore.state.value.githubToken
            val result = updater.downloadUpdateApk(
                update = update,
                githubToken = token,
                onProgress = { downloaded, total ->
                    val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    _uiState.value = _uiState.value.copy(
                        updateState = _uiState.value.updateState.copy(
                            status = UpdateStatus.DOWNLOADING,
                            downloadProgress = frac,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    )
                }
            )

            result.fold(
                onSuccess = { apkPath ->
                    _uiState.value = _uiState.value.copy(
                        updateState = _uiState.value.updateState.copy(
                            status = UpdateStatus.READY_TO_INSTALL,
                            downloadProgress = 1f,
                            downloadedApkPath = apkPath,
                            errorMessage = null
                        )
                    )
                    feedback.onPinToggle()
                    _effects.tryEmit(LauncherEffect.InstallApk(apkPath))
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        updateState = _uiState.value.updateState.copy(
                            status = UpdateStatus.ERROR,
                            errorMessage = error.localizedMessage ?: "Failed to download update APK."
                        )
                    )
                }
            )
        }
    }

    fun installDownloadedUpdate() {
        val apkPath = _uiState.value.updateState.downloadedApkPath ?: return
        feedback.onLaunch()
        _effects.tryEmit(LauncherEffect.InstallApk(apkPath))
    }

    fun openUpdateInBrowser() {
        val url = _uiState.value.updateState.availableUpdate?.htmlUrl
            ?: "https://github.com/DC3R/Android-PS5-Launcher/releases/latest"
        _effects.tryEmit(LauncherEffect.OpenUrl(url))
    }

    fun resetCustomizations() {
        stateStore.update { persisted ->
            LauncherPersistedState(
                usageRecords = persisted.usageRecords,
                githubToken = persisted.githubToken,
                lastUpdateCheckMillis = persisted.lastUpdateCheckMillis,
                settings = LauncherSettings()
            )
        }
        feedback.onMenuClose()
    }

    private fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        stateStore.update { persisted ->
            persisted.copy(settings = transform(persisted.settings))
        }
    }

    /**
     * Unified DualSense / Bluetooth controller / D-pad input handler across all PS5 screens & overlays.
     */
    fun handleInputAction(action: Ps5InputAction, libraryColumns: Int = 4): Boolean {
        val state = _uiState.value
        if (action == Ps5InputAction.CONTROL_CENTER) {
            toggleControlCenter()
            return true
        }

        return when (val overlay = state.overlay) {
            is Ps5Overlay.None -> {
                if (state.settings.layoutStyle == LayoutStyle.ONE_UI_PS5) {
                    handleOneUiHomeInput(state, action, columns = 4)
                } else {
                    handleHomeInput(state, action)
                }
            }
            is Ps5Overlay.AppLibrary -> handleLibraryInput(state, overlay, action, libraryColumns.coerceAtLeast(1))
            is Ps5Overlay.Search -> handleSearchInput(state, overlay, action)
            is Ps5Overlay.AppOptions -> handleOptionsInput(state, overlay, action)
            is Ps5Overlay.ControlCenter -> handleControlCenterInput(state, overlay, action)
            is Ps5Overlay.Settings, is Ps5Overlay.UpdateDialog -> {
                if (action == Ps5InputAction.BACK) {
                    dismissOverlay()
                    true
                } else {
                    false
                }
            }
        }
    }

    private fun handleOneUiHomeInput(
        state: LauncherUiState,
        action: Ps5InputAction,
        columns: Int
    ): Boolean {
        val apps = state.activeOneUiPageApps
        return when (action) {
            Ps5InputAction.PREV_TAB -> {
                selectHomePage((state.activeHomePage - 1 + 3) % 3)
                true
            }
            Ps5InputAction.NEXT_TAB -> {
                selectHomePage((state.activeHomePage + 1) % 3)
                true
            }
            Ps5InputAction.SEARCH -> {
                openSearch()
                true
            }
            Ps5InputAction.OPTIONS -> {
                state.focusedApp?.let { openAppOptions(it.packageName) }
                true
            }
            Ps5InputAction.BACK -> {
                if (state.activeHomePage != 0) {
                    selectHomePage(0)
                }
                true
            }
            Ps5InputAction.MOVE_LEFT -> {
                if (apps.isNotEmpty()) {
                    val nextIdx = (state.oneUiSelectedIndex - 1).coerceIn(0, apps.lastIndex)
                    if (nextIdx != state.oneUiSelectedIndex) {
                        val next = state.copy(oneUiSelectedIndex = nextIdx)
                        _uiState.value = next
                        feedback.onNavigate()
                        syncFocusedBackdrop(next.focusedApp?.customBackdropUri)
                    }
                }
                true
            }
            Ps5InputAction.MOVE_RIGHT -> {
                if (apps.isNotEmpty()) {
                    val nextIdx = (state.oneUiSelectedIndex + 1).coerceIn(0, apps.lastIndex)
                    if (nextIdx != state.oneUiSelectedIndex) {
                        val next = state.copy(oneUiSelectedIndex = nextIdx)
                        _uiState.value = next
                        feedback.onNavigate()
                        syncFocusedBackdrop(next.focusedApp?.customBackdropUri)
                    }
                }
                true
            }
            Ps5InputAction.MOVE_UP -> {
                if (apps.isNotEmpty()) {
                    val nextIdx = (state.oneUiSelectedIndex - columns).coerceIn(0, apps.lastIndex)
                    if (nextIdx != state.oneUiSelectedIndex) {
                        val next = state.copy(oneUiSelectedIndex = nextIdx)
                        _uiState.value = next
                        feedback.onNavigate()
                        syncFocusedBackdrop(next.focusedApp?.customBackdropUri)
                    }
                }
                true
            }
            Ps5InputAction.MOVE_DOWN -> {
                if (apps.isNotEmpty()) {
                    val nextIdx = (state.oneUiSelectedIndex + columns).coerceIn(0, apps.lastIndex)
                    if (nextIdx != state.oneUiSelectedIndex) {
                        val next = state.copy(oneUiSelectedIndex = nextIdx)
                        _uiState.value = next
                        feedback.onNavigate()
                        syncFocusedBackdrop(next.focusedApp?.customBackdropUri)
                    }
                }
                true
            }
            Ps5InputAction.CONFIRM -> {
                apps.getOrNull(state.oneUiSelectedIndex)?.let { launchApp(it.packageName) }
                    ?: openLibrary(LibraryFilter.ALL)
                true
            }
            Ps5InputAction.CONTROL_CENTER -> {
                toggleControlCenter()
                true
            }
        }
    }

    private fun handleHomeInput(state: LauncherUiState, action: Ps5InputAction): Boolean {
        when (action) {
            Ps5InputAction.PREV_TAB -> {
                selectTab(if (state.activeTab == Ps5Tab.MEDIA) Ps5Tab.GAMES else Ps5Tab.MEDIA)
                return true
            }
            Ps5InputAction.NEXT_TAB -> {
                selectTab(if (state.activeTab == Ps5Tab.GAMES) Ps5Tab.MEDIA else Ps5Tab.GAMES)
                return true
            }
            Ps5InputAction.SEARCH -> {
                openSearch()
                return true
            }
            Ps5InputAction.OPTIONS -> {
                state.focusedApp?.let { openAppOptions(it.packageName) }
                return true
            }
            Ps5InputAction.BACK -> {
                if (state.focusZone != HomeFocusZone.CAROUSEL) {
                    _uiState.value = state.copy(focusZone = HomeFocusZone.CAROUSEL)
                    feedback.onNavigate()
                }
                // Home Launcher consumes Back on root home screen
                return true
            }
            Ps5InputAction.MOVE_UP -> {
                val nextZone = when (state.focusZone) {
                    HomeFocusZone.HERO_ACTIONS -> HomeFocusZone.CAROUSEL
                    HomeFocusZone.CAROUSEL -> HomeFocusZone.TOP_BAR
                    HomeFocusZone.TOP_BAR -> HomeFocusZone.TOP_BAR
                }
                if (nextZone != state.focusZone) {
                    val topIdx = if (state.activeTab == Ps5Tab.GAMES) 0 else 1
                    _uiState.value = state.copy(
                        focusZone = nextZone,
                        topBarFocusIndex = if (nextZone == HomeFocusZone.TOP_BAR) topIdx else state.topBarFocusIndex
                    )
                    feedback.onNavigate()
                }
                return true
            }
            Ps5InputAction.MOVE_DOWN -> {
                val nextZone = when (state.focusZone) {
                    HomeFocusZone.TOP_BAR -> HomeFocusZone.CAROUSEL
                    HomeFocusZone.CAROUSEL -> HomeFocusZone.HERO_ACTIONS
                    HomeFocusZone.HERO_ACTIONS -> HomeFocusZone.HERO_ACTIONS
                }
                if (nextZone != state.focusZone) {
                    _uiState.value = state.copy(
                        focusZone = nextZone,
                        heroActionFocusIndex = 0
                    )
                    feedback.onNavigate()
                }
                return true
            }
            Ps5InputAction.MOVE_LEFT -> {
                when (state.focusZone) {
                    HomeFocusZone.CAROUSEL -> {
                        if (state.selectedCarouselIndex > 0) {
                            selectCarouselIndex(state.selectedCarouselIndex - 1)
                        }
                    }
                    HomeFocusZone.HERO_ACTIONS -> {
                        val maxHeroIdx = if (state.focusedApp != null) 2 else 0
                        val nextIdx = (state.heroActionFocusIndex - 1).coerceIn(0, maxHeroIdx)
                        if (nextIdx != state.heroActionFocusIndex) {
                            _uiState.value = state.copy(heroActionFocusIndex = nextIdx)
                            feedback.onNavigate()
                        }
                    }
                    HomeFocusZone.TOP_BAR -> {
                        val nextIdx = (state.topBarFocusIndex - 1).coerceIn(0, 3)
                        if (nextIdx != state.topBarFocusIndex) {
                            _uiState.value = state.copy(topBarFocusIndex = nextIdx)
                            if (nextIdx == 0) selectTab(Ps5Tab.GAMES)
                            else if (nextIdx == 1) selectTab(Ps5Tab.MEDIA)
                            else feedback.onNavigate()
                        }
                    }
                }
                return true
            }
            Ps5InputAction.MOVE_RIGHT -> {
                when (state.focusZone) {
                    HomeFocusZone.CAROUSEL -> {
                        if (state.selectedCarouselIndex < state.carouselItems.lastIndex) {
                            selectCarouselIndex(state.selectedCarouselIndex + 1)
                        }
                    }
                    HomeFocusZone.HERO_ACTIONS -> {
                        val maxHeroIdx = if (state.focusedApp != null) 2 else 0
                        val nextIdx = (state.heroActionFocusIndex + 1).coerceIn(0, maxHeroIdx)
                        if (nextIdx != state.heroActionFocusIndex) {
                            _uiState.value = state.copy(heroActionFocusIndex = nextIdx)
                            feedback.onNavigate()
                        }
                    }
                    HomeFocusZone.TOP_BAR -> {
                        val nextIdx = (state.topBarFocusIndex + 1).coerceIn(0, 3)
                        if (nextIdx != state.topBarFocusIndex) {
                            _uiState.value = state.copy(topBarFocusIndex = nextIdx)
                            if (nextIdx == 0) selectTab(Ps5Tab.GAMES)
                            else if (nextIdx == 1) selectTab(Ps5Tab.MEDIA)
                            else feedback.onNavigate()
                        }
                    }
                }
                return true
            }
            Ps5InputAction.CONFIRM -> {
                when (state.focusZone) {
                    HomeFocusZone.CAROUSEL -> activateFocusedCarouselItem()
                    HomeFocusZone.HERO_ACTIONS -> {
                        val app = state.focusedApp
                        if (app == null) {
                            activateFocusedCarouselItem()
                        } else {
                            when (state.heroActionFocusIndex) {
                                0 -> launchApp(app.packageName)
                                1 -> openAppOptions(app.packageName)
                                2 -> requestPickCustomBackdropForFocused()
                            }
                        }
                    }
                    HomeFocusZone.TOP_BAR -> {
                        when (state.topBarFocusIndex) {
                            0 -> selectTab(Ps5Tab.GAMES)
                            1 -> selectTab(Ps5Tab.MEDIA)
                            2 -> openSearch()
                            3 -> openSettings()
                        }
                    }
                }
                return true
            }
            Ps5InputAction.CONTROL_CENTER -> {
                toggleControlCenter()
                return true
            }
        }
    }

    private fun handleLibraryInput(
        state: LauncherUiState,
        overlay: Ps5Overlay.AppLibrary,
        action: Ps5InputAction,
        columns: Int
    ): Boolean {
        val apps = state.filteredLibraryApps(overlay.filter, overlay.sort)
        val filters = LibraryFilter.entries
        return when (action) {
            Ps5InputAction.BACK -> {
                dismissOverlay()
                true
            }
            Ps5InputAction.SEARCH -> {
                openSearch()
                true
            }
            Ps5InputAction.PREV_TAB -> {
                val prev = filters[(overlay.filter.ordinal - 1 + filters.size) % filters.size]
                updateLibraryFilter(prev)
                true
            }
            Ps5InputAction.NEXT_TAB -> {
                val next = filters[(overlay.filter.ordinal + 1) % filters.size]
                updateLibraryFilter(next)
                true
            }
            Ps5InputAction.MOVE_LEFT -> {
                if (apps.isNotEmpty()) {
                    val next = (overlay.selectedIndex - 1).coerceIn(0, apps.lastIndex)
                    if (next != overlay.selectedIndex) {
                        _uiState.value = state.copy(overlay = overlay.copy(selectedIndex = next))
                        feedback.onNavigate()
                    }
                }
                true
            }
            Ps5InputAction.MOVE_RIGHT -> {
                if (apps.isNotEmpty()) {
                    val next = (overlay.selectedIndex + 1).coerceIn(0, apps.lastIndex)
                    if (next != overlay.selectedIndex) {
                        _uiState.value = state.copy(overlay = overlay.copy(selectedIndex = next))
                        feedback.onNavigate()
                    }
                }
                true
            }
            Ps5InputAction.MOVE_UP -> {
                if (apps.isNotEmpty()) {
                    val next = (overlay.selectedIndex - columns).coerceIn(0, apps.lastIndex)
                    if (next != overlay.selectedIndex) {
                        _uiState.value = state.copy(overlay = overlay.copy(selectedIndex = next))
                        feedback.onNavigate()
                    }
                }
                true
            }
            Ps5InputAction.MOVE_DOWN -> {
                if (apps.isNotEmpty()) {
                    val next = (overlay.selectedIndex + columns).coerceIn(0, apps.lastIndex)
                    if (next != overlay.selectedIndex) {
                        _uiState.value = state.copy(overlay = overlay.copy(selectedIndex = next))
                        feedback.onNavigate()
                    }
                }
                true
            }
            Ps5InputAction.CONFIRM -> {
                apps.getOrNull(overlay.selectedIndex)?.let { launchApp(it.packageName) }
                true
            }
            Ps5InputAction.OPTIONS -> {
                apps.getOrNull(overlay.selectedIndex)?.let { openAppOptions(it.packageName) }
                true
            }
            Ps5InputAction.CONTROL_CENTER -> {
                toggleControlCenter()
                true
            }
        }
    }

    private fun handleSearchInput(
        state: LauncherUiState,
        overlay: Ps5Overlay.Search,
        action: Ps5InputAction
    ): Boolean {
        val results = state.searchApps(overlay.query)
        return when (action) {
            Ps5InputAction.BACK -> {
                dismissOverlay()
                true
            }
            Ps5InputAction.MOVE_DOWN, Ps5InputAction.MOVE_RIGHT -> {
                if (results.isNotEmpty()) {
                    val next = (overlay.selectedIndex + 1).coerceIn(0, results.lastIndex)
                    _uiState.value = state.copy(overlay = overlay.copy(selectedIndex = next))
                    feedback.onNavigate()
                }
                true
            }
            Ps5InputAction.MOVE_UP, Ps5InputAction.MOVE_LEFT -> {
                if (results.isNotEmpty()) {
                    val next = (overlay.selectedIndex - 1).coerceIn(0, results.lastIndex)
                    _uiState.value = state.copy(overlay = overlay.copy(selectedIndex = next))
                    feedback.onNavigate()
                }
                true
            }
            Ps5InputAction.CONFIRM -> {
                results.getOrNull(overlay.selectedIndex)?.let { launchApp(it.packageName) }
                true
            }
            Ps5InputAction.OPTIONS -> {
                results.getOrNull(overlay.selectedIndex)?.let { openAppOptions(it.packageName) }
                true
            }
            else -> false
        }
    }

    private fun handleOptionsInput(
        state: LauncherUiState,
        overlay: Ps5Overlay.AppOptions,
        action: Ps5InputAction
    ): Boolean {
        val app = state.allApps.find { it.packageName == overlay.targetPackage }
        val entries = app?.let { state.optionsForApp(it) }.orEmpty()
        return when (action) {
            Ps5InputAction.BACK, Ps5InputAction.OPTIONS -> {
                dismissOverlay()
                true
            }
            Ps5InputAction.MOVE_DOWN -> {
                if (entries.isNotEmpty()) {
                    val next = (overlay.selectedIndex + 1).coerceIn(0, entries.lastIndex)
                    _uiState.value = state.copy(overlay = overlay.copy(selectedIndex = next))
                    feedback.onNavigate()
                }
                true
            }
            Ps5InputAction.MOVE_UP -> {
                if (entries.isNotEmpty()) {
                    val next = (overlay.selectedIndex - 1).coerceIn(0, entries.lastIndex)
                    _uiState.value = state.copy(overlay = overlay.copy(selectedIndex = next))
                    feedback.onNavigate()
                }
                true
            }
            Ps5InputAction.CONFIRM -> {
                val chosen = entries.getOrNull(overlay.selectedIndex)
                if (app != null && chosen != null) {
                    executeAppOption(app.packageName, chosen.action)
                }
                true
            }
            else -> false
        }
    }

    private fun handleControlCenterInput(
        state: LauncherUiState,
        overlay: Ps5Overlay.ControlCenter,
        action: Ps5InputAction
    ): Boolean {
        val cardCount = 6
        return when (action) {
            Ps5InputAction.BACK, Ps5InputAction.CONTROL_CENTER -> {
                dismissOverlay()
                true
            }
            Ps5InputAction.MOVE_LEFT -> {
                val next = (overlay.selectedCardIndex - 1).coerceIn(0, cardCount - 1)
                if (next != overlay.selectedCardIndex) {
                    _uiState.value = state.copy(overlay = overlay.copy(selectedCardIndex = next))
                    feedback.onNavigate()
                }
                true
            }
            Ps5InputAction.MOVE_RIGHT -> {
                val next = (overlay.selectedCardIndex + 1).coerceIn(0, cardCount - 1)
                if (next != overlay.selectedCardIndex) {
                    _uiState.value = state.copy(overlay = overlay.copy(selectedCardIndex = next))
                    feedback.onNavigate()
                }
                true
            }
            Ps5InputAction.CONFIRM -> {
                when (overlay.selectedCardIndex) {
                    0 -> {
                        dismissOverlay()
                        selectCarouselIndex(0)
                    }
                    1 -> openLibrary(LibraryFilter.ALL)
                    2 -> setSoundEnabled(!state.settings.soundEnabled)
                    3 -> triggerSystemShortcut(SystemShortcutTarget.BLUETOOTH)
                    4 -> cycleAmbientPreset()
                    5 -> openSettings()
                }
                true
            }
            else -> false
        }
    }

    override fun onCleared() {
        super.onCleared()
        feedback.release()
    }

    class Factory(
        private val catalogDataSource: AppCatalogDataSource,
        private val stateStore: LauncherStateStore,
        private val feedback: Ps5Feedback,
        private val updaterDataSource: AppUpdaterDataSource? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(
                catalogDataSource = catalogDataSource,
                stateStore = stateStore,
                feedback = feedback,
                updaterDataSource = updaterDataSource
            ) as T
        }
    }
}
