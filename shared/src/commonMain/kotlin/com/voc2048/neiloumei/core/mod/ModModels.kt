package com.voc2048.neiloumei.core.mod

import androidx.compose.ui.graphics.ImageBitmap
import com.voc2048.neiloumei.core.dialogue.DialogueTrigger
import com.voc2048.neiloumei.core.economy.ShopCategory
import com.voc2048.neiloumei.core.economy.ShopItem

/**
 * 模組功能／類別標準列舉（可隨核心擴充；第三方 Mod 亦可額外申報自訂類別名稱）。
 * Standard mod feature/category enum; third-party mods may also declare custom category labels.
 */
enum class ModFeature(val title: String) {
    PET_LOGIC("桌寵邏輯"),
    ECONOMY_REWARDS("經濟與獎勵"),
    CARRIER("承載物"),
    ACCESSORY("飾物"),
    SKIN("角色皮膚"),
    FOOD("食物"),
    FUEL("燃料"),
    BROTH_BASE("湯料"),
    GIFT("禮物"),
    TONIC("補品"),
    MYSTERY("神秘道具"),
    ACTIVITY("活動"),
    SCHEDULE("日程表");

    companion object {
        fun fromRawOrNull(raw: String): ModFeature? {
            val key = raw.trim()
            if (key.isEmpty()) return null
            return entries.firstOrNull {
                it.name.equals(key, ignoreCase = true) || it.title == key
            }
        }
    }
}

/**
 * Mod 清單資訊（對齊第三方 Mod `mod.json` 標準）。
 * Mod manifest metadata matching the third-party `mod.json` specification.
 */
data class ModManifest(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val author: String = "Unknown",
    val description: String = "",
    val minCoreVersion: String = "1.0.0",
    val isBuiltin: Boolean = false,
    val iconFile: String = "icon.png",
    val declaredFeatures: List<ModFeature> = emptyList(),
    val customFeatureLabels: List<String> = emptyList(),
)

data class ModActivityDef(
    val id: String,
    val title: String,
    val brothPerMin: Double,
    val baseHeatCostPerMin: Double,
    val isEndless: Boolean = false,
)

data class ModSkinDef(
    val id: String,
    val displayName: String,
    val bodyHex: Long = 0xFFF4F1DBL,
    val eyeHex: Long = 0xFFA9DFCDL,
    val footHex: Long = 0xFF606366L,
    val earHex: Long = 0xFF9C3E42L,
    val spriteSheetPath: String? = null,
    val frameWidth: Int = 64,
    val frameHeight: Int = 64,
    val frameCount: Int = 1,
)

data class LoadedMod(
    val manifest: ModManifest,
    val items: List<ShopItem> = emptyList(),
    val activities: List<ModActivityDef> = emptyList(),
    val skins: List<ModSkinDef> = emptyList(),
    val dialogues: Map<String, List<String>> = emptyMap(),
    val sounds: Map<String, String> = emptyMap(),
    val sourcePath: String = "",
) {
    val itemCount: Int get() = items.size
    val activityCount: Int get() = activities.size
    val skinCount: Int get() = skins.size

    fun detectedCategories(): List<String> {
        val tags = linkedSetOf<String>()
        manifest.declaredFeatures.forEach { tags.add(it.title) }
        manifest.customFeatureLabels.map { it.trim() }.filter { it.isNotEmpty() }.forEach { tags.add(it) }
        if (skins.isNotEmpty()) tags.add(ModFeature.SKIN.title)
        if (items.isNotEmpty()) {
            items.map { it.category }.distinct().forEach { cat ->
                tags.add(if (cat == ShopCategory.MYSTERY) ModFeature.MYSTERY.title else cat.title)
            }
        }
        if (activities.isNotEmpty()) tags.add(ModFeature.ACTIVITY.title)
        return tags.toList()
    }
}

/**
 * 中央模組註冊表：管理「本體內容 Mod」與已掃描的第三方 Mod，並依停用清單過濾可用項目。
 * Central mod registry managing the built-in content pack and external mods.
 */
object ModRegistry {
    const val CORE_VERSION = "1.0.0"
    const val BUILTIN_MOD_ID = "builtin_neiloumei_core"
    const val SCHEDULE_MOD_ID = "builtin_neiloumei_schedule"

