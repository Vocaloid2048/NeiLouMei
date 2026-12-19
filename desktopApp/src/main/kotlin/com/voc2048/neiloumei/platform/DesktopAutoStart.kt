package com.voc2048.neiloumei.platform

import com.voc2048.neiloumei.window.DesktopOs
import java.io.File

/**
 * 跨平台開機自動啟動管理（Windows HKCU Run / macOS LaunchAgents）。
 * Cross-platform auto-start on login (Windows HKCU Run registry / macOS LaunchAgents plist).
 */
internal object DesktopAutoStart {
    private const val WIN_RUN_KEY = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"
    private const val APP_NAME = "NeiLouMei"
    private const val MAC_PLIST_ID = "com.voc2048.neiloumei"

    private fun macPlistFile(): File = File(
        System.getProperty("user.home"),
        "Library/LaunchAgents/$MAC_PLIST_ID.plist",
    )

    private fun resolveLaunchCommand(): String {
        val codeSource = DesktopAutoStart::class.java.protectionDomain?.codeSource?.location?.toURI()?.let { File(it) }
        val exePath = ProcessHandle.current().info().command().orElse(null)
        val isJavaLauncher = exePath == null ||
            exePath.endsWith("java.exe", ignoreCase = true) ||
            exePath.endsWith("javaw.exe", ignoreCase = true)
        return when {
            DesktopOs.isWindows && !isJavaLauncher ->
                "\"$exePath\""
            codeSource != null && codeSource.isFile && codeSource.name.endsWith(".jar", ignoreCase = true) -> {
                val javaw = exePath?.replace("java.exe", "javaw.exe", ignoreCase = true) ?: "javaw"
                "\"$javaw\" -jar \"${codeSource.absolutePath}\""
            }
            else -> {
                val javaw = exePath?.replace("java.exe", "javaw.exe", ignoreCase = true) ?: "javaw"
                val cp = System.getProperty("java.class.path").orEmpty()
                if (cp.isNotBlank()) "\"$javaw\" -cp \"$cp\" com.voc2048.neiloumei.MainKt" else "\"$javaw\""
            }
        }
    }

    private fun resolveMacLaunchArgs(): List<String> {
        val exePath = ProcessHandle.current().info().command().orElse("/usr/bin/java")
        val marker = ".app/Contents/MacOS/"
        val idx = exePath.indexOf(marker)
        if (idx > 0) {
            val appBundle = exePath.substring(0, idx + 4)
            return listOf("/usr/bin/open", "-a", appBundle)
        }
        val codeSource = DesktopAutoStart::class.java.protectionDomain?.codeSource?.location?.toURI()?.let { File(it) }
        return if (codeSource != null && codeSource.isFile && codeSource.name.endsWith(".jar", ignoreCase = true)) {
            listOf(exePath, "-jar", codeSource.absolutePath)
        } else {
            val cp = System.getProperty("java.class.path").orEmpty()
            if (cp.isNotBlank()) listOf(exePath, "-cp", cp, "com.voc2048.neiloumei.MainKt") else listOf(exePath)
        }
    }

    fun isEnabled(): Boolean {
        return when {
            DesktopOs.isWindows -> runCatching {
                val proc = ProcessBuilder("reg", "query", WIN_RUN_KEY, "/v", APP_NAME)
                    .redirectErrorStream(true)
                    .start()
                proc.waitFor() == 0
            }.getOrDefault(false)
            DesktopOs.isMac -> macPlistFile().exists()
            else -> false
        }
    }

    fun setEnabled(enabled: Boolean): Boolean {
        return when {
            DesktopOs.isWindows -> runCatching {
                if (!enabled && !isEnabled()) return true
                val cmd = if (enabled) {
                    listOf("reg", "add", WIN_RUN_KEY, "/v", APP_NAME, "/t", "REG_SZ", "/d", resolveLaunchCommand(), "/f")
                } else {
                    listOf("reg", "delete", WIN_RUN_KEY, "/v", APP_NAME, "/f")
                }
                val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
                proc.waitFor() == 0
            }.getOrDefault(false)
            DesktopOs.isMac -> runCatching {
                val plist = macPlistFile()
                if (!enabled) {
                    !plist.exists() || plist.delete()
                } else {
                    plist.parentFile?.mkdirs()
                    val argsXml = resolveMacLaunchArgs().joinToString("\n") { arg ->
                        val escaped = arg.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                        "        <string>$escaped</string>"
                    }
                    plist.writeText(
                        """
                        <?xml version="1.0" encoding="UTF-8"?>
                        <!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">
                        <plist version="1.0">
                        <dict>
                            <key>Label</key>
                            <string>$MAC_PLIST_ID</string>
                            <key>ProgramArguments</key>
                            <array>
                        $argsXml
                            </array>
                            <key>LimitLoadToSessionType</key>
                            <string>Aqua</string>
                            <key>RunAtLoad</key>
                            <true/>
                        </dict>
                        </plist>
                        """.trimIndent(),
                    )
                    true
                }
            }.getOrDefault(false)
            else -> false
        }
    }
}
