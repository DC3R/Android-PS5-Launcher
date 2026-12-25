package com.dc3r.ps5launcher.data

import android.content.pm.ApplicationInfo

/**
 * Classifies installed Android packages into PS5 "Games" vs "Media / Apps"
 * using Android manifest categories, legacy flags, and known gaming/emulator/cloud-play prefixes.
 */
object GameClassifier {

    private val knownGamePackagePrefixes = listOf(
        "com.playstation.remoteplay",
        "com.playstation.",
        "com.scee.psxandroid",
        "com.xbox.gamepass",
        "com.microsoft.xcloud",
        "com.nvidia.geforcenow",
        "com.valvesoftware.steamlink",
        "com.moonlight_stream",
        "com.limelight",
        "com.backbone.",
        "com.razer.nexus",
        "com.supercell.",
        "com.miHoYo.",
        "com.HoYoverse.",
        "com.activision.",
        "com.ea.game.",
        "com.ea.gp.",
        "com.ubisoft.",
        "com.gameloft.",
        "com.square_enix.",
        "com.bandainamcoent.",
        "com.capcom.",
        "com.sega.",
        "com.nintendo.",
        "com.nianticlabs.",
        "com.roblox.",
        "com.mojang.",
        "com.epicgames.",
        "com.riotgames.",
        "com.innersloth.",
        "com.king.",
        "com.rovio.",
        "com.kiloo.",
        "com.sybogames.",
        "com.halfbrick.",
        "com.devolver.",
        "com.annapurnainteractive.",
        "com.netflix.NGP.",
        "org.ppsspp.",
        "org.dolphinemu.",
        "com.retroarch",
        "xyz.aethersx2.",
        "org.citra.",
        "org.vita3k.",
        "io.github.lime3ds",
        "com.drastic."
    )

    private val nonGameExclusions = setOf(
        "com.google.android.play.games",
        "com.discord",
        "tv.twitch.android.app"
    )

    @Suppress("DEPRECATION")
    fun isGameApplication(appInfo: ApplicationInfo): Boolean {
        val categoryIsGame = appInfo.category == ApplicationInfo.CATEGORY_GAME
        val flagIsGame = (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        return isGame(
            packageName = appInfo.packageName,
            manifestCategory = appInfo.category,
            hasLegacyGameFlag = flagIsGame || categoryIsGame
        )
    }

    fun isGame(
        packageName: String,
        manifestCategory: Int,
        hasLegacyGameFlag: Boolean = false
    ): Boolean {
        if (manifestCategory == ApplicationInfo.CATEGORY_GAME || hasLegacyGameFlag) {
            return true
        }
        if (packageName in nonGameExclusions) {
            return false
        }
        val lowerPkg = packageName.lowercase()
        return knownGamePackagePrefixes.any { prefix ->
            lowerPkg.startsWith(prefix.lowercase())
        }
    }
}
