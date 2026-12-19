package com.voc2048.neiloumei.platform

import com.voc2048.neiloumei.window.DesktopOs
import java.awt.Desktop
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.util.zip.ZipInputStream

internal data class ReleaseUpdateInfo(
    val latestTag: String,
    val htmlUrl: String,
    val isPrerelease: Boolean,
    val installerUrl: String?,
    val installerFileName: String?,
    val payloadUrl: String?,
    val payloadFileName: String?,
    val isUpdateAvailable: Boolean,
)

internal enum class UpdateApplyOutcome {
    HOT_UPDATE_RESTARTING,
    INSTALLER_LAUNCHED,
}

/**
 * GitHub Releases 應用程式內更新檢查與更新器：
 * - 支援正式版（main）與 Beta 開發版（cmp-v2 Pre-release）分流檢查
 * - 打包環境且資料夾可寫入時，優先下載 app-payload.zip 進行免重裝就地熱替換與自動重啟
 * - 否則自動回退下載並啟動 .msi / .dmg 安裝檔
 */
internal object AppUpdateChecker {
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/Vocaloid2048/NeiLouMei/releases/latest"
    private const val LIST_RELEASES_API = "https://api.github.com/repos/Vocaloid2048/NeiLouMei/releases?per_page=15"

    fun checkLatestRelease(
        currentVersion: String,
        currentBuildNumber: Int,
        includeBeta: Boolean = false,
    ): Result<ReleaseUpdateInfo> = runCatching {
        val apiUrl = if (includeBeta) LIST_RELEASES_API else LATEST_RELEASE_API
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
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
        val releaseJson = if (includeBeta) extractFirstNonDraftRelease(body) ?: body else body

        val tag = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(releaseJson)?.groupValues?.get(1).orEmpty()
        val htmlUrl = Regex("\"html_url\"\\s*:\\s*\"([^\"]+)\"").find(releaseJson)?.groupValues?.get(1)
            ?: "https://github.com/Vocaloid2048/NeiLouMei/releases"
        val isPrerelease = Regex("\"prerelease\"\\s*:\\s*(true|false)").find(releaseJson)?.groupValues?.get(1) == "true"

        val assetUrls = Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"")
            .findAll(releaseJson)
            .map { it.groupValues[1] }
            .toList()

        val installerExt = if (DesktopOs.isMac) ".dmg" else ".msi"
        val matchingInstaller = assetUrls.firstOrNull { it.endsWith(installerExt, ignoreCase = true) }

        val payloadSuffix = if (DesktopOs.isMac) "macos-app-payload.zip" else "windows-app-payload.zip"
        val matchingPayload = assetUrls.firstOrNull { it.endsWith(payloadSuffix, ignoreCase = true) }

