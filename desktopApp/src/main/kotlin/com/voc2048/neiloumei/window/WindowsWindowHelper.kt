package com.voc2048.neiloumei.window

import java.awt.Window
import java.awt.geom.Area
import java.awt.geom.RoundRectangle2D

/**
 * Windows: 設定視窗形狀區域，使蛋與鍋以外的透明區域穿透點擊。
 * Windows: sets AWT window shape to egg + pot bounds for click-through outside the pet.
 */
internal fun applyWindowsPetHitShape(window: Window) {
    if (!DesktopOs.isWindows) return
    val w = window.width.toDouble().takeIf { it > 0 } ?: 280.0
    val h = window.height.toDouble().takeIf { it > 0 } ?: 280.0
    val unit = minOf(w, h) / 32.0
    val ox = (w - 32.0 * unit) / 2.0
    val oy = (h - 32.0 * unit) / 2.0

    val eggShape = RoundRectangle2D.Double(
        ox + 10.5 * unit,
        oy + 5.5 * unit,
        11.0 * unit,
        13.0 * unit,
        4.0 * unit,
        4.0 * unit,
    )
    val potShape = RoundRectangle2D.Double(
        ox + 3.5 * unit,
        oy + 14.0 * unit,
        25.0 * unit,
        14.5 * unit,
        4.0 * unit,
        4.0 * unit,
    )

    val hitArea = Area(eggShape).apply { add(Area(potShape)) }
    runCatching { window.shape = hitArea }
}
