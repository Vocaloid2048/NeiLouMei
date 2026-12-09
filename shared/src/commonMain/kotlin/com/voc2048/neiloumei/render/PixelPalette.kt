package com.voc2048.neiloumei.render

import androidx.compose.ui.graphics.Color
import com.voc2048.neiloumei.core.model.TemperatureTier

/**
 * 64x64 像素風調色盤：圓潤鑄鐵燉鍋、無描邊方圓茶葉蛋、溫度三檔滷水與動態氣泡蒸氣。
 * 64x64 pixel-art palette for cast-iron pot, lineless rounded tea-egg, broth tiers, and steam.
 */
object PixelPalette {
    // 鑄鐵燉鍋
    val potBack = Color(0xFF2C2928)
    val potRimBack = Color(0xFF433E3B)
    val potRimHighlight = Color(0xFF7B736E)
    val potFrontRim = Color(0xFF5A534F)
    val potBody = Color(0xFF3E3A37)
    val potBodyHighlight = Color(0xFF544E4A)
    val potBodyShadow = Color(0xFF2D2A28)
    val potBase = Color(0xFF221F1E)

    // 方圓茶葉蛋（乾淨奶茶色 + 大理石茶葉細紋 + 粗鋸齒裂紋）
    val eggShell = Color(0xFFE0C097)
    val eggShellHighlight = Color(0xFFEDD3B0)
    val eggShellShade = Color(0xFFCDA87C)
    val eggTeaVein = Color(0xFFAF7A52)
    val eggTeaVeinDark = Color(0xFF8E5B3A)
    val eggEye = Color(0xFF1E1B1A)
    val eggEyeHighlight = Color(0xFFFFFFFF)
    val eggMouth = Color(0xFF6A3D2E)
    val eggCrack = Color(0xFF38221D)

    // 氣泡與蒸氣
    val steamLight = Color(0xCCFFFFFF)
    val steamSoft = Color(0x77FFF8EE)

    data class BrothColors(
        val base: Color,
        val ripple: Color,
        val bubble: Color,
    )

    fun brothFor(tier: TemperatureTier): BrothColors = when (tier) {
        TemperatureTier.BOILING -> BrothColors(
            base = Color(0xFFB86B25),
            ripple = Color(0xFFE29642),
            bubble = Color(0xFFFFD180),
        )
        TemperatureTier.COOLING -> BrothColors(
            base = Color(0xFF704424),
            ripple = Color(0xFF8B5833),
            bubble = Color(0xFF9C6840),
        )
        TemperatureTier.CHILLED -> BrothColors(
            base = Color(0xFF4D4641),
            ripple = Color(0xFF59524C),
            bubble = Color(0xFF4D4641),
        )
    }
}
