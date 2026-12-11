package com.voc2048.neiloumei.core.economy

/**
 * 離線收益結算摘要（啟動時顯示單頁卡片）。
 * Offline reward summary shown once on startup.
 */
data class OfflineSummary(
    val elapsedMs: Long,
    val earnedBroth: Int,
    val currentTemperature: Double,
    val message: String,
    val hasInterruptedActivity: Boolean = false,
    val interruptedTitle: String? = null,
    val interruptedEarnedBroth: Int = 0,
)

/**
 * 離線收益、存在感獎勵與自動加熱解鎖常數與計算（對齊功能規格 §5.9）。
 * Pure rules for offline broth, OS-idle presence rewards, and auto-heat unlock.
 */
object OfflineAndPresenceRules {
    const val OFFLINE_BROTH_PER_MIN_PER_LEVEL = 1.5
    const val OFFLINE_MAX_HOURS = 12.0
    const val MIN_OFFLINE_CARD_MS = 60_000L

    const val PRESENCE_BROTH_PER_HOUR = 8.0
    const val PRESENCE_DAILY_CAP = 40
    const val PRESENCE_ACTIVE_IDLE_THRESHOLD_SEC = 60.0

    const val AUTO_HEAT_UNLOCK_COST = 120
    const val AUTO_HEAT_TRIGGER_TEMP = 40.0
    const val MOOD_MIN = -100
    const val MOOD_MAX = 100
    const val MOOD_HEAT_DRAIN_THRESHOLD = 30.0
    const val MOOD_NEED_MEDICINE_THRESHOLD = -80
    const val AUTO_MOOD_TRIGGER = 0
    const val KEYSTROKES_PER_BROTH = 100

    private const val MS_PER_HOUR = 3_600_000.0
    const val MS_PER_DAY = 86_400_000L

    fun calculateOfflineBroth(elapsedMs: Long, level: Int = 1): Int {
        if (elapsedMs <= 0L) return 0
        val mins = (elapsedMs / 60_000.0).coerceIn(0.0, OFFLINE_MAX_HOURS * 60.0)
        return (level.coerceAtLeast(1) * mins * OFFLINE_BROTH_PER_MIN_PER_LEVEL).toInt().coerceAtLeast(0)
    }

    fun offlineMessage(elapsedMs: Long, temperature: Double): String {
        val hours = elapsedMs / MS_PER_HOUR
        return when {
            temperature < 10.0 -> "鍋底都涼透了…快幫我添點柴吧。"
            hours >= 8.0 -> "你睡得好嗎？鍋裡慢慢熬出了不少滷汁。"
            hours >= 1.0 -> "回來了！滷汁剛剛好溫熱。"
            else -> "才離開一會兒，鍋裡還熱騰騰的呢。"
        }
    }
}
