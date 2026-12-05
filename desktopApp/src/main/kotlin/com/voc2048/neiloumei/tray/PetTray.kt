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

internal fun createPetWindowIcon(size: Int = 64): ImageBitmap {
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
    return img.toComposeImageBitmap()
}

private fun createPlaceholderTrayIcon(): ImageBitmap = createPetWindowIcon(16)
