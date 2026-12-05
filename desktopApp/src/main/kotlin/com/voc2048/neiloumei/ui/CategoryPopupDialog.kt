package com.voc2048.neiloumei.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.VerticalScrollbar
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.core.economy.OfflineAndPresenceRules
import com.voc2048.neiloumei.core.economy.ShopRules
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.state.TemperatureRules
import com.voc2048.neiloumei.window.BASE_PET_SIZE_DP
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
 * 主功能視窗：預設 1080x720 可自由縮放，無系統標題列，改以內嵌可拖曳頂欄搭配左側導覽與雙欄商店卡片。
 * Main feature window (default 1080x720, resizable, undecorated with embedded draggable bar).
 */
@Composable
internal fun CategoryPopupDialog(
    initialCategory: MenuCategory,
    state: PetState,
    petScale: Float,
    discordEnabled: Boolean,
    discordClientId: String,
    discordStatus: String,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
    onBuyCharcoal: () -> Unit,
    onFeedSnack: () -> Unit,
    onUnlockAutoHeat: () -> Unit,
    onToggleAutoHeat: (Boolean) -> Unit,
    onChangePetScale: (Float) -> Unit,
    onToggleDiscord: (Boolean) -> Unit,
    onUpdateDiscordClientId: (String) -> Unit,
    onRename: (String) -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var renameDraft by remember(state.petName) { mutableStateOf(state.petName) }

    val windowState = rememberWindowState(
        size = DpSize(1080.dp, 720.dp),
        position = WindowPosition(Alignment.Center),
    )
    val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough).roundToInt()

    Window(
        onCloseRequest = onDismiss,
        state = windowState,
        undecorated = true,
        resizable = true,
    ) {
        MaterialTheme(colorScheme = TeaLightColors) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, Color(0xFFCBB49D)),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 內嵌可拖曳頂欄（無系統標題列）
                    WindowDraggableArea {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF8C4A1C))
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Lv ${state.levelProgress.level} · ${state.petName}",
                                    color = Color(0xFFFFFBF5),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "滷汁 ${state.broth}   |   熱度 ${state.temperature.roundToInt()} / $maxTemp   |   心情 ${state.mood} / 100   |   炭 ${state.charcoalCount}",
                                    color = Color(0xFFFCE8D2),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ChromeControlButton("—") { windowState.isMinimized = true }
                                ChromeControlButton("□") {
                                    windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                                        WindowPlacement.Floating
                                    } else {
                                        WindowPlacement.Maximized
                                    }
                                }
                                ChromeControlButton("×", isClose = true, onClick = onDismiss)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        // 左側分類導覽欄
                        Column(
                            modifier = Modifier
                                .width(156.dp)
                                .fillMaxHeight()
                                .background(Color(0xFFFFFDF9))
                                .padding(vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "功能選單",
                                color = Color(0xFF9E531A),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                            )
                            MenuCategory.entries.forEach { category ->
                                val selected = selectedCategory == category
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (selected) Color(0xFF9E531A) else Color.Transparent)
                                        .clickable { selectedCategory = category }
                                        .padding(horizontal = 18.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        text = category.title,
                                        color = if (selected) Color(0xFFFFFBF5) else Color(0xFF3A2B20),
                                        fontSize = 15.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        // 右側內容區（含明顯捲軸提示）
                        val scrollState = rememberScrollState()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFFF6EFE6)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                                    .padding(start = 20.dp, top = 20.dp, bottom = 20.dp, end = 28.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                when (selectedCategory) {
                                    MenuCategory.FEED -> FeedCardsGrid(
                                        state = state,
                                        onStoke = onStoke,
                                        onUseCharcoal = onUseCharcoal,
                                        onBuyCharcoal = onBuyCharcoal,
                                        onFeedSnack = onFeedSnack,
                                    )

                                    MenuCategory.ACTIVITY -> ActivityOverview()

                                    MenuCategory.SETTINGS -> SettingsPanel(
                                        state = state,
                                        renameDraft = renameDraft,
                                        petScale = petScale,
                                        discordEnabled = discordEnabled,
                                        discordClientId = discordClientId,
                                        discordStatus = discordStatus,
                                        onDraftChange = { if (it.length <= 16) renameDraft = it },
                                        onRename = { onRename(renameDraft) },
                                        onUnlockAutoHeat = onUnlockAutoHeat,
                                        onToggleAutoHeat = onToggleAutoHeat,
                                        onChangePetScale = onChangePetScale,
                                        onToggleDiscord = onToggleDiscord,
                                        onUpdateDiscordClientId = onUpdateDiscordClientId,
                                        onHide = {
                                            onHide()
                                            onDismiss()
                                        },
                                        onExit = onExit,
                                    )
                                }
                            }
                            VerticalScrollbar(
                                adapter = rememberScrollbarAdapter(scrollState),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChromeControlButton(
    symbol: String,
    isClose: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 30.dp, height = 24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(if (isClose) Color(0xFFB84A39) else Color(0x33FFFFFF))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = symbol,
            color = Color(0xFFFFFBF5),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun FeedCardsGrid(
    state: PetState,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
    onBuyCharcoal: () -> Unit,
    onFeedSnack: () -> Unit,
) {
    Text(
        text = "加熱與投餵商店",
        color = Color(0xFF2B2118),
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ItemActionCard(
            title = "添柴加熱",
            costText = "${TemperatureRules.STOKE_BROTH_COST} 滷汁",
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

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ItemActionCard(
            title = "購買木炭",
            costText = "${ShopRules.CHARCOAL_PRICE} 滷汁",
            effectText = "庫存木炭 +1 顆",
            buttonLabel = "購買",
            enabled = state.broth >= ShopRules.CHARCOAL_PRICE,
            onClick = onBuyCharcoal,
            icon = { CharcoalPixelIcon() },
            modifier = Modifier.weight(1f),
        )
        ItemActionCard(
            title = "滷味小點心",
            costText = "${ShopRules.SNACK_PRICE} 滷汁",
            effectText = "心情 +${ShopRules.SNACK_MOOD_GAIN}",
            buttonLabel = "購買投餵",
            enabled = state.broth >= ShopRules.SNACK_PRICE,
            onClick = onFeedSnack,
            icon = { SnackPixelIcon() },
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            color = Color(0xFF2B2118),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            icon()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = costText,
                    color = Color(0xFF9E531A),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
                Button(
                    onClick = onClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(7.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
                ) {
                    Text(buttonLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            text = effectText,
            color = Color(0xFF6B5544),
            fontSize = 13.sp,
        )
    }
}

@Composable
private fun FirewoodPixelIcon() {
    Canvas(modifier = Modifier.size(52.dp)) {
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
    Canvas(modifier = Modifier.size(52.dp)) {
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
private fun SnackPixelIcon() {
    Canvas(modifier = Modifier.size(52.dp)) {
        val px = size.width / 12f
        fun block(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
            drawRect(color, Offset(gx * px, gy * px), Size(gw * px, gh * px))
        }
        block(2, 6, 8, 3, Color(0xFFD9B89C))
        block(3, 3, 6, 4, Color(0xFFB46927))
        block(4, 4, 2, 2, Color(0xFF6B3E2E))
        block(6, 5, 2, 1, Color(0xFF69AE49))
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
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "出遊探索（即將推出）",
            color = Color(0xFF2B2118),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "後續將在此開放「灶台邊 / 街市 / 老滷缸」三個探索地點，發派前可預覽返程預計溫度，出發後於懸浮面板上方進度條追蹤倒數。",
            color = Color(0xFF5C4738),
            fontSize = 14.sp,
            lineHeight = 21.sp,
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
    petScale: Float,
    discordEnabled: Boolean,
    discordClientId: String,
    discordStatus: String,
    onDraftChange: (String) -> Unit,
    onRename: () -> Unit,
    onUnlockAutoHeat: () -> Unit,
    onToggleAutoHeat: (Boolean) -> Unit,
    onChangePetScale: (Float) -> Unit,
    onToggleDiscord: (Boolean) -> Unit,
    onUpdateDiscordClientId: (String) -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
) {
    var customSizeDraft by remember(petScale) {
        mutableStateOf((BASE_PET_SIZE_DP * petScale).roundToInt().toString())
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val currentPx = (BASE_PET_SIZE_DP * petScale).roundToInt()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "桌寵縮放大小 (${(petScale * 100).roundToInt()}% · ${currentPx}×$currentPx)",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2B2118),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = customSizeDraft,
                    onValueChange = { v -> customSizeDraft = v.filter { it.isDigit() }.take(3) },
                    singleLine = true,
                    label = { Text("寬高") },
                    modifier = Modifier.width(88.dp),
                )
                Button(
                    onClick = {
                        val px = customSizeDraft.toIntOrNull()?.coerceIn(140, 840) ?: return@Button
                        onChangePetScale(px / BASE_PET_SIZE_DP)
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("套用")
                }
            }
        }
        // 帶節點圓點的 50% - 300% 進度滑桿
        Slider(
            value = petScale,
            onValueChange = { raw ->
                val snapped = ((raw * 10f).roundToInt() / 10f).coerceIn(0.5f, 3.0f)
                onChangePetScale(snapped)
            },
            valueRange = 0.5f..3.0f,
            steps = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf(0.5f, 1.0f, 1.5f, 2.0f, 2.5f, 3.0f).forEach { mark ->
                val active = kotlin.math.abs(petScale - mark) < 0.06f
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onChangePetScale(mark) },
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (active) Color(0xFF9E531A) else Color(0xFFD4BEA7)),
                    )
                    Text(
                        text = "${(mark * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) Color(0xFF9E531A) else Color(0xFF6B5544),
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("寵物改名（免費無限次）", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A382B))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("自動購買燃料加熱", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
            Text(
                "熱度低於 50 時自動花 8 滷汁添柴（今日存在感 ${state.presenceEarnedToday}/40）",
                fontSize = 12.sp,
                color = Color(0xFF6B5544),
            )
        }
        if (state.autoHeatUnlocked) {
            Switch(checked = state.autoHeatEnabled, onCheckedChange = onToggleAutoHeat)
        } else {
            Button(
                onClick = onUnlockAutoHeat,
                enabled = state.broth >= OfflineAndPresenceRules.AUTO_HEAT_UNLOCK_COST,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("解鎖 (${OfflineAndPresenceRules.AUTO_HEAT_UNLOCK_COST})", fontWeight = FontWeight.Bold)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Discord 遊戲狀態 (Rich Presence)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                Text("狀態：$discordStatus", fontSize = 12.sp, color = Color(0xFF9E531A), fontWeight = FontWeight.Medium)
            }
            Switch(checked = discordEnabled, onCheckedChange = onToggleDiscord)
        }
        OutlinedTextField(
            value = discordClientId,
            onValueChange = onUpdateDiscordClientId,
            singleLine = true,
            label = { Text("Discord Application ID") },
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Spacer(modifier = Modifier.weight(1f))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
