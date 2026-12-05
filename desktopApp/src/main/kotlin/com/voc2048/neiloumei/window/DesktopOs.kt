package com.voc2048.neiloumei.window

import java.awt.MouseInfo
import java.awt.Window

internal object DesktopOs {
    private val osName = System.getProperty("os.name").lowercase()
    val isWindows: Boolean = osName.contains("win")
    val isMac: Boolean = osName.contains("mac")
}

internal const val HOST_WIDTH_DP = 300
internal const val HOST_HEIGHT_DP = 360
private const val PET_AREA_DP = 280.0
private const val MENU_MAX_Y_DP = 148.0

/**
 * 判斷目前螢幕游標是否落在底部 280x280 的蛋／鍋範圍，或（展開時的）上方懸浮選單範圍內。
 * Checks whether the screen cursor lies inside the bottom 280x280 pet bounds or expanded hover menu.
 */
internal fun isCursorInPetHitArea(window: Window, includeMenu: Boolean = false): Boolean {
    val pointer = MouseInfo.getPointerInfo()?.location ?: return false
    val w = window.width.toDouble().takeIf { it > 0 } ?: HOST_WIDTH_DP.toDouble()
    val h = window.height.toDouble().takeIf { it > 0 } ?: HOST_HEIGHT_DP.toDouble()
    val localX = (pointer.x - window.x).toDouble()
    val localY = (pointer.y - window.y).toDouble()

    if (localX < 0 || localY < 0 || localX > w || localY > h) return false

    if (includeMenu && localX in 4.0..(w - 4.0) && localY in 2.0..MENU_MAX_Y_DP) {
        return true
    }

    val petOx = (w - PET_AREA_DP) / 2.0
    val petOy = h - PET_AREA_DP
    val unit = PET_AREA_DP / 32.0
    val gx = (localX - petOx) / unit
    val gy = (localY - petOy) / unit

    val inEgg = gx in 10.0..22.0 && gy in 5.0..18.5
    val inPot = gx in 3.5..28.5 && gy in 14.0..28.5
    return inEgg || inPot
}
