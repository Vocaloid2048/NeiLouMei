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
    if (size <= 16) {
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

    val g2d = img.createGraphics()
    g2d.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON)
    g2d.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY)
    g2d.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC)

    val s = size.toFloat()

    // 1. Pot body
    val potColor = java.awt.Color(0x4A, 0x42, 0x3D)
    val potRimColor = java.awt.Color(0x61, 0x56, 0x50)
    val brothColor = java.awt.Color(0xE6, 0x81, 0x32)
    val brothHighlight = java.awt.Color(0xFA, 0xD0, 0x2C, 200)
    val eggBodyColor = java.awt.Color(0xF5, 0xE9, 0xBC)
    val eggShadowColor = java.awt.Color(0xE5, 0xD3, 0x98)
    val eyeColor = java.awt.Color(0x23, 0x1F, 0x1E)
    val blushColor = java.awt.Color(0xFB, 0x71, 0x85, 170)
    val leafColor = java.awt.Color(0x05, 0x96, 0x69)

    // Pot base
    val potW = s * 0.76f
    val potH = s * 0.42f
    val potX = (s - potW) / 2f
    val potY = s * 0.52f
    g2d.color = potColor
    g2d.fill(java.awt.geom.RoundRectangle2D.Float(potX, potY, potW, potH, s * 0.18f, s * 0.18f))

    // Pot rim
    val rimW = potW * 1.08f
    val rimH = s * 0.12f
    val rimX = (s - rimW) / 2f
    val rimY = potY - rimH * 0.4f
    g2d.color = potRimColor
    g2d.fill(java.awt.geom.RoundRectangle2D.Float(rimX, rimY, rimW, rimH, s * 0.08f, s * 0.08f))

    // Broth surface
    val brothW = rimW * 0.86f
    val brothH = rimH * 0.85f
    val brothX = (s - brothW) / 2f
    val brothY = rimY + (rimH - brothH) / 2f
    g2d.color = brothColor
    g2d.fill(java.awt.geom.Ellipse2D.Float(brothX, brothY, brothW, brothH))

    g2d.color = brothHighlight
    g2d.fill(java.awt.geom.Ellipse2D.Float(brothX + brothW * 0.22f, brothY + brothH * 0.2f, brothW * 0.28f, brothH * 0.4f))

    // Ahcha (Egg character)
    val eggW = s * 0.52f
    val eggH = s * 0.58f
    val eggX = (s - eggW) / 2f
    val eggY = s * 0.15f

    // Shadow behind egg
    g2d.color = eggShadowColor
    g2d.fill(java.awt.geom.Ellipse2D.Float(eggX, eggY + s * 0.04f, eggW, eggH))

    // Egg body
    g2d.color = eggBodyColor
    g2d.fill(java.awt.geom.Ellipse2D.Float(eggX, eggY, eggW, eggH))

    // Glossy highlight arc
    g2d.color = java.awt.Color(255, 255, 255, 140)
    g2d.fill(java.awt.geom.Arc2D.Float(eggX + eggW * 0.15f, eggY + eggH * 0.08f, eggW * 0.38f, eggH * 0.28f, 40.0f, 130.0f, java.awt.geom.Arc2D.OPEN))

    // Eyes
    val eyeW = s * 0.065f
    val eyeH = s * 0.085f
    val leftEyeX = eggX + eggW * 0.3f - eyeW / 2f
    val rightEyeX = eggX + eggW * 0.7f - eyeW / 2f
    val eyeY = eggY + eggH * 0.38f
    g2d.color = eyeColor
    g2d.fill(java.awt.geom.Ellipse2D.Float(leftEyeX, eyeY, eyeW, eyeH))
    g2d.fill(java.awt.geom.Ellipse2D.Float(rightEyeX, eyeY, eyeW, eyeH))

    // Eye shines
    val shineSize = s * 0.024f
    g2d.color = java.awt.Color.WHITE
    g2d.fill(java.awt.geom.Ellipse2D.Float(leftEyeX + eyeW * 0.22f, eyeY + eyeH * 0.18f, shineSize, shineSize))
    g2d.fill(java.awt.geom.Ellipse2D.Float(rightEyeX + eyeW * 0.22f, eyeY + eyeH * 0.18f, shineSize, shineSize))

    // Cheeks
    val blushW = s * 0.11f
    val blushH = s * 0.065f
    g2d.color = blushColor
    g2d.fill(java.awt.geom.Ellipse2D.Float(leftEyeX - blushW * 0.4f, eyeY + eyeH * 0.85f, blushW, blushH))
    g2d.fill(java.awt.geom.Ellipse2D.Float(rightEyeX + eyeW - blushW * 0.6f, eyeY + eyeH * 0.85f, blushW, blushH))

    // Smile
    g2d.color = eyeColor
    g2d.stroke = java.awt.BasicStroke(s * 0.02f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND)
    g2d.draw(java.awt.geom.Arc2D.Float(eggX + eggW * 0.35f, eggY + eggH * 0.5f, eggW * 0.3f, eggH * 0.22f, 195.0f, 150.0f, java.awt.geom.Arc2D.OPEN))

    // Sprout on top
    g2d.color = leafColor
    val leafX = s * 0.5f
    val leafY = eggY - s * 0.03f
    g2d.fill(java.awt.geom.Ellipse2D.Float(leafX - s * 0.028f, leafY - s * 0.07f, s * 0.056f, s * 0.08f))

    g2d.dispose()
    return img
}

internal fun createPetWindowIcon(size: Int = 64): ImageBitmap = createPetBufferedImage(size).toComposeImageBitmap()
