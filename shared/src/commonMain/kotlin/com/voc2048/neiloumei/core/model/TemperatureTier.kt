package com.voc2048.neiloumei.core.model

/**
 * 鍋的溫度視覺分檔。
 * Visual temperature tiers driving pot and broth appearance.
 */
enum class TemperatureTier {
    /** 沸騰 (≥ 70) / Boiling */
    BOILING,

    /** 冷卻 (10–69.9) / Cooling */
    COOLING,

    /** 涼透 (< 10) / Chilled */
    CHILLED,
    ;

    companion object {
        fun fromTemperature(temperature: Double): TemperatureTier = when {
            temperature >= 70.0 -> BOILING
            temperature >= 10.0 -> COOLING
            else -> CHILLED
        }
    }
}
