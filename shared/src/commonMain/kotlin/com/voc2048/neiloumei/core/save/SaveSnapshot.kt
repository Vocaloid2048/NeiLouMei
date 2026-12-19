package com.voc2048.neiloumei.core.save

import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.expedition.ActiveExpedition
import com.voc2048.neiloumei.core.model.DEFAULT_HOVER_MENU_CATEGORIES
import com.voc2048.neiloumei.core.model.OfflineActivityResumeMode
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.schedule.ScheduleCodec
import com.voc2048.neiloumei.render.skins.PetSkinRegistry

/**
 * 本機存檔資料結構（含結構版本號與互動／背包／活動狀態）。
 * Local save snapshot with explicit schema version, interactions, inventory, and activity state.
 */
data class SaveSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val petName: String,
    val temperature: Double,
    val cracks: Int,
    val chilledThrough: Boolean,
    val mood: Int,
    val broth: Int,
    val totalEarnedBroth: Int,
    val charcoalCount: Int,
    val presenceDay: Long = 0L,
    val presenceEarnedToday: Int = 0,
    val autoHeatUnlocked: Boolean = true,
    val autoHeatEnabled: Boolean = false,
    val autoBuyNecessitiesEnabled: Boolean = false,
    val autoBuyGiftEnabled: Boolean = false,
    val inputCounter: Int = 0,
    val totalInteractions: Long = 0L,
    val totalKeystrokes: Long = 0L,
    val keystrokeBrothRemainder: Int = 0,
    val pendingGifts: Int = 0,
    val lastGiftGeneratedMs: Long = -1L,
    val isDead: Boolean = false,
    val failMarks: Int = 0,
    val characterId: String = "tea_egg",
    val containerId: String = "lou_mei_pot",
    val unlockedSkinsEncoded: String = "tea_egg,endchi_lv1",
    val unlockedAccessoriesEncoded: String = "acc_leaf_hat",
    val equippedHatId: String = "",
    val equippedGlassesId: String = "",
    val equippedNeckId: String = "",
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
    val offlineActivityResumeMode: String = OfflineActivityResumeMode.ASK.name,
    val ownerName: String = "主人",
    val ownerBirthday: String = "",
    val speechBubbleEnabled: Boolean = true,
    val controllerInputEnabled: Boolean = true,
    val lastBirthdayGiftYear: Int = 0,
    val lastHolidayGiftKey: String = "",
    val unlockedAchievementsEncoded: String = "",
    val discoveredItemsEncoded: String = "",
    val discoveredLocationsEncoded: String = "",
    val completedExpeditionsCount: Int = 0,
    val masterVolume: Float = 1.0f,
    val petSoundVolume: Float = 1.0f,
    val uiSoundVolume: Float = 1.0f,
    val themeId: String = "tea_light",
    val customThemePrimaryHex: Long = 0xFF9E531AL,
    val customThemeSecondaryHex: Long = 0xFFD4BEA7L,
    val customThemeBackgroundHex: Long = 0xFFF6EFE6L,
    val customThemeCardHex: Long = 0xFFFFFDF9L,
    val hoverMenuCategoriesEncoded: String = "",
    val receiveBetaUpdates: Boolean = false,
    val scheduleEncoded: String = "",
    val disabledModsEncoded: String = "",
    val inventoryEncoded: String = "",
    val starredEncoded: String = "",
    val activeExpeditionEncoded: String = "",
    val lastSavedAtMs: Long,
    val lastStokeMs: Long,
) {
    fun toPetState(): PetState {
        val inv = decodeInventory(inventoryEncoded).ifEmpty {
            if (charcoalCount > 0) mapOf(ShopCatalog.CHARCOAL_ID to charcoalCount) else emptyMap()
        }
        val starred = starredEncoded.split(',').filter { it.isNotBlank() }.toSet()
        val exp = decodeExpedition(activeExpeditionEncoded)
        return PetState(
            petName = petName,
            characterId = characterId.ifBlank { "tea_egg" },
            containerId = containerId.ifBlank { "lou_mei_pot" },
            temperature = temperature,
            cracks = cracks,
            chilledThrough = chilledThrough,
            isDead = isDead,
            failMarks = failMarks,
            presence = if (exp != null && !exp.isActivity) Presence.EXPEDITION else Presence.IN_POT,
            mood = mood,
            broth = broth,
            totalEarnedBroth = totalEarnedBroth,
            charcoalCount = inv[ShopCatalog.CHARCOAL_ID] ?: charcoalCount,
            inventory = inv,
            starredItemIds = starred,
            unlockedSkins = (unlockedSkinsEncoded.split(',').filter { it.isNotBlank() }.toSet() + PetSkinRegistry.allSkinIds),
            unlockedAccessories = unlockedAccessoriesEncoded.split(',').filter { it.isNotBlank() }.toSet(),
            equippedHatId = equippedHatId.ifBlank { null },
            equippedGlassesId = equippedGlassesId.ifBlank { null },
            equippedNeckId = equippedNeckId.ifBlank { null },
            soundMuted = soundMuted,
            fpsCap = fpsCap.coerceIn(10, 120),
            petScale = petScale.coerceIn(0.5f, 2.0f),
            alwaysOnTop = alwaysOnTop,
            alwaysOnTopInFullscreen = alwaysOnTopInFullscreen,
            hoverOpacity = hoverOpacity.coerceIn(0.2f, 1.0f),
            hoverFadeSeconds = hoverFadeSeconds.coerceIn(0.0f, 2.0f),
            gameModeEnabled = gameModeEnabled,
            autoGameModeOnFullscreen = autoGameModeOnFullscreen,
            weekStartsOnSunday = weekStartsOnSunday,
            autoBackupIntervalMinutes = autoBackupIntervalMinutes.coerceIn(0, 60),
            maxBackupCount = maxBackupCount.coerceIn(1, 1000),
            languageCode = languageCode,
            totalUptimeSeconds = totalUptimeSeconds.coerceAtLeast(0L),
            offlineActivityResumeMode = runCatching { OfflineActivityResumeMode.valueOf(offlineActivityResumeMode) }
                .getOrDefault(OfflineActivityResumeMode.ASK),
            ownerName = ownerName.ifBlank { "主人" },
            ownerBirthday = ownerBirthday,
            speechBubbleEnabled = speechBubbleEnabled,
            controllerInputEnabled = controllerInputEnabled,
            lastBirthdayGiftYear = lastBirthdayGiftYear,
            lastHolidayGiftKey = lastHolidayGiftKey,
            unlockedAchievements = unlockedAchievementsEncoded.split(',').filter { it.isNotBlank() }.toSet(),
            discoveredItemIds = (discoveredItemsEncoded.split(',').filter { it.isNotBlank() }.toSet() + setOf(ShopCatalog.CHARCOAL_ID, "acc_leaf_hat")),
            discoveredLocationIds = discoveredLocationsEncoded.split(',').filter { it.isNotBlank() }.toSet(),
            completedExpeditionsCount = completedExpeditionsCount.coerceAtLeast(0),
            masterVolume = masterVolume.coerceIn(0f, 1f),
            petSoundVolume = petSoundVolume.coerceIn(0f, 1f),
            uiSoundVolume = uiSoundVolume.coerceIn(0f, 1f),
            themeId = themeId.ifBlank { "tea_light" },
            customThemePrimaryHex = customThemePrimaryHex,
            customThemeSecondaryHex = customThemeSecondaryHex,
            customThemeBackgroundHex = customThemeBackgroundHex,
            customThemeCardHex = customThemeCardHex,
            hoverMenuCategories = decodeHoverMenuCategories(hoverMenuCategoriesEncoded),
            receiveBetaUpdates = receiveBetaUpdates,
            scheduleEntries = ScheduleCodec.decode(scheduleEncoded),
            disabledModIds = disabledModsEncoded.split(',').filter { it.isNotBlank() }.toSet(),
            presenceDay = presenceDay,
            presenceEarnedToday = presenceEarnedToday,
            autoHeatUnlocked = autoHeatUnlocked,
            autoHeatEnabled = autoHeatEnabled,
            autoBuyNecessitiesEnabled = autoBuyNecessitiesEnabled,
            autoBuyGiftEnabled = autoBuyGiftEnabled,
            inputCounter = inputCounter,
            totalInteractions = totalInteractions,
            totalKeystrokes = totalKeystrokes,
            keystrokeBrothRemainder = keystrokeBrothRemainder,
            pendingGifts = pendingGifts,
            lastGiftGeneratedMs = lastGiftGeneratedMs,
            activeExpedition = exp,
            lastTickMs = lastSavedAtMs,
            lastStokeMs = lastStokeMs,
            lastInteractionMs = lastSavedAtMs,
        )
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 3

        fun fromPetState(state: PetState, savedAtMs: Long): SaveSnapshot = SaveSnapshot(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            petName = state.petName,
            temperature = state.temperature,
            cracks = state.cracks,
            chilledThrough = state.chilledThrough,
            mood = state.mood,
            broth = state.broth,
            totalEarnedBroth = state.totalEarnedBroth,
            charcoalCount = state.charcoalCount,
            presenceDay = state.presenceDay,
            presenceEarnedToday = state.presenceEarnedToday,
            autoHeatUnlocked = state.autoHeatUnlocked,
            autoHeatEnabled = state.autoHeatEnabled,
            autoBuyNecessitiesEnabled = state.autoBuyNecessitiesEnabled,
            autoBuyGiftEnabled = state.autoBuyGiftEnabled,
            inputCounter = state.inputCounter,
            totalInteractions = state.totalInteractions,
            totalKeystrokes = state.totalKeystrokes,
            keystrokeBrothRemainder = state.keystrokeBrothRemainder,
            pendingGifts = state.pendingGifts,
            lastGiftGeneratedMs = state.lastGiftGeneratedMs,
            isDead = state.isDead,
            failMarks = state.failMarks,
            characterId = state.characterId,
            containerId = state.containerId,
            unlockedSkinsEncoded = state.unlockedSkins.joinToString(","),
            unlockedAccessoriesEncoded = state.unlockedAccessories.joinToString(","),
            equippedHatId = state.equippedHatId ?: "",
            equippedGlassesId = state.equippedGlassesId ?: "",
            equippedNeckId = state.equippedNeckId ?: "",
            soundMuted = state.soundMuted,
            fpsCap = state.fpsCap.coerceIn(10, 120),
            petScale = state.petScale.coerceIn(0.5f, 2.0f),
            alwaysOnTop = state.alwaysOnTop,
            alwaysOnTopInFullscreen = state.alwaysOnTopInFullscreen,
            hoverOpacity = state.hoverOpacity.coerceIn(0.2f, 1.0f),
            hoverFadeSeconds = state.hoverFadeSeconds.coerceIn(0.0f, 2.0f),
            gameModeEnabled = state.gameModeEnabled,
            autoGameModeOnFullscreen = state.autoGameModeOnFullscreen,
            weekStartsOnSunday = state.weekStartsOnSunday,
            autoBackupIntervalMinutes = state.autoBackupIntervalMinutes.coerceIn(0, 60),
            maxBackupCount = state.maxBackupCount.coerceIn(1, 1000),
            languageCode = state.languageCode,
            totalUptimeSeconds = state.totalUptimeSeconds.coerceAtLeast(0L),
            offlineActivityResumeMode = state.offlineActivityResumeMode.name,
            ownerName = state.ownerName,
            ownerBirthday = state.ownerBirthday,
            speechBubbleEnabled = state.speechBubbleEnabled,
            controllerInputEnabled = state.controllerInputEnabled,
            lastBirthdayGiftYear = state.lastBirthdayGiftYear,
            lastHolidayGiftKey = state.lastHolidayGiftKey,
            unlockedAchievementsEncoded = state.unlockedAchievements.joinToString(","),
            discoveredItemsEncoded = state.discoveredItemIds.joinToString(","),
            discoveredLocationsEncoded = state.discoveredLocationIds.joinToString(","),
            completedExpeditionsCount = state.completedExpeditionsCount.coerceAtLeast(0),
            masterVolume = state.masterVolume.coerceIn(0f, 1f),
            petSoundVolume = state.petSoundVolume.coerceIn(0f, 1f),
            uiSoundVolume = state.uiSoundVolume.coerceIn(0f, 1f),
            themeId = state.themeId,
            customThemePrimaryHex = state.customThemePrimaryHex,
            customThemeSecondaryHex = state.customThemeSecondaryHex,
            customThemeBackgroundHex = state.customThemeBackgroundHex,
            customThemeCardHex = state.customThemeCardHex,
            hoverMenuCategoriesEncoded = state.hoverMenuCategories.joinToString(","),
            receiveBetaUpdates = state.receiveBetaUpdates,
            scheduleEncoded = ScheduleCodec.encode(state.scheduleEntries),
            disabledModsEncoded = state.disabledModIds.joinToString(","),
            inventoryEncoded = encodeInventory(state.inventory),
            starredEncoded = state.starredItemIds.joinToString(","),
            activeExpeditionEncoded = encodeExpedition(state.activeExpedition),
            lastSavedAtMs = savedAtMs,
            lastStokeMs = state.lastStokeMs,
        )

        private fun decodeHoverMenuCategories(raw: String): List<String> {
            if (raw.isBlank()) return DEFAULT_HOVER_MENU_CATEGORIES
            return if (raw == "__NONE__") emptyList() else raw.split(',').filter { it.isNotBlank() }
        }

        private fun encodeInventory(inv: Map<String, Int>): String =
            inv.entries.filter { it.value > 0 }.joinToString(";") { "${it.key}:${it.value}" }

        private fun decodeInventory(raw: String): Map<String, Int> {
            if (raw.isBlank()) return emptyMap()
            return buildMap {
                raw.split(';').forEach { entry ->
                    val parts = entry.split(':')
                    if (parts.size == 2) {
                        val qty = parts[1].toIntOrNull() ?: 0
                        if (parts[0].isNotBlank() && qty > 0) put(parts[0], qty)
                    }
                }
            }
        }

        private fun encodeExpedition(exp: ActiveExpedition?): String {
            if (exp == null) return ""
            return listOf(
                exp.locationId,
                exp.startedAtMs.toString(),
                exp.durationMs.toString(),
                exp.activityId ?: "",
                exp.multiplier.toString(),
                exp.earnedBroth.toString(),
                exp.customTitle?.replace("|", "_") ?: "",
                exp.customBrothPerMin?.toString() ?: "",
                exp.customHeatCostPerMin?.toString() ?: "",
                if (exp.customEndless) "1" else "0",
            ).joinToString("|")
        }

        private fun decodeExpedition(raw: String): ActiveExpedition? {
            if (raw.isBlank()) return null
            val parts = raw.split('|')
            if (parts.size < 3) return null
            val started = parts[1].toLongOrNull() ?: return null
            val duration = parts[2].toLongOrNull() ?: return null
            val actId = parts.getOrNull(3)?.ifBlank { null }
            val mul = parts.getOrNull(4)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val earned = parts.getOrNull(5)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val cTitle = parts.getOrNull(6)?.ifBlank { null }
            val cBroth = parts.getOrNull(7)?.toDoubleOrNull()
            val cHeat = parts.getOrNull(8)?.toDoubleOrNull()
            val cEndless = parts.getOrNull(9) == "1"
            return ActiveExpedition(
                locationId = parts[0],
                startedAtMs = started,
                durationMs = duration,
                activityId = actId,
                multiplier = mul,
                earnedBroth = earned,
                customTitle = cTitle,
                customBrothPerMin = cBroth,
                customHeatCostPerMin = cHeat,
                customEndless = cEndless,
            )
        }
    }
}
