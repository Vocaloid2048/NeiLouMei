package com.voc2048.neiloumei.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import com.voc2048.neiloumei.core.model.PetState
import kotlin.math.roundToInt

/**
 * 分類功能彈窗：依點選的「投餵／活動／設定」開啟對應操作分頁。
 * Category popup dialog displaying Feed, Activity, or Settings actions.
 */
@Composable
internal fun CategoryPopupDialog(
    initialCategory: MenuCategory,
    state: PetState,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
    onRename: (String) -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var renameDraft by remember(state.petName) { mutableStateOf(state.petName) }

    val dialogState = rememberDialogState(
        size = DpSize(340.dp, 260.dp),
        position = WindowPosition(Alignment.Center),
    )

    DialogWindow(
        onCloseRequest = onDismiss,
        state = dialogState,
        title = "${state.petName} · ${selectedCategory.title}",
        resizable = false,
        alwaysOnTop = true,
    ) {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TabRow(selectedTabIndex = MenuCategory.entries.indexOf(selectedCategory)) {
                        MenuCategory.entries.forEach { category ->
                            Tab(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                text = { Text(category.title, fontWeight = FontWeight.Bold) },
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (selectedCategory) {
                            MenuCategory.FEED -> {
                                Text(
                                    text = "熱度 ${state.temperature.roundToInt()} / 100 · 滷汁 ${state.broth} · 炭 ${state.charcoalCount}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Button(
                                    onClick = onStoke,
                                    enabled = state.broth >= 8,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("添柴 (+12 熱度 / 花費 8 滷汁)")
                                }
                                Button(
                                    onClick = onUseCharcoal,
                                    enabled = state.charcoalCount > 0,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("使用炭 (+30 熱度 / 剩餘 ${state.charcoalCount})")
                                }
                            }

                            MenuCategory.ACTIVITY -> {
                                Text(
                                    text = "出遊探索功能開發中（M2.2 將加入灶台邊 / 街市 / 老滷缸與倒數動畫）。",
                                    fontSize = 13.sp,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedButton(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("出遊探索 (即將推出)")
                                }
                            }

                            MenuCategory.SETTINGS -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    OutlinedTextField(
                                        value = renameDraft,
                                        onValueChange = { if (it.length <= 16) renameDraft = it },
                                        singleLine = true,
                                        label = { Text("寵物名稱") },
                                        modifier = Modifier.weight(1f),
                                    )
                                    Button(
                                        onClick = { onRename(renameDraft) },
                                        enabled = renameDraft.trim().isNotEmpty(),
                                    ) {
                                        Text("改名")
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onHide()
                                            onDismiss()
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("隱藏${state.petName}")
                                    }
                                    Button(
                                        onClick = onExit,
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A)),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("退出程式")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
