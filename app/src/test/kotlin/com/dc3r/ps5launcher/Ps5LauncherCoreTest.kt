package com.dc3r.ps5launcher

import android.content.pm.ApplicationInfo
import android.view.KeyEvent
import androidx.compose.ui.graphics.ImageBitmap
import com.dc3r.ps5launcher.audio.Ps5Sfx
import com.dc3r.ps5launcher.audio.Ps5SoundSynthesizer
import com.dc3r.ps5launcher.data.AppCatalogDataSource
import com.dc3r.ps5launcher.data.AppColorExtractor
import com.dc3r.ps5launcher.data.AppUpdaterDataSource
import com.dc3r.ps5launcher.data.GameClassifier
import com.dc3r.ps5launcher.data.GitHubReleaseParser
import com.dc3r.ps5launcher.data.InMemoryLauncherStateStore
import com.dc3r.ps5launcher.data.UpdateCheckResult
import com.dc3r.ps5launcher.input.Ps5ControllerInput
import com.dc3r.ps5launcher.input.Ps5InputAction
import com.dc3r.ps5launcher.model.AvailableUpdate
import com.dc3r.ps5launcher.model.DeviceTelemetry
import com.dc3r.ps5launcher.model.HomeCarouselItem
import com.dc3r.ps5launcher.model.LayoutStyle
import com.dc3r.ps5launcher.model.LibraryFilter
import com.dc3r.ps5launcher.model.Ps5Tab
import com.dc3r.ps5launcher.model.RawInstalledApp
import com.dc3r.ps5launcher.model.UpdateStatus
import com.dc3r.ps5launcher.ui.LauncherEffect
import com.dc3r.ps5launcher.ui.LauncherViewModel
import com.dc3r.ps5launcher.ui.Ps5Overlay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class Ps5LauncherCoreTest {

    @Test
    fun `GameClassifier identifies manifest games and known gaming packages`() {
        assertTrue(
            GameClassifier.isGame(
                packageName = "com.studio.anygame",
                manifestCategory = ApplicationInfo.CATEGORY_GAME
            )
        )
        assertTrue(
            GameClassifier.isGame(
                packageName = "com.playstation.remoteplay",
                manifestCategory = ApplicationInfo.CATEGORY_UNDEFINED
            )
        )
        assertTrue(
            GameClassifier.isGame(
                packageName = "com.HoYoverse.hkrpgoversea",
                manifestCategory = ApplicationInfo.CATEGORY_UNDEFINED
            )
        )
        assertFalse(
            GameClassifier.isGame(
                packageName = "com.spotify.music",
                manifestCategory = ApplicationInfo.CATEGORY_AUDIO
            )
        )
        assertFalse(
            GameClassifier.isGame(
                packageName = "com.discord",
                manifestCategory = ApplicationInfo.CATEGORY_SOCIAL
            )
        )
    }

    @Test
    fun `AppColorExtractor extracts vibrant dominant hue and ignores monochrome noise`() {
        val vividBlue = 0xFF0072CE.toInt()
        val pureWhite = 0xFFFFFFFF.toInt()
        val darkGray = 0xFF1A1A1A.toInt()
        val pixels = IntArray(64) { index ->
            when {
                index < 24 -> pureWhite
                index < 44 -> darkGray
                else -> vividBlue
            }
        }

        val (primary, secondary) = AppColorExtractor.extractPaletteFromPixels(pixels, "com.test.blue")
        val blueChannel = primary and 0xFF
        val redChannel = (primary ushr 16) and 0xFF
        assertTrue("Expected extracted primary color to remain blue-dominant", blueChannel > redChannel)
        assertEquals(0xFF, (secondary ushr 24) and 0xFF)
    }

    @Test
    fun `Ps5SoundSynthesizer generates valid PCM16 RIFF WAVE buffers for all UI tones`() {
        for (sfx in Ps5Sfx.entries) {
            val wav = Ps5SoundSynthesizer.synthesizeWavBytes(sfx)
            assertTrue("WAV file for $sfx should exceed 44-byte header", wav.size > 1000)
            assertEquals("RIFF", String(wav, 0, 4))
            assertEquals("WAVE", String(wav, 8, 4))
            assertEquals("fmt ", String(wav, 12, 4))
            assertEquals("data", String(wav, 36, 4))

            val buffer = ByteBuffer.wrap(wav, 44, wav.size - 44).order(ByteOrder.LITTLE_ENDIAN)
            var peakAbs = 0
            while (buffer.remaining() >= 2) {
                val sample = kotlin.math.abs(buffer.short.toInt())
                if (sample > peakAbs) peakAbs = sample
            }
            assertTrue("Expected audible non-zero waveform for $sfx", peakAbs > 1500)
        }
    }

    @Test
    fun `Ps5ControllerInput maps DualSense face buttons and bumpers accurately`() {
        assertEquals(Ps5InputAction.CONFIRM, Ps5ControllerInput.mapKeyCode(KeyEvent.KEYCODE_BUTTON_A))
        assertEquals(Ps5InputAction.BACK, Ps5ControllerInput.mapKeyCode(KeyEvent.KEYCODE_BUTTON_B))
        assertEquals(Ps5InputAction.OPTIONS, Ps5ControllerInput.mapKeyCode(KeyEvent.KEYCODE_BUTTON_X))
        assertEquals(Ps5InputAction.SEARCH, Ps5ControllerInput.mapKeyCode(KeyEvent.KEYCODE_BUTTON_Y))
        assertEquals(Ps5InputAction.PREV_TAB, Ps5ControllerInput.mapKeyCode(KeyEvent.KEYCODE_BUTTON_L1))
        assertEquals(Ps5InputAction.NEXT_TAB, Ps5ControllerInput.mapKeyCode(KeyEvent.KEYCODE_BUTTON_R1))
        assertEquals(
            Ps5InputAction.CONTROL_CENTER,
            Ps5ControllerInput.mapKeyCode(KeyEvent.KEYCODE_BUTTON_MODE)
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `One UI x PS5 layout populates Samsung dock, home grid, pages, and dock customization`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val fakeApps = listOf(
            sampleRawApp("com.samsung.android.messaging", "Messages", isGame = false),
            sampleRawApp("com.microsoft.emmx", "Edge", isGame = false),
            sampleRawApp("com.samsung.android.dialer", "Phone", isGame = false),
            sampleRawApp("com.sec.android.app.camera", "Camera", isGame = false),
            sampleRawApp("com.playstation.remoteplay", "PS Remote Play", isGame = true),
            sampleRawApp("com.mojang.minecraftpe", "Minecraft", isGame = true),
            sampleRawApp("com.spotify.music", "Spotify", isGame = false),
            sampleRawApp("com.android.vending", "Play Store", isGame = false)
        )

        val fakeCatalog = object : AppCatalogDataSource {
            override suspend fun loadInstalledApps(): List<RawInstalledApp> = fakeApps
            override suspend fun loadCustomBackdrop(uriString: String): ImageBitmap? = null
            override suspend fun readDeviceTelemetry(): DeviceTelemetry = DeviceTelemetry(
                batteryPercent = 72,
                isCharging = false,
                isDefaultLauncher = true
            )
        }

        val vm = LauncherViewModel(
            catalogDataSource = fakeCatalog,
            stateStore = InMemoryLauncherStateStore(),
            mainDispatcher = dispatcher
        )

        val initial = vm.uiState.value
        assertEquals(LayoutStyle.ONE_UI_PS5, initial.settings.layoutStyle)
        assertEquals(0, initial.activeHomePage)

        // Default One UI dock order: Messages, Edge, Phone, Camera
        assertEquals(
            listOf(
                "com.samsung.android.messaging",
                "com.microsoft.emmx",
                "com.samsung.android.dialer",
                "com.sec.android.app.camera"
            ),
            initial.dockApps.map { it.packageName }
        )

        // Non-docked apps populate the Home 4-column grid
        assertEquals(4, initial.homeGridApps.size)
        assertTrue(initial.homeGridApps.none { it.isDocked })

        // R1 switches across One UI pages: Home (0) -> Games (1) -> Media (2)
        vm.handleInputAction(Ps5InputAction.NEXT_TAB)
        assertEquals(1, vm.uiState.value.activeHomePage)
        assertEquals(2, vm.uiState.value.gamesApps.size)

        vm.handleInputAction(Ps5InputAction.NEXT_TAB)
        assertEquals(2, vm.uiState.value.activeHomePage)
        assertEquals(6, vm.uiState.value.mediaApps.size)

        // Pin Spotify to Bottom Dock -> keeps max 4 dock items and includes Spotify
        vm.toggleDock("com.spotify.music")
        val updatedDock = vm.uiState.value.dockApps.map { it.packageName }
        assertEquals(4, updatedDock.size)
        assertTrue("com.spotify.music" in updatedDock)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `Classic PS5 layout organizes tabs, pins, category overrides, and controller navigation`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val fakeApps = listOf(
            sampleRawApp("com.playstation.remoteplay", "PS Remote Play", isGame = true),
            sampleRawApp("com.mojang.minecraftpe", "Minecraft", isGame = true),
            sampleRawApp("com.netflix.mediaclient", "Netflix", isGame = false),
            sampleRawApp("com.spotify.music", "Spotify", isGame = false)
        )

        val fakeCatalog = object : AppCatalogDataSource {
            override suspend fun loadInstalledApps(): List<RawInstalledApp> = fakeApps
            override suspend fun loadCustomBackdrop(uriString: String): ImageBitmap? = null
            override suspend fun readDeviceTelemetry(): DeviceTelemetry = DeviceTelemetry(
                batteryPercent = 88,
                isCharging = true,
                isDefaultLauncher = true
            )
        }

        val store = InMemoryLauncherStateStore()
        var fakeClock = 1_700_000_000_000L
        val vm = LauncherViewModel(
            catalogDataSource = fakeCatalog,
            stateStore = store,
            clockMillis = { fakeClock },
            mainDispatcher = dispatcher
        )
        vm.setLayoutStyle(LayoutStyle.CLASSIC_PS5)

        // Starts on GAMES tab with 2 games + 1 App Library tile
        val initial = vm.uiState.value
        assertFalse(initial.isLoading)
        assertEquals(Ps5Tab.GAMES, initial.activeTab)
        assertEquals(3, initial.carouselItems.size)
        assertEquals("Minecraft", initial.focusedApp?.label)
        assertTrue(initial.carouselItems.last() is HomeCarouselItem.LibraryTile)

        // Pin PS Remote Play -> moves to index 0 ahead of Minecraft
        vm.togglePin("com.playstation.remoteplay")
        val afterPin = vm.uiState.value
        val firstTile = afterPin.carouselItems.first() as HomeCarouselItem.AppTile
        assertEquals("com.playstation.remoteplay", firstTile.app.packageName)
        assertTrue(firstTile.app.isPinned)

        // Press R1 -> switches to MEDIA tab
        vm.handleInputAction(Ps5InputAction.NEXT_TAB)
        assertEquals(Ps5Tab.MEDIA, vm.uiState.value.activeTab)
        assertEquals("Netflix", vm.uiState.value.focusedApp?.label)

        // Move Spotify from MEDIA to GAMES via category override
        vm.setCategoryOverride("com.spotify.music", Ps5Tab.GAMES)
        assertEquals(3, vm.uiState.value.gamesCount)
        assertEquals(1, vm.uiState.value.mediaCount)

        // Navigate D-pad right onto Library tile and press Cross (CONFIRM) -> opens App Library
        vm.handleInputAction(Ps5InputAction.MOVE_RIGHT)
        assertTrue(vm.uiState.value.focusedItem is HomeCarouselItem.LibraryTile)
        vm.handleInputAction(Ps5InputAction.CONFIRM)
        val libOverlay = vm.uiState.value.overlay as? Ps5Overlay.AppLibrary
        assertNotNull(libOverlay)
        assertEquals(LibraryFilter.MEDIA, libOverlay?.filter)

        // Press PS Button -> toggles Control Center
        vm.handleInputAction(Ps5InputAction.CONTROL_CENTER)
        assertTrue(vm.uiState.value.overlay is Ps5Overlay.ControlCenter)

        // Launch an app and verify usage tracking & emitted LaunchPackage effect
        fakeClock += 60_000L
        var emittedEffect: LauncherEffect? = null
        val collectJob = launch(dispatcher) {
            emittedEffect = vm.effects.first()
        }
        vm.launchApp("com.netflix.mediaclient")
        collectJob.cancel()

        assertEquals(LauncherEffect.LaunchPackage("com.netflix.mediaclient"), emittedEffect)
        assertEquals(1, vm.uiState.value.recentApps.size)
        assertEquals("com.netflix.mediaclient", vm.uiState.value.recentApps.first().packageName)
        assertEquals(1, vm.uiState.value.recentApps.first().launchCount)
    }

    @Test
    fun `GitHubReleaseParser compares semantic versions accurately`() {
        assertTrue(GitHubReleaseParser.isNewerVersion("v1.2.0", "1.1.0"))
        assertTrue(GitHubReleaseParser.isNewerVersion("1.10.0", "1.2.9"))
        assertTrue(GitHubReleaseParser.isNewerVersion("2.0", "1.9.9"))
        assertFalse(GitHubReleaseParser.isNewerVersion("v1.2.0", "1.2.0"))
        assertFalse(GitHubReleaseParser.isNewerVersion("v1.1.0", "1.2.0"))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `LauncherViewModel detects GitHub update, shows banner, and triggers APK install`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val fakeCatalog = object : AppCatalogDataSource {
            override suspend fun loadInstalledApps(): List<RawInstalledApp> = emptyList()
            override suspend fun loadCustomBackdrop(uriString: String): ImageBitmap? = null
            override suspend fun readDeviceTelemetry(): DeviceTelemetry = DeviceTelemetry()
        }

        val fakeUpdate = AvailableUpdate(
            tagName = "v1.3.0",
            versionName = "1.3.0",
            title = "PS5 Launcher v1.3.0",
            releaseNotes = "Added new DualSense theme.",
            htmlUrl = "https://github.com/DC3R/Android-PS5-Launcher/releases/tag/v1.3.0",
            apkDownloadUrl = "https://example.com/PS5-Launcher.apk",
            isRepoApiDownload = false
        )

        val fakeUpdater = object : AppUpdaterDataSource {
            override val currentVersionName: String = "1.2.0"
            override suspend fun checkForUpdate(githubToken: String): UpdateCheckResult =
                UpdateCheckResult.UpdateAvailable(fakeUpdate)

            override suspend fun downloadUpdateApk(
                update: AvailableUpdate,
                githubToken: String,
                onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
            ): Result<String> {
                onProgress(500_000L, 1_000_000L)
                onProgress(1_000_000L, 1_000_000L)
                return Result.success("/cache/updates/PS5-Launcher-v1.3.0.apk")
            }
        }

        val vm = LauncherViewModel(
            catalogDataSource = fakeCatalog,
            stateStore = InMemoryLauncherStateStore(),
            updaterDataSource = fakeUpdater,
            clockMillis = { 1_700_000_000_000L },
            mainDispatcher = dispatcher
        )

        // Auto-check on start finds v1.3.0 and shows the Home update banner
        val afterCheck = vm.uiState.value.updateState
        assertEquals(UpdateStatus.AVAILABLE, afterCheck.status)
        assertTrue(afterCheck.showBanner)
        assertTrue(afterCheck.hasUpdateAvailable)
        assertEquals("1.3.0", afterCheck.availableUpdate?.versionName)

        // Dismiss banner -> hides toast, keeps update badge available
        vm.dismissUpdateBanner()
        assertFalse(vm.uiState.value.updateState.showBanner)
        assertTrue(vm.uiState.value.updateState.hasUpdateAvailable)

        // Download & verify InstallApk effect emitted
        var emittedEffect: LauncherEffect? = null
        val job = launch(dispatcher) {
            emittedEffect = vm.effects.first()
        }
        vm.downloadAvailableUpdate()
        job.cancel()

        assertEquals(UpdateStatus.READY_TO_INSTALL, vm.uiState.value.updateState.status)
        assertEquals(
            LauncherEffect.InstallApk("/cache/updates/PS5-Launcher-v1.3.0.apk"),
            emittedEffect
        )
    }

    private fun sampleRawApp(pkg: String, label: String, isGame: Boolean): RawInstalledApp {
        return RawInstalledApp(
            packageName = pkg,
            activityName = "$pkg.MainActivity",
            label = label,
            isDetectedGame = isGame,
            isSystemApp = false,
            versionName = "1.2.0",
            installedAtMillis = 1_600_000_000_000L,
            updatedAtMillis = 1_600_000_000_000L,
            primaryColorArgb = 0xFF0072CE.toInt(),
            secondaryColorArgb = 0xFF08142E.toInt(),
            iconBitmap = null
        )
    }
}
