package com.voc2048.neiloumei.tray

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.window.ApplicationScope
import androidx.compose.ui.window.Tray
import java.awt.image.BufferedImage
import kotlin.math.roundToInt

/**
 * 系統托盤圖示與右鍵選單。
 * System tray icon and context menu.
 */
@Composable
internal fun ApplicationScope.PetTray(
    petName: String,
    temperature: Double,
    broth: Int,
    charcoalCount: Int,
    idleSeconds: Double,
    userVisible: Boolean,
    onToggleVisible: () -> Unit,
    onResetPosition: () -> Unit,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
    onRename: () -> Unit,
    onExit: () -> Unit,
) {
    val trayIcon = remember { BitmapPainter(createPlaceholderTrayIcon()) }

    Tray(
        icon = trayIcon,
        tooltip = "你滷味 / $petName",
        menu = {
            Item(
                text = "$petName · 熱度 ${temperature.roundToInt()} · 滷汁 $broth · 閒置 ${idleSeconds.roundToInt()}s",
                enabled = false,
                onClick = {},
            )
            Separator()
            Item(
                text = "添柴 (+12 / 8 滷汁)",
                onClick = onStoke,
            )
            Item(
                text = "使用炭 (+30 / 剩 $charcoalCount)",
                enabled = charcoalCount > 0,
                onClick = onUseCharcoal,
            )
            Item(
                text = "改名",
                onClick = onRename,
            )
            Separator()
            Item(
                text = if (userVisible) "隱藏$petName" else "顯示$petName",
                onClick = onToggleVisible,
            )
            Item(
                text = "回到右下角",
                onClick = onResetPosition,
            )
            Separator()
            Item(
                text = "退出",
                onClick = onExit,
            )
        },
    )
}

private fun createPlaceholderTrayIcon(): ImageBitmap {
    val size = 16
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val egg = Color(0xFFD8B894).toArgb()
    val pot = Color(0xFF47413D).toArgb()
    val eye = Color(0xFF231F20).toArgb()

    for (y in 2..9) {
        for (x in 4..11) {
            img.setRGB(x, y, egg)
        }
    }
    img.setRGB(6, 5, eye)
    img.setRGB(9, 5, eye)

    for (y in 9..13) {
        for (x in 3..12) {
            img.setRGB(x, y, pot)
        }
    }
    return img.toComposeImageBitmap()
}
