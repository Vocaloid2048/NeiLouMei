package com.voc2048.neiloumei.platform

import com.voc2048.neiloumei.window.DesktopOs
import java.awt.Desktop
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

internal data class ReleaseUpdateInfo(
    val latestTag: String,
    val htmlUrl: String,
    val installerUrl: String?,
    val installerFileName: String?,
    val isUpdateAvailable: Boolean,
)

/**
 * GitHub Releases 應用程式內更新檢查與安裝器下載（支援 Windows MSI / macOS DMG）。
 * In-app GitHub Releases update checker and installer downloader (Windows MSI / macOS DMG).
 */
internal object AppUpdateChecker {
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/Vocaloid2048/NeiLouMei/releases/latest"

    fun checkLatestRelease(currentVersion: String, currentBuildNumber: Int): Result<ReleaseUpdateInfo> = runCatching {
        val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "NeiLouMei-Updater/$currentVersion")
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            error("HTTP $code")
        }
        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1).orEmpty()
        val htmlUrl = Regex("\"html_url\"\\s*:\\s*\"([^\"]+)\"").find(body)?.groupValues?.get(1)
            ?: "https://github.com/Vocaloid2048/NeiLouMei/releases"
        val targetExt = if (DesktopOs.isMac) ".dmg" else ".msi"
        val assetUrls = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"")
            .findAll(body)
            .map { it.groupValues[1] }
            .toList()
        val matchingAsset = assetUrls.firstOrNull { it.endsWith(targetExt, ignoreCase = true) }
        val assetName = matchingAsset?.substringAfterLast('/')
        val isNewer = isNewerVersion(tag, currentVersion, currentBuildNumber)
        ReleaseUpdateInfo(
            latestTag = tag.ifBlank { currentVersion },
            htmlUrl = htmlUrl,
            installerUrl = matchingAsset,
            installerFileName = assetName,
            isUpdateAvailable = isNewer,
        )
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String, currentBuildNumber: Int): Boolean {
        val remoteParts = parseVersionParts(remoteTag)
        if (remoteParts.isEmpty()) return false
        val currentSem = parseVersionParts(currentVersion)
        val currentWithBuild = if (currentSem.size >= 2) {
            listOf(currentSem[0], currentSem[1], currentBuildNumber)
        } else {
            listOf(1, 0, currentBuildNumber)
        }
        val maxLen = maxOf(remoteParts.size, currentWithBuild.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentWithBuild.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val clean = raw.trim().removePrefix("v").removePrefix("V")
        return clean.split('.', '-', '+').mapNotNull { it.toIntOrNull() }
    }

    fun downloadAndLaunchInstaller(
        url: String,
        fileName: String,
        onProgress: (Int) -> Unit,
    ): Result<File> = runCatching {
        val outFile = File(System.getProperty("java.io.tmpdir"), fileName)
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "NeiLouMei-Updater")
        }
        val total = conn.contentLengthLong.coerceAtLeast(1L)
        conn.inputStream.use { input ->
            outFile.outputStream().use { output ->
                val buf = ByteArray(16 * 1024)
                var downloaded = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    output.write(buf, 0, read)
                    downloaded += read
                    onProgress(((downloaded * 100L) / total).toInt().coerceIn(0, 100))
                }
            }
        }
        when {
            DesktopOs.isWindows && outFile.name.endsWith(".msi", ignoreCase = true) -> {
                ProcessBuilder("msiexec", "/i", outFile.absolutePath).start()
            }
            DesktopOs.isMac -> {
                ProcessBuilder("open", outFile.absolutePath).start()
            }
            Desktop.isDesktopSupported() -> {
                Desktop.getDesktop().open(outFile)
            }
        }
        outFile
    }
}
