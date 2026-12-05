package com.voc2048.neiloumei.core

import com.voc2048.neiloumei.core.economy.ShopRules
import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.state.PetStateMachine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShopEconomyTest {

    @Test
    fun buyingCharcoalAndFeedingSnackConsumesBroth() {
        val clock = FakeClock(1_000L)
        val machine = PetStateMachine(
            clock,
            PetState(broth = 50, totalEarnedBroth = 50, charcoalCount = 0, mood = 60, lastTickMs = 1_000L),
        )

        assertTrue(machine.buyCharcoal())
        assertEquals(50 - ShopRules.CHARCOAL_PRICE, machine.state.broth)
        assertEquals(1, machine.state.charcoalCount)

        assertTrue(machine.feedSnack())
        assertEquals(50 - ShopRules.CHARCOAL_PRICE - ShopRules.SNACK_PRICE, machine.state.broth)
        assertEquals(60 + ShopRules.SNACK_MOOD_GAIN, machine.state.mood)
        assertEquals(PetAction.HAPPY, machine.state.action)

        // 餘額不足 15 時無法再買
        assertFalse(machine.feedSnack())
    }
}
