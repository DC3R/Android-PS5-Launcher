package com.dc3r.ps5launcher.model

import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.serialization.Serializable

/**
 * Top horizontal categories matching the exact PS5 Console Launcher flow:
 * Games | Media | Apps | Settings
 */
@Serializable
enum class Ps5Tab(val title: String) {
    GAMES("Games"),
    MEDIA("Media"),
    APPS("Apps")
}

@Serializable
enum class AmbientPreset(
    val displayName: String,
    val primaryArgb: Int,
    val secondaryArgb: Int,
    val ribbonAccentArgb: Int
) {
    ASTRO_BLUE(
        "PlayStation Blue",
        0xFF006EFF.toInt(),
        0xFF071130.toInt(),
        0xFF7C4DFF.toInt()
    ),
    DYNAMIC_APP(
        "Dynamic App Aura",
        0xFF0070D1.toInt(),
        0xFF071330.toInt(),
        0xFF56B4FF.toInt()
    ),
    COSMIC_MIDNIGHT(
        "Cosmic Violet",
        0xFF6366F1.toInt(),
        0xFF090722.toInt(),
        0xFFA855F7.toInt()
    ),
    DUALSENSE_CYAN(
        "Ice Cyan",
        0xFF0EA5E9.toInt(),
        0xFF041729.toInt(),
        0xFF38BDF8.toInt()
    ),
    SPIDER_CRIMSON(
        "Crimson Pulse",
        0xFFDC2626.toInt(),
        0xFF190712.toInt(),
        0xFFF43F5E.toInt()
    )
}

@Serializable
enum class OrientationMode(val displayName: String) {
    ADAPTIVE("Adaptive (Portrait & Landscape)"),
    LANDSCAPE("Landscape Console Lock"),
    PORTRAIT("Portrait Phone Lock")
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    GAMES("Games"),
    MEDIA("Media"),
    APPS("Apps"),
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
    val coloredButtonPrompts: Boolean = false,
    val showStartScreenOnLaunch: Boolean = true,
    val autoCheckUpdates: Boolean = true,
    val ambientPreset: AmbientPreset = AmbientPreset.ASTRO_BLUE,
    val orientationMode: OrientationMode = OrientationMode.ADAPTIVE,
    val maxHomeRowApps: Int = 24
)

@Serializable
data class LauncherPersistedState(
    val pinnedPackages: List<String> = emptyList(),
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

private val knownMediaKeywords = listOf(
    "youtube", "netflix", "spotify", "twitch", "disney", "hulu", "max", "primevideo",
    "hbo", "plex", "crunchyroll", "soundcloud", "tidal", "pandora", "music", "video",
    "photos", "gallery", "camera", "tiktok", "instagram", "podcast", "vlc", "kodi",
    "appletv", "paramount", "peacock", "tv", "radio", "audible"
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
        get() = categoryOverride ?: when {
            isDetectedGame -> Ps5Tab.GAMES
            knownMediaKeywords.any {
                packageName.contains(it, ignoreCase = true) || label.contains(it, ignoreCase = true)
            } -> Ps5Tab.MEDIA
            else -> Ps5Tab.APPS
        }

    val actionLabel: String
        get() = if (effectiveTab == Ps5Tab.GAMES) "Play" else "Open"

    val badgeLabel: String
        get() = when (effectiveTab) {
            Ps5Tab.GAMES -> "PS5 • GAME"
            Ps5Tab.MEDIA -> "MEDIA"
            Ps5Tab.APPS -> if (isSystemApp) "SYSTEM APP" else "APP"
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
    val currentVersionName: String = "2.0.0",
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
