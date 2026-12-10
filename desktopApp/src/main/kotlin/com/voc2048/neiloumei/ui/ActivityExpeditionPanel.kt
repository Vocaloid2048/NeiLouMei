package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.expedition.ActivityRules
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.ModActivityDef
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.PetState
import kotlin.math.roundToInt

private enum class ActivityPanelTab(val title: String) {
    DAILY_ACTIVITY("日常活動"),
    EXPEDITION("外出出遊"),
}

/**
 * 活動與出遊分頁：日常活動採「左側列表＋右側詳情／倍率／可拖動節點進度條」，出遊則隱藏阿茶。
 * Activity & expedition panel with list-detail daily activities (draggable duration dots bar) and expeditions.
 */
@Composable
internal fun ActivityExpeditionPanel(
    state: PetState,
    nowMs: Long,
    onStartActivity: (ActivityType, Int, Int) -> Unit,
    onStartCustomActivity: (ModActivityDef, Int, Int) -> Unit,
    onStartExpedition: (ExpeditionLocation, Int) -> Unit,
    onRecallExpedition: () -> Unit,
    onReviveWithBroth: () -> Unit,
) {
    val theme = LocalAppTheme.current
    val lang = LocalAppLang.current
    if (state.isDead || state.chilledThrough) {
        val level = state.levelProgress.level
        val title = if (state.isDead) "心情歸零已倒下" else "涼透鎖定中"
        val desc = if (state.isDead) {
            if (level > 1) {
                "熱度過低導致心情跌至 -100。可免費復活${state.petName}（經驗等級扣減 1 等）。"
            } else {
                "熱度過低導致心情跌至 -100。可免費復活${state.petName}（Lv 1 不扣等級）。"
            }
        } else {
            val revivePct = ((state.naturalReviveProgressMs.toDouble() / ExpeditionRules.NATURAL_REVIVE_DURATION_MS) * 100.0)
                .roundToInt().coerceIn(0, 100)
            "連續失敗 3 次進入涼透，熱度上限壓在 20。維持熱度 ≥ 50 達 6 小時可自然恢復（進度 $revivePct%），或付 ${ExpeditionRules.REVIVE_BROTH_COST} 滷汁立即復活。"
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFDF3EE))
                .border(1.dp, Color(0xFFD98A6C), RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = Color(0xFF8C2D19), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = Color(0xFF5C4738), fontSize = 13.sp)
            Button(
                onClick = onReviveWithBroth,
                enabled = state.isDead || state.broth >= ExpeditionRules.REVIVE_BROTH_COST,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E531A)),
                shape = RoundedCornerShape(8.dp),
            ) {
                val btnText = if (state.isDead) {
                    if (level > 1) "免費復活（等級 -1）" else "免費復活"
                } else {
                    "付 ${ExpeditionRules.REVIVE_BROTH_COST} 滷汁復活"
                }
                Text(btnText, fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    val activeExp = state.activeExpedition
    if (activeExp != null) {
        val elapsedMin = ((nowMs - activeExp.startedAtMs).coerceAtLeast(0L) / 60_000L)
        val totalMin = (activeExp.durationMs / 60_000L).coerceAtLeast(1L)
        val timeSummary = if (activeExp.isEndless) {
            "已進行 $elapsedMin 分鐘（無盡模式）"
        } else {
            val remainingMin = ((activeExp.endsAtMs - nowMs).coerceAtLeast(0L) / 60_000L)
            "剩餘約 $remainingMin 分鐘（總計 $totalMin 分鐘）"
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val prefix = if (activeExp.isActivity) "進行中" else "正在出遊"
            val mulText = if (activeExp.multiplier > 1) "（×${activeExp.multiplier}）" else ""
            Text("$prefix：${activeExp.displayTitle()}$mulText", color = Color(0xFF2B2118), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "$timeSummary · 已獲得滷汁 +${activeExp.earnedBroth} · 熱度 ${state.temperature.roundToInt()} · 心情 ${state.mood}",
                color = Color(0xFF5C4738),
                fontSize = 13.sp,
            )
            OutlinedButton(
                onClick = onRecallExpedition,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = if (activeExp.isActivity) "提前結束／停止" else "提前召回（按比例 60% 滷汁，無寶箱）",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        return
    }

    var activeTab by remember { mutableStateOf(ActivityPanelTab.DAILY_ACTIVITY) }
    val level = state.levelProgress.level

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActivityPanelTab.entries.forEach { tab ->
            val selected = activeTab == tab
            Text(
                text = tab.title,
                color = if (selected) Color(0xFFFFFBF5) else Color(0xFF4A382B),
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

    if (activeTab == ActivityPanelTab.DAILY_ACTIVITY) {
        val customActivities = ModRegistry.activeCustomActivities(state.disabledModIds)
        var selectedActivity by remember { mutableStateOf<ActivityType?>(ActivityType.STUDY) }
        var selectedCustom by remember { mutableStateOf<ModActivityDef?>(null) }
        val maxMultiplier = ActivityRules.maxMultiplier(level)
        var selectedMultiplier by remember(maxMultiplier) { mutableIntStateOf(1.coerceAtMost(maxMultiplier)) }
        val durations = ActivityRules.DURATION_OPTIONS_MINUTES
        var durationIndex by remember { mutableIntStateOf(1) } // 預設 30 分鐘

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // 左側活動列表（含第三方 Mod 自訂活動）
            Column(
                modifier = Modifier
                    .weight(0.36f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = I18n.t("activity.list_title", lang),
                    color = theme.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
                ActivityType.entries.forEach { act ->
                    val selected = selectedActivity == act && selectedCustom == null
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) theme.primary else theme.background)
                            .border(1.dp, theme.borderColor, RoundedCornerShape(7.dp))
                            .clickable {
                                selectedActivity = act
                                selectedCustom = null
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = act.title,
                            color = if (selected) theme.onPrimary else theme.onCard,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "+${formatOneDecimal(act.brothPerMin)}/分",
                            color = if (selected) theme.onPrimary.copy(alpha = 0.85f) else theme.mutedOnCard,
                            fontSize = 11.sp,
                        )
                    }
                }
                customActivities.forEach { modAct ->
                    val selected = selectedCustom?.id == modAct.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (selected) Color(0xFF9E531A) else Color(0xFFF0F4FA))
                            .border(1.dp, Color(0xFFB7C9E2), RoundedCornerShape(7.dp))
                            .clickable {
                                selectedCustom = modAct
                                selectedActivity = null
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${modAct.title} (Mod)",
                            color = if (selected) Color(0xFFFFFBF5) else Color(0xFF2B2118),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "+${formatOneDecimal(modAct.brothPerMin)}/分",
                            color = if (selected) Color(0xFFFCE8D2) else Color(0xFF4D6A8F),
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            // 右側詳細資料、影響數值、倍率與節點時長進度條
            val activeBuiltIn = selectedActivity ?: ActivityType.STUDY
            val activeTitle = selectedCustom?.title ?: activeBuiltIn.title
            val isEndless = selectedCustom?.isEndless ?: activeBuiltIn.isEndless
            val brothRate = selectedCustom?.let { it.brothPerMin * selectedMultiplier }
                ?: ActivityRules.brothPerMin(activeBuiltIn, selectedMultiplier)
            val heatCost = selectedCustom?.let { it.baseHeatCostPerMin * ActivityRules.costFactor(selectedMultiplier) }
                ?: ActivityRules.heatCostPerMin(activeBuiltIn, selectedMultiplier)
            val selectedDurationMin = durations[durationIndex.coerceIn(durations.indices)]

            Column(
                modifier = Modifier
                    .weight(0.64f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "$activeTitle · 詳細數值",
                    color = theme.onCard,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.background)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricItem("滷汁產出", "+${formatOneDecimal(brothRate)} / 分", theme.primary)
                    MetricItem("熱度消耗", "-${formatOneDecimal(heatCost)} / 分", Color(0xFFD97925))
                    MetricItem("心情影響", "不變", theme.mutedOnCard)
                }

                Text(
                    text = "倍率選擇（每 10 級解鎖 +1x，目前上限 ×$maxMultiplier）",
                    color = Color(0xFF4A382B),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..maxMultiplier).forEach { mul ->
                        val selected = mul == selectedMultiplier
                        Text(
                            text = "×$mul",
                            color = if (selected) Color(0xFFFFFBF5) else Color(0xFF4A382B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                                .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(7.dp))
                                .clickable { selectedMultiplier = mul }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                if (!isEndless) {
                    val durLabel = if (selectedDurationMin >= 60) "${selectedDurationMin / 60} 小時" else "$selectedDurationMin 分鐘"
                    Text(
                        text = "活動時長：$durLabel",
                        color = Color(0xFF4A382B),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Slider(
                            value = durationIndex.toFloat(),
                            onValueChange = { durationIndex = it.roundToInt().coerceIn(durations.indices) },
                            valueRange = 0f..(durations.lastIndex.toFloat()),
                            steps = (durations.size - 2).coerceAtLeast(0),
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF9E531A),
                                activeTrackColor = Color(0xFF9E531A),
                                inactiveTrackColor = Color(0xFFF0E3D5),
                                activeTickColor = Color(0xFFFFFBF5),
                                inactiveTickColor = Color(0xFF9E531A),
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            durations.forEachIndexed { idx, min ->
                                val active = idx == durationIndex
                                val shortLabel = if (min >= 60) "${min / 60}h" else "${min}m"
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable { durationIndex = idx },
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (active) 8.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(if (active) Color(0xFF9E531A) else Color(0xFFCBB49D)),
                                    )
                                    Text(
                                        text = shortLabel,
                                        fontSize = 11.sp,
                                        color = if (active) Color(0xFF9E531A) else Color(0xFF7D6654),
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "無盡模式：持續進行直到手動點擊「提前結束」",
                        color = Color(0xFF6B5544),
                        fontSize = 12.sp,
                    )
                }

                Button(
                    onClick = {
                        val modAct = selectedCustom
                        if (modAct != null) {
                            onStartCustomActivity(modAct, selectedDurationMin, selectedMultiplier)
                        } else {
                            onStartActivity(selectedActivity ?: ActivityType.STUDY, selectedDurationMin, selectedMultiplier)
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("開始$activeTitle（進行中保留角色動畫）", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    var selectedLoc by remember { mutableStateOf(ExpeditionLocation.STOVE_EDGE) }
    var selectedDurationMin by remember(selectedLoc) { mutableIntStateOf(selectedLoc.durationsMinutes.first()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.card)
            .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("選擇出遊地點（出遊期間阿茶會暫時離鍋）", color = theme.onCard, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "提醒：若透過「日程表」自動出遊時熱度或心情不足，將依「投餵」分頁開啟的自動購買設定先行補給後再出發。",
            color = theme.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExpeditionLocation.entries.forEach { loc ->
                val unlocked = level >= loc.unlockLevel
                val selected = loc == selectedLoc
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) theme.primary else theme.background)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                        .clickable(enabled = unlocked) { selectedLoc = loc }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = if (unlocked) loc.title else "${loc.title} (Lv${loc.unlockLevel})",
                        color = if (selected) Color(0xFFFFFBF5) else if (unlocked) Color(0xFF2B2118) else Color(0xFF9E9287),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "門檻 ${loc.minTemp.roundToInt()} · 費用 ${loc.costBroth}",
                        color = if (selected) Color(0xFFFCE8D2) else Color(0xFF6B5544),
                        fontSize = 11.sp,
                    )
                    Text(
                        text = "報酬 ${loc.minReward}-${loc.maxReward}",
                        color = if (selected) Color(0xFFFCE8D2) else Color(0xFF6B5544),
                        fontSize = 11.sp,
                    )
                }
            }
        }

        Text("選擇時長", color = Color(0xFF4A382B), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            selectedLoc.durationsMinutes.forEach { min ->
                val selected = min == selectedDurationMin
                val label = if (min >= 60) "${min / 60} 小時" else "$min 分鐘"
                Text(
                    text = label,
                    color = if (selected) Color(0xFFFFFBF5) else Color(0xFF4A382B),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                        .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(7.dp))
                        .clickable { selectedDurationMin = min }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        val estimatedTemp = ExpeditionRules.estimateReturnTemperature(state.temperature, selectedDurationMin).roundToInt()
        val canStart = level >= selectedLoc.unlockLevel &&
            state.temperature >= selectedLoc.minTemp &&
            state.broth >= selectedLoc.costBroth

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "返程時預計熱度：$estimatedTemp / 100" + if (estimatedTemp < 15) "（注意：低於 15 會累積失敗！）" else "",
                color = if (estimatedTemp < 15) Color(0xFFB84A39) else Color(0xFF4A382B),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Button(
                onClick = { onStartExpedition(selectedLoc, selectedDurationMin) },
                enabled = canStart,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("派${state.petName}出遊 (${selectedLoc.costBroth} 滷汁)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MetricItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = Color(0xFF7D6654))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
