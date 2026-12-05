package com.voc2048.neiloumei.core

import com.voc2048.neiloumei.core.clock.Clock

class FakeClock(var currentMs: Long = 0L) : Clock {
    override fun nowMs(): Long = currentMs
    fun advanceMs(deltaMs: Long) {
        currentMs += deltaMs
    }
}