        val isNewer = isNewerVersion(tag, currentVersion, currentBuildNumber)
        ReleaseUpdateInfo(
            latestTag = tag.ifBlank { currentVersion },
            htmlUrl = htmlUrl,
            isPrerelease = isPrerelease,
            installerUrl = matchingInstaller,
            installerFileName = matchingInstaller?.substringAfterLast('/'),
            payloadUrl = matchingPayload,
            payloadFileName = matchingPayload?.substringAfterLast('/'),
            isUpdateAvailable = isNewer,
        )
    }

    private fun extractFirstNonDraftRelease(arrayJson: String): String? {
        // 依 "tag_name" 粗略切分陣列中的每個 release 物件，略過 draft=true 的項目
        val chunks = arrayJson.split("\"url\":\"https://api.github.com/repos/")
        for (i in 1 until chunks.size) {
            val chunk = chunks[i]
            val isDraft = Regex("\"draft\"\\s*:\\s*(true|false)").find(chunk)?.groupValues?.get(1) == "true"
            if (!isDraft) return chunk
        }
        return null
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

    private data class PackagedTarget(
        val appDir: File,
        val relaunchCmd: List<String>,
    )

    private fun detectWritablePackagedTarget(): PackagedTarget? {
        val exePath = ProcessHandle.current().info().command().orElse(null) ?: return null
        val exeFile = File(exePath)
        if (!exeFile.exists()) return null

        return when {
            DesktopOs.isWindows && !exeFile.name.equals("java.exe", true) && !exeFile.name.equals("javaw.exe", true) -> {
                val appDir = File(exeFile.parentFile, "app")
                if (appDir.isDirectory && Files.isWritable(appDir.toPath())) {
                    PackagedTarget(appDir, listOf(exeFile.absolutePath))
                } else {
                    null
                }
            }
            DesktopOs.isMac -> {
                val marker = ".app/Contents/MacOS/"
                val idx = exePath.indexOf(marker)
                if (idx <= 0) return null
                val appBundle = File(exePath.substring(0, idx + 4))
                val appDir = File(appBundle, "Contents/app")
                if (appDir.isDirectory && Files.isWritable(appDir.toPath())) {
                    PackagedTarget(appDir, listOf("/usr/bin/open", "-a", appBundle.absolutePath))
                } else {
                    null
                }
            }
            else -> null
        }
    }

    fun downloadAndApplyUpdate(
        info: ReleaseUpdateInfo,
        onProgress: (Int) -> Unit,
    ): Result<UpdateApplyOutcome> = runCatching {
        val packaged = detectWritablePackagedTarget()
        if (packaged != null && info.payloadUrl != null && info.payloadFileName != null) {
            val zipFile = downloadFile(info.payloadUrl, info.payloadFileName, onProgress)
            val stagingDir = Files.createTempDirectory("neiloumei-update-").toFile()
            unzipToDir(zipFile, stagingDir)
            launchHotReplaceScript(
                pid = ProcessHandle.current().pid(),
                stagingDir = stagingDir,
                targetAppDir = packaged.appDir,
                relaunchCmd = packaged.relaunchCmd,
            )
            return@runCatching UpdateApplyOutcome.HOT_UPDATE_RESTARTING
        }

        val url = info.installerUrl ?: error("No installer asset")
        val fileName = info.installerFileName ?: error("No installer filename")
        val outFile = downloadFile(url, fileName, onProgress)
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
        UpdateApplyOutcome.INSTALLER_LAUNCHED
    }

    private fun downloadFile(url: String, fileName: String, onProgress: (Int) -> Unit): File {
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
        return outFile
    }

    private fun unzipToDir(zipFile: File, destDir: File) {
        val canonicalDest = destDir.canonicalPath + File.separator
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val out = File(destDir, entry.name)
                if (!out.canonicalPath.startsWith(canonicalDest)) {
                    error("Blocked zip-slip entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    out.mkdirs()
                } else {
                    out.parentFile?.mkdirs()
                    out.outputStream().use { zis.copyTo(it) }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    private fun launchHotReplaceScript(
        pid: Long,
        stagingDir: File,
        targetAppDir: File,
        relaunchCmd: List<String>,
    ) {
        if (DesktopOs.isWindows) {
            val script = File(System.getProperty("java.io.tmpdir"), "neiloumei-apply-update.cmd")
            val exe = relaunchCmd.first()
            script.writeText(
                """
                @echo off
                :waitloop
                tasklist /FI "PID eq $pid" 2>NUL | find /I "$pid" >NUL
                if not errorlevel 1 (
                    timeout /t 1 /nobreak >NUL
                    goto waitloop
                )
                xcopy /E /Y /I "${stagingDir.absolutePath}\*" "${targetAppDir.absolutePath}\" >NUL
                rmdir /S /Q "${stagingDir.absolutePath}" >NUL 2>&1
                start "" "$exe"
                del "%~f0"
                """.trimIndent(),
                Charsets.UTF_8,
            )
            ProcessBuilder("cmd", "/c", "start", "/min", "", script.absolutePath).start()
        } else {
            val script = File(System.getProperty("java.io.tmpdir"), "neiloumei-apply-update.sh")
            val relaunchJoined = relaunchCmd.joinToString(" ") { "\"$it\"" }
            script.writeText(
                """
                #!/bin/sh
                while kill -0 $pid 2>/dev/null; do
                    sleep 1
                done
                cp -Rf "${stagingDir.absolutePath}/." "${targetAppDir.absolutePath}/"
                rm -rf "${stagingDir.absolutePath}"
                $relaunchJoined
                rm -f "${script.absolutePath}"
                """.trimIndent(),
                Charsets.UTF_8,
            )
            script.setExecutable(true)
            ProcessBuilder("/bin/sh", script.absolutePath).start()
        }
    }
}
