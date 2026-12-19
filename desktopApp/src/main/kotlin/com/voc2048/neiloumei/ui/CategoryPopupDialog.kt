package com.voc2048.neiloumei.ui

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.LoadedMod
import com.voc2048.neiloumei.core.mod.ModActivityDef
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.mod.JarAddonManager
import com.voc2048.neiloumei.mod.LoadedJarAddon
import com.voc2048.neiloumei.core.model.AccessorySlot
import com.voc2048.neiloumei.core.model.OfflineActivityResumeMode
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.schedule.ScheduleEntry
import com.voc2048.neiloumei.core.state.TemperatureRules
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 主功能視窗：預設 1080x720 可自由縮放，共用 TeaPopupWindow 32dp 圓角外框與主題色彩。
 */
@Composable
internal fun CategoryPopupDialog(
    initialCategory: MenuCategory,
    state: PetState,
    nowMs: Long,
    petScale: Float,
    theme: AppThemePalette,
    discordEnabled: Boolean,
    discordStatus: String,
    autoStartEnabled: Boolean,
    loadedMods: List<LoadedMod>,
    jarAddons: List<LoadedJarAddon> = emptyList(),
    jarAddonManager: JarAddonManager? = null,
    addonHost: AddonHostContext? = null,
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
    onSaveOwnerProfile: (String, String) -> Unit,
    onChangeVolumes: (Float, Float, Float) -> Unit,
    onChangeFpsCap: (Int) -> Unit,
    onToggleAlwaysOnTop: (Boolean) -> Unit,
    onToggleAlwaysOnTopInFullscreen: (Boolean) -> Unit,
    onChangeHoverOpacity: (Float) -> Unit,
    onChangeHoverFadeSeconds: (Float) -> Unit,
    onChangeBackupInterval: (Int) -> Unit,
    onChangeMaxBackupCount: (Int) -> Unit,
    onChangeLanguageCode: (String) -> Unit,
    onSelectTheme: (String, Long, Long, Long, Long) -> Unit,
    onToggleGameMode: (Boolean) -> Unit,
    onToggleAutoGameModeFullscreen: (Boolean) -> Unit,
    onToggleWeekStartsOnSunday: (Boolean) -> Unit,
    onChangeOfflineResumeMode: (OfflineActivityResumeMode) -> Unit,
    onToggleSpeechBubble: (Boolean) -> Unit,
    onToggleControllerInput: (Boolean) -> Unit,
    onChangeHoverMenuCategories: (List<String>) -> Unit,
    onToggleReceiveBetaUpdates: (Boolean) -> Unit,
    onRequestAppExitForUpdate: () -> Unit,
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
    var selectedJarAddonId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember(state.petName) { mutableStateOf(state.petName) }
    val langCode = I18n.effectiveLanguage(
        savedCode = state.languageCode,
        sysLanguage = Locale.getDefault().language,
        sysCountry = Locale.getDefault().country,
        sysScript = Locale.getDefault().script,
    )
    val scheduleEnabled = ModRegistry.isScheduleEnabled(state.disabledModIds)
    if (!scheduleEnabled && selectedCategory == MenuCategory.SCHEDULE && selectedJarAddonId == null) {
        selectedCategory = MenuCategory.MODS
    }
    val activeTabAddons = jarAddons.filter {
        it.addon.id !in state.disabledModIds &&
            it.addon.id != ModRegistry.SCHEDULE_MOD_ID &&
            it.addon.localizedMenuTitle(langCode) != null
    }
    if (selectedJarAddonId != null && activeTabAddons.none { it.addon.id == selectedJarAddonId }) {
        selectedJarAddonId = null
    }

    val windowState = rememberWindowState(
        size = DpSize(1080.dp, 720.dp),
        position = WindowPosition(Alignment.Center),
    )
    val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough).roundToInt()
    val categoryKey = when (selectedCategory) {
        MenuCategory.FEED -> "menu.feed"
        MenuCategory.ACTIVITY -> "menu.activity"
        MenuCategory.SCHEDULE -> "menu.schedule"
        MenuCategory.APPEARANCE -> "menu.appearance"
        MenuCategory.CODEX -> "menu.codex"
        MenuCategory.MODS -> "menu.mods"
        MenuCategory.BACKUP -> "menu.backup"
        MenuCategory.SETTINGS -> "menu.settings"
    }

    TeaPopupWindow(
        title = "Lv ${state.levelProgress.level} · ${state.petName}   |   ${I18n.t("hud.broth", langCode)} ${state.broth}   |   ${I18n.t("hud.heat", langCode)} ${state.temperature.roundToInt()} / $maxTemp   |   ${I18n.t("hud.mood", langCode)} ${state.mood} / 100",
        windowTitle = "${state.petName} · ${I18n.t(categoryKey, langCode)}",
        size = DpSize(1080.dp, 720.dp),
        resizable = true,
        bringToFrontKey = initialCategory to selectedCategory,
        theme = theme,
        langCode = langCode,
        windowState = windowState,
        headerControls = {
            ChromeControlButton("—") { windowState.isMinimized = true }
            ChromeControlButton("□") {
                windowState.placement = if (windowState.placement == WindowPlacement.Maximized) {
                    WindowPlacement.Floating
                } else {
                    WindowPlacement.Maximized
                }
            }
            ChromeControlButton("×", isClose = true, onClick = onDismiss)
        },
        onDismiss = onDismiss,
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .width(156.dp)
                    .fillMaxHeight()
                    .background(theme.card)
                    .padding(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = I18n.t("menu.title", langCode),
                    color = theme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
                )
                MenuCategory.entries
                    .filter { it != MenuCategory.SETTINGS }
                    .filter { it != MenuCategory.SCHEDULE || scheduleEnabled }
                    .forEach { category ->
                        val selected = selectedJarAddonId == null && selectedCategory == category
                        val labelKey = when (category) {
                            MenuCategory.FEED -> "menu.feed"
                            MenuCategory.ACTIVITY -> "menu.activity"
                            MenuCategory.SCHEDULE -> "menu.schedule"
                            MenuCategory.APPEARANCE -> "menu.appearance"
                            MenuCategory.CODEX -> "menu.codex"
                            MenuCategory.MODS -> "menu.mods"
                            MenuCategory.BACKUP -> "menu.backup"
                            MenuCategory.SETTINGS -> "menu.settings"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (selected) theme.primary else Color.Transparent)
                                .clickable {
                                    selectedJarAddonId = null
                                    selectedCategory = category
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = I18n.t(labelKey, langCode),
                                color = if (selected) theme.onPrimary else theme.onCard,
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }

                activeTabAddons.forEach { jarEntry ->
                    val addonId = jarEntry.addon.id
                    val selected = selectedJarAddonId == addonId
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) theme.primary else Color.Transparent)
                            .clickable { selectedJarAddonId = addonId }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = jarEntry.addon.localizedMenuTitle(langCode) ?: jarEntry.addon.name,
                            color = if (selected) theme.onPrimary else theme.onCard,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }

                // 固定將「設定」置於側邊欄最後一行
                val settingsSelected = selectedJarAddonId == null && selectedCategory == MenuCategory.SETTINGS
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (settingsSelected) theme.primary else Color.Transparent)
                        .clickable {
                            selectedJarAddonId = null
                            selectedCategory = MenuCategory.SETTINGS
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = I18n.t("menu.settings", langCode),
                        color = if (settingsSelected) theme.onPrimary else theme.onCard,
                        fontSize = 15.sp,
                        fontWeight = if (settingsSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }

            val scrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(theme.background),
            ) {
                val activeJarEntry = selectedJarAddonId?.let { id -> activeTabAddons.firstOrNull { it.addon.id == id } }
                if (activeJarEntry != null && jarAddonManager != null && addonHost != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(start = 24.dp, top = 24.dp, end = 34.dp, bottom = 24.dp),
                    ) {
                        jarAddonManager.RenderSafeTab(activeJarEntry, addonHost)
                    }
                } else if (selectedCategory == MenuCategory.SCHEDULE) {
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

                            MenuCategory.CODEX -> CodexPanel(state = state)

                            MenuCategory.MODS -> ModManagerPanel(
                                state = state,
                                mods = loadedMods,
                                jarAddons = jarAddons,
                                onToggleMod = onToggleMod,
                                onRescanMods = onRescanMods,
                            )

                            MenuCategory.BACKUP -> BackupPanel(
                                state = state,
                                onRestoreState = onRestoreState,
                                onChangeBackupInterval = onChangeBackupInterval,
                                onChangeMaxBackupCount = onChangeMaxBackupCount,
                            )

                            MenuCategory.SETTINGS -> SettingsPanel(
                                state = state,
                                langCode = langCode,
                                theme = theme,
                                renameDraft = renameDraft,
                                petScale = petScale,
                                discordEnabled = discordEnabled,
                                discordStatus = discordStatus,
                                autoStartEnabled = autoStartEnabled,
                                onDraftChange = { if (it.length <= 16) renameDraft = it },
                                onRename = { onRename(renameDraft) },
                                onSaveOwnerProfile = onSaveOwnerProfile,
                                onChangeVolumes = onChangeVolumes,
                                onChangePetScale = onChangePetScale,
                                onToggleDiscord = onToggleDiscord,
                                onChangeFpsCap = onChangeFpsCap,
                                onToggleAlwaysOnTop = onToggleAlwaysOnTop,
                                onToggleAlwaysOnTopInFullscreen = onToggleAlwaysOnTopInFullscreen,
                                onChangeHoverOpacity = onChangeHoverOpacity,
                                onChangeHoverFadeSeconds = onChangeHoverFadeSeconds,
                                onChangeLanguageCode = onChangeLanguageCode,
                                onSelectTheme = onSelectTheme,
                                onToggleGameMode = onToggleGameMode,
                                onToggleAutoGameModeFullscreen = onToggleAutoGameModeFullscreen,
                                onToggleWeekStartsOnSunday = onToggleWeekStartsOnSunday,
                                onChangeOfflineResumeMode = onChangeOfflineResumeMode,
                                onToggleSpeechBubble = onToggleSpeechBubble,
                                onToggleControllerInput = onToggleControllerInput,
                                onChangeHoverMenuCategories = onChangeHoverMenuCategories,
                                onToggleReceiveBetaUpdates = onToggleReceiveBetaUpdates,
                                onRequestAppExitForUpdate = onRequestAppExitForUpdate,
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
