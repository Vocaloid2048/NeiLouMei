package com.voc2048.neiloumei.platform

import com.voc2048.neiloumei.core.clock.Clock

/**
 * JVM 桌面端使用的系統時鐘實作。
 * JVM system clock implementation.
 */
object SystemClock : Clock {
    override fun nowMs(): Long = System.currentTimeMillis()
}
