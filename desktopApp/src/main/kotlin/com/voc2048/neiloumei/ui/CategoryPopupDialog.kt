package com.voc2048.neiloumei.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.mod.LoadedMod
import com.voc2048.neiloumei.core.mod.ModActivityDef
import com.voc2048.neiloumei.core.model.AccessorySlot
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.schedule.ScheduleEntry
import com.voc2048.neiloumei.core.state.TemperatureRules
import com.voc2048.neiloumei.tray.createPetWindowIcon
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
 * 主功能視窗：預設 1080x720 可自由縮放，32dp 圓角無系統標題列，搭配左側導覽與右側功能分頁。
 * Main feature window (1080x720, resizable, 32dp rounded undecorated with embedded top bar).
 */
@Composable
internal fun CategoryPopupDialog(
    initialCategory: MenuCategory,
    state: PetState,
    nowMs: Long,
    petScale: Float,
    discordEnabled: Boolean,
    discordStatus: String,
    autoStartEnabled: Boolean,
    loadedMods: List<LoadedMod>,
    onToggleAutoFeed: (Boolean) -> Unit,
    onToggleAutoBuyNecessities: (Boolean) -> Unit,
    onToggleAutoBuyGift: (Boolean) -> Unit,
    onToggleStar: (String) -> Unit,
    onBuyItem: (String, Int) -> Unit,
    onUseItem: (String, Int) -> Unit,
    onStartActivity: (ActivityType, Int, Int) -> Unit,
    onStartCustomActivity: (ModActivityDef, Int, Int) -> Unit,
    onStartExpedition: (ExpeditionLocation, Int) -> Unit,
    onRecallExpedition: () -> Unit,
    onReviveWithBroth: () -> Unit,
    onChangePetScale: (Float) -> Unit,
    onToggleDiscord: (Boolean) -> Unit,
    onSelectSkin: (String) -> Unit,
    onSelectContainer: (String) -> Unit,
    onEquipAccessory: (AccessorySlot, String?) -> Unit,
    onToggleMod: (String, Boolean) -> Unit,
    onRescanMods: () -> Unit,
    onRestoreState: (PetState) -> Unit,
    onToggleSoundMuted: (Boolean) -> Unit,
    onChangeFpsCap: (Int) -> Unit,
    onToggleAlwaysOnTop: (Boolean) -> Unit,
    onChangeHoverOpacity: (Float) -> Unit,
    onToggleGameMode: (Boolean) -> Unit,
    onToggleAutoGameModeFullscreen: (Boolean) -> Unit,
    onToggleWeekStartsOnSunday: (Boolean) -> Unit,
    onUpsertSchedule: (ScheduleEntry) -> Unit,
    onReplaceSchedule: (List<ScheduleEntry>) -> Unit,
    onRemoveSchedule: (String) -> Unit,
    onToggleSchedule: (String, Boolean) -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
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
    val petIcon = remember { BitmapPainter(createPetWindowIcon(64)) }

    Window(
        onCloseRequest = onDismiss,
        state = windowState,
        title = "${state.petName} · ${selectedCategory.title}",
        icon = petIcon,
        transparent = true,
        undecorated = true,
        resizable = true,
    ) {
        val windowShape = RoundedCornerShape(32.dp)
        MaterialTheme(colorScheme = TeaLightColors) {
            Surface(
                shape = windowShape,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(windowShape)
                    .border(1.5.dp, Color(0xFFCBB49D), windowShape),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 內嵌可拖曳頂欄（32dp 圓角下左右僅加 16dp 邊距）
                    WindowDraggableArea {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF8C4A1C))
                                .padding(horizontal = 16.dp)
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
                                    text = "滷汁 ${state.broth}   |   熱度 ${state.temperature.roundToInt()} / $maxTemp   |   心情 ${state.mood} / 100",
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

                        val scrollState = rememberScrollState()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFFF6EFE6)),
                        ) {
                            if (selectedCategory == MenuCategory.SCHEDULE) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                ) {
                                    SchedulePanel(
                                        state = state,
                                        onUpsertEntry = onUpsertSchedule,
                                        onReplaceAll = onReplaceSchedule,
                                        onRemoveEntry = onRemoveSchedule,
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                        .padding(start = 20.dp, top = 20.dp, bottom = 20.dp, end = 28.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    when (selectedCategory) {
                                        MenuCategory.FEED -> FeedShopPanel(
                                            state = state,
                                            onToggleAutoFeed = onToggleAutoFeed,
                                            onToggleAutoBuyNecessities = onToggleAutoBuyNecessities,
                                            onToggleAutoBuyGift = onToggleAutoBuyGift,
                                            onToggleStar = onToggleStar,
                                            onBuyItem = onBuyItem,
                                            onUseItem = onUseItem,
                                        )

                                        MenuCategory.ACTIVITY -> ActivityExpeditionPanel(
                                            state = state,
                                            nowMs = nowMs,
                                            onStartActivity = onStartActivity,
                                            onStartCustomActivity = onStartCustomActivity,
                                            onStartExpedition = onStartExpedition,
                                            onRecallExpedition = onRecallExpedition,
                                            onReviveWithBroth = onReviveWithBroth,
                                        )

                                        MenuCategory.SCHEDULE -> Unit

                                        MenuCategory.APPEARANCE -> AppearancePanel(
                                            state = state,
                                            onSelectSkin = onSelectSkin,
                                            onSelectContainer = onSelectContainer,
                                            onEquipAccessory = onEquipAccessory,
                                        )

                                        MenuCategory.MODS -> ModManagerPanel(
                                            state = state,
                                            mods = loadedMods,
                                            onToggleMod = onToggleMod,
                                            onRescanMods = onRescanMods,
                                        )

                                        MenuCategory.BACKUP -> BackupPanel(
                                            state = state,
                                            onRestoreState = onRestoreState,
                                        )

                                        MenuCategory.SETTINGS -> SettingsPanel(
                                            state = state,
                                            renameDraft = renameDraft,
                                            petScale = petScale,
                                            discordEnabled = discordEnabled,
                                            discordStatus = discordStatus,
                                            autoStartEnabled = autoStartEnabled,
                                            onDraftChange = { if (it.length <= 16) renameDraft = it },
                                            onRename = { onRename(renameDraft) },
                                            onChangePetScale = onChangePetScale,
                                            onToggleDiscord = onToggleDiscord,
                                            onSelectSkin = onSelectSkin,
                                            onSelectContainer = onSelectContainer,
                                            onEquipAccessory = onEquipAccessory,
                                            onToggleSoundMuted = onToggleSoundMuted,
                                            onChangeFpsCap = onChangeFpsCap,
                                            onToggleAlwaysOnTop = onToggleAlwaysOnTop,
                                            onChangeHoverOpacity = onChangeHoverOpacity,
                                            onToggleGameMode = onToggleGameMode,
                                            onToggleAutoGameModeFullscreen = onToggleAutoGameModeFullscreen,
                                            onToggleWeekStartsOnSunday = onToggleWeekStartsOnSunday,
                                            onToggleAutoStart = onToggleAutoStart,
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

private enum class SettingsTab(val title: String) {
    ALL("全部"),
    WINDOW("視窗與外觀"),
    PERFORMANCE("效能與音效"),
    SCHEDULE_AND_SOCIAL("排程與互動"),
    SYSTEM("寵物與系統"),
}

@Composable
private fun ColumnScope.SettingsPanel(
    state: PetState,
    renameDraft: String,
    petScale: Float,
    discordEnabled: Boolean,
    discordStatus: String,
    autoStartEnabled: Boolean,
    onDraftChange: (String) -> Unit,
    onRename: () -> Unit,
    onChangePetScale: (Float) -> Unit,
    onToggleDiscord: (Boolean) -> Unit,
    onSelectSkin: (String) -> Unit,
    onSelectContainer: (String) -> Unit,
    onEquipAccessory: (AccessorySlot, String?) -> Unit,
    onToggleSoundMuted: (Boolean) -> Unit,
    onChangeFpsCap: (Int) -> Unit,
    onToggleAlwaysOnTop: (Boolean) -> Unit,
    onChangeHoverOpacity: (Float) -> Unit,
    onToggleGameMode: (Boolean) -> Unit,
    onToggleAutoGameModeFullscreen: (Boolean) -> Unit,
    onToggleWeekStartsOnSunday: (Boolean) -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(SettingsTab.ALL) }
    var customSizeDraft by remember(petScale) {
        mutableStateOf((BASE_PET_SIZE_DP * petScale).roundToInt().toString())
    }

    fun matches(tab: SettingsTab, vararg keywords: String): Boolean {
        if (selectedTab != SettingsTab.ALL && selectedTab != tab) return false
        val q = searchQuery.trim()
        if (q.isEmpty()) return true
        return keywords.any { it.contains(q, ignoreCase = true) } || tab.title.contains(q, ignoreCase = true)
    }

    // 搜尋欄與分類 Chip 列
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            placeholder = { Text("搜尋設定項目（例如：幀率、縮放、置頂、星期、Discord...）") },
            modifier = Modifier.fillMaxWidth(),
        )
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SettingsTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                Text(
                    text = tab.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color(0xFFFFFBF5) else Color(0xFF6B4226),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                        .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(8.dp))
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }

    // 1. 視窗與外觀：置頂、縮放、懸浮透明度
    if (matches(SettingsTab.WINDOW, "置頂", "Always on Top", "最上層", "遮擋")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("桌寵置頂 (Always on Top)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                Text("開啟後桌寵永遠保持在最上層，不被其他視窗遮擋", fontSize = 11.sp, color = Color(0xFF7D6654))
            }
            Switch(checked = state.alwaysOnTop, onCheckedChange = onToggleAlwaysOnTop)
        }
    }

    if (matches(SettingsTab.WINDOW, "縮放", "大小", "寬高", "比例", "scale")) {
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
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) customSizeDraft = it },
                        singleLine = true,
                        label = { Text("寬高") },
                        modifier = Modifier.width(88.dp),
                    )
                    Button(
                        onClick = {
                            val px = customSizeDraft.toIntOrNull()
                            if (px != null) {
                                onChangePetScale((px / BASE_PET_SIZE_DP).coerceIn(0.5f, 2.0f))
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text("套用")
                    }
                }
            }
            Slider(
                value = petScale.coerceIn(0.5f, 2.0f),
                onValueChange = { onChangePetScale(it.coerceIn(0.5f, 2.0f)) },
                valueRange = 0.5f..2.0f,
                steps = 2,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF9E531A),
                    activeTrackColor = Color(0xFF9E531A),
                    inactiveTrackColor = Color(0xFFEBDACC),
                    activeTickColor = Color(0xFFFFFBF5),
                    inactiveTickColor = Color(0xFF9E531A),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { mark ->
                    val isCurrent = kotlin.math.abs(petScale - mark) < 0.08f
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onChangePetScale(mark) },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isCurrent) Color(0xFF9E531A) else Color(0xFFD4BEA7)),
                        )
                        Text(
                            text = "${(mark * 100).roundToInt()}%",
                            fontSize = 11.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) Color(0xFF9E531A) else Color(0xFF6B5544),
                        )
                    }
                }
            }
        }
    }

    if (matches(SettingsTab.WINDOW, "透明度", "懸浮", "半透明", "opacity")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val pct = (state.hoverOpacity * 100f).roundToInt()
            Text(
                text = "滑鼠懸浮桌寵透明度 ($pct%)（懸浮資訊卡維持 100% 不受影響）",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2B2118),
            )
            Slider(
                value = state.hoverOpacity.coerceIn(0.2f, 1.0f),
                onValueChange = { onChangeHoverOpacity(it.coerceIn(0.2f, 1.0f)) },
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF9E531A),
                    activeTrackColor = Color(0xFF9E531A),
                    inactiveTrackColor = Color(0xFFEBDACC),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // 2. 效能與音效：遊戲模式、幀率上限、靜音
    if (matches(SettingsTab.PERFORMANCE, "遊戲模式", "全螢幕", "隱藏", "效能")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("遊戲模式（手動隱藏與暫停動畫）", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                    Text("強制隱藏桌寵並暫停動畫繪製以節省效能", fontSize = 11.sp, color = Color(0xFF7D6654))
                }
                Switch(checked = state.gameModeEnabled, onCheckedChange = onToggleGameMode)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("全螢幕／遊戲時自動啟用遊戲模式", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                    Text("偵測到全螢幕應用程式或遊戲時自動隱藏並暫停，離開後自動恢復", fontSize = 11.sp, color = Color(0xFF7D6654))
                }
                Switch(checked = state.autoGameModeOnFullscreen, onCheckedChange = onToggleAutoGameModeFullscreen)
            }
        }
    }

    if (matches(SettingsTab.PERFORMANCE, "幀率", "FPS", "省電", "刷新率")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val fpsTierLabel = when {
                state.fpsCap <= 24 -> "省電低耗"
                state.fpsCap <= 60 -> "標準流暢"
                else -> "高刷新率"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "動畫幀率上限 (${state.fpsCap} FPS · $fpsTierLabel)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2B2118),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 24, 30, 60, 120).forEach { preset ->
                        val selected = state.fpsCap == preset
                        Text(
                            text = "$preset",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color(0xFFFFFBF5) else Color(0xFF6B4226),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                                .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(6.dp))
                                .clickable { onChangeFpsCap(preset) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Slider(
                value = state.fpsCap.coerceIn(10, 120).toFloat(),
                onValueChange = { onChangeFpsCap(it.roundToInt()) },
                valueRange = 10f..120f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFF9E531A),
                    activeTrackColor = Color(0xFF9E531A),
                    inactiveTrackColor = Color(0xFFEBDACC),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (matches(SettingsTab.PERFORMANCE, "靜音", "音效", "聲音", "sound")) {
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
                Text("靜音音效", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                Text("關閉戳擊、添柴與禮物提示音效", fontSize = 11.sp, color = Color(0xFF7D6654))
            }
            Switch(checked = state.soundMuted, onCheckedChange = onToggleSoundMuted)
        }
    }

    // 3. 排程與互動：一星期的第一天、Discord Rich Presence、累計互動
    if (matches(SettingsTab.SCHEDULE_AND_SOCIAL, "星期", "一週", "第一天", "日程", "課表")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("一星期的第一天", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                Text("控制日程表週課表的起始欄位順序（預設星期日）", fontSize = 11.sp, color = Color(0xFF7D6654))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(true to "星期日", false to "星期一").forEach { (sunFirst, lbl) ->
                    val selected = state.weekStartsOnSunday == sunFirst
                    Text(
                        text = lbl,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color(0xFFFFFBF5) else Color(0xFF6B4226),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                            .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(8.dp))
                            .clickable { onToggleWeekStartsOnSunday(sunFirst) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    if (matches(SettingsTab.SCHEDULE_AND_SOCIAL, "Discord", "Rich Presence", "狀態")) {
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
                Text("Discord 遊戲狀態 (Rich Presence)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                Text("狀態：$discordStatus", fontSize = 12.sp, color = Color(0xFF9E531A), fontWeight = FontWeight.Medium)
            }
            Switch(checked = discordEnabled, onCheckedChange = onToggleDiscord)
        }
    }

    if (matches(SettingsTab.SCHEDULE_AND_SOCIAL, "互動", "打字", "次數", "滷汁")) {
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
            Text("累計互動次數（每 100 字 +1 滷汁）", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
            Text("${state.totalInteractions} 次", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9E531A))
        }
    }

    // 4. 寵物與系統：改名、開機啟動、隱藏／退出
    if (matches(SettingsTab.SYSTEM, "改名", "名字", "名稱")) {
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
    }

    if (matches(SettingsTab.SYSTEM, "開機", "啟動", "autoStart")) {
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
                Text("開機自動啟動", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                Text("登入系統時自動在桌面開啟桌寵", fontSize = 11.sp, color = Color(0xFF7D6654))
            }
            Switch(checked = autoStartEnabled, onCheckedChange = onToggleAutoStart)
        }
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
