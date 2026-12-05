package com.voc2048.neiloumei.render

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence

/**
 * 分層像素畫布：依序合成鍋後壁、滷水、蛋本體（含裂紋）、鍋沿前緣。
 * Layered pixel-art canvas: renders pot back, broth, egg + cracks, and pot front rim in order.
 */
@Composable
fun PetLayersCanvas(
    state: PetState,
    modifier: Modifier = Modifier,
) {
    val broth = PixelPalette.brothFor(state.temperatureTier)

    Canvas(modifier = modifier.fillMaxSize()) {
        val grid = 32f
        val px = minOf(size.width, size.height) / grid
        val originX = (size.width - grid * px) / 2f
        val originY = (size.height - grid * px) / 2f

        fun block(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
            drawRect(
                color = color,
                topLeft = Offset(originX + gx * px, originY + gy * px),
                size = Size(gw * px, gh * px),
            )
        }

        // 1. 鍋體後壁
        block(6, 15, 20, 11, PixelPalette.potBack)
        block(7, 14, 18, 2, PixelPalette.potRimBack)

        // 2. 滷水液面
        block(8, 15, 16, 4, broth.base)
        block(10, 16, 4, 1, broth.highlight)
        block(18, 16, 3, 1, broth.highlight)

        // 3. 阿茶蛋本體（外出或漫遊時鍋內不畫蛋，鍋仍留在畫面）
        if (state.presence == Presence.IN_POT) {
            block(11, 7, 10, 11, PixelPalette.eggShell)
            block(12, 6, 8, 1, PixelPalette.eggShell)
            block(12, 8, 2, 1, PixelPalette.eggTeaPattern)
            block(18, 9, 2, 2, PixelPalette.eggTeaPattern)

            // 寵物 / Minecraft 風方塊五官
            block(13, 11, 2, 2, PixelPalette.eggEye)
            block(17, 11, 2, 2, PixelPalette.eggEye)
            block(13, 11, 1, 1, PixelPalette.eggEyeHighlight)
            block(17, 11, 1, 1, PixelPalette.eggEyeHighlight)
            block(12, 13, 1, 1, PixelPalette.eggCheek)
            block(19, 13, 1, 1, PixelPalette.eggCheek)
            block(15, 13, 2, 1, PixelPalette.eggMouth)

            // 4. 裂紋疊層 (0-2)
            if (state.cracks >= 1) {
                block(14, 7, 1, 2, PixelPalette.eggCrack)
                block(15, 9, 1, 1, PixelPalette.eggCrack)
            }
            if (state.cracks >= 2) {
                block(19, 11, 1, 2, PixelPalette.eggCrack)
                block(18, 13, 1, 1, PixelPalette.eggCrack)
            }
        }

        // 5. 鍋沿前緣遮罩（遮住蛋底部）
        block(6, 17, 20, 2, PixelPalette.potFrontRim)
        block(7, 19, 18, 7, PixelPalette.potFrontBody)
        block(8, 26, 16, 2, PixelPalette.potBase)
        block(4, 17, 2, 3, PixelPalette.potRimBack)
        block(26, 17, 2, 3, PixelPalette.potRimBack)
    }
}
