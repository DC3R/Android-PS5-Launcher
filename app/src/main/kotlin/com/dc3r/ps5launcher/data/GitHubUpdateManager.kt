package com.dc3r.ps5launcher.data

import android.content.Context
import com.dc3r.ps5launcher.model.AvailableUpdate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val update: AvailableUpdate) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class AuthRequired(val message: String) : UpdateCheckResult
    data class Failure(val message: String) : UpdateCheckResult
}

interface AppUpdaterDataSource {
    val currentVersionName: String
    suspend fun checkForUpdate(githubToken: String): UpdateCheckResult
    suspend fun downloadUpdateApk(
        update: AvailableUpdate,
        githubToken: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<String>
}

/**
 * Checks DC3R/Android-PS5-Launcher on GitHub for newer releases, supports optional
 * fine-grained GitHub tokens for private repos, and downloads APKs with live progress.
 */
object GitHubReleaseParser {

    const val REPO_OWNER = "DC3R"
    const val REPO_NAME = "Android-PS5-Launcher"
    const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
    const val REPO_APK_FALLBACK_RAW =
        "https://github.com/$REPO_OWNER/$REPO_NAME/raw/main/releases/PS5-Launcher.apk"

    fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    /**
     * Returns true when [candidateVersion] is strictly newer than [currentVersion].
     */
    fun isNewerVersion(candidateVersion: String, currentVersion: String): Boolean {
        val candidateParts = parseNumericParts(normalizeVersion(candidateVersion))
        val currentParts = parseNumericParts(normalizeVersion(currentVersion))
        if (candidateParts.isEmpty()) return false
        val maxLen = maxOf(candidateParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val c = candidateParts.getOrElse(i) { 0 }
            val cur = currentParts.getOrElse(i) { 0 }
            if (c != cur) return c > cur
        }
        return false
    }

    private fun parseNumericParts(clean: String): List<Int> {
        if (clean.isBlank()) return emptyList()
        return clean.split('.').mapNotNull { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }

    fun parseLatestReleaseJson(jsonText: String): AvailableUpdate? {
        return runCatching {
            val root = JSONObject(jsonText)
            val tagName = root.optString("tag_name", "").trim()
            if (tagName.isBlank()) return@runCatching null

            val cleanVersion = normalizeVersion(tagName)
            val title = root.optString("name", "").trim().ifBlank { "PS5 Launcher $tagName" }
            val body = root.optString("body", "").trim()
            val htmlUrl = root.optString("html_url", "https://github.com/$REPO_OWNER/$REPO_NAME/releases/tag/$tagName")
            val publishedAt = root.optString("published_at", "")

            var apkUrl: String? = null
            var isRepoApi = false

            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("url", "")
                            .takeIf { it.isNotBlank() }
                            ?: asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                        isRepoApi = asset.optString("url", "").isNotBlank()
                        break
                    }
                }
            }

            if (apkUrl.isNullOrBlank()) {
                // Fall back to the prebuilt APK committed at releases/PS5-Launcher.apk for this tag
                apkUrl = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/contents/releases/PS5-Launcher.apk?ref=$tagName"
                isRepoApi = true
            }

            AvailableUpdate(
                tagName = tagName,
                versionName = cleanVersion.ifBlank { tagName },
                title = title,
                releaseNotes = body,
                htmlUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                isRepoApiDownload = isRepoApi,
                publishedAt = publishedAt
            )
        }.getOrNull()
    }
}

