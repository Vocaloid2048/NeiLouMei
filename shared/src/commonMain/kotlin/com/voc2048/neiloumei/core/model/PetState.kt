package com.voc2048.neiloumei.core.model

import com.voc2048.neiloumei.core.economy.LevelCurve
import com.voc2048.neiloumei.core.economy.LevelProgress
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.expedition.ActiveExpedition
import com.voc2048.neiloumei.core.schedule.ScheduleEntry
import com.voc2048.neiloumei.render.skins.PetSkinRegistry

val DEFAULT_HOVER_MENU_CATEGORIES: List<String> = listOf(
    "FEED",
    "ACTIVITY",
    "SCHEDULE",
    "APPEARANCE",
    "CODEX",
    "MODS",
    "BACKUP",
    "SETTINGS",
)

enum class AccessorySlot(val title: String) {
    HAT("頭飾"),
    GLASSES("眼鏡"),
    NECK("頸飾"),
}

enum class OfflineActivityResumeMode(val title: String) {
    ASK("每次詢問"),
    AUTO_RESUME("自動繼續"),
    AUTO_SETTLE("自動結束並結算"),
}

/**
 * 阿茶與滷水鍋的不可變核心狀態快照（區分寵物本體 characterId 與承載物 containerId）。
 * Immutable core state snapshot separating pet characterId and containerId.
 */
data class PetState(
    val petName: String = "阿茶",
    val characterId: String = "tea_egg",
    val containerId: String = "lou_mei_pot",
    val temperature: Double = 80.0,
    val cracks: Int = 0,
    val chilledThrough: Boolean = false,
    val presence: Presence = Presence.IN_POT,
    val action: PetAction = PetAction.IDLE,
    val mood: Int = 60,
    val broth: Int = 100,
    val totalEarnedBroth: Int = 100,
    val charcoalCount: Int = 1,
    val inventory: Map<String, Int> = mapOf(ShopCatalog.CHARCOAL_ID to 1),
    val starredItemIds: Set<String> = emptySet(),
    val presenceDay: Long = 0L,
    val presenceEarnedToday: Int = 0,
    val presenceRemainderProgress: Double = 0.0,
    val autoHeatUnlocked: Boolean = true,
    val autoHeatEnabled: Boolean = false,
    val autoBuyNecessitiesEnabled: Boolean = false,
    val autoBuyGiftEnabled: Boolean = false,
    val activeSessionMs: Long = 0L,
    val sessionEarnedBroth: Int = 0,
    val inputCounter: Int = 0,
    val totalInteractions: Long = 0L,
    val totalKeystrokes: Long = 0L,
    val keystrokeBrothRemainder: Int = 0,
    val pendingGifts: Int = 0,
    val lastGiftGeneratedMs: Long = -1L,
    val unlockedSkins: Set<String> = PetSkinRegistry.allSkinIds,
    val unlockedContainers: Set<String> = setOf("lou_mei_pot", "meadow_mat", "bamboo_steamer", "porcelain_bowl", "hot_spring"),
    val unlockedAccessories: Set<String> = setOf("acc_leaf_hat"),
    val disabledModIds: Set<String> = emptySet(),
    val equippedHatId: String? = null,
    val equippedGlassesId: String? = null,
    val equippedNeckId: String? = null,
    val soundMuted: Boolean = false,
    val fpsCap: Int = 60,
    val petScale: Float = 1.0f,
    val alwaysOnTop: Boolean = true,
    val alwaysOnTopInFullscreen: Boolean = false,
    val hoverOpacity: Float = 0.4f,
    val hoverFadeSeconds: Float = 0.5f,
    val gameModeEnabled: Boolean = false,
    val autoGameModeOnFullscreen: Boolean = true,
    val weekStartsOnSunday: Boolean = true,
    val autoBackupIntervalMinutes: Int = 60,
    val maxBackupCount: Int = 48,
    val languageCode: String = "",
    val totalUptimeSeconds: Long = 0L,
    val offlineActivityResumeMode: OfflineActivityResumeMode = OfflineActivityResumeMode.ASK,
    val ownerName: String = "主人",
    val ownerBirthday: String = "",
    val speechBubbleEnabled: Boolean = true,
    val controllerInputEnabled: Boolean = true,
    val lastBirthdayGiftYear: Int = 0,
    val lastHolidayGiftKey: String = "",
    val unlockedAchievements: Set<String> = emptySet(),
    val discoveredItemIds: Set<String> = setOf(ShopCatalog.CHARCOAL_ID, "acc_leaf_hat"),
    val discoveredLocationIds: Set<String> = emptySet(),
    val completedExpeditionsCount: Int = 0,
    val masterVolume: Float = 1.0f,
    val petSoundVolume: Float = 1.0f,
    val uiSoundVolume: Float = 1.0f,
    val themeId: String = "tea_light",
    val customThemePrimaryHex: Long = 0xFF9E531AL,
    val customThemeSecondaryHex: Long = 0xFFD4BEA7L,
    val customThemeBackgroundHex: Long = 0xFFF6EFE6L,
    val customThemeCardHex: Long = 0xFFFFFDF9L,
    val hoverMenuCategories: List<String> = DEFAULT_HOVER_MENU_CATEGORIES,
    val receiveBetaUpdates: Boolean = false,
    val scheduleEntries: List<ScheduleEntry> = emptyList(),
    val failMarks: Int = 0,
    val isDead: Boolean = false,
    val moodDrainRemainder: Double = 0.0,
    val naturalReviveProgressMs: Long = 0L,
    val activeExpedition: ActiveExpedition? = null,
    val lastTickMs: Long = 0L,
    val lastStokeMs: Long = -1L,
    val lastInteractionMs: Long = 0L,
    val actionUntilMs: Long = 0L,
) {
    val temperatureTier: TemperatureTier
        get() = TemperatureTier.fromTemperature(temperature)

    val levelProgress: LevelProgress
        get() = LevelCurve.progressFor(totalEarnedBroth)

    val moodStatusLabel: String
        get() = when {
            isDead || mood <= -100 -> "已死亡"
            mood <= -80 -> "需吃藥"
            mood < 0 -> "需禮物"
            mood == 0 -> "不太開心"
            else -> "正常"
        }

    val moodStatusKey: String
        get() = when {
            isDead || mood <= -100 -> "hud.mood_dead"
            mood <= -80 -> "hud.mood_medicine"
            mood < 0 -> "hud.mood_gift"
            mood == 0 -> "hud.mood_unhappy"
            else -> "hud.mood_normal"
        }

    fun itemCount(itemId: String): Int = inventory[itemId] ?: 0
}
