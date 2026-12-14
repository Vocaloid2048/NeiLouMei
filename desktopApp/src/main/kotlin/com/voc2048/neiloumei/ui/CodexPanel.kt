package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.codex.AchievementAndCodexRules
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas

private enum class CodexTab(val labelKey: String) {
    ACHIEVEMENTS("codex.tab_achievements"),
    ITEMS("codex.tab_items"),
    LOCATIONS("codex.tab_locations"),
}

/**
 * 成就與圖鑑分頁：展示已解鎖成就徽章、道具圖鑑收集進度與出遊地點紀錄。
 * Achievements & Codex panel showing achievement badges, item codex, and expedition locations.
 */
@Composable
internal fun CodexPanel(state: PetState) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    var activeTab by remember { mutableStateOf(CodexTab.ACHIEVEMENTS) }

    val unlockedAchCount = state.unlockedAchievements.size
    val totalAchCount = AchievementAndCodexRules.allAchievements.size
    val discoveredItemCount = state.discoveredItemIds.count { id -> ShopCatalog.findById(id) != null }
    val totalItemCount = ShopCatalog.items.size
    val discoveredLocCount = state.discoveredLocationIds.size
    val totalLocCount = ExpeditionLocation.entries.size

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 總覽卡片
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            CodexStatItem(I18n.t("codex.tab_achievements", lang), "$unlockedAchCount / $totalAchCount")
            CodexStatItem(I18n.t("codex.tab_items", lang), "$discoveredItemCount / $totalItemCount")
            CodexStatItem(I18n.t("codex.tab_locations", lang), "$discoveredLocCount / $totalLocCount")
        }

        // 分頁切換
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CodexTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Text(
                    text = I18n.t(tab.labelKey, lang),
                    color = if (selected) theme.onPrimary else theme.onCard,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) theme.primary else theme.card)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                        .clickable { activeTab = tab }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }

        when (activeTab) {
            CodexTab.ACHIEVEMENTS -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AchievementAndCodexRules.allAchievements.forEach { ach ->
                        val unlocked = ach.id in state.unlockedAchievements
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.card)
                                .border(
                                    width = 1.dp,
                                    color = if (unlocked) theme.primary else theme.borderColor,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .alpha(if (unlocked) 1f else 0.58f)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = (if (unlocked) "🏆 " else "🔒 ") + I18n.t("ach.${ach.id}.title", lang),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.onCard,
                                )
                                Text(
                                    text = I18n.t("ach.${ach.id}.desc", lang),
                                    fontSize = 12.sp,
                                    color = theme.mutedOnCard,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(theme.background)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                BrothDropletIcon(modifier = Modifier.size(12.dp))
                                Text(
                                    text = "+${ach.rewardBroth}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) theme.primary else theme.mutedOnCard,
                                )
                            }
                        }
                    }
                }
            }

            CodexTab.ITEMS -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 180.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 520.dp),
                ) {
                    items(ShopCatalog.items, key = { it.id }) { item ->
                        val discovered = item.id in state.discoveredItemIds
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.card)
                                .border(1.dp, if (discovered) theme.primary else theme.borderColor, RoundedCornerShape(10.dp))
                                .alpha(if (discovered) 1f else 0.52f)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CategoryItemIcon(item.category)
                                Column {
                                    Text(
                                        text = if (discovered) I18n.t("item.${item.id}", lang) else "???",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.onCard,
                                    )
                                    Text(
                                        text = if (discovered) I18n.t("codex.discovered", lang) else I18n.t("codex.undiscovered", lang),
                                        fontSize = 11.sp,
                                        color = if (discovered) theme.primary else theme.mutedOnCard,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CodexTab.LOCATIONS -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpeditionLocation.entries.forEach { loc ->
                        val discovered = loc.id in state.discoveredLocationIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(theme.card)
                                .border(1.dp, if (discovered) theme.primary else theme.borderColor, RoundedCornerShape(10.dp))
                                .alpha(if (discovered) 1f else 0.55f)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(theme.background),
                            ) {
                                PetLayersCanvas(
                                    state = state.copy(characterId = state.characterId),
                                    modifier = Modifier.size(44.dp),
                                    animate = false,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = I18n.t("exp.${loc.id}", lang),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.onCard,
                                )
                                Text(
                                    text = I18n.t("activity.expedition_reward", lang)
                                        .replace("{0}", "${loc.minReward}")
                                        .replace("{1}", "${loc.maxReward}"),
                                    fontSize = 12.sp,
                                    color = theme.mutedOnCard,
                                )
                            }
                            Text(
                                text = if (discovered) I18n.t("codex.discovered", lang) else I18n.t("codex.undiscovered", lang),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (discovered) theme.primary else theme.mutedOnCard,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CodexStatItem(label: String, value: String) {
    val theme = LocalAppTheme.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = theme.primary)
        Text(label, fontSize = 12.sp, color = theme.mutedOnCard)
    }
}
