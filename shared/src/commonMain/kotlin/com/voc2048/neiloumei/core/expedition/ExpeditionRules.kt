package com.voc2048.neiloumei.core.expedition

import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.roundToInt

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
) {
    val endsAtMs: Long get() = startedAtMs + durationMs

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
