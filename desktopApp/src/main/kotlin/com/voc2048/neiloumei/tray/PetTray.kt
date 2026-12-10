package com.voc2048.neiloumei.tray

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.ApplicationScope
import com.voc2048.neiloumei.ui.MenuCategory
import com.voc2048.neiloumei.window.DesktopOs
import java.awt.Font
import java.awt.MouseInfo
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.image.BufferedImage
import javax.swing.JDialog
import javax.swing.JMenuItem
import javax.swing.JPopupMenu
import javax.swing.SwingUtilities
import kotlin.math.roundToInt

/**
 * 系統托盤圖示與右鍵選單：使用 Swing JPopupMenu（指定微軟正黑體 / SansSerif）避免 Windows AWT 亂碼方塊，
 * 並提供「投餵、活動、設定」三個功能按鈕。
 * System tray icon using Swing JPopupMenu (avoids Windows AWT CJK square glyphs) with Feed/Activity/Settings items.
 */
@Composable
internal fun ApplicationScope.PetTray(
    petName: String,
    temperature: Double,
    broth: Int,
    idleSeconds: Double,
    userVisible: Boolean,
    scheduleEnabled: Boolean = true,
    onOpenCategory: (MenuCategory) -> Unit,
    onToggleVisible: () -> Unit,
    onResetPosition: () -> Unit,
    onExit: () -> Unit,
) {
    val latestPetName by rememberUpdatedState(petName)
    val latestTemp by rememberUpdatedState(temperature)
    val latestBroth by rememberUpdatedState(broth)
    val latestIdle by rememberUpdatedState(idleSeconds)
    val latestVisible by rememberUpdatedState(userVisible)
    val latestScheduleEnabled by rememberUpdatedState(scheduleEnabled)
    val latestOpenCategory by rememberUpdatedState(onOpenCategory)
    val latestToggleVisible by rememberUpdatedState(onToggleVisible)
    val latestResetPosition by rememberUpdatedState(onResetPosition)
    val latestExit by rememberUpdatedState(onExit)

    val trayAwtImage = remember { createPetBufferedImage(16) }

    DisposableEffect(Unit) {
        if (!SystemTray.isSupported()) {
            return@DisposableEffect onDispose {}
        }

        val systemTray = SystemTray.getSystemTray()
        val menuFont = Font(
            if (DesktopOs.isWindows) "Microsoft JhengHei UI" else "PingFang TC",
            Font.PLAIN,
            13,
        )
        val hiddenOwner = JDialog().apply {
            isUndecorated = true
            setSize(1, 1)
        }

        val trayIcon = TrayIcon(trayAwtImage, "你滷味 / $latestPetName").apply {
            isImageAutoSize = true
        }

        fun showContextMenu(x: Int, y: Int) {
            SwingUtilities.invokeLater {
                val popup = JPopupMenu()
                val statusItem = JMenuItem(
                    "$latestPetName · 熱度 ${latestTemp.roundToInt()} · 滷汁 $latestBroth · 閒置 ${latestIdle.roundToInt()}s",
                ).apply {
                    isEnabled = false
                    font = menuFont
                }
                popup.add(statusItem)
                popup.addSeparator()

                fun addActionItem(label: String, action: () -> Unit) {
                    val item = JMenuItem(label).apply {
                        font = menuFont
                        addActionListener { action() }
                    }
                    popup.add(item)
                }

                addActionItem("投餵") { latestOpenCategory(MenuCategory.FEED) }
                addActionItem("活動") { latestOpenCategory(MenuCategory.ACTIVITY) }
                if (latestScheduleEnabled) {
                    addActionItem("日程") { latestOpenCategory(MenuCategory.SCHEDULE) }
                }
                addActionItem("外觀") { latestOpenCategory(MenuCategory.APPEARANCE) }
                addActionItem("模組") { latestOpenCategory(MenuCategory.MODS) }
                addActionItem("備份") { latestOpenCategory(MenuCategory.BACKUP) }
                addActionItem("設定") { latestOpenCategory(MenuCategory.SETTINGS) }
                popup.addSeparator()
                addActionItem(if (latestVisible) "隱藏$latestPetName" else "顯示$latestPetName") {
                    latestToggleVisible()
                }
                addActionItem("回到右下角") { latestResetPosition() }
                popup.addSeparator()
                addActionItem("退出") { latestExit() }

                hiddenOwner.setLocation(x, y)
                hiddenOwner.isVisible = true
                hiddenOwner.toFront()
                popup.show(hiddenOwner, 0, 0)
            }
        }

        trayIcon.addMouseListener(
            object : MouseAdapter() {
                override fun mouseReleased(e: MouseEvent) {
                    if (e.isPopupTrigger || SwingUtilities.isRightMouseButton(e) || SwingUtilities.isLeftMouseButton(e)) {
                        val pt = MouseInfo.getPointerInfo()?.location
                        showContextMenu(pt?.x ?: e.xOnScreen, pt?.y ?: e.yOnScreen)
                    }
                }
            },
        )

        runCatching { systemTray.add(trayIcon) }

        onDispose {
            runCatching { systemTray.remove(trayIcon) }
            runCatching { hiddenOwner.dispose() }
        }
    }
}

internal fun createPetBufferedImage(size: Int = 64): BufferedImage {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val scale = (size / 16).coerceAtLeast(1)
    val egg = Color(0xFFE0C097).toArgb()
    val broth = Color(0xFFB86B25).toArgb()
    val pot = Color(0xFF3E3A37).toArgb()
    val eye = Color(0xFF1E1B1A).toArgb()

    fun fillPixel(gx: Int, gy: Int, argb: Int) {
        val sx = gx * scale
        val sy = gy * scale
        for (dy in 0 until scale) {
            for (dx in 0 until scale) {
                if (sx + dx < size && sy + dy < size) {
                    img.setRGB(sx + dx, sy + dy, argb)
                }
            }
        }
    }

    for (y in 2..9) for (x in 5..10) fillPixel(x, y, egg)
    fillPixel(6, 5, eye)
    fillPixel(9, 5, eye)
    for (x in 3..12) fillPixel(x, 9, broth)
    for (y in 10..13) for (x in 2..13) fillPixel(x, y, pot)
    return img
}

internal fun createPetWindowIcon(size: Int = 64): ImageBitmap = createPetBufferedImage(size).toComposeImageBitmap()
