package com.dc3r.ps5launcher.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.dc3r.ps5launcher.model.DeviceTelemetry
import com.dc3r.ps5launcher.model.RawInstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

interface AppCatalogDataSource {
    suspend fun loadInstalledApps(): List<RawInstalledApp>
    suspend fun loadCustomBackdrop(uriString: String): ImageBitmap?
    suspend fun readDeviceTelemetry(): DeviceTelemetry
}

class AndroidInstalledAppsRepository(
    private val context: Context
) : AppCatalogDataSource {

    private data class CachedVisuals(
        val updatedAtMillis: Long,
        val iconBitmap: ImageBitmap,
        val primaryColorArgb: Int,
        val secondaryColorArgb: Int
    )

    private val visualsCache = ConcurrentHashMap<String, CachedVisuals>()
    private val backdropCache = ConcurrentHashMap<String, ImageBitmap>()

    override suspend fun loadInstalledApps(): List<RawInstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val ownPackage = context.packageName
        val seenPackages = HashSet<String>()
        val results = ArrayList<RawInstalledApp>(resolveInfos.size)

        for (resolveInfo in resolveInfos) {
            val activityInfo = resolveInfo.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == ownPackage || !seenPackages.add(pkg)) continue

            val appInfo = activityInfo.applicationInfo ?: continue
            val label = runCatching {
                resolveInfo.loadLabel(pm).toString().trim()
            }.getOrDefault("").ifBlank { pkg.substringAfterLast('.') }

            val packageInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
            }.getOrNull()

            val installedAt = packageInfo?.firstInstallTime ?: 0L
            val updatedAt = packageInfo?.lastUpdateTime ?: installedAt
            val versionName = packageInfo?.versionName ?: "1.0"
            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            val isGame = GameClassifier.isGameApplication(appInfo)

            val cached = visualsCache[pkg]?.takeIf { it.updatedAtMillis == updatedAt }
            val visuals = cached ?: runCatching {
                val drawable = resolveInfo.loadIcon(pm) ?: appInfo.loadIcon(pm)
                val bitmap = AppColorExtractor.renderDrawableToBitmap(drawable, sizePx = 192)
                val (primary, secondary) = AppColorExtractor.extractFromBitmap(bitmap, pkg)
                CachedVisuals(
                    updatedAtMillis = updatedAt,
                    iconBitmap = bitmap.asImageBitmap(),
                    primaryColorArgb = primary,
                    secondaryColorArgb = secondary
                ).also { visualsCache[pkg] = it }
            }.getOrElse {
                val (primary, secondary) = AppColorExtractor.fallbackForSeed(pkg)
                null to (primary to secondary)
                null
            }

            val (primaryColor, secondaryColor) = if (visuals != null) {
                visuals.primaryColorArgb to visuals.secondaryColorArgb
            } else {
                AppColorExtractor.fallbackForSeed(pkg)
            }

            results.add(
                RawInstalledApp(
                    packageName = pkg,
                    activityName = activityInfo.name ?: "",
                    label = label,
                    isDetectedGame = isGame,
                    isSystemApp = isSystemApp,
                    versionName = versionName,
                    installedAtMillis = installedAt,
                    updatedAtMillis = updatedAt,
                    primaryColorArgb = primaryColor,
                    secondaryColorArgb = secondaryColor,
                    iconBitmap = visuals?.iconBitmap
                )
            )
        }

        results.sortBy { it.label.lowercase() }
        results
    }

    override suspend fun loadCustomBackdrop(uriString: String): ImageBitmap? = withContext(Dispatchers.IO) {
        backdropCache[uriString]?.let { return@withContext it }

        runCatching {
            val uri = Uri.parse(uriString)
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }

            val maxDim = 1920
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim || boundsOpts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }

            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
            decoded?.asImageBitmap()?.also { imageBitmap ->
                if (backdropCache.size > 16) {
                    backdropCache.clear()
                }
                backdropCache[uriString] = imageBitmap
            }
        }.getOrNull()
    }

    override suspend fun readDeviceTelemetry(): DeviceTelemetry = withContext(Dispatchers.IO) {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).toInt().coerceIn(0, 100)
        } else {
            100
        }
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val (storageUsedGb, storageTotalGb) = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.blockCountLong * stat.blockSizeLong
            val availBytes = stat.availableBlocksLong * stat.blockSizeLong
            val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
            val gb = 1024f * 1024f * 1024f
            (usedBytes / gb) to (totalBytes / gb)
        }.getOrDefault(48f to 128f)

        val (ramUsedGb, ramTotalGb) = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            val gb = 1024f * 1024f * 1024f
            val used = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L)
            (used / gb) to (memInfo.totalMem / gb)
        }.getOrDefault(4.2f to 8.0f)

        val isDefault = runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved?.activityInfo?.packageName == context.packageName
        }.getOrDefault(false)

        DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            storageUsedGb = storageUsedGb,
            storageTotalGb = storageTotalGb,
            ramUsedGb = ramUsedGb,
            ramTotalGb = ramTotalGb,
            isDefaultLauncher = isDefault
        )
    }
}
