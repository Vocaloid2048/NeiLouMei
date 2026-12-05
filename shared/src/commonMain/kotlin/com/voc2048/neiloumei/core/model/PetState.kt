package com.voc2048.neiloumei.core.model

import com.voc2048.neiloumei.core.economy.LevelCurve
import com.voc2048.neiloumei.core.economy.LevelProgress

/**
 * 阿茶與滷水鍋的不可變核心狀態快照。
 * Immutable core state snapshot of A-Cha and the lou mei pot.
 */
data class PetState(
    val petName: String = "阿茶",
    val temperature: Double = 80.0,
    val cracks: Int = 0,
    val chilledThrough: Boolean = false,
    val presence: Presence = Presence.IN_POT,
    val action: PetAction = PetAction.IDLE,
    val mood: Int = 60,
    val broth: Int = 30,
    val totalEarnedBroth: Int = 30,
    val charcoalCount: Int = 1,
    val presenceDay: Long = 0L,
    val presenceEarnedToday: Int = 0,
    val presenceRemainderProgress: Double = 0.0,
    val autoHeatUnlocked: Boolean = false,
    val autoHeatEnabled: Boolean = false,
    val lastTickMs: Long = 0L,
    val lastStokeMs: Long = -1L,
    val lastInteractionMs: Long = 0L,
    val actionUntilMs: Long = 0L,
) {
    val temperatureTier: TemperatureTier
        get() = TemperatureTier.fromTemperature(temperature)

    val levelProgress: LevelProgress
        get() = LevelCurve.progressFor(totalEarnedBroth)
}
