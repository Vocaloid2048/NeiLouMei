package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import com.voc2048.neiloumei.core.model.PetState
import kotlin.math.roundToInt

private enum class ActivityPanelTab(val title: String) {
    DAILY_ACTIVITY("日常活動"),
    EXPEDITION("外出出遊"),
}

/**
 * 活動與出遊分頁：含 9 種活動（含無盡與 floor(等級/10) 倍率）、涼透復活、出遊地點／時長選擇與提前結束。
 * Activity & expedition panel with 9 activities, floor(level/10) multiplier, expedition dispatch, and early stop.
 */
@Composable
internal fun ActivityExpeditionPanel(
    state: PetState,
    nowMs: Long,
    onStartActivity: (ActivityType, Int, Int) -> Unit,
    onStartExpedition: (ExpeditionLocation, Int) -> Unit,
    onRecallExpedition: () -> Unit,
    onReviveWithBroth: () -> Unit,
) {
    if (state.chilledThrough) {
        val revivePct = ((state.naturalReviveProgressMs.toDouble() / ExpeditionRules.NATURAL_REVIVE_DURATION_MS) * 100.0)
            .roundToInt().coerceIn(0, 100)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFDF3EE))
                .border(1.dp, Color(0xFFD98A6C), RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("涼透鎖定中", color = Color(0xFF8C2D19), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "連續失敗 3 次進入涼透，熱度上限壓在 20。維持熱度 ≥ 50 達 6 小時可自然恢復（進度 $revivePct%），或付 200 滷汁立即復活。",
                color = Color(0xFF5C4738),
                fontSize = 13.sp,
            )
            Button(
                onClick = onReviveWithBroth,
                enabled = state.broth >= ExpeditionRules.REVIVE_BROTH_COST,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E531A)),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("付 ${ExpeditionRules.REVIVE_BROTH_COST} 滷汁復活", fontWeight = FontWeight.Bold)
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
                    .background(if (selected) Color(0xFF9E531A) else Color(0xFFFFFDF9))
                    .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(8.dp))
                    .clickable { activeTab = tab }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }

    if (activeTab == ActivityPanelTab.DAILY_ACTIVITY) {
        var selectedActivity by remember { mutableStateOf(ActivityType.STUDY) }
        val maxMultiplier = ActivityRules.maxMultiplier(level)
        var selectedMultiplier by remember(maxMultiplier) { mutableIntStateOf(1.coerceAtMost(maxMultiplier)) }
        var selectedDurationMin by remember { mutableIntStateOf(30) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("選擇日常活動", color = Color(0xFF2B2118), fontSize = 15.sp, fontWeight = FontWeight.Bold)

            ActivityType.entries.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowItems.forEach { act ->
                        val selected = act == selectedActivity
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                                .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(8.dp))
                                .clickable { selectedActivity = act }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = act.title,
                                color = if (selected) Color(0xFFFFFBF5) else Color(0xFF2B2118),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "滷汁 +${formatOneDecimal(act.brothPerMin)}/分",
                                color = if (selected) Color(0xFFFCE8D2) else Color(0xFF6B5544),
                                fontSize = 11.sp,
                            )
                            Text(
                                text = "熱-${formatOneDecimal(act.baseHeatCostPerMin)} 心-${formatOneDecimal(act.baseMoodCostPerMin)}",
                                color = if (selected) Color(0xFFFCE8D2) else Color(0xFF7D6654),
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }

            Text(
                text = "倍率選擇（依等級每 10 級解鎖：目前上限 ×$maxMultiplier）",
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

            if (!selectedActivity.isEndless) {
                Text("選擇時長", color = Color(0xFF4A382B), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActivityRules.DURATION_OPTIONS_MINUTES.forEach { min ->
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
            }

            val brothRate = ActivityRules.brothPerMin(selectedActivity, selectedMultiplier)
            val heatCost = ActivityRules.heatCostPerMin(selectedActivity, selectedMultiplier)
            val moodCost = ActivityRules.moodCostPerMin(selectedActivity, selectedMultiplier)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "每分鐘：滷汁 +${formatOneDecimal(brothRate)} · 熱度 -${formatOneDecimal(heatCost)} · 心情 -${formatOneDecimal(moodCost)}",
                    color = Color(0xFF4A382B),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Button(
                    onClick = { onStartActivity(selectedActivity, selectedDurationMin, selectedMultiplier) },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text("開始${selectedActivity.title}", fontWeight = FontWeight.Bold)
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
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("選擇出遊地點", color = Color(0xFF2B2118), fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
                        .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                        .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(8.dp))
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

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
