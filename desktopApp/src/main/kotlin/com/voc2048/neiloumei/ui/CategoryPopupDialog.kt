package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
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
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.roundToInt

private val TeaLightColors = lightColorScheme(
    primary = Color(0xFF8C4A1C),
    onPrimary = Color(0xFFFFFBF5),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF2B2118),
    surfaceVariant = Color(0xFFF3EAE0),
    onSurfaceVariant = Color(0xFF5C4738),
    outline = Color(0xFFD4BEA7),
)

/**
 * 分類功能彈窗：暖茶配色與卡片式排版，承載「投餵／活動／設定」操作分頁。
 * Category popup dialog with warm tea palette and clean card layout for Feed, Activity, and Settings.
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
        size = DpSize(360.dp, 300.dp),
        position = WindowPosition(Alignment.Center),
    )

    DialogWindow(
        onCloseRequest = onDismiss,
        state = dialogState,
        title = "${state.petName} · ${selectedCategory.title}",
        resizable = false,
        alwaysOnTop = true,
    ) {
        MaterialTheme(colorScheme = TeaLightColors) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    val selectedIdx = MenuCategory.entries.indexOf(selectedCategory)
                    TabRow(
                        selectedTabIndex = selectedIdx,
                        containerColor = Color(0xFFF5ECE2),
                        contentColor = Color(0xFF7A3E15),
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIdx]),
                                color = Color(0xFF8C4A1C),
                            )
                        },
                    ) {
                        MenuCategory.entries.forEach { category ->
                            Tab(
                                selected = selectedCategory == category,
                                onClick = { selectedCategory = category },
                                text = {
                                    Text(
                                        text = category.title,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (selectedCategory) {
                            MenuCategory.FEED -> FeedTabContent(
                                state = state,
                                onStoke = onStoke,
                                onUseCharcoal = onUseCharcoal,
                            )

                            MenuCategory.ACTIVITY -> ActivityTabContent()

                            MenuCategory.SETTINGS -> SettingsTabContent(
                                state = state,
                                renameDraft = renameDraft,
                                onDraftChange = { if (it.length <= 16) renameDraft = it },
                                onRename = { onRename(renameDraft) },
                                onHide = {
                                    onHide()
                                    onDismiss()
                                },
                                onExit = onExit,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedTabContent(
    state: PetState,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
) {
    val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough).roundToInt()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF6EFE6))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        StatChip(label = "熱度", value = "${state.temperature.roundToInt()} / $maxTemp")
        StatChip(label = "滷汁", value = "${state.broth}")
        StatChip(label = "炭", value = "${state.charcoalCount}")
    }

    Button(
        onClick = onStoke,
        enabled = state.broth >= TemperatureRules.STOKE_BROTH_COST,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("添柴加熱", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("熱度 +12 · 消耗 8 滷汁（冷卻 3 分鐘）", fontSize = 11.sp)
        }
    }

    Button(
        onClick = onUseCharcoal,
        enabled = state.charcoalCount > 0,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A4638)),
        modifier = Modifier.fillMaxWidth().height(50.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("投入木炭", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("即時升溫 +30 · 剩餘 ${state.charcoalCount} 顆", fontSize = 11.sp)
        }
    }
}

@Composable
private fun ColumnScope.ActivityTabContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF6EFE6))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "出遊探索（即將推出）",
            color = Color(0xFF2B2118),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "後續將開放「灶台邊 / 街市 / 老滷缸」三個探索地點，可查看返程預計溫度、真實時間倒數與寶箱結算。",
            color = Color(0xFF5C4738),
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
    }
    Spacer(modifier = Modifier.weight(1f))
    OutlinedButton(
        onClick = {},
        enabled = false,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Text("敬請期待 M2.2 探索系統", fontSize = 13.sp)
    }
}

@Composable
private fun ColumnScope.SettingsTabContent(
    state: PetState,
    renameDraft: String,
    onDraftChange: (String) -> Unit,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF6EFE6))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("寵物改名（免費無限次）", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A382B))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = renameDraft,
                onValueChange = onDraftChange,
                singleLine = true,
                placeholder = { Text("輸入新名字") },
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onRename,
                enabled = renameDraft.trim().isNotEmpty(),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("儲存", fontWeight = FontWeight.Bold)
            }
        }
    }

    Spacer(modifier = Modifier.weight(1f))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onHide,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.weight(1f).height(44.dp),
        ) {
            Text("隱藏${state.petName}", fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onExit,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB84A39)),
            modifier = Modifier.weight(1f).height(44.dp),
        ) {
            Text("退出程式", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = Color(0xFF755D4B), fontWeight = FontWeight.Medium)
        Text(value, fontSize = 14.sp, color = Color(0xFF2B2118), fontWeight = FontWeight.Bold)
    }
}
