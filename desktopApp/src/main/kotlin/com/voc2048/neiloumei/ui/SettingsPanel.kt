package com.voc2048.neiloumei.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.voc2048.neiloumei.platform.AppUpdateChecker
import com.voc2048.neiloumei.platform.ReleaseUpdateInfo
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.model.DEFAULT_HOVER_MENU_CATEGORIES
import com.voc2048.neiloumei.core.model.OfflineActivityResumeMode
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.platform.UpdateApplyOutcome
import com.voc2048.neiloumei.window.BASE_PET_SIZE_DP
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.awt.Desktop
import java.lang.management.ManagementFactory
import java.net.URI
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SettingsTab(val titleKey: String) {
    ALL("settings.tab_all"),
    PET("settings.tab_pet"),
    PERFORMANCE("settings.tab_performance"),
    SOCIAL("settings.tab_social"),
    SYSTEM("settings.tab_system"),
    ABOUT("settings.tab_about"),
}

private enum class ThemeColorSlot(val labelKey: String) {
    PRIMARY("settings.color_primary"),
    SECONDARY("settings.color_secondary"),
    BACKGROUND("settings.color_background"),
    CARD("settings.color_card"),
}

@Composable
private fun SubCategoryHeader(title: String, theme: AppThemePalette) {
    Text(
        text = title,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = theme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 2.dp),
    )
}

