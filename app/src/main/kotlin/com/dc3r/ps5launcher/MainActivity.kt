package com.dc3r.ps5launcher

import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.hardware.input.InputManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.core.content.FileProvider
import com.dc3r.ps5launcher.audio.AndroidPs5FeedbackController
import com.dc3r.ps5launcher.data.AndroidGitHubUpdater
import com.dc3r.ps5launcher.data.AndroidInstalledAppsRepository
import com.dc3r.ps5launcher.data.SharedPrefsLauncherStateStore
import com.dc3r.ps5launcher.input.Ps5ControllerInput
import com.dc3r.ps5launcher.model.OrientationMode
import com.dc3r.ps5launcher.ui.LauncherEffect
import com.dc3r.ps5launcher.ui.LauncherViewModel
import com.dc3r.ps5launcher.ui.Ps5LauncherScreen
import com.dc3r.ps5launcher.ui.SystemShortcutTarget
import com.dc3r.ps5launcher.ui.theme.PS5LauncherTheme
import com.dc3r.ps5launcher.ui.theme.Ps5VoidBlack
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    private val stateStore by lazy { SharedPrefsLauncherStateStore(applicationContext) }
    private val appsRepository by lazy { AndroidInstalledAppsRepository(applicationContext) }
    private val githubUpdater by lazy { AndroidGitHubUpdater(applicationContext) }
    private val feedbackController by lazy {
        AndroidPs5FeedbackController(applicationContext) {
            stateStore.state.value.settings
        }
    }

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.Factory(
            catalogDataSource = appsRepository,
            stateStore = stateStore,
            feedback = feedbackController,
            updaterDataSource = githubUpdater
        )
    }

    private var pendingBackdropPackage: String? = null
    private var isSearchFieldFocused: Boolean = false

    private val pickBackdropLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val targetPkg = pendingBackdropPackage
        pendingBackdropPackage = null
        if (uri != null && targetPkg != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setCustomBackdrop(targetPkg, uri.toString())
        }
    }

    private val defaultHomeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshSystemStatus()
    }

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.refreshInstalledApps()
        }
    }

    private val inputDeviceListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = viewModel.refreshSystemStatus()
        override fun onInputDeviceRemoved(deviceId: Int) = viewModel.refreshSystemStatus()
        override fun onInputDeviceChanged(deviceId: Int) = viewModel.refreshSystemStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        registerPackageAndInputListeners()
        observeLauncherEffects()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.settings.orientationMode) {
                applyOrientationMode(uiState.settings.orientationMode)
            }

            PS5LauncherTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Ps5VoidBlack
                ) {
                    Ps5LauncherScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onSearchFieldFocusChanged = { focused ->
                            isSearchFieldFocused = focused
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatus()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing the physical/gesture Home button closes any open overlay and returns to Home page 0
        viewModel.dismissOverlay()
        viewModel.selectHomePage(0, playFeedback = false)
        viewModel.refreshSystemStatus()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            // Allow system volume keys to work normally
            if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
                event.keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
            ) {
                return super.dispatchKeyEvent(event)
            }

            val mapped = Ps5ControllerInput.mapKeyCode(
                keyCode = event.keyCode,
                isSearchFieldFocused = isSearchFieldFocused
            )
            if (mapped != null) {
                val cfg = resources.configuration
                val isLandscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE ||
                    cfg.screenWidthDp >= 640
                val cols = if (isLandscape) 6 else 4
                if (viewModel.handleInputAction(mapped, libraryColumns = cols)) {
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun observeLauncherEffects() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is LauncherEffect.LaunchPackage -> launchExternalPackage(effect.packageName)
                        is LauncherEffect.OpenAppInfo -> openSystemAppInfo(effect.packageName)
                        is LauncherEffect.RequestUninstall -> requestPackageUninstall(effect.packageName)
                        is LauncherEffect.PickCustomBackdrop -> {
                            pendingBackdropPackage = effect.packageName
                            runCatching {
                                pickBackdropLauncher.launch(arrayOf("image/*"))
                            }.onFailure {
                                Toast.makeText(
                                    this@MainActivity,
                                    "No image picker found on device",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        is LauncherEffect.OpenSystemShortcut -> openSystemShortcut(effect.target)
                        is LauncherEffect.InstallApk -> installDownloadedApk(effect.filePath)
                        is LauncherEffect.OpenUrl -> openExternalUrl(effect.url)
                    }
                }
            }
        }
    }

    private fun installDownloadedApk(filePath: String) {
        val apkFile = File(filePath)
        if (!apkFile.exists()) {
            Toast.makeText(this, "Update APK file not found", Toast.LENGTH_SHORT).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(
                this,
                "Allow PS5 Launcher to install updates, then tap Install Update again",
                Toast.LENGTH_LONG
            ).show()
            runCatching {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.fromParts("package", packageName, null)
                    )
                )
            }
            return
        }

        runCatching {
            val contentUri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(installIntent)
        }.onFailure { error ->
            Toast.makeText(
                this,
                "Could not launch installer: ${error.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }.onFailure {
            Toast.makeText(this, "No browser found to open link", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchExternalPackage(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        if (launchIntent == null) {
            Toast.makeText(this, "Unable to launch app", Toast.LENGTH_SHORT).show()
            viewModel.refreshInstalledApps()
            return
        }
        runCatching {
            val opts = ActivityOptions.makeCustomAnimation(
                this,
                android.R.anim.fade_in,
                android.R.anim.fade_out
            )
            startActivity(launchIntent, opts.toBundle())
        }.onFailure {
            runCatching { startActivity(launchIntent) }
        }
    }

    private fun openSystemAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }
    }

    private fun requestPackageUninstall(packageName: String) {
        runCatching {
            @Suppress("DEPRECATION")
            val intent = Intent(Intent.ACTION_UNINSTALL_PACKAGE).apply {
                data = Uri.fromParts("package", packageName, null)
                putExtra(Intent.EXTRA_RETURN_RESULT, true)
            }
            startActivity(intent)
        }.onFailure {
            runCatching {
                startActivity(
                    Intent(
                        Intent.ACTION_DELETE,
                        Uri.fromParts("package", packageName, null)
                    )
                )
            }
        }
    }

    private fun openSystemShortcut(target: SystemShortcutTarget) {
        val intent = when (target) {
            SystemShortcutTarget.WIFI -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_WIFI)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }
            }
            SystemShortcutTarget.BLUETOOTH -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            SystemShortcutTarget.DISPLAY -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
            SystemShortcutTarget.SOUND -> Intent(Settings.ACTION_SOUND_SETTINGS)
            SystemShortcutTarget.SYSTEM_SETTINGS -> Intent(Settings.ACTION_SETTINGS)
            SystemShortcutTarget.DEFAULT_HOME -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val roleManager = getSystemService(RoleManager::class.java)
                    if (roleManager != null &&
                        roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                        !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
                    ) {
                        defaultHomeRoleLauncher.launch(
                            roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                        )
                        return
                    }
                }
                Intent(Settings.ACTION_HOME_SETTINGS)
            }
        }
        runCatching {
            startActivity(intent)
        }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    private fun applyOrientationMode(mode: OrientationMode) {
        val target = when (mode) {
            OrientationMode.ADAPTIVE -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        if (requestedOrientation != target) {
            requestedOrientation = target
        }
    }

    private fun registerPackageAndInputListeners() {
        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageChangeReceiver, pkgFilter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(packageChangeReceiver, pkgFilter)
        }

        val inputManager = getSystemService(Context.INPUT_SERVICE) as? InputManager
        inputManager?.registerInputDeviceListener(inputDeviceListener, null)
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageChangeReceiver) }
        val inputManager = getSystemService(Context.INPUT_SERVICE) as? InputManager
        inputManager?.unregisterInputDeviceListener(inputDeviceListener)
        super.onDestroy()
    }
}
