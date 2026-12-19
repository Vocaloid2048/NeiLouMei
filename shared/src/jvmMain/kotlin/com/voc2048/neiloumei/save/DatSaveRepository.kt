package com.voc2048.neiloumei.save

import com.voc2048.neiloumei.core.save.SaveRepository
import com.voc2048.neiloumei.core.save.SaveSnapshot
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Properties

/**
 * Key-Value `.dat` 本機存檔實作（附 CRC32 校驗與舊版 SQLite `.db` 自動遷移）。
 * Key-value `.dat` local save repository with CRC32 verification and automatic legacy `.db` migration.
 */
class DatSaveRepository(
    private val saveFile: File,
    private val legacyDbFile: File? = null,
) : SaveRepository {

    init {
        saveFile.parentFile?.mkdirs()
    }

    override fun load(): SaveSnapshot? {
        if (!saveFile.exists() && legacyDbFile != null && legacyDbFile.exists()) {
            val migrated = SqliteSaveRepository(legacyDbFile).load()
            if (migrated != null) {
                save(migrated)
                return migrated
            }
        }
        if (!saveFile.exists()) return null

        return runCatching {
            val props = Properties()
            saveFile.bufferedReader(StandardCharsets.UTF_8).use { props.load(it) }
            val snapshot = SaveSnapshot(
                schemaVersion = props.getProperty("schemaVersion")?.toIntOrNull() ?: SaveSnapshot.CURRENT_SCHEMA_VERSION,
                petName = props.getProperty("petName") ?: return null,
                temperature = props.getProperty("temperature")?.toDoubleOrNull() ?: return null,
                cracks = props.getProperty("cracks")?.toIntOrNull() ?: 0,
                chilledThrough = props.getProperty("chilledThrough") == "1",
                mood = props.getProperty("mood")?.toIntOrNull() ?: 60,
                broth = props.getProperty("broth")?.toIntOrNull() ?: 30,
                totalEarnedBroth = props.getProperty("totalEarnedBroth")?.toIntOrNull() ?: 30,
                charcoalCount = props.getProperty("charcoalCount")?.toIntOrNull() ?: 1,
                presenceDay = props.getProperty("presenceDay")?.toLongOrNull() ?: 0L,
                presenceEarnedToday = props.getProperty("presenceEarnedToday")?.toIntOrNull() ?: 0,
                autoHeatUnlocked = props.getProperty("autoHeatUnlocked") != "0",
                autoHeatEnabled = props.getProperty("autoHeatEnabled") == "1",
                autoBuyNecessitiesEnabled = props.getProperty("autoBuyNecessitiesEnabled") == "1",
                autoBuyGiftEnabled = props.getProperty("autoBuyGiftEnabled") == "1",
                inputCounter = props.getProperty("inputCounter")?.toIntOrNull() ?: 0,
                totalInteractions = props.getProperty("totalInteractions")?.toLongOrNull() ?: 0L,
                totalKeystrokes = props.getProperty("totalKeystrokes")?.toLongOrNull() ?: 0L,
                keystrokeBrothRemainder = props.getProperty("keystrokeBrothRemainder")?.toIntOrNull() ?: 0,
                pendingGifts = props.getProperty("pendingGifts")?.toIntOrNull() ?: 0,
                lastGiftGeneratedMs = props.getProperty("lastGiftGeneratedMs")?.toLongOrNull() ?: -1L,
                isDead = props.getProperty("isDead") == "1",
                failMarks = props.getProperty("failMarks")?.toIntOrNull() ?: 0,
                characterId = props.getProperty("characterId") ?: "tea_egg",
                containerId = props.getProperty("containerId") ?: "lou_mei_pot",
                unlockedSkinsEncoded = props.getProperty("unlockedSkinsEncoded") ?: "tea_egg,endchi_lv1",
                unlockedAccessoriesEncoded = props.getProperty("unlockedAccessoriesEncoded") ?: "acc_leaf_hat",
                equippedHatId = props.getProperty("equippedHatId") ?: "",
                equippedGlassesId = props.getProperty("equippedGlassesId") ?: "",
                equippedNeckId = props.getProperty("equippedNeckId") ?: "",
                soundMuted = props.getProperty("soundMuted") == "1",
                fpsCap = (props.getProperty("fpsCap")?.toIntOrNull() ?: 60).coerceIn(10, 120),
                petScale = (props.getProperty("petScale")?.toFloatOrNull() ?: 1.0f).coerceIn(0.5f, 2.0f),
                alwaysOnTop = props.getProperty("alwaysOnTop") != "0",
                alwaysOnTopInFullscreen = props.getProperty("alwaysOnTopInFullscreen") == "1",
                hoverOpacity = (props.getProperty("hoverOpacity")?.toFloatOrNull() ?: 0.4f).coerceIn(0.2f, 1.0f),
                hoverFadeSeconds = (props.getProperty("hoverFadeSeconds")?.toFloatOrNull() ?: 0.5f).coerceIn(0.0f, 2.0f),
                gameModeEnabled = props.getProperty("gameModeEnabled") == "1",
                autoGameModeOnFullscreen = props.getProperty("autoGameModeOnFullscreen") != "0",
                weekStartsOnSunday = props.getProperty("weekStartsOnSunday") != "0",
                autoBackupIntervalMinutes = (props.getProperty("autoBackupIntervalMinutes")?.toIntOrNull() ?: 60).coerceIn(0, 60),
                maxBackupCount = (props.getProperty("maxBackupCount")?.toIntOrNull() ?: 48).coerceIn(1, 1000),
                languageCode = props.getProperty("languageCode") ?: "",
                totalUptimeSeconds = (props.getProperty("totalUptimeSeconds")?.toLongOrNull() ?: 0L).coerceAtLeast(0L),
                offlineActivityResumeMode = props.getProperty("offlineActivityResumeMode") ?: "ASK",
                ownerName = props.getProperty("ownerName") ?: "主人",
                ownerBirthday = props.getProperty("ownerBirthday") ?: "",
                speechBubbleEnabled = props.getProperty("speechBubbleEnabled") != "0",
                controllerInputEnabled = props.getProperty("controllerInputEnabled") != "0",
                lastBirthdayGiftYear = props.getProperty("lastBirthdayGiftYear")?.toIntOrNull() ?: 0,
                lastHolidayGiftKey = props.getProperty("lastHolidayGiftKey") ?: "",
                unlockedAchievementsEncoded = props.getProperty("unlockedAchievementsEncoded") ?: "",
                discoveredItemsEncoded = props.getProperty("discoveredItemsEncoded") ?: "",
                discoveredLocationsEncoded = props.getProperty("discoveredLocationsEncoded") ?: "",
                completedExpeditionsCount = (props.getProperty("completedExpeditionsCount")?.toIntOrNull() ?: 0).coerceAtLeast(0),
                masterVolume = (props.getProperty("masterVolume")?.toFloatOrNull() ?: 1.0f).coerceIn(0f, 1f),
                petSoundVolume = (props.getProperty("petSoundVolume")?.toFloatOrNull() ?: 1.0f).coerceIn(0f, 1f),
                uiSoundVolume = (props.getProperty("uiSoundVolume")?.toFloatOrNull() ?: 1.0f).coerceIn(0f, 1f),
                themeId = props.getProperty("themeId") ?: "tea_light",
                customThemePrimaryHex = props.getProperty("customThemePrimaryHex")?.toLongOrNull() ?: 0xFF9E531AL,
                customThemeSecondaryHex = props.getProperty("customThemeSecondaryHex")?.toLongOrNull() ?: 0xFFD4BEA7L,
                customThemeBackgroundHex = props.getProperty("customThemeBackgroundHex")?.toLongOrNull() ?: 0xFFF6EFE6L,
                customThemeCardHex = props.getProperty("customThemeCardHex")?.toLongOrNull() ?: 0xFFFFFDF9L,
                hoverMenuCategoriesEncoded = props.getProperty("hoverMenuCategoriesEncoded") ?: "",
                receiveBetaUpdates = props.getProperty("receiveBetaUpdates") == "1",
                scheduleEncoded = props.getProperty("scheduleEncoded") ?: "",
                disabledModsEncoded = props.getProperty("disabledModsEncoded") ?: "",
                inventoryEncoded = props.getProperty("inventoryEncoded") ?: "",
                starredEncoded = props.getProperty("starredEncoded") ?: "",
                activeExpeditionEncoded = props.getProperty("activeExpeditionEncoded") ?: "",
                lastSavedAtMs = props.getProperty("lastSavedAtMs")?.toLongOrNull() ?: return null,
                lastStokeMs = props.getProperty("lastStokeMs")?.toLongOrNull() ?: -1L,
            )
            val storedCrc = props.getProperty("crc32")?.toLongOrNull() ?: return null
            val expectedCrc = SqliteSaveRepository.computeCrc32(snapshot)
            if (storedCrc != expectedCrc) null else snapshot
        }.getOrNull()
    }

    override fun save(snapshot: SaveSnapshot) {
        val crc = SqliteSaveRepository.computeCrc32(snapshot)
        val props = Properties().apply {
            setProperty("schemaVersion", snapshot.schemaVersion.toString())
            setProperty("petName", snapshot.petName)
            setProperty("temperature", snapshot.temperature.toString())
            setProperty("cracks", snapshot.cracks.toString())
            setProperty("chilledThrough", if (snapshot.chilledThrough) "1" else "0")
            setProperty("mood", snapshot.mood.toString())
            setProperty("broth", snapshot.broth.toString())
            setProperty("totalEarnedBroth", snapshot.totalEarnedBroth.toString())
            setProperty("charcoalCount", snapshot.charcoalCount.toString())
            setProperty("presenceDay", snapshot.presenceDay.toString())
            setProperty("presenceEarnedToday", snapshot.presenceEarnedToday.toString())
            setProperty("autoHeatUnlocked", if (snapshot.autoHeatUnlocked) "1" else "0")
            setProperty("autoHeatEnabled", if (snapshot.autoHeatEnabled) "1" else "0")
            setProperty("autoBuyNecessitiesEnabled", if (snapshot.autoBuyNecessitiesEnabled) "1" else "0")
            setProperty("autoBuyGiftEnabled", if (snapshot.autoBuyGiftEnabled) "1" else "0")
            setProperty("inputCounter", snapshot.inputCounter.toString())
            setProperty("totalInteractions", snapshot.totalInteractions.toString())
            setProperty("totalKeystrokes", snapshot.totalKeystrokes.toString())
            setProperty("keystrokeBrothRemainder", snapshot.keystrokeBrothRemainder.toString())
            setProperty("pendingGifts", snapshot.pendingGifts.toString())
            setProperty("lastGiftGeneratedMs", snapshot.lastGiftGeneratedMs.toString())
            setProperty("isDead", if (snapshot.isDead) "1" else "0")
            setProperty("failMarks", snapshot.failMarks.toString())
            setProperty("characterId", snapshot.characterId)
            setProperty("containerId", snapshot.containerId)
            setProperty("unlockedSkinsEncoded", snapshot.unlockedSkinsEncoded)
            setProperty("unlockedAccessoriesEncoded", snapshot.unlockedAccessoriesEncoded)
            setProperty("equippedHatId", snapshot.equippedHatId)
            setProperty("equippedGlassesId", snapshot.equippedGlassesId)
            setProperty("equippedNeckId", snapshot.equippedNeckId)
            setProperty("soundMuted", if (snapshot.soundMuted) "1" else "0")
            setProperty("fpsCap", snapshot.fpsCap.coerceIn(10, 120).toString())
            setProperty("petScale", snapshot.petScale.coerceIn(0.5f, 2.0f).toString())
            setProperty("alwaysOnTop", if (snapshot.alwaysOnTop) "1" else "0")
            setProperty("alwaysOnTopInFullscreen", if (snapshot.alwaysOnTopInFullscreen) "1" else "0")
            setProperty("hoverOpacity", snapshot.hoverOpacity.coerceIn(0.2f, 1.0f).toString())
            setProperty("hoverFadeSeconds", snapshot.hoverFadeSeconds.coerceIn(0.0f, 2.0f).toString())
            setProperty("gameModeEnabled", if (snapshot.gameModeEnabled) "1" else "0")
            setProperty("autoGameModeOnFullscreen", if (snapshot.autoGameModeOnFullscreen) "1" else "0")
            setProperty("weekStartsOnSunday", if (snapshot.weekStartsOnSunday) "1" else "0")
            setProperty("autoBackupIntervalMinutes", snapshot.autoBackupIntervalMinutes.coerceIn(0, 60).toString())
            setProperty("maxBackupCount", snapshot.maxBackupCount.coerceIn(1, 1000).toString())
            setProperty("languageCode", snapshot.languageCode)
            setProperty("totalUptimeSeconds", snapshot.totalUptimeSeconds.coerceAtLeast(0L).toString())
            setProperty("offlineActivityResumeMode", snapshot.offlineActivityResumeMode)
            setProperty("ownerName", snapshot.ownerName)
            setProperty("ownerBirthday", snapshot.ownerBirthday)
            setProperty("speechBubbleEnabled", if (snapshot.speechBubbleEnabled) "1" else "0")
            setProperty("controllerInputEnabled", if (snapshot.controllerInputEnabled) "1" else "0")
            setProperty("lastBirthdayGiftYear", snapshot.lastBirthdayGiftYear.toString())
            setProperty("lastHolidayGiftKey", snapshot.lastHolidayGiftKey)
            setProperty("unlockedAchievementsEncoded", snapshot.unlockedAchievementsEncoded)
            setProperty("discoveredItemsEncoded", snapshot.discoveredItemsEncoded)
            setProperty("discoveredLocationsEncoded", snapshot.discoveredLocationsEncoded)
            setProperty("completedExpeditionsCount", snapshot.completedExpeditionsCount.toString())
            setProperty("masterVolume", snapshot.masterVolume.coerceIn(0f, 1f).toString())
            setProperty("petSoundVolume", snapshot.petSoundVolume.coerceIn(0f, 1f).toString())
            setProperty("uiSoundVolume", snapshot.uiSoundVolume.coerceIn(0f, 1f).toString())
            setProperty("themeId", snapshot.themeId)
            setProperty("customThemePrimaryHex", snapshot.customThemePrimaryHex.toString())
            setProperty("customThemeSecondaryHex", snapshot.customThemeSecondaryHex.toString())
            setProperty("customThemeBackgroundHex", snapshot.customThemeBackgroundHex.toString())
            setProperty("customThemeCardHex", snapshot.customThemeCardHex.toString())
            setProperty("hoverMenuCategoriesEncoded", if (snapshot.hoverMenuCategoriesEncoded.isEmpty()) "__NONE__" else snapshot.hoverMenuCategoriesEncoded)
            setProperty("receiveBetaUpdates", if (snapshot.receiveBetaUpdates) "1" else "0")
            setProperty("scheduleEncoded", snapshot.scheduleEncoded)
            setProperty("disabledModsEncoded", snapshot.disabledModsEncoded)
            setProperty("inventoryEncoded", snapshot.inventoryEncoded)
            setProperty("starredEncoded", snapshot.starredEncoded)
            setProperty("activeExpeditionEncoded", snapshot.activeExpeditionEncoded)
            setProperty("lastSavedAtMs", snapshot.lastSavedAtMs.toString())
            setProperty("lastStokeMs", snapshot.lastStokeMs.toString())
            setProperty("crc32", crc.toString())
        }
        saveFile.parentFile?.mkdirs()
        saveFile.bufferedWriter(StandardCharsets.UTF_8).use { writer ->
            props.store(writer, "NeiLouMei Save Data")
        }
    }
}
