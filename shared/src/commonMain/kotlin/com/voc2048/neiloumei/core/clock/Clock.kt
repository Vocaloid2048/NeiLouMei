package com.voc2048.neiloumei.core.clock

/**
 * 時間來源介面，供 core 狀態機注入以便單元測試。
 * Time source abstraction injected into core state machine for deterministic unit testing.
 */
interface Clock {
    /** 目前時間戳（毫秒）/ Current epoch timestamp in milliseconds. */
    fun nowMs(): Long
}
