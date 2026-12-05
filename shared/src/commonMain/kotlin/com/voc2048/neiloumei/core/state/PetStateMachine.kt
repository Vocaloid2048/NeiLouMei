package com.voc2048.neiloumei.core.state

import com.voc2048.neiloumei.core.clock.Clock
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
        val now = clock.nowMs()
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
