package com.dc3r.ps5launcher.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.dc3r.ps5launcher.model.LauncherSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.ConcurrentHashMap

interface Ps5Feedback {
    fun onNavigate()
    fun onTabSwitch()
    fun onLaunch()
    fun onMenuOpen()
    fun onMenuClose()
    fun onPinToggle()
    fun release()
}

object NoOpPs5Feedback : Ps5Feedback {
    override fun onNavigate() = Unit
    override fun onTabSwitch() = Unit
    override fun onLaunch() = Unit
    override fun onMenuOpen() = Unit
    override fun onMenuClose() = Unit
    override fun onPinToggle() = Unit
    override fun release() = Unit
}

class AndroidPs5FeedbackController(
    context: Context,
    private val settingsProvider: () -> LauncherSettings
) : Ps5Feedback {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val soundIds = ConcurrentHashMap<Ps5Sfx, Int>()
    private val readySoundIds = ConcurrentHashMap.newKeySet<Int>()

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
        .apply {
            setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    readySoundIds.add(sampleId)
                }
            }
        }

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    init {
        scope.launch {
            val sfxDir = File(appContext.cacheDir, "ps5_sfx_v1").apply { mkdirs() }
            for (sfx in Ps5Sfx.entries) {
                runCatching {
                    val wavFile = File(sfxDir, "${sfx.name.lowercase()}.wav")
                    if (!wavFile.exists() || wavFile.length() <= 44L) {
                        wavFile.writeBytes(Ps5SoundSynthesizer.synthesizeWavBytes(sfx))
                    }
                    val id = soundPool.load(wavFile.absolutePath, 1)
                    soundIds[sfx] = id
                }
            }
        }
    }

    override fun onNavigate() {
        playSfx(Ps5Sfx.NAV_TICK, volume = 0.55f)
        vibrateTick()
    }

    override fun onTabSwitch() {
        playSfx(Ps5Sfx.TAB_SWITCH, volume = 0.72f)
        vibrateClick()
    }

    override fun onLaunch() {
        playSfx(Ps5Sfx.LAUNCH_APP, volume = 0.88f)
        vibrateLaunch()
    }

    override fun onMenuOpen() {
        playSfx(Ps5Sfx.MENU_OPEN, volume = 0.68f)
        vibrateClick()
    }

    override fun onMenuClose() {
        playSfx(Ps5Sfx.MENU_CLOSE, volume = 0.60f)
        vibrateTick()
    }

    override fun onPinToggle() {
        playSfx(Ps5Sfx.PIN_TOGGLE, volume = 0.75f)
        vibrateClick()
    }

    private fun playSfx(sfx: Ps5Sfx, volume: Float) {
        if (!settingsProvider().soundEnabled) return
        val id = soundIds[sfx] ?: return
        if (id in readySoundIds) {
            runCatching {
                soundPool.play(id, volume, volume, 1, 0, 1.0f)
            }
        }
    }

    private fun vibrateTick() {
        if (!settingsProvider().hapticsEnabled) return
        val vib = vibrator?.takeIf { it.hasVibrator() } ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                vib.vibrate(VibrationEffect.createOneShot(9L, 65))
            }
        }
    }

    private fun vibrateClick() {
        if (!settingsProvider().hapticsEnabled) return
        val vib = vibrator?.takeIf { it.hasVibrator() } ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                vib.vibrate(VibrationEffect.createOneShot(15L, 120))
            }
        }
    }

    private fun vibrateLaunch() {
        if (!settingsProvider().hapticsEnabled) return
        val vib = vibrator?.takeIf { it.hasVibrator() } ?: return
        runCatching {
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0L, 12L, 32L, 24L),
                intArrayOf(0, 110, 0, 215),
                -1
            )
            vib.vibrate(effect)
        }
    }

    override fun release() {
        scope.cancel()
        runCatching { soundPool.release() }
    }
}
