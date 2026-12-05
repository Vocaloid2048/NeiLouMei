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
import com.voc2048.neiloumei.core.economy.GiftReward
import com.voc2048.neiloumei.core.economy.GiftRules
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.model.PetState
import kotlin.math.roundToInt

/**
 * 活動與出遊分頁：含輸入計數禮物箱、涼透復活、出遊地點／時長選擇與返程預計溫度。
 * Activity & expedition tab with input-counter gift box, chilled revival, and expedition dispatch.
 */
@Composable
internal fun ActivityExpeditionPanel(
    state: PetState,
    nowMs: Long,
    lastGiftMessage: String?,
    onOpenGift: () -> Unit,
    onStartExpedition: (ExpeditionLocation, Int) -> Unit,
    onRecallExpedition: () -> Unit,
    onReviveWithBroth: () -> Unit,
) {
    // 禮物箱進度卡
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = "互動禮物箱（待開啟：${state.pendingGifts} / ${GiftRules.activeCap}）",
                color = Color(0xFF2B2118),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "累計互動 ${state.inputCounter} / ${GiftRules.INPUT_THRESHOLD}（每 1000 次得 1 份，CD 30 分鐘）",
                color = Color(0xFF6B5544),
                fontSize = 12.sp,
            )
            if (lastGiftMessage != null) {
                Text(
                    text = "最近開出：$lastGiftMessage",
                    color = Color(0xFF9E531A),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Button(
            onClick = onOpenGift,
            enabled = state.pendingGifts > 0,
            shape = RoundedCornerShape(8.dp),
        ) {
            Text("開啟禮物", fontWeight = FontWeight.Bold)
        }
    }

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
        val loc = activeExp.location()
        val remainingMin = ((activeExp.endsAtMs - nowMs).coerceAtLeast(0L) / 60_000L)
        val totalMin = (activeExp.durationMs / 60_000L).coerceAtLeast(1L)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFDF9))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("正在出遊：${loc.title}", color = Color(0xFF2B2118), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "剩餘約 $remainingMin 分鐘（總計 $totalMin 分鐘）· 目前熱度 ${state.temperature.roundToInt()}",
                color = Color(0xFF5C4738),
                fontSize = 13.sp,
            )
            OutlinedButton(
                onClick = onRecallExpedition,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("提前召回（按比例 60% 滷汁，無寶箱）", fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    var selectedLoc by remember { mutableStateOf(ExpeditionLocation.STOVE_EDGE) }
    var selectedDurationMin by remember(selectedLoc) { mutableIntStateOf(selectedLoc.durationsMinutes.first()) }
    val level = state.levelProgress.level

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
