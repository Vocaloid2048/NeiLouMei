package com.voc2048.neiloumei.core.dialogue

/**
 * 桌寵互動對話氣泡觸發類型。
 * Triggers for desktop pet interactive speech bubbles.
 */
enum class DialogueTrigger {
    GREETING,
    POKE,
    FEED,
    LOW_HEAT,
    LOW_MOOD,
    ACTIVITY_DONE,
    BIRTHDAY,
    HOLIDAY,
}

/**
 * 節日定義：包含固定公曆節日與農曆對照表（2025–2030），登入當日發放一次性滷汁紅包與專屬問候。
 * Holiday definition supporting fixed solar dates and 2025-2030 lunar festival dates.
 */
data class HolidayDef(
    val id: String,
    val brothBonus: Int,
)

data class SpecialDateEvent(
    val isBirthday: Boolean = false,
    val holiday: HolidayDef? = null,
    val grantedBroth: Int = 0,
    val grantedGiftBox: Boolean = false,
)

object PetDialogueRules {
    private val fixedHolidays: Map<Pair<Int, Int>, HolidayDef> = mapOf(
        (1 to 1) to HolidayDef("new_year", 66),
        (2 to 14) to HolidayDef("valentines", 52),
        (4 to 4) to HolidayDef("spring_kids", 44),
        (10 to 31) to HolidayDef("halloween", 55),
        (12 to 25) to HolidayDef("christmas", 88),
    )

    // 農曆主要節日公曆對照表（春節、端午、中秋）
    private val lunarHolidays: Map<Triple<Int, Int, Int>, HolidayDef> = mapOf(
        Triple(2025, 1, 29) to HolidayDef("lunar_new_year", 128),
        Triple(2025, 5, 31) to HolidayDef("dragon_boat", 68),
        Triple(2025, 10, 6) to HolidayDef("mid_autumn", 88),
        Triple(2026, 2, 17) to HolidayDef("lunar_new_year", 128),
        Triple(2026, 6, 19) to HolidayDef("dragon_boat", 68),
        Triple(2026, 9, 25) to HolidayDef("mid_autumn", 88),
        Triple(2027, 2, 6) to HolidayDef("lunar_new_year", 128),
        Triple(2027, 6, 9) to HolidayDef("dragon_boat", 68),
        Triple(2027, 9, 15) to HolidayDef("mid_autumn", 88),
        Triple(2028, 1, 26) to HolidayDef("lunar_new_year", 128),
        Triple(2028, 5, 28) to HolidayDef("dragon_boat", 68),
        Triple(2028, 10, 3) to HolidayDef("mid_autumn", 88),
        Triple(2029, 2, 13) to HolidayDef("lunar_new_year", 128),
        Triple(2029, 6, 16) to HolidayDef("dragon_boat", 68),
        Triple(2029, 9, 22) to HolidayDef("mid_autumn", 88),
        Triple(2030, 2, 3) to HolidayDef("lunar_new_year", 128),
        Triple(2030, 6, 5) to HolidayDef("dragon_boat", 68),
        Triple(2030, 9, 12) to HolidayDef("mid_autumn", 88),
    )

    fun matchHoliday(year: Int, month: Int, day: Int): HolidayDef? =
        lunarHolidays[Triple(year, month, day)] ?: fixedHolidays[month to day]

    /**
     * 解析主人生日格式 (`MM-DD` 或 `M-D` 或 `MM/DD`) 並比對今日日期。
     */
    fun isOwnerBirthday(ownerBirthday: String, month: Int, day: Int): Boolean {
        val clean = ownerBirthday.trim()
        if (clean.isEmpty()) return false
        val parts = clean.split('-', '/')
        if (parts.size != 2) return false
        val m = parts[0].trim().toIntOrNull() ?: return false
        val d = parts[1].trim().toIntOrNull() ?: return false
        return m == month && d == day
    }

    fun dialogueKey(trigger: DialogueTrigger, seed: Int, holidayId: String? = null): String {
        if (trigger == DialogueTrigger.HOLIDAY && !holidayId.isNullOrBlank()) {
            return "dialogue.holiday.$holidayId"
        }
        val idx = ((seed.let { if (it < 0) -it else it }) % 3) + 1
        return when (trigger) {
            DialogueTrigger.GREETING -> "dialogue.greeting_$idx"
            DialogueTrigger.POKE -> "dialogue.poke_$idx"
            DialogueTrigger.FEED -> "dialogue.feed_$idx"
            DialogueTrigger.LOW_HEAT -> "dialogue.low_heat_$idx"
            DialogueTrigger.LOW_MOOD -> "dialogue.low_mood_$idx"
            DialogueTrigger.ACTIVITY_DONE -> "dialogue.activity_done_$idx"
            DialogueTrigger.BIRTHDAY -> "dialogue.birthday"
            DialogueTrigger.HOLIDAY -> "dialogue.holiday.default"
        }
    }
}
