package com.voc2048.neiloumei.tray

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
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
 * 並支援動態反映目前裝備的寵物皮膚／樣式。
 * System tray icon using Swing JPopupMenu with live pet skin support.
 */
@Composable
internal fun ApplicationScope.PetTray(
    petName: String,
    temperature: Double,
    broth: Int,
    idleSeconds: Double,
    userVisible: Boolean,
    scheduleEnabled: Boolean = true,
    characterId: String = "tea_egg",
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
    val latestCharacterId by rememberUpdatedState(characterId)
    val latestOpenCategory by rememberUpdatedState(onOpenCategory)
    val latestToggleVisible by rememberUpdatedState(onToggleVisible)
    val latestResetPosition by rememberUpdatedState(onResetPosition)
    val latestExit by rememberUpdatedState(onExit)

    val trayIconRef = remember { mutableStateOf<TrayIcon?>(null) }

    LaunchedEffect(latestCharacterId, latestPetName) {
        trayIconRef.value?.let { icon ->
            icon.image = createPetBufferedImage(16, latestCharacterId)
            icon.toolTip = "你滷味 / $latestPetName"
        }
    }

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

        val trayIcon = TrayIcon(createPetBufferedImage(16, latestCharacterId), "你滷味 / $latestPetName").apply {
            isImageAutoSize = true
        }
        trayIconRef.value = trayIcon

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
            trayIconRef.value = null
            runCatching { systemTray.remove(trayIcon) }
            runCatching { hiddenOwner.dispose() }
        }
    }
}

