package com.voc2048.neiloumei.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import com.voc2048.neiloumei.core.economy.OfflineAndPresenceRules
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.roundToInt

private val TeaLightColors = lightColorScheme(
    primary = Color(0xFF9E531A),
    onPrimary = Color(0xFFFFFBF5),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF2B2118),
    surfaceVariant = Color(0xFFF6EFE6),
    onSurfaceVariant = Color(0xFF5C4738),
    outline = Color(0xFFD4BEA7),
)

/**
 * 側邊欄＋卡片式功能彈窗：暖茶頂欄與左側分類導覽，右側以 2 欄像素卡片呈現操作項目。
 * Sidebar + card-grid popup dialog with warm tea header, left navigation, and pixel item cards.
 */
@Composable
internal fun CategoryPopupDialog(
    initialCategory: MenuCategory,
    state: PetState,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
    onUnlockAutoHeat: () -> Unit,
    onToggleAutoHeat: (Boolean) -> Unit,
    onRename: (String) -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var renameDraft by remember(state.petName) { mutableStateOf(state.petName) }

    val dialogState = rememberDialogState(
        size = DpSize(560.dp, 380.dp),
        position = WindowPosition(Alignment.Center),
    )
    val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough).roundToInt()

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
                    // 頂部暖茶狀態列
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF8C4A1C))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Lv ${state.levelProgress.level} · ${state.petName}",
                            color = Color(0xFFFFFBF5),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "滷汁 ${state.broth}   |   熱度 ${state.temperature.roundToInt()} / $maxTemp   |   炭 ${state.charcoalCount}",
                            color = Color(0xFFFCE8D2),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        // 左側分類導覽欄
                        Column(
                            modifier = Modifier
                                .width(114.dp)
                                .fillMaxHeight()
                                .background(Color(0xFFFFFDF9))
                                .padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "功能選單",
                                color = Color(0xFF9E531A),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            )
                            MenuCategory.entries.forEach { category ->
                                val selected = selectedCategory == category
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (selected) Color(0xFF9E531A) else Color.Transparent)
                                        .clickable { selectedCategory = category }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = category.title,
                                        color = if (selected) Color(0xFFFFFBF5) else Color(0xFF3A2B20),
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        // 右側內容區
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFFF6EFE6))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (selectedCategory) {
                                MenuCategory.FEED -> FeedCardsGrid(
                                    state = state,
                                    onStoke = onStoke,
                                    onUseCharcoal = onUseCharcoal,
                                )

                                MenuCategory.ACTIVITY -> ActivityOverview()

                                MenuCategory.SETTINGS -> SettingsPanel(
                                    state = state,
                                    renameDraft = renameDraft,
                                    onDraftChange = { if (it.length <= 16) renameDraft = it },
                                    onRename = { onRename(renameDraft) },
                                    onUnlockAutoHeat = onUnlockAutoHeat,
                                    onToggleAutoHeat = onToggleAutoHeat,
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
}

@Composable
private fun FeedCardsGrid(
    state: PetState,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ItemActionCard(
            title = "添柴加熱",
            costText = "8 滷汁",
            effectText = "熱度 +12 · 冷卻 3 分鐘",
            buttonLabel = "添柴",
            enabled = state.broth >= TemperatureRules.STOKE_BROTH_COST,
            onClick = onStoke,
            icon = { FirewoodPixelIcon() },
            modifier = Modifier.weight(1f),
        )
        ItemActionCard(
            title = "投入木炭",
            costText = "剩餘 ${state.charcoalCount} 顆",
            effectText = "熱度 +30 · 即時升溫",
            buttonLabel = "用炭",
            enabled = state.charcoalCount > 0,
            onClick = onUseCharcoal,
            icon = { CharcoalPixelIcon() },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ItemActionCard(
    title: String,
    costText: String,
    effectText: String,
    buttonLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            color = Color(0xFF2B2118),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            icon()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = costText,
                    color = Color(0xFF9E531A),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Button(
                    onClick = onClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(7.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(buttonLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            text = effectText,
            color = Color(0xFF6B5544),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun FirewoodPixelIcon() {
    Canvas(modifier = Modifier.size(44.dp)) {
        val px = size.width / 12f
        fun block(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
            drawRect(color, Offset(gx * px, gy * px), Size(gw * px, gh * px))
        }
        block(2, 7, 8, 3, Color(0xFF7A4B2A))
        block(3, 8, 6, 1, Color(0xFF9C663B))
        block(4, 3, 4, 4, Color(0xFFE26A2C))
        block(5, 2, 2, 3, Color(0xFFFFB74D))
    }
}

@Composable
private fun CharcoalPixelIcon() {
    Canvas(modifier = Modifier.size(44.dp)) {
        val px = size.width / 12f
        fun block(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
            drawRect(color, Offset(gx * px, gy * px), Size(gw * px, gh * px))
        }
        block(3, 4, 6, 5, Color(0xFF2B2725))
        block(2, 5, 8, 3, Color(0xFF3D3734))
        block(4, 5, 2, 1, Color(0xFF6E655F))
        block(7, 6, 2, 2, Color(0xFFE05A2B))
    }
}

@Composable
private fun ColumnScope.ActivityOverview() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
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
            text = "M2.2 將在此分頁開放「灶台邊 / 街市 / 老滷缸」三個探索地點，發派前可預覽返程預計溫度，出發後於上方進度條追蹤倒數。",
            color = Color(0xFF5C4738),
            fontSize = 13.sp,
            lineHeight = 19.sp,
        )
    }
    Spacer(modifier = Modifier.weight(1f))
    OutlinedButton(
        onClick = {},
        enabled = false,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("敬請期待出遊探索系統", fontSize = 13.sp)
    }
}

@Composable
private fun ColumnScope.SettingsPanel(
    state: PetState,
    renameDraft: String,
    onDraftChange: (String) -> Unit,
    onRename: () -> Unit,
    onUnlockAutoHeat: () -> Unit,
    onToggleAutoHeat: (Boolean) -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "自動購買燃料加熱",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2B2118),
            )
            Text(
                text = "熱度低於 50 時自動花 8 滷汁添柴（今日存在感 ${state.presenceEarnedToday}/40）",
                fontSize = 11.sp,
                color = Color(0xFF6B5544),
            )
        }
        if (state.autoHeatUnlocked) {
            Switch(
                checked = state.autoHeatEnabled,
                onCheckedChange = onToggleAutoHeat,
            )
        } else {
            Button(
                onClick = onUnlockAutoHeat,
                enabled = state.broth >= OfflineAndPresenceRules.AUTO_HEAT_UNLOCK_COST,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("解鎖 (${OfflineAndPresenceRules.AUTO_HEAT_UNLOCK_COST})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text("隱藏${state.petName}", fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onExit,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB84A39)),
            modifier = Modifier.weight(1f),
        ) {
            Text("退出程式", fontWeight = FontWeight.Bold)
        }
    }
}
