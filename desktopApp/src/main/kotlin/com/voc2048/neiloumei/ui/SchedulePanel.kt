package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.schedule.ScheduleActionKind
import com.voc2048.neiloumei.core.schedule.ScheduleEntry
import java.util.UUID

@Composable
internal fun SchedulePanel(
    state: PetState,
    onUpsertEntry: (ScheduleEntry) -> Unit,
    onRemoveEntry: (String) -> Unit,
    onToggleEntry: (String, Boolean) -> Unit,
) {
    var hourDraft by remember { mutableStateOf("09") }
    var minuteDraft by remember { mutableStateOf("00") }
    var selectedKind by remember { mutableStateOf(ScheduleActionKind.ACTIVITY) }
    var selectedTargetId by remember { mutableStateOf(ActivityType.STUDY.name) }
    var durationDraft by remember { mutableIntStateOf(60) }
    var multiplierDraft by remember { mutableIntStateOf(1) }
    var overrideActive by remember { mutableStateOf(false) }

    val maxMult = ActivityRules.maxMultiplier(state.levelProgress.level)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFFDF9))
            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("每日自動日程表", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
        Text(
            text = "設定每日固定時間 (HH:MM) 自動執行日常活動或外出出遊，時間到達時將自動開始。",
            fontSize = 12.sp,
            color = Color(0xFF6B5544),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = hourDraft,
                onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) hourDraft = it },
                singleLine = true,
                label = { Text("時 (0-23)") },
                modifier = Modifier.width(88.dp),
            )
            Text(":", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A382B))
            OutlinedTextField(
                value = minuteDraft,
                onValueChange = { if (it.length <= 2 && it.all(Char::isDigit)) minuteDraft = it },
                singleLine = true,
                label = { Text("分 (0-59)") },
                modifier = Modifier.width(88.dp),
            )

            ScheduleActionKind.entries.forEach { kind ->
                val selected = selectedKind == kind
                Text(
                    text = kind.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color(0xFFFFFBF5) else Color(0xFF6B4226),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                        .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(8.dp))
                        .clickable {
                            selectedKind = kind
                            selectedTargetId = if (kind == ScheduleActionKind.ACTIVITY) {
                                ActivityType.STUDY.name
                            } else {
                                ExpeditionLocation.entries.first().name
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (selectedKind == ScheduleActionKind.ACTIVITY) {
                ActivityType.entries.filterNot { it.isEndless }.forEach { act ->
                    val selected = selectedTargetId == act.name
                    Text(
                        text = act.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color(0xFFFFFBF5) else Color(0xFF4A382B),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                            .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(6.dp))
                            .clickable { selectedTargetId = act.name }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            } else {
                ExpeditionLocation.entries.forEach { loc ->
                    val selected = selectedTargetId == loc.name
                    Text(
                        text = loc.title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (selected) Color(0xFFFFFBF5) else Color(0xFF4A382B),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                            .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(6.dp))
                            .clickable { selectedTargetId = loc.name }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("時長：", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A382B))
            listOf(30, 60, 120, 180).forEach { mins ->
                val selected = durationDraft == mins
                Text(
                    text = if (mins < 60) "${mins}分" else "${mins / 60}h",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color(0xFFFFFBF5) else Color(0xFF6B4226),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                        .clickable { durationDraft = mins }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            if (selectedKind == ScheduleActionKind.ACTIVITY && maxMult > 1) {
                Text("倍率：", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A382B))
                (1..maxMult.coerceAtMost(5)).forEach { m ->
                    val selected = multiplierDraft == m
                    Text(
                        text = "x$m",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color(0xFFFFFBF5) else Color(0xFF6B4226),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) Color(0xFF9E531A) else Color(0xFFF6EFE6))
                            .clickable { multiplierDraft = m }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Switch(checked = overrideActive, onCheckedChange = { overrideActive = it })
                Text("若已有活動進行中，自動結束並切換", fontSize = 12.sp, color = Color(0xFF5C4738))
            }

            Button(
                onClick = {
                    val h = (hourDraft.toIntOrNull() ?: 9).coerceIn(0, 23)
                    val m = (minuteDraft.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onUpsertEntry(
                        ScheduleEntry(
                            id = UUID.randomUUID().toString().take(8),
                            hour = h,
                            minute = m,
                            actionKind = selectedKind,
                            targetId = selectedTargetId,
                            durationMinutes = durationDraft,
                            multiplier = multiplierDraft.coerceIn(1, maxMult),
                            enabled = true,
                            overrideActive = overrideActive,
                        ),
                    )
                },
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("新增日程", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (state.scheduleEntries.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFF9F4EE))
                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("尚未安排任何日程", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A382B))
            Text("上方可自由排定每天的學習、摸魚或出遊時間。", fontSize = 12.sp, color = Color(0xFF7D6654))
        }
    } else {
        state.scheduleEntries.forEach { entry ->
            val targetTitle = when (entry.actionKind) {
                ScheduleActionKind.ACTIVITY -> ActivityType.entries.firstOrNull { it.name == entry.targetId }?.title ?: entry.targetId
                ScheduleActionKind.EXPEDITION -> ExpeditionLocation.entries.firstOrNull { it.name == entry.targetId }?.title ?: entry.targetId
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFFDF9))
                    .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${entry.formattedTime} · [${entry.actionKind.title}] $targetTitle",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2B2118),
                    )
                    val durLabel = if (entry.durationMinutes < 60) "${entry.durationMinutes} 分鐘" else "${entry.durationMinutes / 60} 小時"
                    val overrideLabel = if (entry.overrideActive) "覆蓋進行中活動" else "僅空閒時執行"
                    Text(
                        text = "時長 $durLabel · 倍率 x${entry.multiplier} · $overrideLabel",
                        fontSize = 11.sp,
                        color = Color(0xFF7D6654),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Switch(
                        checked = entry.enabled,
                        onCheckedChange = { onToggleEntry(entry.id, it) },
                    )
                    OutlinedButton(
                        onClick = { onRemoveEntry(entry.id) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB53B30)),
                    ) {
                        Text("刪除", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
