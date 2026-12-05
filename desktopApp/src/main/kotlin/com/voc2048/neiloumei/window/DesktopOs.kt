package com.voc2048.neiloumei.window

import java.awt.MouseInfo
import java.awt.Window

internal object DesktopOs {
    private val osName = System.getProperty("os.name").lowercase()
    val isWindows: Boolean = osName.contains("win")
    val isMac: Boolean = osName.contains("mac")
}

/**
 * 判斷目前螢幕游標是否落在蛋與鍋體的可互動範圍內（對應 32x32 邏輯網格）。
 * Checks whether the current screen cursor lies inside the egg + pot interactive bounds.
 */
internal fun isCursorInPetHitArea(window: Window): Boolean {
    val pointer = MouseInfo.getPointerInfo()?.location ?: return false
    val w = window.width.toDouble().takeIf { it > 0 } ?: 280.0
    val h = window.height.toDouble().takeIf { it > 0 } ?: 280.0
    val localX = (pointer.x - window.x).toDouble()
    val localY = (pointer.y - window.y).toDouble()

    if (localX < 0 || localY < 0 || localX > w || localY > h) return false

    val unit = minOf(w, h) / 32.0
    val ox = (w - 32.0 * unit) / 2.0
    val oy = (h - 32.0 * unit) / 2.0
    val gx = (localX - ox) / unit
    val gy = (localY - oy) / unit

    val inEgg = gx in 10.0..22.0 && gy in 5.0..18.5
    val inPot = gx in 3.5..28.5 && gy in 14.0..28.5
    return inEgg || inPot
}
