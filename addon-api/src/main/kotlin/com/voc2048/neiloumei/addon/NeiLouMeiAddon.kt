package com.voc2048.neiloumei.addon

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class AddonThemeColors(
    val primary: Color = Color(0xFF9E531A),
    val secondary: Color = Color(0xFFD4BEA7),
    val background: Color = Color(0xFFF6EFE6),
    val card: Color = Color(0xFFFFFDF9),
    val onPrimary: Color = Color(0xFFFFFBF5),
    val onCard: Color = Color(0xFF2B2118),
    val mutedOnCard: Color = Color(0xFF6B5544),
    val borderColor: Color = Color(0xFFD4BEA7),
)

data class AddonActivityInfo(
    val id: String,
    val title: String,
    val brothPerMin: Double,
    val isEndless: Boolean = false,
)

data class AddonExpeditionInfo(
    val id: String,
    val title: String,
    val minTemp: Double,
    val costBroth: Int,
    val defaultDurationMin: Int,
)

data class AddonSystemStats(
    val cpuPercent: Float = 0f,
    val cpuTempC: Float? = null,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val gpuPercent: Float? = null,
    val gpuTempC: Float? = null,
    val vramUsedGb: Float? = null,
    val vramTotalGb: Float? = null,
)

data class AddonMediaState(
    val title: String = "",
    val artist: String = "",
    val sourceApp: String = "",
    val isPlaying: Boolean = false,
)

data class AddonStateSnapshot(
    val petName: String,
    val level: Int,
    val broth: Int,
    val temperature: Double,
    val mood: Int,
    val langCode: String,
    val weekStartsOnSunday: Boolean,
    val isActivityActive: Boolean,
    val theme: AddonThemeColors,
)

/**
 * 提供給 .jar 附加模組的安全宿主介面（隔離核心狀態機，避免模組直接操作內部物件）。
 * Safe host context exposed to .jar addons for reading state, triggering activities, and persisting addon data.
 */
interface AddonHostContext {
    fun snapshot(): AddonStateSnapshot
    fun availableActivities(): List<AddonActivityInfo>
    fun availableExpeditions(): List<AddonExpeditionInfo>
    fun startActivity(activityId: String, durationMin: Int, multiplier: Int = 1, overrideActive: Boolean = false): Boolean
    fun startExpedition(locationId: String, durationMin: Int, overrideActive: Boolean = false): Boolean
    fun stopActivityEarly()
    fun grantBroth(amount: Int)
    fun showBubble(text: String)
    fun showToast(text: String)
    fun i18n(key: String): String
    fun readAddonData(fileName: String): String?
    fun writeAddonData(fileName: String, content: String)
    fun setBeatPulse(intensity: Float) {}
    fun updateSystemStats(stats: AddonSystemStats?) {}
    fun updateMediaState(media: AddonMediaState?, onCommand: ((String) -> Unit)? = null) {}
}

/**
 * 你滷味 (NeiLouMei) 程式碼層級 .jar 附加模組標準 SPI 介面。
 * Standard ServiceLoader SPI interface for code-level .jar addons.
 */
interface NeiLouMeiAddon {
    val id: String
    val name: String
    val version: String
    val author: String
    val description: String
    val isOfficial: Boolean get() = false
    val features: List<String> get() = emptyList()
    val menuTabTitle: String? get() = null

    fun localizedName(langCode: String): String = name
    fun localizedDescription(langCode: String): String = description
    fun localizedMenuTitle(langCode: String): String? = menuTabTitle

    fun onLoad(host: AddonHostContext) {}
    fun onUnload() {}
    fun onTick(host: AddonHostContext, nowMs: Long) {}

    @Composable
    fun RenderTabContent(host: AddonHostContext) {}

    @Composable
    fun RenderOverlayWidget(host: AddonHostContext) {}
}
