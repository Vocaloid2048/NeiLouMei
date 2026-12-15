package com.voc2048.neiloumei.addons.schedule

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.NeiLouMeiAddon
import java.time.ZonedDateTime
import java.util.UUID

data class JarScheduleSlot(
    val id: String,
    val dayOfWeek: Int, // 0=Daily, 1..7=Mon..Sun
    val hour: Int,
    val minute: Int,
    val isExpedition: Boolean,
    val targetId: String,
    val durationMin: Int,
    val enabled: Boolean = true,
) {
    val timeText: String get() = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}

/**
 * 獨立 .jar 日程表附加模組：實作 NeiLouMeiAddon SPI，可熱重載與獨立編譯打包為 schedule-addon.jar。
 */
class ScheduleJarAddon : NeiLouMeiAddon {
    override val id: String = "builtin_neiloumei_schedule"
    override val name: String = "日程表模組"
    override val version: String = "1.1.0"
    override val author: String = "Vocaloid2048"
    override val description: String = "獨立 .jar 附加模組：提供週課表時段管理與每日定時自動觸發活動／出遊。"
    override val isOfficial: Boolean = true
    override val features: List<String> = listOf("日程表", "桌寵邏輯")
    override val menuTabTitle: String = "日程"

    private val slots = mutableListOf<JarScheduleSlot>()
    private val triggeredTodayKeys = mutableSetOf<String>()

    override fun localizedName(langCode: String): String = when (langCode) {
        "en" -> "Schedule Module (.jar)"
        "zh_CN" -> "日程表模组 (.jar)"
        else -> "日程表模組 (.jar)"
    }

    override fun localizedDescription(langCode: String): String = when (langCode) {
        "en" -> "Standalone .jar addon providing weekly schedule slots and automatic activity/expedition triggers."
        "zh_CN" -> "独立 .jar 附加模组：提供周课表时段管理与每日定时自动触发活动／出游。"
        else -> "獨立 .jar 附加模組：提供週課表時段管理與每日定時自動觸發活動／出遊。"
    }

    override fun localizedMenuTitle(langCode: String): String = when (langCode) {
        "en" -> "Schedule"
        else -> "日程"
    }

    override fun onLoad(host: AddonHostContext) {
        slots.clear()
        val raw = host.readAddonData("schedule_slots.txt").orEmpty()
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                val p = line.split('|')
                if (p.size >= 8) {
                    slots.add(
                        JarScheduleSlot(
                            id = p[0],
                            dayOfWeek = p[1].toIntOrNull() ?: 0,
                            hour = (p[2].toIntOrNull() ?: 9).coerceIn(0, 23),
                            minute = (p[3].toIntOrNull() ?: 0).coerceIn(0, 59),
                            isExpedition = p[4] == "1",
                            targetId = p[5],
                            durationMin = (p[6].toIntOrNull() ?: 60).coerceAtLeast(15),
                            enabled = p[7] == "1",
                        ),
                    )
                }
            }
    }

    override fun onUnload() {
        slots.clear()
        triggeredTodayKeys.clear()
    }

    override fun onTick(host: AddonHostContext, nowMs: Long) {
        val zdt = ZonedDateTime.now()
        val epochDay = zdt.toLocalDate().toEpochDay()
        val dow = zdt.dayOfWeek.value
        val curH = zdt.hour
        val curM = zdt.minute
        slots.filter { it.enabled && (it.dayOfWeek == 0 || it.dayOfWeek == dow) && it.hour == curH && it.minute == curM }
            .forEach { slot ->
                val dedupKey = "$epochDay:${slot.id}"
                if (triggeredTodayKeys.add(dedupKey)) {
                    val ok = if (slot.isExpedition) {
                        host.startExpedition(slot.targetId, slot.durationMin, overrideActive = true)
                    } else {
                        host.startActivity(slot.targetId, slot.durationMin, multiplier = 1, overrideActive = true)
                    }
                    if (ok) {
                        host.showToast("⏰ ${slot.timeText} · ${slot.targetId}")
                    }
                }
            }
    }

    private fun persistSlots(host: AddonHostContext) {
        val encoded = slots.joinToString("\n") { s ->
            "${s.id}|${s.dayOfWeek}|${s.hour}|${s.minute}|${if (s.isExpedition) "1" else "0"}|${s.targetId}|${s.durationMin}|${if (s.enabled) "1" else "0"}"
        }
        host.writeAddonData("schedule_slots.txt", encoded)
    }

    @Composable
    override fun RenderTabContent(host: AddonHostContext) {
        val snap = host.snapshot()
        val theme = snap.theme
        val lang = snap.langCode
        val uiSlots = remember { mutableStateListOf<JarScheduleSlot>().apply { addAll(slots) } }
        val activities = remember(lang) { host.availableActivities().filterNot { it.isEndless } }
        var selectedActIdx by remember { mutableIntStateOf(0) }
        var selectedDay by remember { mutableIntStateOf(0) }
        var selectedHour by remember { mutableIntStateOf(9) }
        var selectedDuration by remember { mutableIntStateOf(60) }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = localizedName(lang),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.onCard,
                )
                Text(
                    text = localizedDescription(lang),
                    fontSize = 12.sp,
                    color = theme.mutedOnCard,
                )

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    activities.forEachIndexed { idx, act ->
                        val active = idx == selectedActIdx
                        Text(
                            text = act.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) theme.onPrimary else theme.onCard,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) theme.primary else theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(7.dp))
                                .clickable { selectedActIdx = idx }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(9, 14, 20).forEach { h ->
                        val active = selectedHour == h
                        Text(
                            text = "${h.toString().padStart(2, '0')}:00",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) theme.onPrimary else theme.onCard,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) theme.primary else theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(7.dp))
                                .clickable { selectedHour = h }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    listOf(30, 60, 120).forEach { d ->
                        val active = selectedDuration == d
                        Text(
                            text = "${d}m",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) theme.onPrimary else theme.onCard,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) theme.primary else theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(7.dp))
                                .clickable { selectedDuration = d }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                    Button(
                        onClick = {
                            val act = activities.getOrNull(selectedActIdx) ?: return@Button
                            val created = JarScheduleSlot(
                                id = UUID.randomUUID().toString().take(8),
                                dayOfWeek = selectedDay,
                                hour = selectedHour,
                                minute = 0,
                                isExpedition = false,
                                targetId = act.id,
                                durationMin = selectedDuration,
                            )
                            slots.add(created)
                            uiSlots.add(created)
                            persistSlots(host)
                        },
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(if (lang == "en") "+ Add Slot" else "+ 新增排程", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            uiSlots.forEach { slot ->
                val actTitle = activities.firstOrNull { it.id == slot.targetId }?.title ?: slot.targetId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.card)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("$actTitle · ${slot.timeText} (${slot.durationMin}m)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = slot.enabled,
                            onCheckedChange = { en ->
                                val idx = slots.indexOfFirst { it.id == slot.id }
                                if (idx >= 0) {
                                    val updated = slot.copy(enabled = en)
                                    slots[idx] = updated
                                    uiSlots[idx] = updated
                                    persistSlots(host)
                                }
                            },
                        )
                        OutlinedButton(
                            onClick = {
                                slots.removeAll { it.id == slot.id }
                                uiSlots.removeAll { it.id == slot.id }
                                persistSlots(host)
                            },
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(if (lang == "en") "Delete" else "刪除", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}
