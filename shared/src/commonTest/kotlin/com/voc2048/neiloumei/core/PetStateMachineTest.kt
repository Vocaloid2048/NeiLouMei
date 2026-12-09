package com.voc2048.neiloumei.core

import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.model.TemperatureTier
import com.voc2048.neiloumei.core.state.PetStateMachine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PetStateMachineTest {

    @Test
    fun temperatureDecaysAtExpectedRates() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(clock, PetState(temperature = 80.0, lastTickMs = 0L))

        // 在鍋內運行 1 小時：-8
        clock.advanceMs(3_600_000L)
        assertEquals(72.0, machine.tick().temperature, 0.001)
        assertEquals(TemperatureTier.BOILING, machine.state.temperatureTier)

        // 外出探索 1 小時：-12
        machine.setPresence(Presence.EXPEDITION)
        clock.advanceMs(3_600_000L)
        assertEquals(60.0, machine.tick().temperature, 0.001)
        assertEquals(TemperatureTier.COOLING, machine.state.temperatureTier)

        // 離線 2 小時：-6
        clock.advanceMs(7_200_000L)
        assertEquals(54.0, machine.tick(isOffline = true).temperature, 0.001)
    }

    @Test
    fun stokeRespectsBrothCostCooldownAndCrackCap() {
        val clock = FakeClock(1_000_000L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 85.0, cracks = 1, broth = 20, lastTickMs = 1_000_000L),
        )

        // 1 級裂紋上限為 90；添柴 +12 應被夾在 90，花費 8 滷汁
        assertTrue(machine.stoke())
        assertEquals(90.0, machine.state.temperature, 0.001)
        assertEquals(12, machine.state.broth)

        // 冷卻 3 分鐘內不可重複添柴
        clock.advanceMs(60_000L)
        assertFalse(machine.stoke())

        // 超過冷卻可再添柴
        clock.advanceMs(120_000L)
        assertTrue(machine.stoke())
        assertEquals(4, machine.state.broth)

        // 滷汁不足 8 失敗
        clock.advanceMs(180_000L)
        assertFalse(machine.stoke())
    }

    @Test
    fun charcoalBoostsTemperatureAndChilledCapsAtTwenty() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(
            clock,
            PetState(temperature = 5.0, chilledThrough = true, charcoalCount = 1, lastTickMs = 0L),
        )
        assertEquals(TemperatureTier.CHILLED, machine.state.temperatureTier)
        assertTrue(machine.useCharcoal())
        assertEquals(20.0, machine.state.temperature, 0.001)
        assertEquals(0, machine.state.charcoalCount)
        assertFalse(machine.useCharcoal())
    }

    @Test
    fun pokeHoverDragDropAndSleepTransitions() {
        val clock = FakeClock(0L)
        val machine = PetStateMachine(clock)

        machine.onHoverChanged(true)
        assertEquals(PetAction.HOVER, machine.state.action)
        machine.onHoverChanged(false)
        assertEquals(PetAction.IDLE, machine.state.action)

        val initialMood = machine.state.mood
        machine.poke()
        assertEquals(PetAction.POKE, machine.state.action)
        assertEquals(initialMood + PetStateMachine.MOOD_POKE_GAIN, machine.state.mood)

        clock.advanceMs(PetStateMachine.POKE_DURATION_MS)
        assertEquals(PetAction.IDLE, machine.tick().action)

        machine.startDrag()
        assertEquals(PetAction.DRAG, machine.state.action)
        machine.endDrag()
        assertEquals(PetAction.DROP, machine.state.action)

        clock.advanceMs(PetStateMachine.DROP_DURATION_MS)
        assertEquals(PetAction.IDLE, machine.tick().action)

        clock.advanceMs(PetStateMachine.SLEEP_IDLE_MS)
        assertEquals(PetAction.SLEEP, machine.tick().action)
    }
}
