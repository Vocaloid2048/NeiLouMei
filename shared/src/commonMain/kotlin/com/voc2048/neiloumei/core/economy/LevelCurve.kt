package com.voc2048.neiloumei.core.economy

/**
 * 等級進度快照：支援無上限等級計算。
 * Level progress snapshot with uncapped level progression.
 */
data class LevelProgress(
    val level: Int,
    val currentInLevel: Int,
    val requiredForNext: Int,
)

/**
 * 滷汁累計經驗與等級曲線（對齊功能規格 §5.8，Lv6 以上每級 +1000，無硬上限）。
 * Broth-based uncapped level curve (Lv1..Lv5 milestones, +1000 per level from Lv6 onward).
 */
object LevelCurve {
    private val EARLY_THRESHOLDS = intArrayOf(0, 200, 600, 1200, 2000)

    fun thresholdForLevel(level: Int): Int {
        if (level <= 1) return 0
        if (level <= EARLY_THRESHOLDS.size) return EARLY_THRESHOLDS[level - 1]
        return EARLY_THRESHOLDS.last() + (level - EARLY_THRESHOLDS.size) * 1000
    }

    fun progressFor(totalEarnedBroth: Int): LevelProgress {
        val safeTotal = totalEarnedBroth.coerceAtLeast(0)
        var level = 1
        while (safeTotal >= thresholdForLevel(level + 1)) {
            level++
        }
        val currentStart = thresholdForLevel(level)
        val nextStart = thresholdForLevel(level + 1)
        return LevelProgress(
            level = level,
            currentInLevel = safeTotal - currentStart,
            requiredForNext = nextStart - currentStart,
        )
    }
}
