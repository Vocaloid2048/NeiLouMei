package com.voc2048.neiloumei.tray

import com.voc2048.neiloumei.core.model.PetState
import java.awt.Window
import javax.swing.JMenuItem
import javax.swing.JPopupMenu
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

/**
 * 視窗內右鍵選單（使用 Swing JPopupMenu，可自然超出 280x280 透明視窗邊界）。
 * In-window right-click context menu using Swing JPopupMenu so it is never clipped by 280x280 bounds.
 */
internal fun showPetContextMenu(
    owner: Window,
    localX: Int,
    localY: Int,
    state: PetState,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
    onRename: () -> Unit,
    onHide: () -> Unit,
    onExit: () -> Unit,
) {
    SwingUtilities.invokeLater {
        val menu = JPopupMenu()

        val statusItem = JMenuItem("${state.petName} · ${state.temperature.roundToInt()}° · 滷汁 ${state.broth}").apply {
            isEnabled = false
        }
        menu.add(statusItem)
        menu.addSeparator()

        menu.add(JMenuItem("添柴 (+12° / 8 滷汁)").apply {
            addActionListener { onStoke() }
        })
        menu.add(JMenuItem("使用炭 (+30° / 剩 ${state.charcoalCount})").apply {
            isEnabled = state.charcoalCount > 0
            addActionListener { onUseCharcoal() }
        })
        menu.addSeparator()

        menu.add(JMenuItem("改名").apply {
            addActionListener { onRename() }
        })
        menu.add(JMenuItem("隱藏${state.petName}").apply {
            addActionListener { onHide() }
        })
        menu.addSeparator()

        menu.add(JMenuItem("退出").apply {
            addActionListener { onExit() }
        })

        menu.show(owner, localX, localY)
    }
}