    val builtinMod = LoadedMod(
        manifest = ModManifest(
            id = BUILTIN_MOD_ID,
            name = "「你滷味」本體內容包",
            version = "1.0.0",
            author = "Vocaloid2048",
            description = "提供「你滷味」完整核心體驗：包含角色互動、加熱熬煮、經濟商店、飾物換裝與多項日常活動／出遊。",
            minCoreVersion = CORE_VERSION,
            isBuiltin = true,
            declaredFeatures = listOf(
                ModFeature.PET_LOGIC,
                ModFeature.ECONOMY_REWARDS,
                ModFeature.CARRIER,
                ModFeature.ACCESSORY,
                ModFeature.SKIN,
                ModFeature.FOOD,
                ModFeature.FUEL,
                ModFeature.BROTH_BASE,
                ModFeature.GIFT,
                ModFeature.TONIC,
                ModFeature.MYSTERY,
                ModFeature.ACTIVITY,
            ),
        ),
        sourcePath = "builtin://core",
    )

    val builtinScheduleMod = LoadedMod(
        manifest = ModManifest(
            id = SCHEDULE_MOD_ID,
            name = "日程表模組",
            version = "1.0.0",
            author = "Vocaloid2048",
            description = "提供可拖放式週課表時間表、重疊時段自動裁切與每日定時觸發活動／出遊（預設啟用，可自由開關）。",
            minCoreVersion = CORE_VERSION,
            isBuiltin = false,
            declaredFeatures = listOf(ModFeature.SCHEDULE, ModFeature.PET_LOGIC),
        ),
        sourcePath = "builtin://schedule",
    )

    private var externalMods: List<LoadedMod> = emptyList()
    var spriteImageLoader: ((String) -> ImageBitmap?)? = null

    fun setExternalMods(mods: List<LoadedMod>) {
        externalMods = mods.filter {
            !it.manifest.isBuiltin &&
                it.manifest.id != BUILTIN_MOD_ID &&
                it.manifest.id != SCHEDULE_MOD_ID
        }
    }

    fun allMods(): List<LoadedMod> = listOf(builtinMod, builtinScheduleMod) + externalMods

    fun isScheduleEnabled(disabledModIds: Set<String>): Boolean = SCHEDULE_MOD_ID !in disabledModIds

    fun activeExternalMods(disabledModIds: Set<String>): List<LoadedMod> =
        externalMods.filter { it.manifest.id !in disabledModIds }

    fun activeCustomItems(disabledModIds: Set<String>): List<ShopItem> =
        activeExternalMods(disabledModIds).flatMap { it.items }

    fun activeCustomActivities(disabledModIds: Set<String>): List<ModActivityDef> =
        activeExternalMods(disabledModIds).flatMap { it.activities }

    fun activeCustomSkins(disabledModIds: Set<String>): List<ModSkinDef> =
        activeExternalMods(disabledModIds).flatMap { it.skins }

    fun activeCustomDialogues(trigger: DialogueTrigger, disabledModIds: Set<String>): List<String> =
        activeExternalMods(disabledModIds).flatMap { it.dialogues[trigger.name].orEmpty() }

    fun activeCustomSoundPath(eventKey: String, disabledModIds: Set<String>): String? =
        activeExternalMods(disabledModIds).firstNotNullOfOrNull { it.sounds[eventKey] }

    fun findCustomItem(id: String, disabledModIds: Set<String> = emptySet()): ShopItem? =
        activeCustomItems(disabledModIds).firstOrNull { it.id == id }

    fun findCustomSkin(id: String): ModSkinDef? =
        externalMods.flatMap { it.skins }.firstOrNull { it.id == id }

    fun parseShopCategory(raw: String): ShopCategory = when (raw.uppercase()) {
        "FUEL", "燃料" -> ShopCategory.FUEL
        "BROTH_BASE", "湯料" -> ShopCategory.BROTH_BASE
        "FOOD", "食物" -> ShopCategory.FOOD
        "GIFT", "禮物" -> ShopCategory.GIFT
        "TONIC", "補品" -> ShopCategory.TONIC
        "MYSTERY", "？？" -> ShopCategory.MYSTERY
        else -> ShopCategory.FOOD
    }
}
