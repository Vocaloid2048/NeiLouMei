package com.voc2048.neiloumei.save

import com.voc2048.neiloumei.core.economy.LevelCurve
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.save.SaveSnapshot
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupEntry(
    val file: File,
    val fileName: String,
    val savedAtMs: Long,
    val petName: String,
    val level: Int,
    val broth: Int,
    val characterId: String,
)

/**
 * 備份與還原管理器：於 `backups/` 目錄建立含 CRC32 校驗之 `.dat` 備份檔，支援建立、還原、刪除與匯出/匯入。
 * Backup and restore manager for `.dat` snapshots in `backups/` with CRC32 validation.
 */
internal object DesktopBackupManager {

    private val fileTimestampFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    fun backupsDirectory(): File = AppDataPaths.defaultBackupsDir()

    fun listBackups(): List<BackupEntry> {
        val dir = backupsDirectory()
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".dat", ignoreCase = true) } ?: return emptyList()
        return files.mapNotNull { file ->
            val snap = DatSaveRepository(file).load() ?: return@mapNotNull null
            val lvl = LevelCurve.progressFor(snap.totalEarnedBroth).level
            BackupEntry(
                file = file,
                fileName = file.name,
                savedAtMs = snap.lastSavedAtMs.takeIf { it > 0L } ?: file.lastModified(),
                petName = snap.petName,
                level = lvl,
                broth = snap.broth,
                characterId = snap.characterId,
            )
        }.sortedByDescending { it.savedAtMs }
    }

    fun createBackup(state: PetState, customPrefix: String = "backup", maxBackups: Int = 48): BackupEntry? {
        val now = System.currentTimeMillis()
        val stamp = fileTimestampFormat.format(Date(now))
        val safeName = state.petName.replace(Regex("""[\\/:*?"<>|\s]+"""), "_").take(16).ifBlank { "pet" }
        val file = File(backupsDirectory(), "${customPrefix}_${safeName}_$stamp.dat")
        val snap = SaveSnapshot.fromPetState(state, now)
        DatSaveRepository(file).save(snap)
        pruneOldBackups(maxBackups)
        val lvl = LevelCurve.progressFor(snap.totalEarnedBroth).level
        return BackupEntry(
            file = file,
            fileName = file.name,
            savedAtMs = now,
            petName = snap.petName,
            level = lvl,
            broth = snap.broth,
            characterId = snap.characterId,
        )
    }

    fun pruneOldBackups(maxCount: Int) {
        val cap = maxCount.coerceIn(1, 1000)
        val existing = listBackups()
        if (existing.size > cap) {
            existing.drop(cap).forEach { entry ->
                runCatching { entry.file.delete() }
            }
        }
    }

    fun restoreBackup(file: File): PetState? {
        if (!file.exists()) return null
        val snap = DatSaveRepository(file).load() ?: return null
        return snap.toPetState()
    }

    fun deleteBackup(file: File): Boolean {
        return runCatching { file.exists() && file.delete() }.getOrDefault(false)
    }

    fun exportBackupTo(state: PetState, targetFile: File): Boolean {
        return runCatching {
            val outFile = if (targetFile.name.endsWith(".dat", ignoreCase = true)) {
                targetFile
            } else {
                File(targetFile.parentFile, "${targetFile.name}.dat")
            }
            DatSaveRepository(outFile).save(SaveSnapshot.fromPetState(state, System.currentTimeMillis()))
            true
        }.getOrDefault(false)
    }

    fun importBackupFrom(sourceFile: File): PetState? {
        if (!sourceFile.exists() || !sourceFile.isFile) return null
        val snap = DatSaveRepository(sourceFile).load() ?: return null
        // 匯入後順便存一份至 backups/ 目錄
        val restored = snap.toPetState()
        createBackup(restored, customPrefix = "imported")
        return restored
    }
}