@Composable
internal fun ColumnScope.SettingsPanel(
    state: PetState,
    langCode: String,
    theme: AppThemePalette,
    renameDraft: String,
    petScale: Float,
    discordEnabled: Boolean,
    discordStatus: String,
    autoStartEnabled: Boolean,
    onDraftChange: (String) -> Unit,
    onRename: () -> Unit,
    onSaveOwnerProfile: (String, String) -> Unit,
    onChangeVolumes: (Float, Float, Float) -> Unit,
    onChangePetScale: (Float) -> Unit,
    onToggleDiscord: (Boolean) -> Unit,
    onChangeFpsCap: (Int) -> Unit,
    onToggleAlwaysOnTop: (Boolean) -> Unit,
    onToggleAlwaysOnTopInFullscreen: (Boolean) -> Unit,
    onChangeHoverOpacity: (Float) -> Unit,
    onChangeHoverFadeSeconds: (Float) -> Unit,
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
    onToggleAutoStart: (Boolean) -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableStateOf(SettingsTab.ALL) }
    var showLibrariesDialog by remember { mutableStateOf(false) }
    var themeDropdownExpanded by remember { mutableStateOf(false) }
    var editingColorSlot by remember { mutableStateOf<ThemeColorSlot?>(null) }

    var ownerNameDraft by remember(state.ownerName) { mutableStateOf(state.ownerName) }
    var ownerBirthdayDraft by remember(state.ownerBirthday) { mutableStateOf(state.ownerBirthday) }
    var customSizeDraft by remember(petScale) {
        mutableStateOf((BASE_PET_SIZE_DP * petScale).roundToInt().toString())
    }

    // 每秒更新當前記憶體用量：實例使用量 [整個軟件的RAM使用量]
    var heapUsedMb by remember { mutableLongStateOf(0L) }
    var totalProcessMb by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val memBean = ManagementFactory.getMemoryMXBean()
        while (isActive) {
            val heap = memBean.heapMemoryUsage
            val nonHeap = memBean.nonHeapMemoryUsage
            heapUsedMb = (heap.used / (1024L * 1024L)).coerceAtLeast(1L)
            totalProcessMb = ((heap.committed + nonHeap.committed) / (1024L * 1024L)).coerceAtLeast(heapUsedMb)
            delay(1000L)
        }
    }

    fun matches(tab: SettingsTab, vararg keywords: String): Boolean {
        if (selectedTab != SettingsTab.ALL && selectedTab != tab) return false
        val q = searchQuery.trim()
        if (q.isEmpty()) return true
        return keywords.any { it.contains(q, ignoreCase = true) } || I18n.t(tab.titleKey, langCode).contains(q, ignoreCase = true)
    }

    // 搜尋欄與分類 Chip 列
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            placeholder = { Text(I18n.t("settings.search_hint", langCode)) },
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
                    text = I18n.t(tab.titleKey, langCode),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) theme.onPrimary else theme.onCard,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) theme.primary else theme.background)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }

    // =========================================================================
    // 1. 桌寵
    // =========================================================================
    val showPetSection = matches(
        SettingsTab.PET,
        "名字", "主人", "生日", "音效", "音量", "置頂", "縮放", "大小", "透明度", "漸變", "懸浮", "按鈕", "排序",
    )
    if (showPetSection) {
        SubCategoryHeader(I18n.t("settings.header_pet", langCode), theme)
    }

    if (matches(SettingsTab.PET, "名字", "改名", "主人", "生日")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(I18n.t("settings.profile_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = onDraftChange,
                    singleLine = true,
                    label = { Text(I18n.t("settings.pet_name_label", langCode)) },
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onRename,
                    enabled = renameDraft.trim().isNotEmpty(),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(I18n.t("settings.btn_save", langCode), fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = ownerNameDraft,
                    onValueChange = { if (it.length <= 16) ownerNameDraft = it },
                    singleLine = true,
                    label = { Text(I18n.t("settings.owner_name_label", langCode)) },
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = ownerBirthdayDraft,
                    onValueChange = { if (it.length <= 10) ownerBirthdayDraft = it },
                    singleLine = true,
                    label = { Text(I18n.t("settings.owner_birthday_label", langCode)) },
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onSaveOwnerProfile(ownerNameDraft, ownerBirthdayDraft) },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(I18n.t("settings.btn_apply", langCode), fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (matches(SettingsTab.PET, "音效", "音量", "聲音", "sound", "volume")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(I18n.t("settings.volume_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            VolumeSliderRow(I18n.t("settings.vol_master", langCode), state.masterVolume, theme) { v ->
                onChangeVolumes(v, state.petSoundVolume, state.uiSoundVolume)
            }
            VolumeSliderRow(I18n.t("settings.vol_pet", langCode), state.petSoundVolume, theme) { v ->
                onChangeVolumes(state.masterVolume, v, state.uiSoundVolume)
            }
            VolumeSliderRow(I18n.t("settings.vol_ui", langCode), state.uiSoundVolume, theme) { v ->
                onChangeVolumes(state.masterVolume, state.petSoundVolume, v)
            }
        }
    }



    if (matches(SettingsTab.PET, "縮放", "大小", "寬高", "比例", "scale")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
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
                    text = I18n.t("settings.scale_title", langCode).replace("{0}", "${(petScale * 100).roundToInt()}").replace("{1}", "$currentPx"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.onCard,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customSizeDraft,
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) customSizeDraft = it },
                        singleLine = true,
                        label = { Text(I18n.t("settings.scale_width_height", langCode)) },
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
                        Text(I18n.t("settings.btn_apply", langCode))
                    }
                }
            }
            val detents = listOf(0.5f, 1.0f, 1.5f, 2.0f)
            Slider(
                value = petScale.coerceIn(0.5f, 2.0f),
                onValueChange = { raw ->
                    // 自由整數值拖曳 + 接近 50/100/150/200% 時提供輕微阻力吸附
                    val snappedDetent = detents.firstOrNull { abs(raw - it) <= 0.035f }
                    val next = snappedDetent ?: (((raw * 100f).roundToInt()) / 100f)
                    onChangePetScale(next.coerceIn(0.5f, 2.0f))
                },
                valueRange = 0.5f..2.0f,
                colors = SliderDefaults.colors(
                    thumbColor = theme.primary,
                    activeTrackColor = theme.primary,
                    inactiveTrackColor = theme.borderColor,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                detents.forEach { mark ->
                    val isCurrent = abs(petScale - mark) < 0.04f
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onChangePetScale(mark) },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isCurrent) theme.primary else theme.borderColor),
                        )
                        Text(
                            text = "${(mark * 100).roundToInt()}%",
                            fontSize = 11.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) theme.primary else theme.mutedOnCard,
                        )
                    }
                }
            }
        }
    }

    if (matches(SettingsTab.PET, "透明度", "懸浮", "半透明", "漸變", "opacity", "fade")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val pct = (state.hoverOpacity * 100f).roundToInt()
            Text(
                text = I18n.t("settings.opacity_title", langCode).replace("{0}", "$pct"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = theme.onCard,
            )
            Slider(
                value = state.hoverOpacity.coerceIn(0.2f, 1.0f),
                onValueChange = { onChangeHoverOpacity(it.coerceIn(0.2f, 1.0f)) },
                valueRange = 0.2f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = theme.primary,
                    activeTrackColor = theme.primary,
                    inactiveTrackColor = theme.borderColor,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            val fadeLabel = String.format(Locale.US, "%.1fs", state.hoverFadeSeconds.coerceIn(0f, 2f))
            Text(
                text = "${I18n.t("settings.hover_fade.title", langCode)} ($fadeLabel)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = theme.onCard,
            )
            Slider(
                value = state.hoverFadeSeconds.coerceIn(0f, 2f),
                onValueChange = { onChangeHoverFadeSeconds((it * 10f).roundToInt() / 10f) },
                valueRange = 0f..2f,
                colors = SliderDefaults.colors(
                    thumbColor = theme.primary,
                    activeTrackColor = theme.primary,
                    inactiveTrackColor = theme.borderColor,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (matches(SettingsTab.PET, "懸浮", "按鈕", "排序", "顯示", "hover", "button", "order")) {
        val enabledOrdered = state.hoverMenuCategories.filter { id ->
            MenuCategory.entries.any { it.name == id }
        }
        val allOrdered = enabledOrdered + MenuCategory.entries.map { it.name }.filter { it !in enabledOrdered }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(I18n.t("settings.hover_buttons_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    Text(I18n.t("settings.hover_buttons_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
                }
                OutlinedButton(
                    onClick = { onChangeHoverMenuCategories(DEFAULT_HOVER_MENU_CATEGORIES) },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(I18n.t("settings.hover_buttons_reset", langCode), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            allOrdered.forEachIndexed { idx, catName ->
                val cat = MenuCategory.entries.first { it.name == catName }
                val labelKey = when (cat) {
                    MenuCategory.FEED -> "menu.feed"
                    MenuCategory.ACTIVITY -> "menu.activity"
                    MenuCategory.SCHEDULE -> "menu.schedule"
                    MenuCategory.APPEARANCE -> "menu.appearance"
                    MenuCategory.CODEX -> "menu.codex"
                    MenuCategory.MODS -> "menu.mods"
                    MenuCategory.BACKUP -> "menu.backup"
                    MenuCategory.SETTINGS -> "menu.settings"
                }
                val isEnabled = catName in enabledOrdered
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.background)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${idx + 1}. ${I18n.t(labelKey, langCode)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isEnabled) theme.onCard else theme.mutedOnCard,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            enabled = idx > 0,
                            onClick = {
                                val mutable = allOrdered.toMutableList()
                                val prev = mutable[idx - 1]
                                mutable[idx - 1] = mutable[idx]
                                mutable[idx] = prev
                                onChangeHoverMenuCategories(mutable.filter { it in enabledOrdered })
                            },
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text("↑", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            enabled = idx < allOrdered.lastIndex,
                            onClick = {
                                val mutable = allOrdered.toMutableList()
                                val next = mutable[idx + 1]
                                mutable[idx + 1] = mutable[idx]
                                mutable[idx] = next
                                onChangeHoverMenuCategories(mutable.filter { it in enabledOrdered })
                            },
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text("↓", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { checked ->
                                val nextEnabled = if (checked) {
                                    allOrdered.filter { it in enabledOrdered || it == catName }
                                } else {
                                    enabledOrdered.filter { it != catName }
                                }
                                onChangeHoverMenuCategories(nextEnabled)
                            },
                        )
                    }
                }
            }
        }
    }

    // =========================================================================
    // 2. 效能
    // =========================================================================
    if (matches(SettingsTab.PERFORMANCE, "遊戲模式", "全螢幕", "幀率", "FPS")) {
        SubCategoryHeader(I18n.t("settings.header_performance", langCode), theme)
    }

    if (matches(SettingsTab.PERFORMANCE, "遊戲模式", "全螢幕", "隱藏", "效能", "置頂", "Always on Top", "最上層")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(I18n.t("settings.game_mode_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    Text(I18n.t("settings.game_mode_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
                }
                Switch(checked = state.gameModeEnabled, onCheckedChange = onToggleGameMode)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(I18n.t("settings.auto_game_mode_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    Text(I18n.t("settings.auto_game_mode_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
                }
                Switch(checked = state.autoGameModeOnFullscreen, onCheckedChange = onToggleAutoGameModeFullscreen)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(I18n.t("settings.always_on_top_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    Text(I18n.t("settings.always_on_top_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
                }
                Switch(checked = state.alwaysOnTop, onCheckedChange = onToggleAlwaysOnTop)
            }

            val unlockedAlwaysOnTopFullscreen = state.alwaysOnTop && !state.autoGameModeOnFullscreen
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = if (unlockedAlwaysOnTopFullscreen) 1f else 0.4f },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(I18n.t("settings.always_on_top_in_fullscreen_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    Text(I18n.t("settings.always_on_top_in_fullscreen_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
                }
                Switch(
                    checked = state.alwaysOnTopInFullscreen,
                    enabled = unlockedAlwaysOnTopFullscreen,
                    onCheckedChange = onToggleAlwaysOnTopInFullscreen,
                )
            }
        }
    }

    if (matches(SettingsTab.PERFORMANCE, "幀率", "FPS", "省電", "刷新率")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val fpsTierLabel = when {
                state.fpsCap <= 24 -> I18n.t("settings.fps_tier_low", langCode)
                state.fpsCap <= 60 -> I18n.t("settings.fps_tier_std", langCode)
                else -> I18n.t("settings.fps_tier_high", langCode)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = I18n.t("settings.fps_title", langCode).replace("{0}", "${state.fpsCap}").replace("{1}", fpsTierLabel),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.onCard,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 24, 30, 60, 120).forEach { preset ->
                        val selected = state.fpsCap == preset
                        Text(
                            text = "$preset",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) theme.onPrimary else theme.onCard,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selected) theme.primary else theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(6.dp))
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
                    thumbColor = theme.primary,
                    activeTrackColor = theme.primary,
                    inactiveTrackColor = theme.borderColor,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // =========================================================================
    // 3. 互動
    // =========================================================================
    if (matches(SettingsTab.SOCIAL, "星期", "離線", "繼續", "Discord", "互動", "次數")) {
        SubCategoryHeader(I18n.t("settings.header_social", langCode), theme)
    }

    if (matches(SettingsTab.SOCIAL, "星期", "一週", "第一天", "日程")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(I18n.t("settings.week_start_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(I18n.t("settings.week_start_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(true to I18n.t("settings.week_sun", langCode), false to I18n.t("settings.week_mon", langCode)).forEach { (sunFirst, lbl) ->
                    val selected = state.weekStartsOnSunday == sunFirst
                    Text(
                        text = lbl,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) theme.onPrimary else theme.onCard,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) theme.primary else theme.background)
                            .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                            .clickable { onToggleWeekStartsOnSunday(sunFirst) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    if (matches(SettingsTab.SOCIAL, "離線", "繼續", "活動", "重開", "詢問")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(I18n.t("settings.offline_resume_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(I18n.t("settings.offline_resume_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OfflineActivityResumeMode.entries.forEach { mode ->
                    val selected = state.offlineActivityResumeMode == mode
                    Text(
                        text = I18n.t("resume.${mode.name.lowercase()}", langCode),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) theme.onPrimary else theme.onCard,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) theme.primary else theme.background)
                            .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                            .clickable { onChangeOfflineResumeMode(mode) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    if (matches(SettingsTab.SOCIAL, "Discord", "Rich Presence", "狀態")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(I18n.t("settings.discord_rpc_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                val localizedDiscordStatus = when (discordStatus) {
                    "已連線 Discord" -> I18n.t("discord.connected", langCode)
                    "已停用" -> I18n.t("discord.disabled", langCode)
                    "連線中..." -> I18n.t("discord.connecting", langCode)
                    "未偵測到本機 Discord 桌面端" -> I18n.t("discord.not_detected", langCode)
                    "Handshake 傳送失敗" -> I18n.t("discord.handshake_failed", langCode)
                    "Handshake 被拒（請確認 Application ID）" -> I18n.t("discord.handshake_rejected", langCode)
                    "Discord 回傳錯誤（請確認 Application ID）" -> I18n.t("discord.error", langCode)
                    else -> discordStatus
                }
                Text("${I18n.t("settings.discord_status_prefix", langCode)}$localizedDiscordStatus", fontSize = 12.sp, color = theme.primary, fontWeight = FontWeight.Medium)
            }
            Switch(checked = discordEnabled, onCheckedChange = onToggleDiscord)
        }
    }

    if (matches(SettingsTab.SOCIAL, "互動", "打字", "次數", "滷汁")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(I18n.t("settings.interactions_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            Text(I18n.t("settings.interactions_unit", langCode).replace("{0}", "${state.totalInteractions}"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.primary)
        }
    }

    if (matches(SettingsTab.SOCIAL, "氣泡", "對話", "bubble", "speech")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(I18n.t("settings.speech_bubble_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(I18n.t("settings.speech_bubble_desc", langCode), fontSize = 12.sp, color = theme.mutedOnCard)
            }
            Switch(checked = state.speechBubbleEnabled, onCheckedChange = onToggleSpeechBubble)
        }
    }

    if (matches(SettingsTab.SOCIAL, "手把", "手掣", "手柄", "controller", "gamepad", "steam", "ps", "xbox", "switch")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(I18n.t("settings.controller_input_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(I18n.t("settings.controller_input_desc", langCode), fontSize = 12.sp, color = theme.mutedOnCard)
            }
            Switch(checked = state.controllerInputEnabled, onCheckedChange = onToggleControllerInput)
        }
    }

    // =========================================================================
    // 4. 系統
    // =========================================================================
    if (matches(SettingsTab.SYSTEM, "語言", "主題", "佈景", "開機", "設備", "記憶體", "時數")) {
        SubCategoryHeader(I18n.t("settings.header_system", langCode), theme)
    }

    if (matches(SettingsTab.SYSTEM, "語言", "繁體", "簡體", "粵語", "English", "language")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(I18n.t("settings.language.title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val followSelected = state.languageCode.isBlank()
                Text(
                    text = I18n.t("settings.language.auto", langCode),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (followSelected) theme.onPrimary else theme.onCard,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (followSelected) theme.primary else theme.background)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                        .clickable { onChangeLanguageCode("") }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
                I18n.availableLanguages().forEach { lang ->
                    val selected = state.languageCode == lang.code
                    Text(
                        text = lang.displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) theme.onPrimary else theme.onCard,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) theme.primary else theme.background)
                            .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                            .clickable { onChangeLanguageCode(lang.code) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }

    if (matches(SettingsTab.SYSTEM, "主題", "佈景", "顏色", "深色", "淺色", "theme")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(I18n.t("settings.theme_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Box {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.background)
                            .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                            .clickable { themeDropdownExpanded = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(theme.localizedName(langCode), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                        ThemeSwatchesRow(theme)
                    }
                    DropdownMenu(
                        expanded = themeDropdownExpanded,
                        onDismissRequest = { themeDropdownExpanded = false },
                        modifier = Modifier.background(theme.card),
                    ) {
                        AppThemeRegistry.presets.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(preset.localizedName(langCode), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(modifier = Modifier.width(16.dp))
                                        ThemeSwatchesRow(preset)
                                    }
                                },
                                onClick = {
                                    themeDropdownExpanded = false
                                    onSelectTheme(
                                        preset.id,
                                        state.customThemePrimaryHex,
                                        state.customThemeSecondaryHex,
                                        state.customThemeBackgroundHex,
                                        state.customThemeCardHex,
                                    )
                                },
                            )
                        }
                        val customPreview = AppThemeRegistry.resolve(
                            AppThemeRegistry.CUSTOM_THEME_ID,
                            state.customThemePrimaryHex,
                            state.customThemeSecondaryHex,
                            state.customThemeBackgroundHex,
                            state.customThemeCardHex,
                        )
                        DropdownMenuItem(
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(I18n.t("theme.custom", langCode), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    ThemeSwatchesRow(customPreview)
                                }
                            },
                            onClick = {
                                themeDropdownExpanded = false
                                onSelectTheme(
                                    AppThemeRegistry.CUSTOM_THEME_ID,
                                    state.customThemePrimaryHex,
                                    state.customThemeSecondaryHex,
                                    state.customThemeBackgroundHex,
                                    state.customThemeCardHex,
                                )
                            },
                        )
                    }
                }
            }

            // 同一子卡片展示 4 個顏色方塊 + 名字（按下開啟調色盤）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val slots = listOf(
                    ThemeColorSlot.PRIMARY to theme.primary,
                    ThemeColorSlot.SECONDARY to theme.secondary,
                    ThemeColorSlot.BACKGROUND to theme.background,
                    ThemeColorSlot.CARD to theme.card,
                )
                slots.forEach { (slot, color) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(theme.background)
                            .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                            .clickable { editingColorSlot = slot }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color)
                                .border(1.dp, theme.onCard.copy(alpha = 0.35f), RoundedCornerShape(4.dp)),
                        )
                        Text(I18n.t(slot.labelKey, langCode), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = theme.onCard)
                    }
                }
            }
        }
    }

    if (matches(SettingsTab.SYSTEM, "開機", "啟動", "autoStart")) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(I18n.t("settings.autostart_title", langCode), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(I18n.t("settings.autostart_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
            }
            Switch(checked = autoStartEnabled, onCheckedChange = onToggleAutoStart)
        }
    }

    if (matches(SettingsTab.SYSTEM, "設備", "OS", "Java", "時數", "記憶體", "RAM")) {
        val upH = state.totalUptimeSeconds / 3600L
        val upM = (state.totalUptimeSeconds % 3600L) / 60L
        val upS = state.totalUptimeSeconds % 60L
        val osInfo = "${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")})"
        val javaInfo = "Java ${System.getProperty("java.version")}"

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AboutInfoRow(I18n.t("settings.os_label", langCode), osInfo, theme)
            AboutInfoRow(I18n.t("settings.java_label", langCode), javaInfo, theme)
            AboutInfoRow(I18n.t("about.uptime", langCode), "${upH}h ${upM}m ${upS}s", theme)
            AboutInfoRow(I18n.t("about.memory", langCode), "$heapUsedMb MB [$totalProcessMb MB]", theme)
        }
    }

    // =========================================================================
    // 5. 關於
    // =========================================================================
    if (matches(SettingsTab.ABOUT, "關於", "版本", "作者", "GitHub", "免責", "library", "開源")) {
        SubCategoryHeader(I18n.t("settings.header_about", langCode), theme)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AboutInfoRow(I18n.t("about.version", langCode), AppVersionInfo.formatted, theme)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(I18n.t("about.author_repo", langCode), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(
                    text = "Vocaloid2048 · GitHub Repo ↗",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.primary,
                    modifier = Modifier.clickable {
                        runCatching {
                            if (Desktop.isDesktopSupported()) {
                                Desktop.getDesktop().browse(URI("https://github.com/Vocaloid2048/NeiLouMei"))
                            }
                        }
                    },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(theme.background)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(I18n.t("about.disclaimer", langCode), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                Text(
                    text = I18n.t("settings.disclaimer_desc", langCode),
                    fontSize = 11.sp,
                    color = theme.mutedOnCard,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(I18n.t("about.libraries", langCode), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                OutlinedButton(
                    onClick = { showLibrariesDialog = true },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(I18n.t("about.libraries.btn", langCode), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // App 內檢查更新與下載新版（支援 Beta 分流與免重裝就地熱更新）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(I18n.t("about.beta_updates_title", langCode), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    Text(I18n.t("about.beta_updates_desc", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
                }
                Switch(checked = state.receiveBetaUpdates, onCheckedChange = onToggleReceiveBetaUpdates)
            }

            val scope = rememberCoroutineScope()
            var updateChecking by remember { mutableStateOf(false) }
            var updateInfo by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
            var updateError by remember { mutableStateOf(false) }
            var downloadProgress by remember { mutableStateOf<Int?>(null) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(I18n.t("about.update_check", langCode), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    val statusMsg = when {
                        updateChecking -> I18n.t("about.update_checking", langCode)
                        downloadProgress != null -> I18n.t("about.update_downloading", langCode).replace("{0}", "${downloadProgress ?: 0}")
                        updateError -> I18n.t("about.update_failed", langCode)
                        updateInfo?.isUpdateAvailable == true -> I18n.t("about.update_available", langCode).replace("{0}", updateInfo?.latestTag.orEmpty())
                        updateInfo != null -> I18n.t("about.update_latest", langCode)
                        else -> AppVersionInfo.formatted
                    }
                    Text(statusMsg, fontSize = 11.sp, color = theme.mutedOnCard)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val foundUpdate = updateInfo
                    if (foundUpdate != null && foundUpdate.isUpdateAvailable && downloadProgress == null) {
                        Button(
                            onClick = {
                                if (foundUpdate.payloadUrl != null || foundUpdate.installerUrl != null) {
                                    downloadProgress = 0
                                    scope.launch {
                                        val res = withContext(Dispatchers.IO) {
                                            AppUpdateChecker.downloadAndApplyUpdate(foundUpdate) { pct ->
                                                downloadProgress = pct
                                            }
                                        }
                                        downloadProgress = null
                                        res.onSuccess { outcome ->
                                            if (outcome == UpdateApplyOutcome.HOT_UPDATE_RESTARTING) {
                                                onRequestAppExitForUpdate()
                                            }
                                        }.onFailure {
                                            updateError = true
                                        }
                                    }
                                } else {
                                    runCatching {
                                        if (Desktop.isDesktopSupported()) {
                                            Desktop.getDesktop().browse(URI(foundUpdate.htmlUrl))
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(I18n.t("about.update_download", langCode), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        enabled = !updateChecking && downloadProgress == null,
                        onClick = {
                            updateChecking = true
                            updateError = false
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    AppUpdateChecker.checkLatestRelease(
                                        currentVersion = AppVersionInfo.version,
                                        currentBuildNumber = AppVersionInfo.buildNumber,
                                        includeBeta = state.receiveBetaUpdates,
                                    )
                                }
                                updateChecking = false
                                res.onSuccess { updateInfo = it }.onFailure { updateError = true }
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(I18n.t("about.update_check", langCode), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // 調色盤彈窗（自訂主題 4 色）
    editingColorSlot?.let { slot ->
        val initialColor = when (slot) {
            ThemeColorSlot.PRIMARY -> Color(state.customThemePrimaryHex)
            ThemeColorSlot.SECONDARY -> Color(state.customThemeSecondaryHex)
            ThemeColorSlot.BACKGROUND -> Color(state.customThemeBackgroundHex)
            ThemeColorSlot.CARD -> Color(state.customThemeCardHex)
        }
        var r by remember(slot) { mutableIntStateOf((initialColor.red * 255).roundToInt()) }
        var g by remember(slot) { mutableIntStateOf((initialColor.green * 255).roundToInt()) }
        var b by remember(slot) { mutableIntStateOf((initialColor.blue * 255).roundToInt()) }
        val previewColor = Color(r, g, b)
        val hexText = String.format("#%02X%02X%02X", r, g, b)

        val paletteTitle = I18n.t("settings.palette_title", langCode)
            .replace("{0}", I18n.t(slot.labelKey, langCode))
            .replace("{1}", hexText)
        TeaPopupWindow(
            title = paletteTitle,
            windowTitle = paletteTitle,
            size = DpSize(380.dp, 390.dp),
            alwaysOnTop = true,
            theme = theme,
            langCode = langCode,
            onDismiss = { editingColorSlot = null },
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .size(44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(previewColor)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp)),
                )
                Text("R: $r", fontSize = 12.sp, color = theme.onCard)
                Slider(value = r.toFloat(), onValueChange = { r = it.roundToInt() }, valueRange = 0f..255f)
                Text("G: $g", fontSize = 12.sp, color = theme.onCard)
                Slider(value = g.toFloat(), onValueChange = { g = it.roundToInt() }, valueRange = 0f..255f)
                Text("B: $b", fontSize = 12.sp, color = theme.onCard)
                Slider(value = b.toFloat(), onValueChange = { b = it.roundToInt() }, valueRange = 0f..255f)
                Spacer(modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    OutlinedButton(onClick = { editingColorSlot = null }, shape = RoundedCornerShape(8.dp)) {
                        Text(I18n.t("settings.btn_cancel", langCode))
                    }
                    Button(
                        onClick = {
                            val argbLong = previewColor.toArgb().toLong() and 0xFFFFFFFFL
                            onSelectTheme(
                                AppThemeRegistry.CUSTOM_THEME_ID,
                                if (slot == ThemeColorSlot.PRIMARY) argbLong else state.customThemePrimaryHex,
                                if (slot == ThemeColorSlot.SECONDARY) argbLong else state.customThemeSecondaryHex,
                                if (slot == ThemeColorSlot.BACKGROUND) argbLong else state.customThemeBackgroundHex,
                                if (slot == ThemeColorSlot.CARD) argbLong else state.customThemeCardHex,
                            )
                            editingColorSlot = null
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(I18n.t("settings.btn_apply_color", langCode))
                    }
                }
            }
        }
    }

    // 開源函式庫列表彈窗（僅列名稱＋可點擊 Repo 連結）
    if (showLibrariesDialog) {
        val libsTitle = I18n.t("about.libraries", langCode)
        TeaPopupWindow(
            title = libsTitle,
            windowTitle = libsTitle,
            size = DpSize(420.dp, 340.dp),
            alwaysOnTop = true,
            theme = theme,
            langCode = langCode,
            onDismiss = { showLibrariesDialog = false },
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(
                    "Kotlin Multiplatform" to "https://github.com/JetBrains/kotlin",
                    "Compose Multiplatform" to "https://github.com/JetBrains/compose-multiplatform",
                    "Skiko" to "https://github.com/JetBrains/skiko",
                    "Kotlinx Coroutines" to "https://github.com/Kotlin/kotlinx.coroutines",
                    "Java Native Access (JNA)" to "https://github.com/java-native-access/jna",
                    "SQLite JDBC" to "https://github.com/xerial/sqlite-jdbc",
                ).forEach { (lib, repoUrl) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(lib, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                        Text(
                            text = "Repo ↗",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.primary,
                            modifier = Modifier.clickable {
                                runCatching {
                                    if (Desktop.isDesktopSupported()) {
                                        Desktop.getDesktop().browse(URI(repoUrl))
                                    }
                                }
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = { showLibrariesDialog = false },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(I18n.t("settings.btn_close", langCode), fontWeight = FontWeight.Bold)
                }
            }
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
            Text(I18n.t("settings.btn_hide_pet", langCode).replace("{0}", state.petName), fontWeight = FontWeight.SemiBold)
        }
        Button(
            onClick = onExit,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB84A39)),
            modifier = Modifier.weight(1f),
        ) {
            Text(I18n.t("settings.btn_exit_app", langCode), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    theme: AppThemePalette,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("$label (${(value * 100).roundToInt()}%)", fontSize = 12.sp, color = theme.onCard, modifier = Modifier.width(108.dp))
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = { onChange(it.coerceIn(0f, 1f)) },
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = theme.primary,
                activeTrackColor = theme.primary,
                inactiveTrackColor = theme.borderColor,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ThemeSwatchesRow(palette: AppThemePalette) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(palette.primary, palette.secondary, palette.background, palette.card).forEach { c ->
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(c)
                    .border(0.5.dp, Color(0x66000000), RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
private fun AboutInfoRow(label: String, value: String, theme: AppThemePalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
        Text(value, fontSize = 12.sp, color = theme.mutedOnCard)
    }
}
