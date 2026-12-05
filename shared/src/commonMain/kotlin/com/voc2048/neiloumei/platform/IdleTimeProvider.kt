package com.voc2048.neiloumei.platform

/**
 * 查詢作業系統閒置時間的介面（由桌面容器實作並注入，不使用 expect/actual）。
 * Platform capability interface for querying OS user idle seconds without global input hooks.
 */
fun interface IdleTimeProvider {
    fun getIdleSeconds(): Double
}
