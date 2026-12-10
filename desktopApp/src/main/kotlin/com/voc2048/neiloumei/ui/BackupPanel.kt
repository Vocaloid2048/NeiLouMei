package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas
import com.voc2048.neiloumei.save.BackupEntry
import com.voc2048.neiloumei.save.DesktopBackupManager
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun BackupPanel(
    state: PetState,
    onRestoreState: (PetState) -> Unit,
    onChangeBackupInterval: (Int) -> Unit,
    onChangeMaxBackupCount: (Int) -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    var backups by remember { mutableStateOf(DesktopBackupManager.listBackups()) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var maxCountDraft by remember(state.maxBackupCount) { mutableStateOf(state.maxBackupCount.toString()) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }

    fun refresh() {
        backups = DesktopBackupManager.listBackups()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(I18n.t("backup.title", lang), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
        Text(
            text = "備份採用與主存檔相同之 `.dat` 格式（內含 CRC32 校驗），儲存於 `${DesktopBackupManager.backupsDirectory().absolutePath}`。",
            fontSize = 12.sp,
            color = theme.mutedOnCard,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val entry = DesktopBackupManager.createBackup(state, maxBackups = state.maxBackupCount)
                    refresh()
                    statusBanner = if (entry != null) {
                        "已建立備份：${entry.fileName}"
                    } else {
                        "建立備份失敗"
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(I18n.t("backup.create_now", lang), fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    val dialog = FileDialog(null as Frame?, "匯出備份檔案 (.dat)", FileDialog.SAVE).apply {
                        file = "neiloumei_backup.dat"
                        isVisible = true
                    }
                    val dir = dialog.directory
                    val file = dialog.file
                    if (dir != null && file != null) {
                        val ok = DesktopBackupManager.exportBackupTo(state, File(dir, file))
                        statusBanner = if (ok) "已匯出至 $file" else "匯出失敗"
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(I18n.t("backup.export", lang), fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    val dialog = FileDialog(null as Frame?, "匯入並還原備份 (.dat)", FileDialog.LOAD).apply {
                        setFilenameFilter { _, name -> name.endsWith(".dat", ignoreCase = true) }
                        isVisible = true
                    }
                    val dir = dialog.directory
                    val file = dialog.file
                    if (dir != null && file != null) {
                        val restored = DesktopBackupManager.importBackupFrom(File(dir, file))
                        if (restored != null) {
                            onRestoreState(restored)
                            refresh()
                            statusBanner = "已匯入並還原：${restored.petName} (Lv.${restored.levelProgress.level})"
                        } else {
                            statusBanner = "匯入失敗：檔案格式錯誤或 CRC32 校驗未通過"
                        }
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(I18n.t("backup.import", lang), fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = {
                    runCatching {
                        val dir = DesktopBackupManager.backupsDirectory().apply { mkdirs() }
                        if (Desktop.isDesktopSupported()) {
                            Desktop.getDesktop().open(dir)
                        }
                    }
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(I18n.t("backup.open_dir", lang), fontWeight = FontWeight.Bold)
            }
        }

        if (statusBanner != null) {
            Text(
                text = statusBanner!!,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF9E531A),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFF6EFE6))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }

    // 自動備份排程與上限設定
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(I18n.t("backup.schedule_title", lang), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                0 to "關閉",
                2 to "每 2 分",
                5 to "每 5 分",
                10 to "每 10 分",
                20 to "每 20 分",
                30 to "每 30 分",
                60 to "每 60 分",
            ).forEach { (mins, lbl) ->
                val selected = state.autoBackupIntervalMinutes == mins
                Text(
                    text = lbl,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) theme.onPrimary else theme.onCard,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) theme.primary else theme.background)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                        .clickable { onChangeBackupInterval(mins) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("最大備份保留數量 (1–1000，預設 48)：", fontSize = 12.sp, color = theme.mutedOnCard)
            OutlinedTextField(
                value = maxCountDraft,
                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) maxCountDraft = it },
                singleLine = true,
                modifier = Modifier.width(88.dp),
            )
            Button(
                onClick = {
                    val count = (maxCountDraft.toIntOrNull() ?: 48).coerceIn(1, 1000)
                    maxCountDraft = count.toString()
                    onChangeMaxBackupCount(count)
                    DesktopBackupManager.pruneOldBackups(count)
                    refresh()
                    statusBanner = "已更新備份上限為 $count 個（超過將自動刪除最舊備份）"
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("套用", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (backups.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("尚無本機備份", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            Text("按下「立即建立備份」即可儲存目前進度快照，隨時安全回溯。", fontSize = 12.sp, color = theme.mutedOnCard)
        }
    } else {
        backups.forEach { entry ->
            BackupEntryCard(
                entry = entry,
                formattedTime = dateFormat.format(Date(entry.savedAtMs)),
                onRestore = {
                    val restored = DesktopBackupManager.restoreBackup(entry.file)
                    if (restored != null) {
                        onRestoreState(restored)
                        statusBanner = "已還原備份：${entry.fileName}"
                    } else {
                        statusBanner = "還原失敗：備份檔損毀或校驗失敗"
                    }
                },
                onDelete = {
                    if (DesktopBackupManager.deleteBackup(entry.file)) {
                        refresh()
                        statusBanner = "已刪除備份：${entry.fileName}"
                    }
                },
            )
        }
    }
}

@Composable
private fun BackupEntryCard(
    entry: BackupEntry,
    formattedTime: String,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PetLayersCanvas(
            state = PetState(characterId = entry.characterId, containerId = "lou_mei_pot"),
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(theme.background),
            animate = false,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${entry.petName} · Lv.${entry.level} · 滷汁 ${entry.broth}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = theme.onCard,
            )
            Text(
                text = "$formattedTime · ${entry.fileName}",
                fontSize = 11.sp,
                color = theme.mutedOnCard,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = onRestore,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("還原", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onDelete,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB53B30)),
            ) {
                Text("刪除", fontWeight = FontWeight.Bold)
            }
        }
    }
}
