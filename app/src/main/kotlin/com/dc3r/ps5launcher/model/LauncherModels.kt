package com.dc3r.ps5launcher.model

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.Serializable

@Serializable
enum class Ps5Tab(val title: String) {
    GAMES("Games"),
    MEDIA("Media")
}

@Serializable
enum class AmbientPreset(
    val displayName: String,
    val primaryArgb: Int,
    val secondaryArgb: Int
) {
    DYNAMIC_APP("Dynamic App Aura", 0xFF0070D1.toInt(), 0xFF071330.toInt()),
    ASTRO_BLUE("PlayStation Blue", 0xFF0072CE.toInt(), 0xFF050E26.toInt()),
    COSMIC_MIDNIGHT("Cosmic Indigo", 0xFF4F46E5.toInt(), 0xFF090820.toInt()),
    DUALSENSE_GOLD("Prospero Gold", 0xFFD99B26.toInt(), 0xFF141224.toInt()),
    SPIDER_CRIMSON("Crimson Pulse", 0xFFDC2626.toInt(), 0xFF190712.toInt())
}

@Serializable
enum class OrientationMode(val displayName: String) {
    ADAPTIVE("Adaptive (Portrait & Landscape)"),
    LANDSCAPE("Landscape Console Lock"),
    PORTRAIT("Portrait Phone Lock")
}

@Serializable
enum class LayoutStyle(val displayName: String) {
    ONE_UI_PS5("One UI × PS5 (Widgets, Grid & Dock)"),
    CLASSIC_PS5("Classic PS5 Console Ribbon")
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    GAMES("Games"),
    MEDIA("Media & Apps"),
    PINNED("Pinned"),
    HIDDEN("Hidden")
}

enum class LibrarySort(val label: String) {
    ALPHABETICAL("A – Z"),
    RECENTLY_PLAYED("Recently Used"),
    MOST_PLAYED("Most Used")
}

@Serializable
data class AppUsageRecord(
    val lastLaunchedMillis: Long = 0L,
    val launchCount: Int = 0
)

@Serializable
data class LauncherSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val particleEffectsEnabled: Boolean = true,
    val coloredButtonPrompts: Boolean = true,
    val ambientPreset: AmbientPreset = AmbientPreset.DYNAMIC_APP,
    val orientationMode: OrientationMode = OrientationMode.ADAPTIVE,
    val layoutStyle: LayoutStyle = LayoutStyle.ONE_UI_PS5,
    val autoCheckUpdates: Boolean = true,
    val maxHomeRowApps: Int = 14
)

@Serializable
data class LauncherPersistedState(
    val pinnedPackages: List<String> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val hasCustomizedDock: Boolean = false,
    val categoryOverrides: Map<String, Ps5Tab> = emptyMap(),
    val hiddenPackages: Set<String> = emptySet(),
    val customBackdropUris: Map<String, String> = emptyMap(),
    val usageRecords: Map<String, AppUsageRecord> = emptyMap(),
    val githubToken: String = "",
    val lastUpdateCheckMillis: Long = 0L,
    val dismissedUpdateTag: String = "",
    val settings: LauncherSettings = LauncherSettings()
)

data class RawInstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isDetectedGame: Boolean,
    val isSystemApp: Boolean,
    val versionName: String,
    val installedAtMillis: Long,
    val updatedAtMillis: Long,
    val primaryColorArgb: Int,
    val secondaryColorArgb: Int,
    val iconBitmap: ImageBitmap? = null
)

data class LauncherApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isDetectedGame: Boolean,
    val isSystemApp: Boolean,
    val categoryOverride: Ps5Tab?,
    val isPinned: Boolean,
    val pinOrder: Int,
    val isDocked: Boolean = false,
    val dockOrder: Int = Int.MAX_VALUE,
    val isHidden: Boolean,
    val customBackdropUri: String?,
    val versionName: String,
    val installedAtMillis: Long,
    val lastLaunchedMillis: Long,
    val launchCount: Int,
    val primaryColorArgb: Int,
    val secondaryColorArgb: Int,
    val iconBitmap: ImageBitmap? = null
) {
    val effectiveTab: Ps5Tab
        get() = categoryOverride ?: if (isDetectedGame) Ps5Tab.GAMES else Ps5Tab.MEDIA

    val actionLabel: String
        get() = if (effectiveTab == Ps5Tab.GAMES) "Play" else "Launch"

    val badgeLabel: String
        get() = when {
            effectiveTab == Ps5Tab.GAMES -> "PS5 • ANDROID GAME"
            isSystemApp -> "SYSTEM UTILITY"
            else -> "MEDIA & APP"
        }
}

sealed interface HomeCarouselItem {
    val key: String

    data class AppTile(val app: LauncherApp) : HomeCarouselItem {
        override val key: String = "app:${app.packageName}"
    }

    data class LibraryTile(
        val tab: Ps5Tab,
        val totalAppsInTab: Int,
        val totalInstalledApps: Int
    ) : HomeCarouselItem {
        override val key: String = "library:${tab.name}"
    }
}

data class DeviceTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 128f,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 8f,
    val isDefaultLauncher: Boolean = false
) {
    val storageFreeGb: Float
        get() = (storageTotalGb - storageUsedGb).coerceAtLeast(0f)

    val storageFraction: Float
        get() = if (storageTotalGb > 0f) (storageUsedGb / storageTotalGb).coerceIn(0f, 1f) else 0f

    val ramFraction: Float
        get() = if (ramTotalGb > 0f) (ramUsedGb / ramTotalGb).coerceIn(0f, 1f) else 0f
}

data class AvailableUpdate(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String,
    val isRepoApiDownload: Boolean = false,
    val publishedAt: String = ""
)

enum class UpdateStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    AVAILABLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    ERROR
}

data class UpdateUiState(
    val currentVersionName: String = "1.2.0",
    val status: UpdateStatus = UpdateStatus.IDLE,
    val availableUpdate: AvailableUpdate? = null,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkPath: String? = null,
    val lastCheckedMillis: Long = 0L,
    val errorMessage: String? = null,
    val requiresAuthToken: Boolean = false,
    val hasTokenConfigured: Boolean = false,
    val showBanner: Boolean = false
) {
    val hasUpdateAvailable: Boolean
        get() = availableUpdate != null && (
            status == UpdateStatus.AVAILABLE ||
                status == UpdateStatus.DOWNLOADING ||
                status == UpdateStatus.READY_TO_INSTALL
            )
}
