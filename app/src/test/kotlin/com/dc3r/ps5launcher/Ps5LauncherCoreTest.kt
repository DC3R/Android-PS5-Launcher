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
    fun `Pure PS5 layout unlocks start screen and organizes Games, Media, and Apps tabs`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val fakeApps = listOf(
            sampleRawApp("com.playstation.remoteplay", "PS Remote Play", isGame = true),
            sampleRawApp("com.mojang.minecraftpe", "Minecraft", isGame = true),
            sampleRawApp("com.netflix.mediaclient", "Netflix", isGame = false),
            sampleRawApp("com.spotify.music", "Spotify", isGame = false),
            sampleRawApp("com.google.android.apps.messaging", "Messages", isGame = false),
            sampleRawApp("com.microsoft.emmx", "Edge", isGame = false)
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

        // Starts with PS5 cosmic Start Screen enabled
        assertTrue(vm.uiState.value.showStartScreen)
        vm.handleInputAction(Ps5InputAction.CONFIRM)
        assertFalse(vm.uiState.value.showStartScreen)

        // Auto-selects APPS tab with Edge & Messages + Library tile
        assertEquals(Ps5Tab.APPS, vm.uiState.value.activeTab)
        assertEquals(2, vm.uiState.value.appsCount)
        assertEquals(2, vm.uiState.value.mediaCount)
        assertEquals(2, vm.uiState.value.gamesCount)
        assertEquals(3, vm.uiState.value.carouselItems.size)
        assertTrue(vm.uiState.value.carouselItems.last() is HomeCarouselItem.LibraryTile)

        // Press R1 -> wraps from APPS to GAMES
        vm.handleInputAction(Ps5InputAction.NEXT_TAB)
        assertEquals(Ps5Tab.GAMES, vm.uiState.value.activeTab)
        assertEquals("Minecraft", vm.uiState.value.focusedApp?.label)

        // Pin PS Remote Play -> jumps to index 0
        vm.togglePin("com.playstation.remoteplay")
        val firstTile = vm.uiState.value.carouselItems.first() as HomeCarouselItem.AppTile
        assertEquals("com.playstation.remoteplay", firstTile.app.packageName)
        assertTrue(firstTile.app.isPinned)

        // Press R1 -> switches to MEDIA tab
        vm.handleInputAction(Ps5InputAction.NEXT_TAB)
        assertEquals(Ps5Tab.MEDIA, vm.uiState.value.activeTab)
        assertEquals("Netflix", vm.uiState.value.focusedApp?.label)

        // Override Spotify into GAMES
        vm.setCategoryOverride("com.spotify.music", Ps5Tab.GAMES)
        assertEquals(3, vm.uiState.value.gamesCount)
        assertEquals(1, vm.uiState.value.mediaCount)

        // Move right onto Library tile and confirm -> opens App Library filtered to Media
        vm.handleInputAction(Ps5InputAction.MOVE_RIGHT)
        assertTrue(vm.uiState.value.focusedItem is HomeCarouselItem.LibraryTile)
        vm.handleInputAction(Ps5InputAction.CONFIRM)
        val libOverlay = vm.uiState.value.overlay as? Ps5Overlay.AppLibrary
        assertNotNull(libOverlay)
        assertEquals(LibraryFilter.MEDIA, libOverlay?.filter)

        // Press PS button -> Control Center
        vm.handleInputAction(Ps5InputAction.CONTROL_CENTER)
        assertTrue(vm.uiState.value.overlay is Ps5Overlay.ControlCenter)

        // Launch Netflix -> tracks recent usage & emits LaunchPackage effect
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
    }

    @Test
    fun `GitHubReleaseParser compares semantic versions accurately`() {
        assertTrue(GitHubReleaseParser.isNewerVersion("v2.0.0", "1.2.0"))
        assertTrue(GitHubReleaseParser.isNewerVersion("1.10.0", "1.2.9"))
        assertTrue(GitHubReleaseParser.isNewerVersion("2.0", "1.9.9"))
        assertFalse(GitHubReleaseParser.isNewerVersion("v2.0.0", "2.0.0"))
        assertFalse(GitHubReleaseParser.isNewerVersion("v1.9.0", "2.0.0"))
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
            tagName = "v2.1.0",
            versionName = "2.1.0",
            title = "PS5 Launcher v2.1.0",
            releaseNotes = "Polished wave animations.",
            htmlUrl = "https://github.com/DC3R/Android-PS5-Launcher/releases/tag/v2.1.0",
            apkDownloadUrl = "https://example.com/PS5-Launcher.apk",
            isRepoApiDownload = false
        )

        val fakeUpdater = object : AppUpdaterDataSource {
            override val currentVersionName: String = "2.0.0"
            override suspend fun checkForUpdate(githubToken: String): UpdateCheckResult =
                UpdateCheckResult.UpdateAvailable(fakeUpdate)

            override suspend fun downloadUpdateApk(
                update: AvailableUpdate,
                githubToken: String,
                onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
            ): Result<String> {
                onProgress(500_000L, 1_000_000L)
                onProgress(1_000_000L, 1_000_000L)
                return Result.success("/cache/updates/PS5-Launcher-v2.1.0.apk")
            }
        }

        val vm = LauncherViewModel(
            catalogDataSource = fakeCatalog,
            stateStore = InMemoryLauncherStateStore(),
            updaterDataSource = fakeUpdater,
            clockMillis = { 1_700_000_000_000L },
            mainDispatcher = dispatcher
        )

        val afterCheck = vm.uiState.value.updateState
        assertEquals(UpdateStatus.AVAILABLE, afterCheck.status)
        assertTrue(afterCheck.showBanner)
        assertTrue(afterCheck.hasUpdateAvailable)
        assertEquals("2.1.0", afterCheck.availableUpdate?.versionName)

        vm.dismissUpdateBanner()
        assertFalse(vm.uiState.value.updateState.showBanner)
        assertTrue(vm.uiState.value.updateState.hasUpdateAvailable)

        var emittedEffect: LauncherEffect? = null
        val job = launch(dispatcher) {
            emittedEffect = vm.effects.first()
        }
        vm.downloadAvailableUpdate()
        job.cancel()

        assertEquals(UpdateStatus.READY_TO_INSTALL, vm.uiState.value.updateState.status)
        assertEquals(
            LauncherEffect.InstallApk("/cache/updates/PS5-Launcher-v2.1.0.apk"),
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
