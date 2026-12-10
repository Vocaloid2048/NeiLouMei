package com.voc2048.neiloumei.core

import com.voc2048.neiloumei.core.economy.OfflineAndPresenceRules
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.state.PetStateMachine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OfflineAndPresenceTest {

    @Test
    fun offlineRewardsCapAtTwelveHoursAndDecayTemperature() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(clock, PetState(temperature = 90.0, broth = 10, totalEarnedBroth = 10, lastTickMs = 0L))

        // 離線 20 小時：溫度 -60 (剩 30)，滷汁上限為 12h * 60m * 1.5 * Lv1 = 1080
        clock.advanceMs(20 * 3_600_000L)
        val summary = machine.settleOfflineSession()
        assertNotNull(summary)
        val expectedBroth = OfflineAndPresenceRules.calculateOfflineBroth(20 * 3_600_000L, level = 1)
        assertEquals(1080, expectedBroth)
        assertEquals(expectedBroth, summary.earnedBroth)
        assertEquals(30.0, summary.currentTemperature, 0.001)
        assertEquals(10 + expectedBroth, machine.state.broth)
    }

    @Test
    fun presenceRewardsRespectIdleThresholdAndDailyCap() {
        val clock = FakeClock(86_400_000L)
        val machine = PetStateMachine(clock, PetState(broth = 0, totalEarnedBroth = 0, lastTickMs = clock.nowMs()))

        // 閒置超過門檻不累積
        assertEquals(0, machine.recordPresenceTick(idleSeconds = 120.0, elapsedMs = 3_600_000L))

        // 在電腦前 6 小時：理論 48，每日上限 40
        val granted = machine.recordPresenceTick(idleSeconds = 5.0, elapsedMs = 6 * 3_600_000L)
        assertEquals(40, granted)
        assertEquals(40, machine.state.broth)
        assertEquals(0, machine.recordPresenceTick(idleSeconds = 5.0, elapsedMs = 3_600_000L))

        // 隔日重置上限
        clock.advanceMs(86_400_000L)
        assertEquals(8, machine.recordPresenceTick(idleSeconds = 5.0, elapsedMs = 3_600_000L))
    }

    @Test
    fun autoHeatAndAutoBuyFuelWhenBelowThreshold() {
        val clock = FakeClock(1_000_000L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 35.0, broth = 20, totalEarnedBroth = 20, inventory = emptyMap(), lastTickMs = 1_000_000L),
        )

        machine.setAutoHeatEnabled(true)
        machine.setAutoBuyEnabled(true)

        // tick 時溫度 < 40 且滷汁 >= 1，自動購買並添柴 (+12, 花費 1 滷汁)
        clock.advanceMs(1_000L)
        machine.tick()
        assertTrue(machine.state.temperature > 45.0)
        assertEquals(19, machine.state.broth)

        // 關閉開關後不再自動添柴
        machine.setAutoHeatEnabled(false)
        assertFalse(machine.state.autoHeatEnabled)
    }
}
