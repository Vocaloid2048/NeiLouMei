package com.voc2048.neiloumei.mod

import com.voc2048.neiloumei.core.economy.ShopItem
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.LoadedMod
import com.voc2048.neiloumei.core.mod.ModActivityDef
import com.voc2048.neiloumei.core.mod.ModFeature
import com.voc2048.neiloumei.core.mod.ModManifest
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.mod.ModSkinDef
import com.voc2048.neiloumei.save.AppDataPaths
import java.io.File
import java.nio.charset.StandardCharsets

/**
 * 第三方 Mod 掃描與載入器：掃描 `mods/<mod_folder>/mod.json` 並註冊至 `ModRegistry`。
 * Third-party mod loader scanning `mods/<mod_folder>/mod.json` into `ModRegistry`.
 */
internal object DesktopModLoader {

    fun modsDirectory(): File = AppDataPaths.defaultModsDir()

    fun ensureSpecDoc() {
        val dir = modsDirectory()
        val specFile = File(dir, "MOD_SPEC.md")
        if (!specFile.exists()) {
            runCatching {
                specFile.writeText(
                    """
                    # 你滷味 (NeiLouMei) 第三方 Mod 標準 (`mod.json`)

                    將您的 Mod 放入此目錄下的獨立子資料夾（例如 `mods/my_tea_mod/mod.json`）：

                    ```json
                    {
                      "id": "my_tea_mod",
                      "name": "珍珠奶茶擴充包",
                      "version": "1.0.0",
                      "author": "YourName",
                      "description": "新增珍奶食物、休息活動與自訂方團團皮膚",
                      "minCoreVersion": "1.0.0",
                      "icon": "icon.png",
                      "features": ["自訂食譜", "特色皮膚"],
                      "items": [
                        {
                          "id": "mod_boba_tea",
                          "name": "黑糖珍奶",
                          "category": "FOOD",
                          "price": 20,
                          "description": "喝一口心情大好。",
                          "tempDelta": 5.0,
                          "moodDelta": 25
                        }
                      ],
                      "activities": [
                        {
                          "id": "mod_tea_break",
                          "title": "喝珍奶",
                          "brothPerMin": 2.2,
                          "baseHeatCostPerMin": 1.2,
                          "isEndless": false
                        }
                      ],
                      "skins": [
                        {
                          "id": "mod_boba_dango",
                          "displayName": "珍奶團團",
                          "bodyHex": "#F5D9A6",
                          "eyeHex": "#4A3222",
                          "footHex": "#8C5A34",
                          "earHex": "#D9924A"
                        }
                      ]
                    }
                    ```
                    """.trimIndent(),
                    StandardCharsets.UTF_8,
                )
            }
        }
    }

    fun scanAndLoad(): List<LoadedMod> {
        ensureSpecDoc()
        I18n.clearModOverrides()
        val dir = modsDirectory()
        val subDirs = dir.listFiles { f -> f.isDirectory } ?: return emptyList()
        val loaded = subDirs.mapNotNull { modDir ->
            val manifestFile = File(modDir, "mod.json")
            if (!manifestFile.exists()) return@mapNotNull null
            runCatching { parseModJson(manifestFile, modDir.absolutePath) }.getOrNull()
        }
        ModRegistry.setExternalMods(loaded)
        return ModRegistry.allMods()
    }