internal fun createPetBufferedImage(size: Int = 64, characterId: String = "tea_egg"): BufferedImage {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g2d = img.createGraphics()
    g2d.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON)
    g2d.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY)
    g2d.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC)

    val s = size.toFloat()

    val (bodyCol, eyeCol) = when (characterId) {
        "tea_egg" -> java.awt.Color(0xE0, 0xC0, 0x97) to java.awt.Color(0x1E, 0x1B, 0x1A)
        "zhuangfangyi" -> java.awt.Color(0xFB, 0xBF, 0x24) to java.awt.Color(0x45, 0x1A, 0x03)
        "fang_admin" -> java.awt.Color(0xE7, 0xE8, 0xEA) to java.awt.Color(0x7C, 0xA5, 0xB8)
        "fang_yvonne" -> java.awt.Color(0xD1, 0x5B, 0x52) to java.awt.Color(0xFF, 0xFF, 0xFF)
        "fang_perlica" -> java.awt.Color(0xE8, 0x9C, 0xAE) to java.awt.Color(0x3A, 0x2A, 0x2E)
        "fang_gilberta" -> java.awt.Color(0x4A, 0x60, 0x7A) to java.awt.Color(0xE0, 0xE6, 0xED)
        "fang_lastrite" -> java.awt.Color(0x36, 0x30, 0x4A) to java.awt.Color(0xA7, 0x8B, 0xFA)
        "fang_camus" -> java.awt.Color(0x52, 0x58, 0x6B) to java.awt.Color(0x38, 0xBD, 0xF8)
        "fang_yezhimiao" -> java.awt.Color(0xF4, 0x72, 0xB6) to java.awt.Color(0x4C, 0x1D, 0x95)
        "fang_snowshine" -> java.awt.Color(0xE2, 0xE8, 0xF0) to java.awt.Color(0x02, 0x84, 0xC7)
        "fang_lino" -> java.awt.Color(0xF5, 0x9E, 0x0B) to java.awt.Color(0x78, 0x35, 0x0F)
        "fang_rossi" -> java.awt.Color(0x1E, 0x29, 0x3B) to java.awt.Color(0xFA, 0xCC, 0x15)
        "fang_tangtang" -> java.awt.Color(0xEC, 0x48, 0x99) to java.awt.Color(0x83, 0x18, 0x43)
        "fang_ardelia" -> java.awt.Color(0x8B, 0x5C, 0xF6) to java.awt.Color(0xFD, 0xE0, 0x47)
        "fang_laevatain" -> java.awt.Color(0xDC, 0x26, 0x26) to java.awt.Color(0xFE, 0xF0, 0x8A)
        "fang_chenqianyu" -> java.awt.Color(0x25, 0x63, 0xEB) to java.awt.Color(0x93, 0xC5, 0xFD)
        "fang_ember" -> java.awt.Color(0xEA, 0x58, 0x0C) to java.awt.Color(0xFF, 0xED, 0xD5)
        "fang_lifeng" -> java.awt.Color(0x10, 0xB9, 0x81) to java.awt.Color(0xD1, 0xFA, 0xE5)
        "fang_mifu" -> java.awt.Color(0x63, 0x66, 0xF1) to java.awt.Color(0xE0, 0xE7, 0xFF)
        "fang_detective" -> java.awt.Color(0x33, 0x41, 0x55) to java.awt.Color(0xCB, 0xD5, 0xE1)
        "fang_typhon" -> java.awt.Color(0x7C, 0x2D, 0x12) to java.awt.Color(0xFF, 0xED, 0xD5)
        "fang_si" -> java.awt.Color(0x17, 0x25, 0x54) to java.awt.Color(0x93, 0xC5, 0xFD)
        "fang_jue" -> java.awt.Color(0x31, 0x2E, 0x81) to java.awt.Color(0xC7, 0xD2, 0xFE)
        else -> {
            val hash = characterId.hashCode()
            val r = (hash and 0xFF0000) shr 16
            val g = (hash and 0x00FF00) shr 8
            val b = (hash and 0x0000FF)
            java.awt.Color((r % 128) + 100, (g % 128) + 100, (b % 128) + 100) to java.awt.Color(0x23, 0x1F, 0x1E)
        }
    }

    // 1. Pot body
    val potColor = java.awt.Color(0x4A, 0x42, 0x3D)
    val potRimColor = java.awt.Color(0x61, 0x56, 0x50)
    val brothColor = java.awt.Color(0xE6, 0x81, 0x32)
    val brothHighlight = java.awt.Color(0xFA, 0xD0, 0x2C, 200)

    val potW = s * 0.76f
    val potH = s * 0.42f
    val potX = (s - potW) / 2f
    val potY = s * 0.52f
    g2d.color = potColor
    g2d.fill(java.awt.geom.RoundRectangle2D.Float(potX, potY, potW, potH, s * 0.18f, s * 0.18f))

    val rimW = potW * 1.08f
    val rimH = s * 0.12f
    val rimX = (s - rimW) / 2f
    val rimY = potY - rimH * 0.4f
    g2d.color = potRimColor
    g2d.fill(java.awt.geom.RoundRectangle2D.Float(rimX, rimY, rimW, rimH, s * 0.08f, s * 0.08f))

    val brothW = rimW * 0.86f
    val brothH = rimH * 0.85f
    val brothX = (s - brothW) / 2f
    val brothY = rimY + (rimH - brothH) / 2f
    g2d.color = brothColor
    g2d.fill(java.awt.geom.Ellipse2D.Float(brothX, brothY, brothW, brothH))

    g2d.color = brothHighlight
    g2d.fill(java.awt.geom.Ellipse2D.Float(brothX + brothW * 0.22f, brothY + brothH * 0.2f, brothW * 0.28f, brothH * 0.4f))

    // 2. Character body
    val charW = s * 0.52f
    val charH = s * 0.58f
    val charX = (s - charW) / 2f
    val charY = s * 0.15f

    g2d.color = bodyCol
    if (characterId == "tea_egg") {
        g2d.fill(java.awt.geom.Ellipse2D.Float(charX, charY, charW, charH))
    } else {
        g2d.fill(java.awt.geom.RoundRectangle2D.Float(charX, charY, charW, charH, s * 0.15f, s * 0.15f))
    }

    // Eyes
    val eyeW = s * 0.065f
    val eyeH = s * 0.085f
    val leftEyeX = charX + charW * 0.3f - eyeW / 2f
    val rightEyeX = charX + charW * 0.7f - eyeW / 2f
    val eyeY = charY + charH * 0.38f
    g2d.color = eyeCol
    g2d.fill(java.awt.geom.Ellipse2D.Float(leftEyeX, eyeY, eyeW, eyeH))
    g2d.fill(java.awt.geom.Ellipse2D.Float(rightEyeX, eyeY, eyeW, eyeH))

    // Smile
    g2d.stroke = java.awt.BasicStroke(s * 0.02f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND)
    g2d.draw(java.awt.geom.Arc2D.Float(charX + charW * 0.35f, charY + charH * 0.5f, charW * 0.3f, charH * 0.22f, 195.0f, 150.0f, java.awt.geom.Arc2D.OPEN))

    g2d.dispose()
    return img
}

internal fun createPetWindowIcon(size: Int = 64, characterId: String = "tea_egg"): ImageBitmap = createPetBufferedImage(size, characterId).toComposeImageBitmap()
