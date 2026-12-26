package com.dc3r.ps5launcher.data

import com.dc3r.ps5launcher.model.LauncherApp

/**
 * Selects the default 4 One UI Favorites Dock apps (Messages, Browser, Phone, Camera)
 * from the user's installed packages until they customize the dock themselves.
 */
object OneUiDockSelector {

    private val messageCandidates = listOf(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms",
        "com.whatsapp",
        "org.thoughtcrime.securesms"
    )

    private val browserCandidates = listOf(
        "com.microsoft.emmx", // Microsoft Edge
        "com.sec.android.app.sbrowser", // Samsung Internet
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.opera.browser"
    )

    private val dialerCandidates = listOf(
        "com.samsung.android.dialer",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.android.contacts"
    )

    private val cameraCandidates = listOf(
        "com.sec.android.app.camera",
        "com.google.android.GoogleCamera",
        "com.android.camera2",
        "com.android.camera",
        "com.oneplus.camera",
        "com.motorola.camera3"
    )

    fun selectDefaultDockApps(visibleApps: List<LauncherApp>, maxCount: Int = 4): List<LauncherApp> {
        if (visibleApps.isEmpty() || maxCount <= 0) return emptyList()

        val byPackage = visibleApps.associateBy { it.packageName }
        val chosen = ArrayList<LauncherApp>(maxCount)
        val chosenPkgs = HashSet<String>()

        fun pickFirst(candidates: List<String>, keywordFallback: List<String>) {
            if (chosen.size >= maxCount) return
            val exact = candidates.firstNotNullOfOrNull { pkg ->
                byPackage[pkg]?.takeIf { it.packageName !in chosenPkgs }
            }
            val match = exact ?: visibleApps.firstOrNull { app ->
                app.packageName !in chosenPkgs && keywordFallback.any { kw ->
                    app.label.equals(kw, ignoreCase = true) ||
                        app.packageName.contains(kw, ignoreCase = true)
                }
            }
            if (match != null) {
                chosen.add(match)
                chosenPkgs.add(match.packageName)
            }
        }

        // Exact One UI order matching Samsung phones: Messages, Browser, Phone, Camera
        pickFirst(messageCandidates, listOf("messages", "messaging"))
        pickFirst(browserCandidates, listOf("edge", "chrome", "browser", "internet"))
        pickFirst(dialerCandidates, listOf("phone", "dialer"))
        pickFirst(cameraCandidates, listOf("camera"))

        // Fill any remaining slots with pinned/most-used/first visible apps
        if (chosen.size < maxCount) {
            val remaining = visibleApps
                .filter { it.packageName !in chosenPkgs }
                .sortedWith(
                    compareByDescending<LauncherApp> { it.isPinned }
                        .thenByDescending { it.lastLaunchedMillis }
                        .thenBy { it.label.lowercase() }
                )
            for (app in remaining) {
                if (chosen.size >= maxCount) break
                chosen.add(app)
                chosenPkgs.add(app.packageName)
            }
        }
        return chosen
    }
}
