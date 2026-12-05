package com.voc2048.neiloumei.core.state

import com.voc2048.neiloumei.core.clock.Clock
import com.voc2048.neiloumei.core.economy.OfflineAndPresenceRules
import com.voc2048.neiloumei.core.economy.OfflineSummary
import com.voc2048.neiloumei.core.economy.ShopRules
import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence

/**
 * 核心狀態機：依注入的 Clock 推進時間與處理玩家互動指令。
 * Core state machine: advances time via injected Clock and reduces player actions.
 */
class PetStateMachine(
    private val clock: Clock,
    initialState: PetState? = null,
) {
    companion object {
        const val SLEEP_IDLE_MS = 180_000L
        const val POKE_DURATION_MS = 450L
        const val DROP_DURATION_MS = 500L
        const val STOKE_DURATION_MS = 800L
        const val MOOD_POKE_GAIN = 5

        private val TRANSIENT_ACTIONS = setOf(
            PetAction.POKE,
            PetAction.DROP,
            PetAction.STOKE,
            PetAction.HAPPY,
        )
    }

    var state: PetState = initialState ?: clock.nowMs().let { now ->
        PetState(lastTickMs = now, lastInteractionMs = now)
    }
        private set

    fun tick(isOffline: Boolean = false): PetState {
        val now = clock.nowMs()
        val elapsed = (now - state.lastTickMs).coerceAtLeast(0L)
        val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough)
        val nextTemp = TemperatureRules.applyDecay(
            currentTemp = state.temperature,
            elapsedMs = elapsed,
            presence = state.presence,
            isOffline = isOffline,
            maxTemp = maxTemp,
        )

        var nextAction = state.action
        if (nextAction in TRANSIENT_ACTIONS && now >= state.actionUntilMs) {
            nextAction = PetAction.IDLE
        }
        if (nextAction == PetAction.IDLE &&
            state.presence == Presence.IN_POT &&
            now - state.lastInteractionMs >= SLEEP_IDLE_MS
        ) {
            nextAction = PetAction.SLEEP
        }

        state = state.copy(
            temperature = nextTemp,
            action = nextAction,
            lastTickMs = now,
        )

        if (!isOffline &&
            state.autoHeatUnlocked &&
            state.autoHeatEnabled &&
            state.temperature < OfflineAndPresenceRules.AUTO_HEAT_TRIGGER_TEMP
        ) {
            performStoke(now)
        }

        return state
    }

    /**
     * 啟動時結算離線期間的降溫與滷汁收益。
     * Settles offline temperature decay and broth earned while the app was closed.
     */
    fun settleOfflineSession(): OfflineSummary? {
        val now = clock.nowMs()
        val elapsed = (now - state.lastTickMs).coerceAtLeast(0L)
        tick(isOffline = true)
        if (elapsed < OfflineAndPresenceRules.MIN_OFFLINE_CARD_MS) {
            return null
        }
        val earned = OfflineAndPresenceRules.calculateOfflineBroth(elapsed)
        if (earned > 0) {
            earnBroth(earned)
        }
        return OfflineSummary(
            elapsedMs = elapsed,
            earnedBroth = earned,
            currentTemperature = state.temperature,
            message = OfflineAndPresenceRules.offlineMessage(elapsed, state.temperature),
        )
    }

    /**
     * 依作業系統閒置秒數累積「存在感獎勵」（每小時 +8，每日上限 40）。
     * Accumulates presence broth (+8/hr, daily cap 40) when OS idle seconds is below threshold.
     */
    fun recordPresenceTick(idleSeconds: Double, elapsedMs: Long): Int {
        if (elapsedMs <= 0L) return 0
        val today = clock.nowMs() / OfflineAndPresenceRules.MS_PER_DAY
        if (state.presenceDay != today) {
            state = state.copy(
                presenceDay = today,
                presenceEarnedToday = 0,
                presenceRemainderProgress = 0.0,
            )
        }
        if (idleSeconds >= OfflineAndPresenceRules.PRESENCE_ACTIVE_IDLE_THRESHOLD_SEC) return 0
        if (state.presenceEarnedToday >= OfflineAndPresenceRules.PRESENCE_DAILY_CAP) return 0

        val gain = (elapsedMs / 3_600_000.0) * OfflineAndPresenceRules.PRESENCE_BROTH_PER_HOUR
        val totalProgress = state.presenceRemainderProgress + gain
        val whole = totalProgress.toInt()
        val remainingCap = OfflineAndPresenceRules.PRESENCE_DAILY_CAP - state.presenceEarnedToday
        val granted = whole.coerceAtMost(remainingCap)
        val leftover = (totalProgress - whole).coerceAtLeast(0.0)

        state = state.copy(
            presenceEarnedToday = state.presenceEarnedToday + granted,
            presenceRemainderProgress = if (granted < remainingCap) leftover else 0.0,
        )
        if (granted > 0) {
            earnBroth(granted)
        }
        return granted
    }

    fun unlockAutoHeat(): Boolean {
        if (state.autoHeatUnlocked) return true
        if (state.broth < OfflineAndPresenceRules.AUTO_HEAT_UNLOCK_COST) return false
        state = state.copy(
            broth = state.broth - OfflineAndPresenceRules.AUTO_HEAT_UNLOCK_COST,
            autoHeatUnlocked = true,
            autoHeatEnabled = true,
        )
        return true
    }

    fun setAutoHeatEnabled(enabled: Boolean): PetState {
        if (state.autoHeatUnlocked) {
            state = state.copy(autoHeatEnabled = enabled)
        }
        return state
    }

    fun onHoverChanged(hovered: Boolean): PetState {
        val now = clock.nowMs()
        if (state.action == PetAction.DRAG) return state
        val nextAction = when {
            hovered && (state.action == PetAction.IDLE || state.action == PetAction.SLEEP) -> PetAction.HOVER
            !hovered && state.action == PetAction.HOVER -> PetAction.IDLE
            else -> state.action
        }
        state = state.copy(
            action = nextAction,
            lastInteractionMs = if (hovered) now else state.lastInteractionMs,
        )
        return state
    }

    fun poke(): PetState {
        val now = clock.nowMs()
        state = state.copy(
            action = PetAction.POKE,
            mood = (state.mood + MOOD_POKE_GAIN).coerceAtMost(100),
            lastInteractionMs = now,
            actionUntilMs = now + POKE_DURATION_MS,
        )
        return state
    }

    fun startDrag(): PetState {
        val now = clock.nowMs()
        state = state.copy(
            action = PetAction.DRAG,
            lastInteractionMs = now,
        )
        return state
    }

    fun endDrag(): PetState {
        val now = clock.nowMs()
        state = state.copy(
            action = PetAction.DROP,
            lastInteractionMs = now,
            actionUntilMs = now + DROP_DURATION_MS,
        )
        return state
    }

    fun stoke(): Boolean {
        tick()
        return performStoke(clock.nowMs())
    }

    private fun performStoke(now: Long): Boolean {
        if (state.broth < TemperatureRules.STOKE_BROTH_COST) return false
        if (state.lastStokeMs >= 0L && now - state.lastStokeMs < TemperatureRules.STOKE_COOLDOWN_MS) {
            return false
        }
        val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough)
        state = state.copy(
            temperature = (state.temperature + TemperatureRules.STOKE_TEMP_GAIN).coerceAtMost(maxTemp),
            broth = state.broth - TemperatureRules.STOKE_BROTH_COST,
            lastStokeMs = now,
            lastInteractionMs = now,
            action = PetAction.STOKE,
            actionUntilMs = now + STOKE_DURATION_MS,
        )
        return true
    }

    fun useCharcoal(): Boolean {
        tick()
        val now = clock.nowMs()
        if (state.charcoalCount <= 0) return false
        val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough)
        state = state.copy(
            temperature = (state.temperature + TemperatureRules.CHARCOAL_TEMP_GAIN).coerceAtMost(maxTemp),
            charcoalCount = state.charcoalCount - 1,
            lastInteractionMs = now,
            action = PetAction.HAPPY,
            actionUntilMs = now + STOKE_DURATION_MS,
        )
        return true
    }

    fun buyCharcoal(): Boolean {
        tick()
        if (state.broth < ShopRules.CHARCOAL_PRICE) return false
        state = state.copy(
            broth = state.broth - ShopRules.CHARCOAL_PRICE,
            charcoalCount = state.charcoalCount + 1,
        )
        return true
    }

    fun feedSnack(): Boolean {
        tick()
        val now = clock.nowMs()
        if (state.broth < ShopRules.SNACK_PRICE) return false
        state = state.copy(
            broth = state.broth - ShopRules.SNACK_PRICE,
            mood = (state.mood + ShopRules.SNACK_MOOD_GAIN).coerceAtMost(100),
            lastInteractionMs = now,
            action = PetAction.HAPPY,
            actionUntilMs = now + STOKE_DURATION_MS,
        )
        return true
    }

    fun setAction(action: PetAction): PetState {
        state = state.copy(action = action)
        return state
    }

    fun setPresence(presence: Presence): PetState {
        tick()
        state = state.copy(presence = presence)
        return state
    }

    fun rename(newName: String): PetState {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            state = state.copy(petName = trimmed)
        }
        return state
    }

    fun earnBroth(amount: Int): PetState {
        if (amount <= 0) return state
        state = state.copy(
            broth = state.broth + amount,
            totalEarnedBroth = state.totalEarnedBroth + amount,
        )
        return state
    }
}
