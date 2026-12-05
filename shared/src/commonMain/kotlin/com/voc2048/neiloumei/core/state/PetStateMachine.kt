package com.voc2048.neiloumei.core.state

import com.voc2048.neiloumei.core.clock.Clock
import com.voc2048.neiloumei.core.economy.GiftReward
import com.voc2048.neiloumei.core.economy.GiftRules
import com.voc2048.neiloumei.core.economy.OfflineAndPresenceRules
import com.voc2048.neiloumei.core.economy.OfflineSummary
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.economy.ShopRules
import com.voc2048.neiloumei.core.expedition.ActiveExpedition
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.expedition.ExpeditionSettlement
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

        var nextReviveMs = state.naturalReviveProgressMs
        var nextChilled = state.chilledThrough
        var nextFailMarks = state.failMarks
        var nextCracks = state.cracks
        if (!isOffline && nextChilled && nextTemp >= ExpeditionRules.NATURAL_REVIVE_TEMP) {
            nextReviveMs += elapsed
            if (nextReviveMs >= ExpeditionRules.NATURAL_REVIVE_DURATION_MS) {
                nextChilled = false
                nextFailMarks = 0
                nextCracks = (nextCracks - 1).coerceAtLeast(0)
                nextReviveMs = 0L
            }
        }

        state = state.copy(
            temperature = nextTemp,
            action = nextAction,
            activeSessionMs = if (!isOffline) state.activeSessionMs + elapsed else state.activeSessionMs,
            chilledThrough = nextChilled,
            failMarks = nextFailMarks,
            cracks = nextCracks,
            naturalReviveProgressMs = nextReviveMs,
            lastTickMs = now,
        )

        if (!isOffline &&
            state.autoHeatEnabled &&
            state.temperature < OfflineAndPresenceRules.AUTO_HEAT_TRIGGER_TEMP
        ) {
            if (state.itemCount(ShopCatalog.WOOD_ID) > 0) {
                useItem(ShopCatalog.WOOD_ID, 1)
            } else if (state.autoBuyEnabled) {
                performStoke(now)
            }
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
        state = state.copy(autoHeatUnlocked = true, autoHeatEnabled = enabled)
        return state
    }

    fun setAutoBuyEnabled(enabled: Boolean): PetState {
        state = state.copy(autoBuyEnabled = enabled)
        return state
    }

    fun toggleStarItem(itemId: String): PetState {
        val next = if (itemId in state.starredItemIds) {
            state.starredItemIds - itemId
        } else {
            state.starredItemIds + itemId
        }
        state = state.copy(starredItemIds = next)
        return state
    }

    fun buyItem(itemId: String, quantity: Int): Boolean {
        if (quantity <= 0) return false
        val item = ShopCatalog.findById(itemId) ?: return false
        val totalCost = item.price * quantity
        if (state.broth < totalCost) return false
        val nextInv = state.inventory.toMutableMap()
        val newQty = (nextInv[itemId] ?: 0) + quantity
        nextInv[itemId] = newQty
        state = state.copy(
            broth = state.broth - totalCost,
            inventory = nextInv,
            charcoalCount = if (itemId == ShopCatalog.CHARCOAL_ID) newQty else state.charcoalCount,
        )
        return true
    }

    fun useItem(itemId: String, quantity: Int): Int {
        if (quantity <= 0) return 0
        val item = ShopCatalog.findById(itemId) ?: return 0
        val owned = state.itemCount(itemId)
        val count = quantity.coerceAtMost(owned)
        if (count <= 0) return 0

        val now = clock.nowMs()
        val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough)
        val nextInv = state.inventory.toMutableMap()
        val remaining = owned - count
        if (remaining > 0) nextInv[itemId] = remaining else nextInv.remove(itemId)

        state = state.copy(
            temperature = (state.temperature + item.tempDelta * count).coerceIn(0.0, maxTemp),
            mood = (state.mood + item.moodDelta * count).coerceIn(0, 100),
            inventory = nextInv,
            charcoalCount = if (itemId == ShopCatalog.CHARCOAL_ID) remaining else state.charcoalCount,
            lastInteractionMs = now,
            action = if (item.tempDelta > 0) PetAction.STOKE else PetAction.HAPPY,
            actionUntilMs = now + STOKE_DURATION_MS,
        )
        return count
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
            sessionEarnedBroth = state.sessionEarnedBroth + amount,
        )
        return state
    }

    fun recordInputActivity(count: Int): Boolean {
        if (count <= 0) return false
        val now = clock.nowMs()
        var nextCount = state.inputCounter + count
        var nextGifts = state.pendingGifts
        var nextGiftMs = state.lastGiftGeneratedMs
        var generated = false

        val cooldownReady = nextGiftMs < 0L || (now - nextGiftMs >= GiftRules.COOLDOWN_MS)
        if (nextCount >= GiftRules.INPUT_THRESHOLD &&
            nextGifts < GiftRules.activeCap &&
            cooldownReady
        ) {
            nextCount -= GiftRules.INPUT_THRESHOLD
            nextGifts += 1
            nextGiftMs = now
            generated = true
        }
        state = state.copy(
            inputCounter = nextCount,
            pendingGifts = nextGifts,
            lastGiftGeneratedMs = nextGiftMs,
        )
        return generated
    }

    fun openGift(seed: Int): GiftReward? {
        if (state.pendingGifts <= 0) return null
        val reward = GiftRules.rollReward(seed)
        val nextInv = state.inventory.toMutableMap()
        if (reward.itemId != null) {
            nextInv[reward.itemId] = (nextInv[reward.itemId] ?: 0) + 1
        }
        val nextSkins = if (reward.unlockedSkinId != null) {
            state.unlockedSkins + reward.unlockedSkinId
        } else {
            state.unlockedSkins
        }
        state = state.copy(
            pendingGifts = state.pendingGifts - 1,
            inventory = nextInv,
            charcoalCount = nextInv[ShopCatalog.CHARCOAL_ID] ?: state.charcoalCount,
            unlockedSkins = nextSkins,
            action = PetAction.OPEN,
            actionUntilMs = clock.nowMs() + STOKE_DURATION_MS,
        )
        if (reward.brothBonus > 0) {
            earnBroth(reward.brothBonus)
        }
        return reward
    }

    fun startExpedition(location: ExpeditionLocation, durationMinutes: Int): Boolean {
        tick()
        if (state.chilledThrough || state.activeExpedition != null) return false
        if (state.levelProgress.level < location.unlockLevel) return false
        if (state.temperature < location.minTemp) return false
        if (state.broth < location.costBroth) return false

        val now = clock.nowMs()
        state = state.copy(
            broth = state.broth - location.costBroth,
            presence = Presence.EXPEDITION,
            action = PetAction.ROLL,
            activeExpedition = ActiveExpedition(
                locationId = location.id,
                startedAtMs = now,
                durationMs = durationMinutes * 60_000L,
            ),
        )
        return true
    }

    fun checkExpeditionCompletion(rollFraction: Double = 0.5): ExpeditionSettlement? {
        val exp = state.activeExpedition ?: return null
        val now = clock.nowMs()
        if (now < exp.endsAtMs) return null

        tick()
        val loc = exp.location()
        val returnTemp = state.temperature
        val reward = ExpeditionRules.computeReward(loc, returnTemp, rollFraction)
        val failed = returnTemp < 15.0
        val nextFails = if (failed) state.failMarks + 1 else 0
        val enteredChilled = nextFails >= ExpeditionRules.MAX_FAIL_MARKS
        val nextCracks = if (enteredChilled) (state.cracks + 1).coerceAtMost(2) else state.cracks

        state = state.copy(
            presence = Presence.IN_POT,
            action = if (failed) PetAction.SAD else PetAction.HAPPY,
            actionUntilMs = now + STOKE_DURATION_MS,
            activeExpedition = null,
            failMarks = if (enteredChilled) ExpeditionRules.MAX_FAIL_MARKS else nextFails,
            chilledThrough = state.chilledThrough || enteredChilled,
            cracks = nextCracks,
        )
        earnBroth(reward)
        return ExpeditionSettlement(
            locationTitle = loc.title,
            returnTemperature = returnTemp,
            earnedBroth = reward,
            failedMarkAdded = failed,
            enteredChilledThrough = enteredChilled,
            recalledEarly = false,
        )
    }

    fun recallExpeditionEarly(): ExpeditionSettlement? {
        val exp = state.activeExpedition ?: return null
        tick()
        val now = clock.nowMs()
        val loc = exp.location()
        val progress = ((now - exp.startedAtMs).toDouble() / exp.durationMs.toDouble()).coerceIn(0.0, 1.0)
        val reward = (loc.minReward * progress * ExpeditionRules.RECALL_BROTH_RATIO).toInt().coerceAtLeast(1)

        state = state.copy(
            presence = Presence.IN_POT,
            action = PetAction.IDLE,
            activeExpedition = null,
        )
        earnBroth(reward)
        return ExpeditionSettlement(
            locationTitle = loc.title,
            returnTemperature = state.temperature,
            earnedBroth = reward,
            failedMarkAdded = false,
            enteredChilledThrough = false,
            recalledEarly = true,
        )
    }

    fun reviveWithBroth(): Boolean {
        if (!state.chilledThrough || state.broth < ExpeditionRules.REVIVE_BROTH_COST) return false
        state = state.copy(
            broth = state.broth - ExpeditionRules.REVIVE_BROTH_COST,
            chilledThrough = false,
            failMarks = 0,
            naturalReviveProgressMs = 0L,
            cracks = (state.cracks - 1).coerceAtLeast(0),
        )
        return true
    }
}