class AndroidGitHubUpdater(
    private val context: Context
) : AppUpdaterDataSource {

    override val currentVersionName: String
        get() = runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName?.takeIf { it.isNotBlank() } ?: "1.2.0"
        }.getOrDefault("1.2.0")

    override suspend fun checkForUpdate(githubToken: String): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = URL(GitHubReleaseParser.LATEST_RELEASE_API)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Android-PS5-Launcher/${currentVersionName}")
                    val trimmedToken = githubToken.trim()
                    if (trimmedToken.isNotEmpty()) {
                        setRequestProperty("Authorization", "Bearer $trimmedToken")
                    }
                }

                try {
                    val code = conn.responseCode
                    when {
                        code in 200..299 -> {
                            val body = conn.inputStream.bufferedReader().use { it.readText() }
                            val update = GitHubReleaseParser.parseLatestReleaseJson(body)
                                ?: return@withContext UpdateCheckResult.Failure(
                                    "Could not read release details from GitHub."
                                )
                            if (GitHubReleaseParser.isNewerVersion(update.versionName, currentVersionName)) {
                                UpdateCheckResult.UpdateAvailable(update)
                            } else {
                                UpdateCheckResult.UpToDate
                            }
                        }
                        code == HttpURLConnection.HTTP_NOT_FOUND ||
                            code == HttpURLConnection.HTTP_UNAUTHORIZED ||
                            code == HttpURLConnection.HTTP_FORBIDDEN -> {
                            if (githubToken.isBlank()) {
                                UpdateCheckResult.AuthRequired(
                                    "Your GitHub repo appears private. Add a read-only GitHub token in Settings → Updates (or make the repo public) to check automatically."
                                )
                            } else {
                                UpdateCheckResult.AuthRequired(
                                    "GitHub rejected the token (HTTP $code). Make sure it has Contents & Releases read access."
                                )
                            }
                        }
                        else -> UpdateCheckResult.Failure("GitHub returned HTTP $code.")
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrElse { error ->
                UpdateCheckResult.Failure(
                    error.localizedMessage ?: "No internet connection or GitHub unreachable."
                )
            }
        }

    override suspend fun downloadUpdateApk(
        update: AvailableUpdate,
        githubToken: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            // Remove older cached APKs first
            updatesDir.listFiles()?.forEach { old ->
                if (old.isFile && old.name.endsWith(".apk")) old.delete()
            }

            val safeTag = update.tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val targetFile = File(updatesDir, "PS5-Launcher-$safeTag.apk")
            val trimmedToken = githubToken.trim()

            val downloadUrl = if (update.isRepoApiDownload) {
                update.apkDownloadUrl
            } else {
                update.apkDownloadUrl.ifBlank { GitHubReleaseParser.REPO_APK_FALLBACK_RAW }
            }

            var currentUrl = URL(downloadUrl)
            var redirects = 0
            var connection: HttpURLConnection? = null

            try {
                while (redirects < 6) {
                    val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        requestMethod = "GET"
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        setRequestProperty("User-Agent", "Android-PS5-Launcher/${currentVersionName}")
                        if (currentUrl.host.equals("api.github.com", ignoreCase = true)) {
                            val accept = if (currentUrl.path.contains("/releases/assets/")) {
                                "application/octet-stream"
                            } else {
                                "application/vnd.github.raw"
                            }
                            setRequestProperty("Accept", accept)
                            if (trimmedToken.isNotEmpty()) {
                                setRequestProperty("Authorization", "Bearer $trimmedToken")
                            }
                        } else if (trimmedToken.isNotEmpty() &&
                            currentUrl.host.contains("github.com", ignoreCase = true)
                        ) {
                            setRequestProperty("Authorization", "Bearer $trimmedToken")
                        }
                    }

                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (location.isNullOrBlank()) {
                            error("Redirect missing location header")
                        }
                        currentUrl = URL(currentUrl, location)
                        redirects++
                        continue
                    }

                    if (code !in 200..299) {
                        conn.disconnect()
                        error("Download failed (HTTP $code)")
                    }

                    connection = conn
                    break
                }

                val activeConn = connection ?: error("Too many redirects downloading APK")
                val totalBytes = activeConn.contentLengthLong
                var downloaded = 0L

                activeConn.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read = input.read(buffer)
                        var lastReported = 0L
                        while (read >= 0) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (downloaded - lastReported >= 32 * 1024 || downloaded == totalBytes) {
                                onProgress(downloaded, totalBytes)
                                lastReported = downloaded
                            }
                            read = input.read(buffer)
                        }
                    }
                }
                onProgress(downloaded, if (totalBytes > 0L) totalBytes else downloaded)

                if (targetFile.length() < 100_000L) {
                    targetFile.delete()
                    error("Downloaded file is too small to be a valid APK.")
                }

                targetFile.absolutePath
            } finally {
                connection?.disconnect()
            }
        }
    }
}
