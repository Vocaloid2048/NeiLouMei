package com.voc2048.neiloumei.core.i18n

data class AppLanguageDef(
    val code: String,
    val displayName: String,
    val isBuiltin: Boolean = true,
)

/**
 * 多語言與模組翻譯註冊表：內建四種語言由獨立 JSON 資源檔 (`i18n/<lang>.json`) 打包載入，方便 Crowdin 翻譯；同時支援第三方 Mod 擴充新語言與鍵值。
 * Crowdin-friendly bundled JSON i18n loader with mod-extensible languages and translation keys.
 */
object I18n {
    val builtinLanguages = listOf(
        AppLanguageDef("zh_TW", "繁體中文", true),
        AppLanguageDef("zh_HK", "粵語", true),
        AppLanguageDef("zh_CN", "简体中文", true),
        AppLanguageDef("en", "English", true),
    )

    private val cachedBuiltinTables = mutableMapOf<String, Map<String, String>>()
    private val modLanguages = linkedMapOf<String, AppLanguageDef>()
    private val modTranslations = linkedMapOf<String, MutableMap<String, String>>()

    fun clearModOverrides() {
        modLanguages.clear()
        modTranslations.clear()
    }

    fun registerModLanguage(code: String, displayName: String, entries: Map<String, String> = emptyMap()) {
        val clean = code.trim()
        if (clean.isEmpty()) return
        if (builtinLanguages.none { it.code.equals(clean, ignoreCase = true) }) {
            modLanguages[clean] = AppLanguageDef(clean, displayName.ifBlank { clean }, isBuiltin = false)
        }
        if (entries.isNotEmpty()) {
            registerModTranslations(clean, entries)
        }
    }

    fun registerModTranslations(code: String, entries: Map<String, String>) {
        val clean = code.trim()
        if (clean.isEmpty() || entries.isEmpty()) return
        val map = modTranslations.getOrPut(clean) { linkedMapOf() }
        entries.forEach { (k, v) ->
            if (k.isNotBlank()) map[k] = v
        }
    }

    fun availableLanguages(): List<AppLanguageDef> = builtinLanguages + modLanguages.values

    fun resolveSystemLanguageCode(language: String, country: String, script: String = ""): String {
        val lang = language.lowercase()
        val ctry = country.uppercase()
        val scr = script.lowercase()
        return when {
            lang.startsWith("en") -> "en"
            lang == "yue" || (lang == "zh" && (ctry == "HK" || ctry == "MO")) -> "zh_HK"
            lang == "zh" && (ctry == "CN" || ctry == "SG" || scr == "hans") -> "zh_CN"
            else -> "zh_TW"
        }
    }

    fun effectiveLanguage(savedCode: String, sysLanguage: String, sysCountry: String, sysScript: String = ""): String {
        if (savedCode.isNotBlank()) return savedCode
        return resolveSystemLanguageCode(sysLanguage, sysCountry, sysScript)
    }

    fun t(key: String, langCode: String): String {
        modTranslations[langCode]?.get(key)?.let { return it }
        loadBuiltinTable(langCode)[key]?.let { return it }
        modTranslations["zh_TW"]?.get(key)?.let { return it }
        return loadBuiltinTable("zh_TW")[key] ?: key
    }

    private fun loadBuiltinTable(code: String): Map<String, String> {
        cachedBuiltinTables[code]?.let { return it }
        val json = loadBundledI18nJson(code)
        val parsed = if (json != null) parseFlatJson(json) else emptyMap()
        cachedBuiltinTables[code] = parsed
        return parsed
    }

    internal fun parseFlatJson(raw: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        val pairRegex = Regex(""""((?:[^"\\]|\\.)*)"\s*:\s*"((?:[^"\\]|\\.)*)"""")
        pairRegex.findAll(raw).forEach { m ->
            val k = unescapeJson(m.groupValues[1])
            val v = unescapeJson(m.groupValues[2])
            if (k.isNotEmpty()) result[k] = v
        }
        return result
    }

    private fun unescapeJson(s: String): String {
        if (!s.contains('\\')) return s
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (val next = s[i + 1]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }
}
