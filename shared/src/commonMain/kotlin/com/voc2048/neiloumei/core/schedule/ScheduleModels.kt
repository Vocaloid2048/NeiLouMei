package com.voc2048.neiloumei.core.schedule

enum class ScheduleActionKind(val title: String) {
    ACTIVITY("日常活動"),
    EXPEDITION("外出出遊"),
}

/**
 * 每日日程表排程項目：依指定時間 (HH:MM) 自動觸發對應活動或出遊。
 * Daily schedule entry triggering an activity or expedition at a configured HH:MM time.
 */
data class ScheduleEntry(
    val id: String,
    val hour: Int,
    val minute: Int,
    val actionKind: ScheduleActionKind = ScheduleActionKind.ACTIVITY,
    val targetId: String,
    val durationMinutes: Int = 30,
    val multiplier: Int = 1,
    val enabled: Boolean = true,
    val overrideActive: Boolean = false,
    val lastTriggeredDay: Long = -1L,
) {
    val formattedTime: String
        get() = "${hour.coerceIn(0, 23).toString().padStart(2, '0')}:${minute.coerceIn(0, 59).toString().padStart(2, '0')}"
}

data class ScheduleTriggerResult(
    val entry: ScheduleEntry,
    val executed: Boolean,
    val reason: String,
)

object ScheduleCodec {
    fun encode(entries: List<ScheduleEntry>): String {
        if (entries.isEmpty()) return ""
        return entries.joinToString(";") { e ->
            val safeId = e.id.replace("|", "_").replace(";", "_")
            val safeTarget = e.targetId.replace("|", "_").replace(";", "_")
            listOf(
                safeId,
                e.hour.coerceIn(0, 23).toString(),
                e.minute.coerceIn(0, 59).toString(),
                e.actionKind.name,
                safeTarget,
                e.durationMinutes.coerceAtLeast(5).toString(),
                e.multiplier.coerceAtLeast(1).toString(),
                if (e.enabled) "1" else "0",
                if (e.overrideActive) "1" else "0",
                e.lastTriggeredDay.toString(),
            ).joinToString("|")
        }
    }

    fun decode(raw: String): List<ScheduleEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';').mapNotNull { token ->
            if (token.isBlank()) return@mapNotNull null
            val parts = token.split('|')
            if (parts.size < 9) return@mapNotNull null
            val kind = runCatching { ScheduleActionKind.valueOf(parts[3]) }.getOrNull() ?: ScheduleActionKind.ACTIVITY
            ScheduleEntry(
                id = parts[0].ifBlank { return@mapNotNull null },
                hour = (parts[1].toIntOrNull() ?: 9).coerceIn(0, 23),
                minute = (parts[2].toIntOrNull() ?: 0).coerceIn(0, 59),
                actionKind = kind,
                targetId = parts[4].ifBlank { return@mapNotNull null },
                durationMinutes = (parts[5].toIntOrNull() ?: 30).coerceIn(5, 480),
                multiplier = (parts[6].toIntOrNull() ?: 1).coerceIn(1, 20),
                enabled = parts[7] == "1",
                overrideActive = parts[8] == "1",
                lastTriggeredDay = parts.getOrNull(9)?.toLongOrNull() ?: -1L,
            )
        }
    }
}
