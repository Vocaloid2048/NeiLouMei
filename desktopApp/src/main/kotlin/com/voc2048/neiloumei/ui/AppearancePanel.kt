package com.voc2048.neiloumei.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.expedition.ActiveExpedition
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.model.AccessorySlot
import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.render.PetLayersCanvas
import com.voc2048.neiloumei.render.skins.PetSkinRegistry
import com.voc2048.neiloumei.render.skins.SkinSeries

private enum class AppearanceTab(val i18nKey: String) {
    CHARACTER("appearance.tab_character"),
    CONTAINER("appearance.tab_container"),
    HAT("appearance.tab_hat"),
    GLASSES("appearance.tab_glasses"),
    NECK("appearance.tab_neck"),
}

/**
 * 獨立外觀分頁：左側以 Tab / Chip 列切換「角色、承載物、頭飾、眼鏡、頸飾」圖像化選擇，右側提供即時動畫預覽。
 * Dedicated Appearance tab with chip-based category selector and live animation preview.
 */
@Composable
internal fun AppearancePanel(
    state: PetState,
    onSelectSkin: (String) -> Unit,
    onSelectContainer: (String) -> Unit,
    onEquipAccessory: (AccessorySlot, String?) -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    var activeTab by remember { mutableStateOf(AppearanceTab.CHARACTER) }
    var selectedSeries by remember { mutableStateOf(SkinSeries.ALL) }
    var previewActivityId by remember { mutableStateOf<String?>("idle") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // 左側：Tab / Chip 列 + 圖像化三欄網格
        Column(
            modifier = Modifier.weight(0.58f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AppearanceTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Text(
                        text = I18n.t(tab.i18nKey, lang),
                        color = if (selected) theme.onPrimary else theme.onCard,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) theme.primary else theme.card)
                            .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                            .clickable { activeTab = tab }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (activeTab) {
                    AppearanceTab.CHARACTER -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SkinSeries.entries.forEach { series ->
                                val selected = selectedSeries == series
                                Text(
                                    text = I18n.t("series.${series.name.lowercase()}", lang),
                                    color = if (selected) theme.onPrimary else theme.onCard,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) theme.primary else theme.background)
                                        .border(1.dp, theme.borderColor, RoundedCornerShape(6.dp))
                                        .clickable { selectedSeries = series }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        val skinOptions = PetSkinRegistry.optionsBySeries(selectedSeries, state.disabledModIds)
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 460.dp),
                        ) {
                            items(skinOptions, key = { it.first }) { (id, rawTitle) ->
                                val isModSkin = id !in PetSkinRegistry.allSkinIds
                                val unlocked = id in state.unlockedSkins || isModSkin
                                val localizedName = I18n.t("skin.$id", lang).let { if (it == "skin.$id") rawTitle else it }
                                VisualOptionCard(
                                    title = if (unlocked) localizedName else "$localizedName${I18n.t("appearance.locked", lang)}",
                                    selected = state.characterId == id,
                                    enabled = unlocked,
                                    onClick = { onSelectSkin(id) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    PetLayersCanvas(
                                        state = PetState(
                                            characterId = id,
                                            containerId = state.containerId,
                                            temperature = 80.0,
                                        ),
                                        modifier = Modifier.size(64.dp),
                                        animate = false,
                                    )
                                }
                            }
                        }
                    }

                    AppearanceTab.CONTAINER -> {
                        val containers = listOf(
                            "lou_mei_pot",
                            "meadow_mat",
                            "bamboo_steamer",
                            "porcelain_bowl",
                            "hot_spring",
                        )
                        containers.chunked(3).forEach { rowContainers ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowContainers.forEach { id ->
                                    VisualOptionCard(
                                        title = I18n.t("container.$id", lang),
                                        selected = state.containerId == id,
                                        enabled = true,
                                        onClick = { onSelectContainer(id) },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        PetLayersCanvas(
                                            state = PetState(
                                                characterId = state.characterId,
                                                containerId = id,
                                                temperature = 80.0,
                                            ),
                                            modifier = Modifier.size(64.dp),
                                            animate = false,
                                        )
                                    }
                                }
                                repeat(3 - rowContainers.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    AppearanceTab.HAT, AppearanceTab.GLASSES, AppearanceTab.NECK -> {
                        val slot = when (activeTab) {
                            AppearanceTab.HAT -> AccessorySlot.HAT
                            AppearanceTab.GLASSES -> AccessorySlot.GLASSES
                            else -> AccessorySlot.NECK
                        }
                        val currentEquipped = when (slot) {
                            AccessorySlot.HAT -> state.equippedHatId
                            AccessorySlot.GLASSES -> state.equippedGlassesId
                            AccessorySlot.NECK -> state.equippedNeckId
                        }
                        val slotItems = ShopCatalog.items.filter { it.accessorySlot == slot }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VisualOptionCard(
                                title = I18n.t("appearance.none", lang),
                                selected = currentEquipped == null,
                                enabled = true,
                                onClick = { onEquipAccessory(slot, null) },
                                modifier = Modifier.weight(1f),
                            ) {
                                AccessoryThumb(itemId = null)
                            }
                            slotItems.forEach { item ->
                                val unlocked = item.id in state.unlockedAccessories
                                val itemName = I18n.t("item.${item.id}", lang).let {
                                    if (it == "item.${item.id}") item.name else it
                                }
                                VisualOptionCard(
                                    title = if (unlocked) itemName else "$itemName${I18n.t("appearance.need_buy", lang)}",
                                    selected = currentEquipped == item.id,
                                    enabled = unlocked,
                                    onClick = { onEquipAccessory(slot, item.id) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    AccessoryThumb(itemId = item.id)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 右側：即時角色＋飾物＋活動動畫預覽區
        Column(
            modifier = Modifier
                .weight(0.42f)
                .clip(RoundedCornerShape(12.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(12.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val currentSkinName = I18n.t("skin.${state.characterId}", lang).let {
                if (it == "skin.${state.characterId}") PetSkinRegistry.displayNameFor(state.characterId) else it
            }
            Text(
                text = "${I18n.t("appearance.preview_title", lang)} · $currentSkinName",
                color = theme.onCard,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )

            val effectiveId = previewActivityId ?: "idle"
            val previewAct = if (effectiveId == "idle") null else ActivityType.entries.firstOrNull { it.id == effectiveId }
            val previewState = state.copy(
                presence = Presence.IN_POT,
                action = previewAct?.petAction ?: PetAction.IDLE,
                activeExpedition = previewAct?.let {
                    ActiveExpedition(locationId = "stove", startedAtMs = 0L, durationMs = 60_000L, activityId = it.id)
                },
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.background)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(16.dp)),
            ) {
                PetLayersCanvas(
                    state = previewState,
                    modifier = Modifier.size(200.dp),
                )
            }

            Text(
                text = I18n.t("appearance.preview_anim", lang),
                color = theme.mutedOnCard,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            val previewOptions: List<Pair<String, String>> = listOf(
                "idle" to I18n.t("act.idle", lang),
                "study" to I18n.t("act.study", lang),
                "coding" to I18n.t("act.coding", lang),
                "singing" to I18n.t("act.singing", lang),
                "rolling" to I18n.t("act.rolling", lang),
                "workout" to I18n.t("act.workout", lang)
            )
            previewOptions.chunked(3).forEach { rowOpts ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowOpts.forEach { (id, label) ->
                        val active = (previewActivityId ?: "idle") == id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) theme.primary else theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(7.dp))
                                .clickable { previewActivityId = id }
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (active) theme.onPrimary else theme.onCard,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualOptionCard(
    title: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) theme.secondary.copy(alpha = 0.35f)
                else if (enabled) theme.background
                else theme.background.copy(alpha = 0.5f),
            )
            .border(if (selected) 2.dp else 1.dp, if (selected) theme.primary else theme.borderColor, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(8.dp),
    ) {
        icon()
        Text(
            text = title,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (enabled) theme.onCard else theme.mutedOnCard,
        )
    }
}

@Composable
private fun AccessoryThumb(itemId: String?) {
    Canvas(modifier = Modifier.size(36.dp)) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val px = size.width / 8f
        if (px <= 0f || px.isNaN()) return@Canvas
        fun block(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
            drawRect(color, Offset(gx * px, gy * px), Size(gw * px, gh * px))
        }
        when (itemId) {
            null -> block(2, 3, 4, 2, Color(0xFFCBB49D))
            "acc_leaf_hat" -> {
                block(3, 4, 2, 3, Color(0xFF4C8C38))
                block(1, 2, 3, 2, Color(0xFF72BA56))
                block(4, 1, 3, 2, Color(0xFF8CD16D))
            }
            "acc_chef_hat" -> {
                block(1, 5, 6, 2, Color(0xFFD9D9D9))
                block(2, 1, 4, 4, Color(0xFFFFFFFF))
            }
            "acc_beret" -> {
                block(1, 4, 6, 2, Color(0xFF8C4A1C))
                block(2, 2, 4, 2, Color(0xFFB36226))
            }
            "acc_crown" -> {
                block(1, 5, 6, 2, Color(0xFFE6B43C))
                block(1, 2, 1, 3, Color(0xFFFFD866))
                block(3, 1, 2, 4, Color(0xFFFFD866))
                block(6, 2, 1, 3, Color(0xFFFFD866))
            }
            "acc_round_glasses" -> {
                block(1, 3, 2, 2, Color(0xFFD6A84C))
                block(3, 4, 2, 1, Color(0xFFD6A84C))
                block(5, 3, 2, 2, Color(0xFFD6A84C))
            }
            "acc_cool_shades" -> {
                block(0, 3, 3, 2, Color(0xFF1F2226))
                block(3, 3, 2, 1, Color(0xFF1F2226))
                block(5, 3, 3, 2, Color(0xFF1F2226))
            }
            "acc_monocle" -> {
                block(3, 2, 3, 3, Color(0xFFE6B84C))
                block(5, 5, 1, 2, Color(0xFFE6B84C))
            }
            "acc_star_glasses" -> {
                block(1, 3, 2, 2, Color(0xFFFFD15C))
                block(3, 4, 2, 1, Color(0xFFFFA834))
                block(5, 3, 2, 2, Color(0xFFFFD15C))
            }
            "acc_red_scarf" -> {
                block(1, 3, 6, 2, Color(0xFFC94436))
                block(2, 5, 2, 2, Color(0xFFB3382B))
            }
            "acc_gold_bell_neck" -> {
                block(1, 3, 6, 1, Color(0xFF8C4A1C))
                block(3, 4, 2, 3, Color(0xFFFFD15C))
            }
            "acc_bowtie" -> {
                block(1, 3, 2, 3, Color(0xFF5A311A))
                block(5, 3, 2, 3, Color(0xFF5A311A))
                block(3, 4, 2, 1, Color(0xFF8C4A1C))
            }
            "acc_pearl_necklace" -> {
                block(1, 3, 1, 1, Color(0xFFFFFBF2))
                block(3, 4, 2, 1, Color(0xFFFFFBF2))
                block(6, 3, 1, 1, Color(0xFFFFFBF2))
            }
        }
    }
}
