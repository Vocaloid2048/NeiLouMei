package com.voc2048.neiloumei.core.schedule

enum class ScheduleActionKind(val title: String) {
    ACTIVITY("日常活動"),
    EXPEDITION("外出出遊"),
}

/**
 * 每日／每週日程表排程項目：依指定星期 (1=週一..7=週日，0=每日) 與時間 (HH:MM) 自動觸發對應活動或出遊。
 * Timetable schedule entry triggering an activity or expedition at a configured day-of-week and HH:MM.
 */
data class ScheduleEntry(
    val id: String,
    val hour: Int,
    val minute: Int,
    val actionKind: ScheduleActionKind = ScheduleActionKind.ACTIVITY,
    val targetId: String,
    val durationMinutes: Int = 60,
    val multiplier: Int = 1,
    val enabled: Boolean = true,
    val overrideActive: Boolean = false,
    val lastTriggeredDay: Long = -1L,
    val dayOfWeek: Int = 1, // 1=Mon .. 7=Sun, 0=Every day (legacy)
) {
    val startMinutes: Int
        get() = hour.coerceIn(0, 23) * 60 + minute.coerceIn(0, 59)

    val endMinutes: Int
        get() = (startMinutes + durationMinutes.coerceAtLeast(1)).coerceAtMost(24 * 60)

    val formattedTime: String
        get() = "${hour.coerceIn(0, 23).toString().padStart(2, '0')}:${minute.coerceIn(0, 59).toString().padStart(2, '0')}"

    val formattedRange: String
        get() {
            val endH = (endMinutes / 60).coerceIn(0, 24)
            val endM = endMinutes % 60
            return "$formattedTime - ${endH.toString().padStart(2, '0')}:${endM.toString().padStart(2, '0')}"
        }
}

data class ScheduleTriggerResult(
    val entry: ScheduleEntry,
    val executed: Boolean,
    val reason: String,
)

object ScheduleOverlapResolver {
    fun findOverlaps(entries: List<ScheduleEntry>, candidate: ScheduleEntry): List<ScheduleEntry> {
        val cStart = candidate.startMinutes
        val cEnd = candidate.endMinutes
        return entries.filter { existing ->
            existing.id != candidate.id &&
                (existing.dayOfWeek == candidate.dayOfWeek || existing.dayOfWeek == 0 || candidate.dayOfWeek == 0) &&
                existing.startMinutes < cEnd &&
                existing.endMinutes > cStart
        }
    }

    /**
     * 以 [candidate] 佔用重疊時段：部分重疊的舊行程將被裁切／拆分為剩餘時段，完全被覆蓋的舊行程則移除。
     */
    fun applyWithOverlapTrim(
        entries: List<ScheduleEntry>,
        candidate: ScheduleEntry,
        idGenerator: (baseId: String, suffix: String) -> String = { baseId, suffix -> "${baseId}_$suffix" },
    ): List<ScheduleEntry> {
        val cStart = candidate.startMinutes
        val cEnd = candidate.endMinutes
        val result = mutableListOf<ScheduleEntry>()

        for (existing in entries) {
            if (existing.id == candidate.id) continue
            val sameDay = existing.dayOfWeek == candidate.dayOfWeek || existing.dayOfWeek == 0 || candidate.dayOfWeek == 0
            if (!sameDay || existing.startMinutes >= cEnd || existing.endMinutes <= cStart) {
                result += existing
                continue
            }

            val eStart = existing.startMinutes
            val eEnd = existing.endMinutes
            // 前段保留
            if (eStart < cStart) {
                val trimDur = cStart - eStart
                if (trimDur >= 15) {
                    result += existing.copy(durationMinutes = trimDur)
                }
            }
            // 後段保留
            if (eEnd > cEnd) {
                val afterDur = eEnd - cEnd
                if (afterDur >= 15) {
                    val newId = if (eStart < cStart) idGenerator(existing.id, "tail") else existing.id
                    result += existing.copy(
                        id = newId,
                        hour = (cEnd / 60).coerceIn(0, 23),
                        minute = cEnd % 60,
                        durationMinutes = afterDur,
                    )
                }
            }
        }

        result += candidate
        return result.sortedWith(compareBy({ it.dayOfWeek }, { it.hour }, { it.minute }, { it.id }))
    }
}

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
                e.durationMinutes.coerceAtLeast(15).toString(),
                e.multiplier.coerceAtLeast(1).toString(),
                if (e.enabled) "1" else "0",
                if (e.overrideActive) "1" else "0",
                e.lastTriggeredDay.toString(),
                e.dayOfWeek.coerceIn(0, 7).toString(),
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
                durationMinutes = (parts[5].toIntOrNull() ?: 60).coerceIn(15, 720),
                multiplier = (parts[6].toIntOrNull() ?: 1).coerceIn(1, 20),
                enabled = parts[7] == "1",
                overrideActive = parts[8] == "1",
                lastTriggeredDay = parts.getOrNull(9)?.toLongOrNull() ?: -1L,
                dayOfWeek = parts.getOrNull(10)?.toIntOrNull()?.coerceIn(0, 7) ?: 0,
            )
        }
    }
}
