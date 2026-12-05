package com.voc2048.neiloumei.core

import com.voc2048.neiloumei.core.economy.LevelCurve
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.state.PetStateMachine
import kotlin.test.Test
import kotlin.test.assertEquals

class LevelCurveTest {

    @Test
    fun uncappedLevelCurveMatchesMilestones() {
        assertEquals(1, LevelCurve.progressFor(0).level)
        assertEquals(0, LevelCurve.progressFor(0).currentInLevel)
        assertEquals(200, LevelCurve.progressFor(0).requiredForNext)

        assertEquals(2, LevelCurve.progressFor(200).level)
        assertEquals(0, LevelCurve.progressFor(200).currentInLevel)
        assertEquals(400, LevelCurve.progressFor(200).requiredForNext)

        assertEquals(4, LevelCurve.progressFor(1200).level)
        assertEquals(5, LevelCurve.progressFor(2000).level)
        assertEquals(6, LevelCurve.progressFor(3000).level)
        assertEquals(12, LevelCurve.progressFor(9000).level)
    }

    @Test
    fun spendingBrothDoesNotReduceLevel() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(clock, PetState(broth = 50, totalEarnedBroth = 250))
        assertEquals(2, machine.state.levelProgress.level)

        machine.stoke()
        assertEquals(42, machine.state.broth)
        assertEquals(250, machine.state.totalEarnedBroth)
        assertEquals(2, machine.state.levelProgress.level)

        machine.earnBroth(400)
        assertEquals(442, machine.state.broth)
        assertEquals(3, machine.state.levelProgress.level)
    }
}
