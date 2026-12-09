package com.voc2048.neiloumei.core.mod

import com.voc2048.neiloumei.core.economy.ShopCategory
import com.voc2048.neiloumei.core.economy.ShopItem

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
    val declaredFeatures: List<String> = emptyList(),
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
)

data class LoadedMod(
    val manifest: ModManifest,
    val items: List<ShopItem> = emptyList(),
    val activities: List<ModActivityDef> = emptyList(),
    val skins: List<ModSkinDef> = emptyList(),
    val sourcePath: String = "",
) {
    val itemCount: Int get() = items.size
    val activityCount: Int get() = activities.size
    val skinCount: Int get() = skins.size

    fun detectedCategories(): List<String> {
        val tags = linkedSetOf<String>()
        manifest.declaredFeatures.map { it.trim() }.filter { it.isNotEmpty() }.forEach { tags.add(it) }
        if (manifest.isBuiltin) {
            tags.add("核心狀態機")
            tags.add("經濟與獎勵")
            tags.add("承載物與飾物")
        }
        if (skins.isNotEmpty()) tags.add("角色皮膚")
        if (items.isNotEmpty()) {
            items.map { it.category }.distinct().forEach { cat ->
                tags.add(if (cat == ShopCategory.MYSTERY) "神秘道具" else cat.title)
            }
        }
        if (activities.isNotEmpty()) tags.add("活動")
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

    val builtinMod = LoadedMod(
        manifest = ModManifest(
            id = BUILTIN_MOD_ID,
            name = "「你滷味」本體內容包",
            version = "1.0.0",
            author = "Vocaloid2048",
            description = "包含阿茶與 22 位方團團角色、5 種承載物、三槽位飾物、商店道具與 9 種日常活動。",
            minCoreVersion = CORE_VERSION,
            isBuiltin = true,
        ),
        sourcePath = "builtin://core",
    )

    private var externalMods: List<LoadedMod> = emptyList()

    fun setExternalMods(mods: List<LoadedMod>) {
        externalMods = mods.filter { !it.manifest.isBuiltin && it.manifest.id != BUILTIN_MOD_ID }
    }

    fun allMods(): List<LoadedMod> = listOf(builtinMod) + externalMods

    fun activeExternalMods(disabledModIds: Set<String>): List<LoadedMod> =
        externalMods.filter { it.manifest.id !in disabledModIds }

    fun activeCustomItems(disabledModIds: Set<String>): List<ShopItem> =
        activeExternalMods(disabledModIds).flatMap { it.items }

    fun activeCustomActivities(disabledModIds: Set<String>): List<ModActivityDef> =
        activeExternalMods(disabledModIds).flatMap { it.activities }

    fun activeCustomSkins(disabledModIds: Set<String>): List<ModSkinDef> =
        activeExternalMods(disabledModIds).flatMap { it.skins }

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
