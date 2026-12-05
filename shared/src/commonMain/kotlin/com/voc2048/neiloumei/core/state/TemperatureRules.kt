package com.voc2048.neiloumei.core.state

import com.voc2048.neiloumei.core.model.Presence

/**
 * 溫度與加熱數值常數與純計算函式（對齊功能規格 §5.3）。
 * Pure constants and calculations for pot temperature decay and heating.
 */
object TemperatureRules {
    const val MIN_TEMP = 0.0
    const val BASE_MAX_TEMP = 100.0
    const val MIN_CAP_TEMP = 20.0
    const val CRACK_PENALTY_PER_LEVEL = 10.0

    const val DECAY_PER_HOUR_IN_POT = 8.0
    const val DECAY_PER_HOUR_EXPEDITION = 12.0
    const val DECAY_PER_HOUR_OFFLINE = 3.0

    const val STOKE_TEMP_GAIN = 12.0
    const val STOKE_BROTH_COST = 8
    const val STOKE_COOLDOWN_MS = 180_000L

    const val CHARCOAL_TEMP_GAIN = 30.0

    private const val MS_PER_HOUR = 3_600_000.0

    fun maxTemperature(cracks: Int, chilledThrough: Boolean): Double {
        if (chilledThrough) return MIN_CAP_TEMP
        val cap = BASE_MAX_TEMP - cracks.coerceIn(0, 2) * CRACK_PENALTY_PER_LEVEL
        return cap.coerceAtLeast(MIN_CAP_TEMP)
    }

    fun decayPerHour(presence: Presence, isOffline: Boolean): Double {
        if (isOffline) return DECAY_PER_HOUR_OFFLINE
        return when (presence) {
            Presence.EXPEDITION -> DECAY_PER_HOUR_EXPEDITION
            Presence.IN_POT, Presence.ROAMING -> DECAY_PER_HOUR_IN_POT
        }
    }

    fun applyDecay(
        currentTemp: Double,
        elapsedMs: Long,
        presence: Presence,
        isOffline: Boolean,
        maxTemp: Double,
    ): Double {
        if (elapsedMs <= 0L) return currentTemp.coerceIn(MIN_TEMP, maxTemp)
        val hours = elapsedMs / MS_PER_HOUR
        val loss = decayPerHour(presence, isOffline) * hours
        return (currentTemp - loss).coerceIn(MIN_TEMP, maxTemp)
    }
}