    private fun parseModJson(file: File, sourcePath: String): LoadedMod? {
        val raw = file.readText(StandardCharsets.UTF_8)
        val root = MiniJsonParser(raw).parseValue() as? Map<*, *> ?: return null
        val id = (root["id"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val name = (root["name"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: id
        val version = (root["version"] as? String) ?: "1.0.0"
        val author = (root["author"] as? String) ?: "Unknown"
        val description = (root["description"] as? String) ?: ""
        val minCore = (root["minCoreVersion"] as? String) ?: "1.0.0"
        val iconFile = (root["icon"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: "icon.png"
        val rawFeatures = ((root["features"] as? List<*>) ?: (root["categories"] as? List<*>))
            ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
            ?: emptyList()
        val declaredFeatures = mutableListOf<ModFeature>()
        val customFeatureLabels = mutableListOf<String>()
        rawFeatures.forEach { rawLabel ->
            val matched = ModFeature.fromRawOrNull(rawLabel)
            if (matched != null) {
                declaredFeatures += matched
            } else {
                customFeatureLabels += rawLabel
            }
        }
        val hasPetLogic = (root["hasPetLogic"] as? Boolean == true) ||
            (root["petLogic"] != null) ||
            (root["logic"] != null)
        if (hasPetLogic && ModFeature.PET_LOGIC !in declaredFeatures) {
            declaredFeatures += ModFeature.PET_LOGIC
        }

        // 支援 Mod 新增語言與翻譯鍵值
        (root["languages"] as? List<*>)?.forEach { entry ->
            val m = entry as? Map<*, *> ?: return@forEach
            val code = (m["code"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
            val displayName = (m["name"] as? String)?.trim()?.ifEmpty { code } ?: code
            val trMap = (m["translations"] as? Map<*, *>)?.entries
                ?.mapNotNull { (k, v) -> (k as? String)?.let { ks -> (v as? String)?.let { vs -> ks to vs } } }
                ?.toMap() ?: emptyMap()
            I18n.registerModLanguage(code, displayName, trMap)
        }
        (root["translations"] as? Map<*, *>)?.forEach { (langKey, entriesRaw) ->
            val code = (langKey as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
            val trMap = (entriesRaw as? Map<*, *>)?.entries
                ?.mapNotNull { (k, v) -> (k as? String)?.let { ks -> (v as? String)?.let { vs -> ks to vs } } }
                ?.toMap() ?: emptyMap()
            I18n.registerModTranslations(code, trMap)
        }

        val items = (root["items"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val itemId = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val itemName = (m["name"] as? String)?.takeIf { it.isNotBlank() } ?: itemId
            ShopItem(
                id = itemId,
                name = itemName,
                category = ModRegistry.parseShopCategory((m["category"] as? String) ?: "FOOD"),
                price = (m["price"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 10,
                description = (m["description"] as? String) ?: "",
                tempDelta = (m["tempDelta"] as? Number)?.toDouble() ?: 0.0,
                moodDelta = (m["moodDelta"] as? Number)?.toInt() ?: 0,
                brothBonus = (m["brothBonus"] as? Number)?.toInt() ?: 0,
            )
        } ?: emptyList()

        val activities = (root["activities"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val actId = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val title = (m["title"] as? String)?.takeIf { it.isNotBlank() } ?: actId
            ModActivityDef(
                id = actId,
                title = title,
                brothPerMin = (m["brothPerMin"] as? Number)?.toDouble()?.coerceAtLeast(0.1) ?: 1.5,
                baseHeatCostPerMin = (m["baseHeatCostPerMin"] as? Number)?.toDouble()?.coerceIn(0.0, 5.0) ?: 1.5,
                isEndless = (m["isEndless"] as? Boolean) ?: false,
            )
        } ?: emptyList()

        val skins = (root["skins"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val skinId = (m["id"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val displayName = (m["displayName"] as? String)?.takeIf { it.isNotBlank() } ?: skinId
            val spriteRel = ((m["spriteSheet"] as? String) ?: (m["image"] as? String))?.trim()?.takeIf { it.isNotEmpty() }
            val resolvedSprite = spriteRel?.let { rel ->
                File(sourcePath, rel).takeIf { it.exists() && it.isFile }?.absolutePath
            }
            ModSkinDef(
                id = skinId,
                displayName = displayName,
                bodyHex = parseHexColor(m["bodyHex"] as? String, 0xFFF4F1DBL),
                eyeHex = parseHexColor(m["eyeHex"] as? String, 0xFFA9DFCDL),
                footHex = parseHexColor(m["footHex"] as? String, 0xFF606366L),
                earHex = parseHexColor(m["earHex"] as? String, 0xFF9C3E42L),
                spriteSheetPath = resolvedSprite,
                frameWidth = (m["frameWidth"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 64,
                frameHeight = (m["frameHeight"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 64,
                frameCount = (m["frameCount"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1,
            )
        } ?: emptyList()

        val dialoguesRaw = root["dialogues"] as? Map<*, *>
        val dialogues = dialoguesRaw?.entries?.mapNotNull { (k, v) ->
            val key = (k as? String)?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val lines = (v as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                ?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            key to lines
        }?.toMap() ?: emptyMap()

        val soundsRaw = root["sounds"] as? Map<*, *>
        val sounds = soundsRaw?.entries?.mapNotNull { (k, v) ->
            val key = (k as? String)?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val rel = (v as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val file = File(sourcePath, rel).takeIf { it.exists() && it.isFile } ?: return@mapNotNull null
            key to file.absolutePath
        }?.toMap() ?: emptyMap()

        return LoadedMod(
            manifest = ModManifest(
                id = id,
                name = name,
                version = version,
                author = author,
                description = description,
                minCoreVersion = minCore,
                isBuiltin = false,
                iconFile = iconFile,
                declaredFeatures = declaredFeatures,
                customFeatureLabels = customFeatureLabels,
            ),
            items = items,
            activities = activities,
            skins = skins,
            dialogues = dialogues,
            sounds = sounds,
            sourcePath = sourcePath,
        )
    }

    private fun parseHexColor(raw: String?, fallback: Long): Long {
        if (raw.isNullOrBlank()) return fallback
        val clean = raw.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        val rgb = clean.toLongOrNull(16) ?: return fallback
        return if (clean.length <= 6) (0xFF000000L or rgb) else rgb
    }
}

private class MiniJsonParser(private val src: String) {
    private var idx = 0

    fun parseValue(): Any? {
        skipWs()
        if (idx >= src.length) return null
        return when (val ch = src[idx]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't', 'f' -> parseBoolean()
            'n' -> {
                idx += 4
                null
            }
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected char '$ch' at $idx")
        }
    }

    private fun parseObject(): Map<String, Any?> {
        idx++ // {
        val map = linkedMapOf<String, Any?>()
        skipWs()
        if (idx < src.length && src[idx] == '}') {
            idx++
            return map
        }
        while (idx < src.length) {
            skipWs()
            val key = parseString()
            skipWs()
            if (idx < src.length && src[idx] == ':') idx++
            val value = parseValue()
            map[key] = value
            skipWs()
            if (idx < src.length && src[idx] == ',') {
                idx++
            } else {
                if (idx < src.length && src[idx] == '}') idx++
                break
            }
        }
        return map
    }

    private fun parseArray(): List<Any?> {
        idx++ // [
        val list = mutableListOf<Any?>()
        skipWs()
        if (idx < src.length && src[idx] == ']') {
            idx++
            return list
        }
        while (idx < src.length) {
            list.add(parseValue())
            skipWs()
            if (idx < src.length && src[idx] == ',') {
                idx++
            } else {
                if (idx < src.length && src[idx] == ']') idx++
                break
            }
        }
        return list
    }

    private fun parseString(): String {
        idx++ // "
        val sb = StringBuilder()
        while (idx < src.length) {
            val ch = src[idx++]
            if (ch == '"') return sb.toString()
            if (ch == '\\' && idx < src.length) {
                when (val esc = src[idx++]) {
                    '"', '\\', '/' -> sb.append(esc)
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        val hex = src.substring(idx, (idx + 4).coerceAtMost(src.length))
                        hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                        idx += 4
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseBoolean(): Boolean {
        return if (src.startsWith("true", idx)) {
            idx += 4
            true
        } else {
            idx += 5
            false
        }
    }

    private fun parseNumber(): Number {
        val start = idx
        while (idx < src.length && src[idx] in "0123456789.-+eE") idx++
        val token = src.substring(start, idx)
        return if (token.contains('.') || token.contains('e') || token.contains('E')) {
            token.toDoubleOrNull() ?: 0.0
        } else {
            token.toLongOrNull() ?: 0L
        }
    }

    private fun skipWs() {
        while (idx < src.length && src[idx].isWhitespace()) idx++
    }
}
