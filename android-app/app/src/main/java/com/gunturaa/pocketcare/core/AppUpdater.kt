package com.gunturaa.pocketcare.core

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkName: String,
    val htmlUrl: String,
    val isNewer: Boolean
)

/**
 * Lightweight self-updater that checks GitHub Releases for Gunturaa/pocketcare,
 * downloads the signed release APK (or debug APK for debug installs), and hands it
 * to Android's native package installer via FileProvider.
 */
object AppUpdater {

    private const val RELEASES_API = "https://api.github.com/repos/Gunturaa/pocketcare/releases/latest"
    private const val RELEASES_LATEST_WEB = "https://github.com/Gunturaa/pocketcare/releases/latest"

    private val http = OkHttpClient.Builder()
        .dns(XiaozhiDnsResolver)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectHttp = OkHttpClient.Builder()
        .dns(XiaozhiDnsResolver)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun normalizeVersion(raw: String): String {
        return raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("-")
            .trim()
    }

    fun isVersionNewer(latest: String, current: String): Boolean {
        val latestParts = normalizeVersion(latest).split(".").map { it.toIntOrNull() ?: 0 }
        val currentParts = normalizeVersion(current).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }

    fun checkLatestRelease(currentVersion: String, isDebugBuild: Boolean): AppUpdateInfo? {
        return try {
            val apiResult = fetchViaGitHubApi(currentVersion, isDebugBuild)
            apiResult ?: fetchViaWebRedirect(currentVersion, isDebugBuild)
        } catch (_: Exception) {
            fetchViaWebRedirect(currentVersion, isDebugBuild)
        }
    }

    private fun fetchViaGitHubApi(currentVersion: String, isDebugBuild: Boolean): AppUpdateInfo? {
        val req = Request.Builder()
            .url(RELEASES_API)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "PocketCare-Android")
            .build()
        return try {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                if (tag.isBlank()) return null

                val notes = json.optString("body", "").trim()
                val htmlUrl = json.optString("html_url", "https://github.com/Gunturaa/pocketcare/releases")
                val assets = json.optJSONArray("assets")

                var pickedUrl = ""
                var pickedName = "PocketCare-$tag.apk"
                val wantedSuffix = if (isDebugBuild) "-debug.apk" else "-signed.apk"

                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        val url = asset.optString("browser_download_url", "")
                        if (name.endsWith(wantedSuffix, ignoreCase = true) && url.isNotBlank()) {
                            pickedUrl = url
                            pickedName = name
                            break
                        }
                    }
                    if (pickedUrl.isBlank()) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val name = asset.optString("name", "")
                            val url = asset.optString("browser_download_url", "")
                            if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                                pickedUrl = url
                                pickedName = name
                                break
                            }
                        }
                    }
                }

                if (pickedUrl.isBlank()) return null
                val cleanLatest = normalizeVersion(tag)
                AppUpdateInfo(
                    latestVersion = cleanLatest,
                    releaseNotes = notes,
                    apkUrl = pickedUrl,
                    apkName = pickedName,
                    htmlUrl = htmlUrl,
                    isNewer = isVersionNewer(cleanLatest, currentVersion)
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Rate-limit-free fallback when api.github.com returns HTTP 403 (60 req/hr limit on shared Wi-Fi).
     * Reads the HTTP 302 Location header from github.com/.../releases/latest -> .../releases/tag/vX.Y.Z.
     */
    private fun fetchViaWebRedirect(currentVersion: String, isDebugBuild: Boolean): AppUpdateInfo? {
        val req = Request.Builder()
            .url(RELEASES_LATEST_WEB)
            .head()
            .header("User-Agent", "PocketCare-Android")
            .build()
        return try {
            noRedirectHttp.newCall(req).execute().use { resp ->
                val loc = resp.header("Location").orEmpty()
                val idx = loc.indexOf("/releases/tag/")
                if (idx < 0) return null
                val tag = loc.substring(idx + "/releases/tag/".length).substringBefore("?").trim()
                if (tag.isBlank()) return null
                val cleanLatest = normalizeVersion(tag)
                val suffix = if (isDebugBuild) "debug" else "signed"
                val apkName = "PocketCare-$tag-$suffix.apk"
                val apkUrl = "https://github.com/Gunturaa/pocketcare/releases/download/$tag/$apkName"
                AppUpdateInfo(
                    latestVersion = cleanLatest,
                    releaseNotes = "Pembaruan PocketCare $tag tersedia.",
                    apkUrl = apkUrl,
                    apkName = apkName,
                    htmlUrl = loc,
                    isNewer = isVersionNewer(cleanLatest, currentVersion)
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    fun downloadApk(
        context: Context,
        apkUrl: String,
        fileName: String,
        onProgress: (Int) -> Unit
    ): File? {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Clean previous cached APKs so 32GB devices never accumulate old installers.
        dir.listFiles()?.forEach { it.delete() }

        val target = File(dir, fileName.ifBlank { "PocketCare-update.apk" })
        val req = Request.Builder()
            .url(apkUrl)
            .header("User-Agent", "PocketCare-Android")
            .build()

        return try {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body ?: return null
                val total = body.contentLength()
                var downloaded = 0L
                var lastPct = -1
                val buf = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(target).use { output ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            if (total > 0L) {
                                val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
                onProgress(100)
                if (target.exists() && target.length() > 100_000L) target else null
            }
        } catch (_: Exception) {
            target.delete()
            null
        }
    }

    fun createInstallIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
