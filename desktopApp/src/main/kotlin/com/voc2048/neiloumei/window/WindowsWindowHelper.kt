package com.voc2048.neiloumei.window

import java.awt.Window
import java.awt.geom.Area
import java.awt.geom.RoundRectangle2D

/**
 * Windows: 設定視窗形狀區域，使蛋、鍋與（展開時的）懸浮選單以外的透明區域穿透點擊。
 * Windows: sets AWT window shape to bottom pet + top hover menu bounds for click-through.
 */
internal fun applyWindowsPetHitShape(window: Window, includeMenu: Boolean = false) {
    if (!DesktopOs.isWindows) return
    val w = window.width.toDouble().takeIf { it > 0 } ?: HOST_WIDTH_DP.toDouble()
    val h = window.height.toDouble().takeIf { it > 0 } ?: HOST_HEIGHT_DP.toDouble()
    val petOx = (w - 280.0) / 2.0
    val petOy = h - 280.0
    val unit = 280.0 / 32.0

    val eggShape = RoundRectangle2D.Double(
        petOx + 10.5 * unit,
        petOy + 5.5 * unit,
        11.0 * unit,
        13.0 * unit,
        4.0 * unit,
        4.0 * unit,
    )
    val potShape = RoundRectangle2D.Double(
        petOx + 3.5 * unit,
        petOy + 14.0 * unit,
        25.0 * unit,
        14.5 * unit,
        4.0 * unit,
        4.0 * unit,
    )

    val hitArea = Area(eggShape).apply { add(Area(potShape)) }
    if (includeMenu) {
        val menuShape = RoundRectangle2D.Double(
            4.0,
            2.0,
            w - 8.0,
            154.0,
            12.0,
            12.0,
        )
        hitArea.add(Area(menuShape))
    }
    runCatching { window.shape = hitArea }
}
