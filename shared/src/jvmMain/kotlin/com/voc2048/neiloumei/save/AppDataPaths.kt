package com.voc2048.neiloumei.save

import java.io.File

/**
 * 依作業系統取得本機資料夾內的存檔路徑。
 * Resolves OS-specific local application data paths.
 */
object AppDataPaths {
    private fun appDataDir(): File {
        val os = System.getProperty("os.name").lowercase()
        val baseDir = when {
            os.contains("win") -> {
                val appData = System.getenv("APPDATA") ?: System.getProperty("user.home")
                File(appData, "NeiLouMei")
            }
            os.contains("mac") -> {
                File(System.getProperty("user.home"), "Library/Application Support/NeiLouMei")
            }
            else -> {
                File(System.getProperty("user.home"), ".local/share/NeiLouMei")
            }
        }
        baseDir.mkdirs()
        return baseDir
    }

    fun defaultSaveFile(): File = File(appDataDir(), "neiloumei.dat")

    fun defaultDbFile(): File = File(appDataDir(), "neiloumei.db")

    fun defaultModsDir(): File = File(appDataDir(), "mods").apply { mkdirs() }

    fun defaultBackupsDir(): File = File(appDataDir(), "backups").apply { mkdirs() }
}
