package com.voc2048.neiloumei.core.state

import com.voc2048.neiloumei.core.clock.Clock
import com.voc2048.neiloumei.core.codex.AchievementAndCodexRules
import com.voc2048.neiloumei.core.codex.AchievementDef
import com.voc2048.neiloumei.core.dialogue.PetDialogueRules
import com.voc2048.neiloumei.core.dialogue.SpecialDateEvent
import com.voc2048.neiloumei.core.economy.GiftReward
import com.voc2048.neiloumei.core.economy.GiftRules
import com.voc2048.neiloumei.core.economy.LevelCurve
import com.voc2048.neiloumei.core.economy.OfflineAndPresenceRules
import com.voc2048.neiloumei.core.economy.OfflineSummary
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.economy.ShopCategory
import com.voc2048.neiloumei.core.economy.ShopRules
import com.voc2048.neiloumei.core.expedition.ActiveExpedition
import com.voc2048.neiloumei.core.expedition.ActivityRules
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.expedition.ExpeditionSettlement
import com.voc2048.neiloumei.core.mod.ModActivityDef
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.AccessorySlot
import com.voc2048.neiloumei.core.model.OfflineActivityResumeMode
import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.schedule.ScheduleActionKind
import com.voc2048.neiloumei.core.schedule.ScheduleEntry
import com.voc2048.neiloumei.core.schedule.ScheduleOverlapResolver
import com.voc2048.neiloumei.core.schedule.ScheduleTriggerResult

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
        if (state.isDead) {
            state = state.copy(lastTickMs = now, action = PetAction.SAD)
            return state
        }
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

        var nextMood = state.mood
        var nextTempAfterActivity = nextTemp
        var nextExp = state.activeExpedition
        var accruedBroth = 0
        if (!isOffline && nextExp != null && nextExp.isActivity && elapsed > 0L) {
            val act = nextExp.activity()
            val brothRatePerMin = when {
                act != null -> ActivityRules.brothPerMin(act, nextExp.multiplier)
                nextExp.customBrothPerMin != null -> nextExp.customBrothPerMin * nextExp.multiplier
                else -> 0.0
            }
            val heatRatePerMin = when {
                act != null -> ActivityRules.heatCostPerMin(act, nextExp.multiplier)
                nextExp.customHeatCostPerMin != null ->
                    nextExp.customHeatCostPerMin * ActivityRules.costFactor(nextExp.multiplier)
                else -> 0.0
            }
            if (act != null || nextExp.customTitle != null) {
                val mins = elapsed / 60_000.0
                val heatDrain = heatRatePerMin * mins + nextExp.heatRemainder
                nextTempAfterActivity = (nextTempAfterActivity - heatDrain).coerceIn(0.0, maxTemp)

                val brothGainTotal = brothRatePerMin * mins + nextExp.brothRemainder
                accruedBroth = brothGainTotal.toInt()
                val nextBrothRem = (brothGainTotal - accruedBroth).coerceAtLeast(0.0)

                // 掛機活動途中不扣減心情，滷汁每分鐘即時給予
                nextExp = nextExp.copy(
                    earnedBroth = nextExp.earnedBroth + accruedBroth,
                    brothRemainder = nextBrothRem,
                    heatRemainder = 0.0,
                    moodRemainder = 0.0,
                )
                if (nextAction !in TRANSIENT_ACTIONS) {
                    nextAction = act?.petAction ?: PetAction.SPECIAL
                }
            }
        }

        // 熱度低於 30 後會持續扣減心情，直至心情 -100 死亡（活動／出遊期間不扣心情）
        var nextMoodDrainRem = state.moodDrainRemainder
        if (!isOffline &&
            nextExp == null &&
            state.presence == Presence.IN_POT &&
            nextTempAfterActivity < OfflineAndPresenceRules.MOOD_HEAT_DRAIN_THRESHOLD &&
            elapsed > 0L
        ) {
            val ratePerMin = if (nextTempAfterActivity < 15.0) 1.0 else 0.5
            val drainTotal = ratePerMin * (elapsed / 60_000.0) + nextMoodDrainRem
            val wholeDrain = drainTotal.toInt()
            nextMood = (nextMood - wholeDrain).coerceIn(
                OfflineAndPresenceRules.MOOD_MIN,
                OfflineAndPresenceRules.MOOD_MAX,
            )
            nextMoodDrainRem = (drainTotal - wholeDrain).coerceAtLeast(0.0)
        }

        val diedNow = nextMood <= OfflineAndPresenceRules.MOOD_MIN
        if (diedNow) {
            nextAction = PetAction.SAD
            nextExp = null
        } else if (nextMood < 0 && nextAction !in TRANSIENT_ACTIONS && nextExp?.isActivity != true) {
            nextAction = PetAction.SAD
        } else if (nextAction == PetAction.IDLE &&
            state.presence == Presence.IN_POT &&
            nextExp == null &&
            now - state.lastInteractionMs >= SLEEP_IDLE_MS
        ) {
            nextAction = PetAction.SLEEP
        }

        var nextReviveMs = state.naturalReviveProgressMs
        var nextChilled = state.chilledThrough
        var nextFailMarks = state.failMarks
        var nextCracks = state.cracks
        if (!isOffline && !diedNow && nextChilled && nextTempAfterActivity >= ExpeditionRules.NATURAL_REVIVE_TEMP) {
            nextReviveMs += elapsed
            if (nextReviveMs >= ExpeditionRules.NATURAL_REVIVE_DURATION_MS) {
                nextChilled = false
                nextFailMarks = 0
                nextCracks = (nextCracks - 1).coerceAtLeast(0)
                nextReviveMs = 0L
            }
        }

        state = state.copy(
            temperature = nextTempAfterActivity,
            mood = nextMood,
            moodDrainRemainder = nextMoodDrainRem,
            isDead = state.isDead || diedNow,
            presence = if (diedNow) Presence.IN_POT else state.presence,
            action = nextAction,
            activeSessionMs = if (!isOffline) state.activeSessionMs + elapsed else state.activeSessionMs,
            activeExpedition = nextExp,
            chilledThrough = nextChilled,
            failMarks = nextFailMarks,
            cracks = nextCracks,
            naturalReviveProgressMs = nextReviveMs,
            lastTickMs = now,
        )
        if (accruedBroth > 0) {
            earnBroth(accruedBroth)
        }

        // 熱度 < 40 時自動加熱／優先購買浪費最少且最實惠的燃料
        if (!isOffline && !state.isDead &&
            state.autoHeatEnabled &&
            state.temperature < OfflineAndPresenceRules.AUTO_HEAT_TRIGGER_TEMP
        ) {
            val deficit = (maxTemp - state.temperature).coerceAtLeast(1.0)
            val bestOwnedHeat = ShopCatalog.items
                .filter { it.tempDelta > 0 && state.itemCount(it.id) > 0 }
                .minByOrNull { (it.tempDelta - deficit).coerceAtLeast(0.0) * 100.0 + it.price }
            if (bestOwnedHeat != null) {
                useItem(bestOwnedHeat.id, 1)
            } else if (state.autoBuyNecessitiesEnabled) {
                val bestBuyHeat = ShopCatalog.items
                    .filter { it.tempDelta > 0 && state.broth >= it.price }
                    .maxByOrNull { item ->
                        val effectiveGain = item.tempDelta.coerceAtMost(deficit)
                        val waste = (item.tempDelta - deficit).coerceAtLeast(0.0)
                        (effectiveGain / item.price.toDouble()) - (waste * 0.02)
                    }
                if (bestBuyHeat != null && buyItem(bestBuyHeat.id, 1)) {
                    useItem(bestBuyHeat.id, 1)
                } else {
                    performStoke(now)
                }
            }
        }

        // 心情 < 0 需禮物，<= -80 需吃藥（補品）
        if (!isOffline && !state.isDead && state.mood < OfflineAndPresenceRules.AUTO_MOOD_TRIGGER) {
            val needMedicine = state.mood <= OfflineAndPresenceRules.MOOD_NEED_MEDICINE_THRESHOLD
            if (state.autoHeatEnabled) {
                val ownedItem = if (needMedicine) {
                    ShopCatalog.items.firstOrNull { it.category == ShopCategory.TONIC && state.itemCount(it.id) > 0 }
                        ?: ShopCatalog.items.firstOrNull { it.moodDelta > 0 && state.itemCount(it.id) > 0 }
                } else {
                    ShopCatalog.items.firstOrNull { it.moodDelta > 0 && state.itemCount(it.id) > 0 }
                }
                if (ownedItem != null) {
                    useItem(ownedItem.id, 1)
                }
            }
            if (state.mood < OfflineAndPresenceRules.AUTO_MOOD_TRIGGER && state.autoBuyGiftEnabled) {
                val targetCat = if (needMedicine) ShopCategory.TONIC else ShopCategory.GIFT
                val affordable = ShopCatalog.items
                    .filter { it.category == targetCat && state.broth >= it.price }
                    .maxByOrNull { it.moodDelta }
                    ?: ShopCatalog.items
                        .filter { it.moodDelta > 0 && state.broth >= it.price }
                        .maxByOrNull { it.moodDelta.toDouble() / it.price.toDouble() }
                if (affordable != null && buyItem(affordable.id, 1)) {
                    useItem(affordable.id, 1)
                }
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
        val prevSavedAt = state.lastTickMs
        val elapsed = (now - prevSavedAt).coerceAtLeast(0L)
        tick(isOffline = true)

        var refundNote = ""
        var hasInterrupted = false
        var interruptedTitle: String? = null
        var interruptedEarned = 0

        val interrupted = state.activeExpedition
        if (interrupted != null) {
            if (!interrupted.isActivity && now >= interrupted.endsAtMs) {
                val settled = checkExpeditionCompletion()
                if (settled != null) {
                    refundNote = "（上次出遊「${settled.locationTitle}」已完成，獲得 +${settled.earnedBroth} 滷汁）"
                }
            } else {
                when (state.offlineActivityResumeMode) {
                    OfflineActivityResumeMode.AUTO_RESUME -> {
                        resumeInterruptedActivity(referenceSavedAtMs = prevSavedAt)
                        refundNote = "（已自動接續「${interrupted.displayTitle()}」先前進度）"
                    }
                    OfflineActivityResumeMode.ASK -> {
                        // 暫存中斷進度，等待使用者在歡迎回來彈窗選擇是否繼續
                        val prevElapsed = (prevSavedAt - interrupted.startedAtMs).coerceAtLeast(0L)
                        state = state.copy(
                            activeExpedition = interrupted.copy(startedAtMs = now - prevElapsed),
                            presence = Presence.IN_POT,
                            action = PetAction.IDLE,
                        )
                        hasInterrupted = true
                        interruptedTitle = interrupted.displayTitle()
                        interruptedEarned = interrupted.earnedBroth
                    }
                    OfflineActivityResumeMode.AUTO_SETTLE -> {
                        settleInterruptedActivity()
                        refundNote = if (interrupted.isActivity) {
                            "（上次「${interrupted.displayTitle()}」中斷，已結算已得滷汁 +${interrupted.earnedBroth}）"
                        } else {
                            "（上次出遊「${interrupted.displayTitle()}」中斷，已退回費用 ${interrupted.location().costBroth} 滷汁）"
                        }
                    }
                }
            }
        }

        val earned = OfflineAndPresenceRules.calculateOfflineBroth(elapsed, state.levelProgress.level)
        if (earned > 0) {
            earnBroth(earned)
        }
        // 在產生歡迎回來摘要前先執行一次自動加熱，確保顯示的目前熱度與主畫面一致
        autoHeatIfNeeded(now)

        if (elapsed < OfflineAndPresenceRules.MIN_OFFLINE_CARD_MS && refundNote.isEmpty() && !hasInterrupted) {
            return null
        }
        return OfflineSummary(
            elapsedMs = elapsed,
            earnedBroth = earned,
            currentTemperature = state.temperature,
            message = OfflineAndPresenceRules.offlineMessage(elapsed, state.temperature) + refundNote,
            hasInterruptedActivity = hasInterrupted,
            interruptedTitle = interruptedTitle,
            interruptedEarnedBroth = interruptedEarned,
        )
    }

    fun resumeInterruptedActivity(referenceSavedAtMs: Long = clock.nowMs()): PetState {
        val exp = state.activeExpedition ?: return state
        val now = clock.nowMs()
        val prevElapsed = (referenceSavedAtMs - exp.startedAtMs).coerceIn(0L, exp.durationMs)
        val resumed = exp.copy(startedAtMs = now - prevElapsed)
        state = state.copy(
            activeExpedition = resumed,
            presence = if (resumed.isActivity) Presence.IN_POT else Presence.EXPEDITION,
            action = if (resumed.isActivity) (resumed.activity()?.petAction ?: PetAction.SPECIAL) else PetAction.IDLE,
            lastTickMs = now,
        )
        return state
    }

    fun settleInterruptedActivity(): PetState {
        val exp = state.activeExpedition ?: return state
        val refund = if (exp.isActivity) 0 else exp.location().costBroth
        state = state.copy(
            broth = state.broth + refund,
            presence = Presence.IN_POT,
            action = PetAction.IDLE,
            activeExpedition = null,
        )
        return state
    }

    private fun autoHeatIfNeeded(now: Long) {
        val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough)
        if (state.isDead || !state.autoHeatEnabled || state.temperature >= OfflineAndPresenceRules.AUTO_HEAT_TRIGGER_TEMP) {
            return
        }
        val deficit = (maxTemp - state.temperature).coerceAtLeast(1.0)
        val bestOwnedHeat = ShopCatalog.items
            .filter { it.tempDelta > 0 && state.itemCount(it.id) > 0 }
            .minByOrNull { (it.tempDelta - deficit).coerceAtLeast(0.0) * 100.0 + it.price }
        if (bestOwnedHeat != null) {
            useItem(bestOwnedHeat.id, 1)
        } else if (state.autoBuyNecessitiesEnabled) {
            val bestBuyHeat = ShopCatalog.items
                .filter { it.tempDelta > 0 && state.broth >= it.price }
                .maxByOrNull { item ->
                    val effectiveGain = item.tempDelta.coerceAtMost(deficit)
                    val waste = (item.tempDelta - deficit).coerceAtLeast(0.0)
                    (effectiveGain / item.price.toDouble()) - (waste * 0.02)
                }
            if (bestBuyHeat != null && buyItem(bestBuyHeat.id, 1)) {
                useItem(bestBuyHeat.id, 1)
            } else {
                performStoke(now)
            }
        }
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

    fun equipAccessory(slot: AccessorySlot, itemId: String?): PetState {
        if (itemId != null && itemId !in state.unlockedAccessories && state.itemCount(itemId) <= 0) {
            return state
        }
        state = when (slot) {
            AccessorySlot.HAT -> state.copy(equippedHatId = itemId)
            AccessorySlot.GLASSES -> state.copy(equippedGlassesId = itemId)
            AccessorySlot.NECK -> state.copy(equippedNeckId = itemId)
        }
        return state
    }

    fun selectCharacterSkin(characterId: String): PetState {
        val modAvailable = ModRegistry.activeCustomSkins(state.disabledModIds).any { it.id == characterId }
        if (characterId in state.unlockedSkins || modAvailable) {
            state = state.copy(characterId = characterId)
        }
        return state
    }

    fun setModEnabled(modId: String, enabled: Boolean): PetState {
        if (modId == ModRegistry.BUILTIN_MOD_ID) return state
        val next = if (enabled) state.disabledModIds - modId else state.disabledModIds + modId
        state = state.copy(disabledModIds = next)
        return state
    }

    fun selectContainer(containerId: String): PetState {
        if (containerId in state.unlockedContainers) {
            state = state.copy(containerId = containerId)
        }
        return state
    }

    fun setSoundMuted(muted: Boolean): PetState {
        state = state.copy(soundMuted = muted)
        return state
    }

    fun setAutoHeatEnabled(enabled: Boolean): PetState {
        state = state.copy(autoHeatUnlocked = true, autoHeatEnabled = enabled)
        return state
    }

    fun setAutoBuyEnabled(enabled: Boolean): PetState = setAutoBuyNecessitiesEnabled(enabled)

    fun setAutoBuyNecessitiesEnabled(enabled: Boolean): PetState {
        state = state.copy(autoBuyNecessitiesEnabled = enabled)
        return state
    }

    fun setAutoBuyGiftEnabled(enabled: Boolean): PetState {
        state = state.copy(autoBuyGiftEnabled = enabled)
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
        val item = ShopCatalog.findById(itemId)
            ?: ModRegistry.findCustomItem(itemId, state.disabledModIds)
            ?: return false
        val totalCost = item.price * quantity
        if (state.broth < totalCost) return false
        val nextInv = state.inventory.toMutableMap()
        val newQty = (nextInv[itemId] ?: 0) + quantity
        nextInv[itemId] = newQty
        val nextUnlockedAcc = if (item.accessorySlot != null) {
            state.unlockedAccessories + itemId
        } else {
            state.unlockedAccessories
        }
        state = state.copy(
            broth = state.broth - totalCost,
            inventory = nextInv,
            unlockedAccessories = nextUnlockedAcc,
            discoveredItemIds = state.discoveredItemIds + itemId,
            charcoalCount = if (itemId == ShopCatalog.CHARCOAL_ID) newQty else state.charcoalCount,
        )
        checkAndUnlockAchievements()
        return true
    }

    fun useItem(itemId: String, quantity: Int): Int {
        if (quantity <= 0) return 0
        val item = ShopCatalog.findById(itemId)
            ?: ModRegistry.findCustomItem(itemId, state.disabledModIds)
            ?: return 0
        if (item.accessorySlot != null) {
            val owned = state.itemCount(itemId) > 0 || itemId in state.unlockedAccessories
            if (!owned) return 0
            equipAccessory(item.accessorySlot, itemId)
            return 1
        }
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
            mood = (state.mood + item.moodDelta * count).coerceIn(
                OfflineAndPresenceRules.MOOD_MIN,
                OfflineAndPresenceRules.MOOD_MAX,
            ),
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

    fun recordKeystrokes(count: Int): Int {
        if (count <= 0) return 0
        val totalRem = state.keystrokeBrothRemainder + count
        val gained = totalRem / OfflineAndPresenceRules.KEYSTROKES_PER_BROTH
        val nextRem = totalRem % OfflineAndPresenceRules.KEYSTROKES_PER_BROTH
        state = state.copy(
            totalKeystrokes = state.totalKeystrokes + count.toLong(),
            keystrokeBrothRemainder = nextRem,
            broth = state.broth + gained,
            totalEarnedBroth = state.totalEarnedBroth + gained,
        )
        return gained
    }

    fun recordInputActivity(count: Int): Boolean {
        if (count <= 0) return false
        val now = clock.nowMs()
        var nextCount = state.inputCounter + count
        var nextGifts = state.pendingGifts
        var nextGiftMs = state.lastGiftGeneratedMs
        var generated = false

        // 滿 5 個獎勵格後才開始計算 30 分鐘冷卻時間
        val cooldownActive = nextGiftMs >= 0L && (now - nextGiftMs < GiftRules.COOLDOWN_MS)
        if (nextGiftMs >= 0L && !cooldownActive) {
            nextGiftMs = -1L
        }
        if (nextCount >= GiftRules.INPUT_THRESHOLD &&
            nextGifts < GiftRules.activeCap &&
            !cooldownActive
        ) {
            nextCount -= GiftRules.INPUT_THRESHOLD
            nextGifts += 1
            if (nextGifts >= GiftRules.activeCap) {
                nextGiftMs = now
            }
            generated = true
        }
        state = state.copy(
            inputCounter = nextCount,
            totalInteractions = state.totalInteractions + count.toLong(),
            pendingGifts = nextGifts,
            lastGiftGeneratedMs = nextGiftMs,
        )
        return generated
    }

    fun openGift(seed: Int): GiftReward? {
        if (state.pendingGifts <= 0) return null
        val reward = GiftRules.rollReward(seed)
        val nextInv = state.inventory.toMutableMap()
        var nextAccessories = state.unlockedAccessories
        if (reward.itemId != null) {
            val shopItem = ShopCatalog.findById(reward.itemId)
            if (shopItem?.accessorySlot != null) {
                nextAccessories = nextAccessories + reward.itemId
            } else {
                nextInv[reward.itemId] = (nextInv[reward.itemId] ?: 0) + 1
            }
        }
        val nextContainers = if (reward.unlockedContainerId != null) {
            state.unlockedContainers + reward.unlockedContainerId
        } else {
            state.unlockedContainers
        }
        state = state.copy(
            pendingGifts = state.pendingGifts - 1,
            inventory = nextInv,
            charcoalCount = nextInv[ShopCatalog.CHARCOAL_ID] ?: state.charcoalCount,
            unlockedAccessories = nextAccessories,
            unlockedContainers = nextContainers,
            discoveredItemIds = if (reward.itemId != null) state.discoveredItemIds + reward.itemId else state.discoveredItemIds,
            action = PetAction.OPEN,
            actionUntilMs = clock.nowMs() + STOKE_DURATION_MS,
        )
        if (reward.brothBonus > 0) {
            earnBroth(reward.brothBonus)
        }
        checkAndUnlockAchievements()
        return reward
    }

    fun startActivity(activity: ActivityType, durationMinutes: Int, multiplier: Int): Boolean {
        tick()
        if (state.isDead || state.chilledThrough || state.activeExpedition != null) return false
        val maxMul = ActivityRules.maxMultiplier(state.levelProgress.level)
        val clampedMul = multiplier.coerceIn(1, maxMul)
        val durationMs = if (activity.isEndless) 0L else durationMinutes.coerceAtLeast(1) * 60_000L
        val now = clock.nowMs()
        state = state.copy(
            presence = Presence.IN_POT,
            action = activity.petAction,
            activeExpedition = ActiveExpedition(
                locationId = ExpeditionLocation.STOVE_EDGE.id,
                startedAtMs = now,
                durationMs = durationMs,
                activityId = activity.id,
                multiplier = clampedMul,
            ),
        )
        return true
    }

    fun startCustomActivity(modActivity: ModActivityDef, durationMinutes: Int, multiplier: Int): Boolean {
        tick()
        if (state.isDead || state.chilledThrough || state.activeExpedition != null) return false
        val maxMul = ActivityRules.maxMultiplier(state.levelProgress.level)
        val clampedMul = multiplier.coerceIn(1, maxMul)
        val durationMs = if (modActivity.isEndless) 0L else durationMinutes.coerceAtLeast(1) * 60_000L
        val now = clock.nowMs()
        state = state.copy(
            presence = Presence.IN_POT,
            action = PetAction.SPECIAL,
            activeExpedition = ActiveExpedition(
                locationId = ExpeditionLocation.STOVE_EDGE.id,
                startedAtMs = now,
                durationMs = durationMs,
                activityId = modActivity.id,
                multiplier = clampedMul,
                customTitle = modActivity.title,
                customBrothPerMin = modActivity.brothPerMin,
                customHeatCostPerMin = modActivity.baseHeatCostPerMin,
                customEndless = modActivity.isEndless,
            ),
        )
        return true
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
        if (exp.isEndless) return null
        val now = clock.nowMs()
        if (now < exp.endsAtMs) return null

        tick()
        if (exp.isActivity) {
            val settled = state.activeExpedition ?: exp
            state = state.copy(
                presence = Presence.IN_POT,
                action = PetAction.HAPPY,
                actionUntilMs = now + STOKE_DURATION_MS,
                activeExpedition = null,
            )
            return ExpeditionSettlement(
                locationTitle = settled.displayTitle(),
                returnTemperature = state.temperature,
                earnedBroth = settled.earnedBroth,
                failedMarkAdded = false,
                enteredChilledThrough = false,
                recalledEarly = false,
            )
        }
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
            discoveredLocationIds = state.discoveredLocationIds + loc.id,
            completedExpeditionsCount = state.completedExpeditionsCount + 1,
        )
        earnBroth(reward)
        checkAndUnlockAchievements()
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
        val settled = state.activeExpedition ?: exp
        if (settled.isActivity) {
            state = state.copy(
                presence = Presence.IN_POT,
                action = PetAction.IDLE,
                activeExpedition = null,
            )
            return ExpeditionSettlement(
                locationTitle = settled.displayTitle(),
                returnTemperature = state.temperature,
                earnedBroth = settled.earnedBroth,
                failedMarkAdded = false,
                enteredChilledThrough = false,
                recalledEarly = true,
            )
        }
        val now = clock.nowMs()
        val loc = settled.location()
        val progress = ((now - settled.startedAtMs).toDouble() / settled.durationMs.toDouble()).coerceIn(0.0, 1.0)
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
        if (state.isDead) {
            val curLevel = state.levelProgress.level
            val nextTotalBroth = if (curLevel > 1) {
                LevelCurve.thresholdForLevel(curLevel - 1)
            } else {
                state.totalEarnedBroth
            }
            state = state.copy(
                totalEarnedBroth = nextTotalBroth,
                chilledThrough = false,
                isDead = false,
                mood = 50,
                temperature = state.temperature.coerceAtLeast(60.0),
                failMarks = 0,
                moodDrainRemainder = 0.0,
                naturalReviveProgressMs = 0L,
                cracks = (state.cracks - 1).coerceAtLeast(0),
                action = PetAction.HAPPY,
            )
            return true
        }
        if (!state.chilledThrough || state.broth < ExpeditionRules.REVIVE_BROTH_COST) return false
        state = state.copy(
            broth = state.broth - ExpeditionRules.REVIVE_BROTH_COST,
            chilledThrough = false,
            failMarks = 0,
            moodDrainRemainder = 0.0,
            naturalReviveProgressMs = 0L,
            cracks = (state.cracks - 1).coerceAtLeast(0),
            action = PetAction.HAPPY,
        )
        return true
    }

    /** 還原備份存檔狀態，並重置 Tick 時間避免立即觸發離線衰減。 */
    fun restoreState(newState: PetState): PetState {
        val now = clock.nowMs()
        state = newState.copy(
            lastTickMs = now,
            sessionEarnedBroth = 0,
        )
        return state
    }

    fun setFpsCap(fps: Int): PetState {
        state = state.copy(fpsCap = fps.coerceIn(10, 120))
        return state
    }

    fun setPetScale(scale: Float): PetState {
        state = state.copy(petScale = scale.coerceIn(0.5f, 2.0f))
        return state
    }

    fun setAlwaysOnTop(enabled: Boolean): PetState {
        state = state.copy(alwaysOnTop = enabled)
        return state
    }

    fun setAlwaysOnTopInFullscreen(enabled: Boolean): PetState {
        state = state.copy(alwaysOnTopInFullscreen = enabled)
        return state
    }

    fun setHoverOpacity(opacity: Float): PetState {
        state = state.copy(hoverOpacity = opacity.coerceIn(0.2f, 1.0f))
        return state
    }

    fun setGameModeEnabled(enabled: Boolean): PetState {
        state = state.copy(gameModeEnabled = enabled)
        return state
    }

    fun setAutoGameModeOnFullscreen(enabled: Boolean): PetState {
        state = state.copy(autoGameModeOnFullscreen = enabled)
        return state
    }

    fun setWeekStartsOnSunday(startsOnSunday: Boolean): PetState {
        state = state.copy(weekStartsOnSunday = startsOnSunday)
        return state
    }

    fun setHoverFadeSeconds(seconds: Float): PetState {
        state = state.copy(hoverFadeSeconds = seconds.coerceIn(0.0f, 2.0f))
        return state
    }

    fun setAutoBackupIntervalMinutes(minutes: Int): PetState {
        state = state.copy(autoBackupIntervalMinutes = minutes.coerceIn(0, 60))
        return state
    }

    fun setMaxBackupCount(count: Int): PetState {
        state = state.copy(maxBackupCount = count.coerceIn(1, 1000))
        return state
    }

    fun setLanguageCode(code: String): PetState {
        state = state.copy(languageCode = code.trim())
        return state
    }

    fun setOfflineActivityResumeMode(mode: OfflineActivityResumeMode): PetState {
        state = state.copy(offlineActivityResumeMode = mode)
        return state
    }

    fun setOwnerProfile(name: String, birthday: String): PetState {
        val cleanName = name.trim().ifEmpty { state.ownerName }
        state = state.copy(ownerName = cleanName, ownerBirthday = birthday.trim())
        return state
    }

    fun setVolumes(master: Float, pet: Float, ui: Float): PetState {
        state = state.copy(
            masterVolume = master.coerceIn(0f, 1f),
            petSoundVolume = pet.coerceIn(0f, 1f),
            uiSoundVolume = ui.coerceIn(0f, 1f),
        )
        return state
    }

    fun checkAndUnlockAchievements(): List<AchievementDef> {
        val newly = AchievementAndCodexRules.newlyUnlocked(state)
        if (newly.isEmpty()) return emptyList()
        val bonusBroth = newly.sumOf { it.rewardBroth }
        state = state.copy(
            unlockedAchievements = state.unlockedAchievements + newly.map { it.id },
        )
        if (bonusBroth > 0) {
            earnBroth(bonusBroth)
        }
        return newly
    }

    fun setSpeechBubbleEnabled(enabled: Boolean): PetState {
        state = state.copy(speechBubbleEnabled = enabled)
        return state
    }

    fun setControllerInputEnabled(enabled: Boolean): PetState {
        state = state.copy(controllerInputEnabled = enabled)
        return state
    }

    fun setHoverMenuCategories(categories: List<String>): PetState {
        state = state.copy(hoverMenuCategories = categories.distinct())
        return state
    }

    fun setReceiveBetaUpdates(enabled: Boolean): PetState {
        state = state.copy(receiveBetaUpdates = enabled)
        return state
    }

    fun checkSpecialDateEvent(year: Int, month: Int, day: Int): SpecialDateEvent {
        val isBirthdayToday = PetDialogueRules.isOwnerBirthday(state.ownerBirthday, month, day)
        val holiday = PetDialogueRules.matchHoliday(year, month, day)
        var grantedBroth = 0
        var grantedGift = false
        var nextBirthdayYear = state.lastBirthdayGiftYear
        var nextHolidayKey = state.lastHolidayGiftKey
        var nextPendingGifts = state.pendingGifts

        if (isBirthdayToday && state.lastBirthdayGiftYear != year) {
            nextBirthdayYear = year
            grantedBroth += 100
            nextPendingGifts += 1
            grantedGift = true
        }
        if (holiday != null) {
            val hKey = "$year-${holiday.id}"
            if (state.lastHolidayGiftKey != hKey) {
                nextHolidayKey = hKey
                grantedBroth += holiday.brothBonus
            }
        }
        if (grantedBroth > 0 || grantedGift || nextBirthdayYear != state.lastBirthdayGiftYear || nextHolidayKey != state.lastHolidayGiftKey) {
            state = state.copy(
                pendingGifts = nextPendingGifts,
                lastBirthdayGiftYear = nextBirthdayYear,
                lastHolidayGiftKey = nextHolidayKey,
            )
            if (grantedBroth > 0) {
                earnBroth(grantedBroth)
            }
        }
        return SpecialDateEvent(
            isBirthday = isBirthdayToday,
            holiday = holiday,
            grantedBroth = grantedBroth,
            grantedGiftBox = grantedGift,
        )
    }

    fun setTheme(
        themeId: String,
        customPrimaryHex: Long = state.customThemePrimaryHex,
        customSecondaryHex: Long = state.customThemeSecondaryHex,
        customBackgroundHex: Long = state.customThemeBackgroundHex,
        customCardHex: Long = state.customThemeCardHex,
    ): PetState {
        state = state.copy(
            themeId = themeId,
            customThemePrimaryHex = customPrimaryHex,
            customThemeSecondaryHex = customSecondaryHex,
            customThemeBackgroundHex = customBackgroundHex,
            customThemeCardHex = customCardHex,
        )
        return state
    }

    private fun ensureScheduleRequirements(requiredMinTemp: Double) {
        if (state.temperature < requiredMinTemp && (state.autoHeatEnabled || state.autoBuyNecessitiesEnabled)) {
            var guard = 0
            while (state.temperature < requiredMinTemp && guard < 5) {
                guard++
                val deficit = (requiredMinTemp - state.temperature).coerceAtLeast(1.0)
                val ownedFuel = ShopCatalog.items
                    .filter { it.tempDelta > 0 && state.itemCount(it.id) > 0 }
                    .minByOrNull { (it.tempDelta - deficit).coerceAtLeast(0.0) * 100.0 + it.price }
                if (ownedFuel != null) {
                    useItem(ownedFuel.id, 1)
                } else if (state.autoBuyNecessitiesEnabled) {
                    val buyFuel = ShopCatalog.items
                        .filter { it.tempDelta > 0 && state.broth >= it.price }
                        .maxByOrNull { it.tempDelta.coerceAtMost(deficit) / it.price.toDouble() }
                    if (buyFuel != null && buyItem(buyFuel.id, 1)) {
                        useItem(buyFuel.id, 1)
                    } else {
                        break
                    }
                } else {
                    break
                }
            }
        }
        if (state.mood < 0 && state.autoBuyGiftEnabled) {
            val moodItem = ShopCatalog.items
                .filter { it.moodDelta > 0 && state.broth >= it.price }
                .maxByOrNull { it.moodDelta.toDouble() / it.price.toDouble() }
            if (moodItem != null && buyItem(moodItem.id, 1)) {
                useItem(moodItem.id, 1)
            }
        }
    }

    fun addUptimeSeconds(seconds: Long): PetState {
        if (seconds <= 0L) return state
        state = state.copy(totalUptimeSeconds = state.totalUptimeSeconds + seconds)
        return state
    }

    fun upsertScheduleEntry(entry: ScheduleEntry): PetState {
        val next = ScheduleOverlapResolver.applyWithOverlapTrim(state.scheduleEntries, entry)
        state = state.copy(scheduleEntries = next)
        return state
    }

    fun replaceScheduleEntries(entries: List<ScheduleEntry>): PetState {
        state = state.copy(
            scheduleEntries = entries.sortedWith(compareBy({ it.dayOfWeek }, { it.hour }, { it.minute }, { it.id })),
        )
        return state
    }

    fun removeScheduleEntry(id: String): PetState {
        state = state.copy(scheduleEntries = state.scheduleEntries.filterNot { it.id == id })
        return state
    }

    fun toggleScheduleEntry(id: String, enabled: Boolean): PetState {
        state = state.copy(
            scheduleEntries = state.scheduleEntries.map { if (it.id == id) it.copy(enabled = enabled) else it },
        )
        return state
    }

    /**
     * 依目前本機時刻與星期 (1=週一..7=週日) 檢查並觸發當日尚未執行的排程（觸發視窗為預定時間後 5 分鐘內）。
     */
    fun checkAndRunScheduledTasks(
        currentHour: Int,
        currentMinute: Int,
        epochDay: Long,
        dayOfWeek: Int = 0,
    ): ScheduleTriggerResult? {
        if (!ModRegistry.isScheduleEnabled(state.disabledModIds) || state.isDead || state.chilledThrough) return null
        val nowMins = currentHour * 60 + currentMinute
        val due = state.scheduleEntries.firstOrNull { entry ->
            val dayMatches = entry.dayOfWeek == 0 || dayOfWeek == 0 || entry.dayOfWeek == dayOfWeek
            if (!entry.enabled || !dayMatches || entry.lastTriggeredDay == epochDay) return@firstOrNull false
            val schedMins = entry.hour * 60 + entry.minute
            val diff = nowMins - schedMins
            diff in 0..5
        } ?: return null

        // 標記今日已觸發，避免同分鐘重複觸發
        state = state.copy(
            scheduleEntries = state.scheduleEntries.map {
                if (it.id == due.id) it.copy(lastTriggeredDay = epochDay) else it
            },
        )

        if (state.activeExpedition != null) {
            if (!due.overrideActive) {
                return ScheduleTriggerResult(due, executed = false, reason = "已有進行中活動，已略過")
            }
            recallExpeditionEarly()
        }

        val started = when (due.actionKind) {
            ScheduleActionKind.ACTIVITY -> {
                ensureScheduleRequirements(40.0)
                val act = ActivityType.entries.firstOrNull { it.name == due.targetId }
                if (act != null) {
                    startActivity(act, due.durationMinutes, due.multiplier)
                } else {
                    val custom = ModRegistry.activeCustomActivities(state.disabledModIds)
                        .firstOrNull { it.id == due.targetId }
                    if (custom != null) startCustomActivity(custom, due.durationMinutes, due.multiplier) else false
                }
            }

            ScheduleActionKind.EXPEDITION -> {
                val loc = ExpeditionLocation.entries.firstOrNull { it.name == due.targetId }
                if (loc != null) {
                    ensureScheduleRequirements(loc.minTemp)
                    startExpedition(loc, due.durationMinutes)
                } else {
                    false
                }
            }
        }
        return ScheduleTriggerResult(
            entry = due,
            executed = started,
            reason = if (started) "已按日程開始" else "條件不足無法開始",
        )
    }

    /**
     * 改動日程表後，若目前無進行中的活動，立即檢查當前時刻是否正處於某個已啟用排程時段內並開始執行。
     */
    fun checkAndRunActiveSlotNow(
        currentHour: Int,
        currentMinute: Int,
        epochDay: Long,
        dayOfWeek: Int = 0,
    ): ScheduleTriggerResult? {
        if (!ModRegistry.isScheduleEnabled(state.disabledModIds) || state.isDead || state.chilledThrough || state.activeExpedition != null) return null
        val nowMins = currentHour * 60 + currentMinute
        val activeEntry = state.scheduleEntries.firstOrNull { entry ->
            val dayMatches = entry.dayOfWeek == 0 || dayOfWeek == 0 || entry.dayOfWeek == dayOfWeek
            entry.enabled && dayMatches && nowMins in entry.startMinutes until entry.endMinutes
        } ?: return null

        val remainingMins = (activeEntry.endMinutes - nowMins).coerceAtLeast(15)
        state = state.copy(
            scheduleEntries = state.scheduleEntries.map {
                if (it.id == activeEntry.id) it.copy(lastTriggeredDay = epochDay) else it
            },
        )

        val started = when (activeEntry.actionKind) {
            ScheduleActionKind.ACTIVITY -> {
                ensureScheduleRequirements(40.0)
                val act = ActivityType.entries.firstOrNull { it.name == activeEntry.targetId }
                if (act != null) {
                    startActivity(act, remainingMins, activeEntry.multiplier)
                } else {
                    val custom = ModRegistry.activeCustomActivities(state.disabledModIds)
                        .firstOrNull { it.id == activeEntry.targetId }
                    if (custom != null) startCustomActivity(custom, remainingMins, activeEntry.multiplier) else false
                }
            }

            ScheduleActionKind.EXPEDITION -> {
                val loc = ExpeditionLocation.entries.firstOrNull { it.name == activeEntry.targetId }
                if (loc != null) {
                    ensureScheduleRequirements(loc.minTemp)
                    startExpedition(loc, remainingMins)
                } else {
                    false
                }
            }
        }
        return ScheduleTriggerResult(
            entry = activeEntry,
            executed = started,
            reason = if (started) "已立即開始當前時段日程" else "條件不足無法開始",
        )
    }
}
