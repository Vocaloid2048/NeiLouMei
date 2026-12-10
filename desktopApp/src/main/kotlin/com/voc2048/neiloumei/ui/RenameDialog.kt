package com.voc2048.neiloumei.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * 免費無限次改名對話框：使用統一 TeaPopupWindow。
 */
@Composable
internal fun RenameDialog(
    currentName: String,
    theme: AppThemePalette = AppThemeRegistry.presets.first(),
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(currentName) { mutableStateOf(currentName) }
    TeaPopupWindow(
        title = "替寵物改名（免費無限次）",
        windowTitle = "替寵物改名",
        size = DpSize(340.dp, 215.dp),
        alwaysOnTop = true,
        theme = theme,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 16) text = it },
                singleLine = true,
                label = { Text("寵物名字") },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                Button(
                    onClick = { onConfirm(text.ifBlank { currentName }) },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("儲存", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
