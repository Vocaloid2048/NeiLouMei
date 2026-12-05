package com.voc2048.neiloumei.render

import androidx.compose.ui.graphics.Color
import com.voc2048.neiloumei.core.model.TemperatureTier

/**
 * 像素風呈現調色盤：依溫度三檔切換滷水液面色板。
 * Pixel-art palette switching broth colors across the three temperature tiers.
 */
object PixelPalette {
    val potBack = Color(0xFF3A3532)
    val potRimBack = Color(0xFF524B47)
    val potFrontRim = Color(0xFF6E655F)
    val potFrontBody = Color(0xFF47413D)
    val potBase = Color(0xFF2B2725)

    val eggShell = Color(0xFFD8B894)
    val eggTeaPattern = Color(0xFF8C5A3C)
    val eggEye = Color(0xFF231F20)
    val eggEyeHighlight = Color(0xFFFFFFFF)
    val eggCheek = Color(0xFFE07A5F)
    val eggMouth = Color(0xFF6B3E2E)
    val eggCrack = Color(0xFF3E2723)

    data class BrothColors(val base: Color, val highlight: Color)

    fun brothFor(tier: TemperatureTier): BrothColors = when (tier) {
        TemperatureTier.BOILING -> BrothColors(
            base = Color(0xFFB46927),
            highlight = Color(0xFFD98A3C),
        )
        TemperatureTier.COOLING -> BrothColors(
            base = Color(0xFF6E4323),
            highlight = Color(0xFF7E4F2B),
        )
        TemperatureTier.CHILLED -> BrothColors(
            base = Color(0xFF4E4742),
            highlight = Color(0xFF4E4742),
        )
    }
}
