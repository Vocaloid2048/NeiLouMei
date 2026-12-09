package com.voc2048.neiloumei.core.expedition

import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * 9 種活動類型：各自有不同的每分鐘滷汁產出、基礎熱度／心情消耗（≤ 5）、對應動畫與無盡模式。
 * 9 activity types with distinct broth/min, base heat/mood drain (<= 5), pet animation, and endless option.
 */
enum class ActivityType(
    val id: String,
    val title: String,
    val brothPerMin: Double,
    val baseHeatCostPerMin: Double,
    val baseMoodCostPerMin: Double,
    val petAction: PetAction,
    val isEndless: Boolean = false,
) {
    STUDY("study", "讀書", 1.6, 1.8, 2.2, PetAction.THINK),
    SLACK("slack", "摸魚", 1.0, 1.0, 0.6, PetAction.IDLE),
    CODING("coding", "編程", 2.4, 2.6, 3.0, PetAction.THINK),
    GAMING("gaming", "打機", 1.4, 2.2, 0.8, PetAction.HAPPY),
    DRAWING("drawing", "畫畫", 1.8, 1.6, 1.4, PetAction.THINK),
    SINGING("singing", "唱歌", 1.7, 2.4, 1.0, PetAction.TALK),
    ROLLING("rolling", "翻滾", 1.5, 3.2, 1.2, PetAction.ROLL),
    WORKOUT("workout", "操肌", 2.8, 4.2, 3.4, PetAction.SPECIAL),
    ENDLESS("endless", "無盡", 2.0, 2.4, 2.0, PetAction.SPECIAL, isEndless = true),
}

object ActivityRules {
    val DURATION_OPTIONS_MINUTES: List<Int> = listOf(15, 30, 60, 120, 240)
    private const val CURVE_ASYMPTOTE_GAIN = 1.6
    private const val CURVE_DECAY_RATE = 0.35

    fun maxMultiplier(level: Int): Int = 1 + (level / 10).coerceAtLeast(0)

    /**
     * 倍率對應消耗係數：base * (1 + 1.6 * (1 - e^(-0.35 * (m - 1))))，呈中等上升但邊際遞減。
     * Diminishing-returns cost multiplier using gentle 1 - e^(-kx) saturation.
     */
    fun costFactor(multiplier: Int): Double {
        val x = (multiplier - 1).coerceAtLeast(0).toDouble()
        return 1.0 + CURVE_ASYMPTOTE_GAIN * (1.0 - exp(-CURVE_DECAY_RATE * x))
    }

    fun brothPerMin(activity: ActivityType, multiplier: Int): Double =
        activity.brothPerMin * multiplier.coerceAtLeast(1)

    fun heatCostPerMin(activity: ActivityType, multiplier: Int): Double =
        activity.baseHeatCostPerMin * costFactor(multiplier)

    fun moodCostPerMin(activity: ActivityType, multiplier: Int): Double =
        activity.baseMoodCostPerMin * costFactor(multiplier)
}

enum class ExpeditionLocation(
    val id: String,
    val title: String,
    val unlockLevel: Int,
    val minTemp: Double,
    val costBroth: Int,
    val minReward: Int,
    val maxReward: Int,
    val chestRate: Double,
    val durationsMinutes: List<Int>,
) {
    STOVE_EDGE("stove", "灶台邊", 1, 40.0, 10, 15, 30, 0.15, listOf(15, 30, 60)),
    MARKET("market", "街市", 2, 50.0, 30, 50, 110, 0.35, listOf(60, 120, 240)),
    OLD_POT("old_pot", "老滷缸", 4, 70.0, 70, 150, 320, 0.55, listOf(240, 360, 480)),
}

data class ActiveExpedition(
    val locationId: String,
    val startedAtMs: Long,
    val durationMs: Long,
    val activityId: String? = null,
    val multiplier: Int = 1,
    val earnedBroth: Int = 0,
    val brothRemainder: Double = 0.0,
    val heatRemainder: Double = 0.0,
    val moodRemainder: Double = 0.0,
    val customTitle: String? = null,
    val customBrothPerMin: Double? = null,
    val customHeatCostPerMin: Double? = null,
    val customEndless: Boolean = false,
) {
    val endsAtMs: Long get() = startedAtMs + durationMs

    val isActivity: Boolean get() = activityId != null || customTitle != null

    val isEndless: Boolean get() = customEndless || activity()?.isEndless == true

    fun activity(): ActivityType? =
        activityId?.let { id -> ActivityType.entries.firstOrNull { it.id == id } }

    fun displayTitle(): String = customTitle ?: activity()?.title ?: location().title

    fun location(): ExpeditionLocation =
        ExpeditionLocation.entries.firstOrNull { it.id == locationId } ?: ExpeditionLocation.STOVE_EDGE
}

data class ExpeditionSettlement(
    val locationTitle: String,
    val returnTemperature: Double,
    val earnedBroth: Int,
    val failedMarkAdded: Boolean,
    val enteredChilledThrough: Boolean,
    val recalledEarly: Boolean,
    val bonusItemId: String? = null,
)

object ExpeditionRules {
    const val REVIVE_BROTH_COST = 200
    const val NATURAL_REVIVE_TEMP = 50.0
    const val NATURAL_REVIVE_DURATION_MS = 6 * 3_600_000L
    const val MAX_FAIL_MARKS = 3
    const val RECALL_BROTH_RATIO = 0.60

    fun estimateReturnTemperature(
        currentTemp: Double,
        durationMinutes: Int,
    ): Double {
        val elapsedMs = durationMinutes * 60_000L
        return TemperatureRules.applyDecay(
            currentTemp = currentTemp,
            elapsedMs = elapsedMs,
            presence = com.voc2048.neiloumei.core.model.Presence.EXPEDITION,
            isOffline = false,
            maxTemp = 100.0,
        )
    }

    fun multiplierForReturnTemp(returnTemp: Double): Double = when {
        returnTemp >= 70.0 -> 1.00
        returnTemp >= 40.0 -> 0.75
        returnTemp >= 15.0 -> 0.45
        else -> 0.20
    }

    fun computeReward(
        location: ExpeditionLocation,
        returnTemp: Double,
        rollFraction: Double,
    ): Int {
        val base = location.minReward + ((location.maxReward - location.minReward) * rollFraction.coerceIn(0.0, 1.0))
        return (base * multiplierForReturnTemp(returnTemp)).roundToInt().coerceAtLeast(1)
    }
}
