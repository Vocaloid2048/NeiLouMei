package com.voc2048.neiloumei.core

import com.voc2048.neiloumei.core.economy.GiftRules
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.state.PetStateMachine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GiftAndExpeditionTest {

    @Test
    fun inputCounterGrantsGiftWithThirtyMinuteCooldownAndCap() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(clock)

        assertFalse(machine.recordInputActivity(999))
        assertTrue(machine.recordInputActivity(1))
        assertEquals(1, machine.state.pendingGifts)

        // 冷卻 30 分鐘內不可再產出第二份禮物
        clock.advanceMs(10 * 60_000L)
        assertFalse(machine.recordInputActivity(1000))
        assertEquals(1, machine.state.pendingGifts)

        // 過了 30 分鐘可產出
        clock.advanceMs(25 * 60_000L)
        assertTrue(machine.recordInputActivity(1000))
        assertEquals(2, machine.state.pendingGifts)

        val reward = machine.openGift(seed = 2)
        assertNotNull(reward)
        assertEquals(1, machine.state.pendingGifts)
    }

    @Test
    fun expeditionLifecycleSettlementAndRecall() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 85.0, broth = 100, totalEarnedBroth = 100, lastTickMs = 0L),
        )

        assertTrue(machine.startExpedition(ExpeditionLocation.STOVE_EDGE, 60))
        assertEquals(Presence.EXPEDITION, machine.state.presence)
        assertEquals(90, machine.state.broth)

        // 60 分鐘後返程溫度 85 - 12 = 73 (>=70, 1.0 倍率)
        clock.advanceMs(60 * 60_000L)
        val settlement = machine.checkExpeditionCompletion(rollFraction = 0.5)
        assertNotNull(settlement)
        assertEquals(Presence.IN_POT, machine.state.presence)
        assertFalse(settlement.failedMarkAdded)
        assertEquals(23, settlement.earnedBroth)

        // 提前召回測試
        assertTrue(machine.startExpedition(ExpeditionLocation.STOVE_EDGE, 60))
        clock.advanceMs(30 * 60_000L)
        val recall = machine.recallExpeditionEarly()
        assertNotNull(recall)
        assertTrue(recall.recalledEarly)
        assertEquals(Presence.IN_POT, machine.state.presence)
    }

    @Test
    fun threeFailuresEnterChilledThroughAndRevive() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 40.0, broth = 500, totalEarnedBroth = 500, lastTickMs = 0L),
        )

        repeat(ExpeditionRules.MAX_FAIL_MARKS) {
            machine.setPresence(Presence.IN_POT)
            machine.tick()
            // 模擬出發，出遊 5 小時後返程溫度必 < 15
            machine.startExpedition(ExpeditionLocation.STOVE_EDGE, 60)
            clock.advanceMs(300 * 60_000L)
            machine.checkExpeditionCompletion()
            // 恢復溫度準備下一次觸發失敗
            if (!machine.state.chilledThrough) {
                machine.buyItem("fuel_charcoal", 2)
                machine.useItem("fuel_charcoal", 2)
            }
        }
        assertTrue(machine.state.chilledThrough)
        assertTrue(machine.reviveWithBroth())
        assertFalse(machine.state.chilledThrough)
    }
}
