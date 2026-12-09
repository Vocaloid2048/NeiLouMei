package com.voc2048.neiloumei.core.i18n

data class AppLanguageDef(
    val code: String,
    val displayName: String,
    val isBuiltin: Boolean = true,
)

/**
 * 多語言與模組翻譯註冊表：內建四種語言以編譯期常數儲存，同時支援第三方 Mod 擴充新語言與鍵值。
 * Built-in compiled i18n registry (zh_TW, zh_HK, zh_CN, en) with mod-extensible languages and keys.
 */
object I18n {
    val builtinLanguages = listOf(
        AppLanguageDef("zh_TW", "繁體中文", true),
        AppLanguageDef("zh_HK", "粵語", true),
        AppLanguageDef("zh_CN", "简体中文", true),
        AppLanguageDef("en", "English", true),
    )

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
        builtinTables[langCode]?.get(key)?.let { return it }
        modTranslations["zh_TW"]?.get(key)?.let { return it }
        return zhTw[key] ?: key
    }

    private val zhTw = mapOf(
        "menu.feed" to "投餵",
        "menu.activity" to "活動",
        "menu.schedule" to "日程",
        "menu.appearance" to "外觀",
        "menu.mods" to "模組",
        "menu.backup" to "備份",
        "menu.settings" to "設定",
        "menu.title" to "功能選單",
        "settings.search_hint" to "搜尋設定項目（例如：幀率、縮放、置頂、備份、語言、關於...）",
        "settings.cat.all" to "全部",
        "settings.cat.window" to "視窗與外觀",
        "settings.cat.performance" to "效能與音效",
        "settings.cat.backup_lang" to "備份與語言",
        "settings.cat.schedule_social" to "排程與互動",
        "settings.cat.system" to "寵物與系統",
        "settings.cat.about" to "關於",
        "settings.sub.window_behavior" to "視窗行為與透明度",
        "settings.sub.pet_scale" to "尺寸與縮放",
        "settings.sub.performance" to "效能與幀率節流",
        "settings.sub.audio" to "音效控制",
        "settings.sub.backup" to "自動備份排程",
        "settings.sub.language" to "介面語言",
        "settings.sub.schedule_social" to "排程與社交整合",
        "settings.sub.pet_profile" to "桌寵檔案與系統整合",
        "settings.sub.about" to "關於本應用程式",
        "settings.language.title" to "顯示語言",
        "settings.language.auto" to "跟隨系統",
        "settings.hover_fade.title" to "滑鼠懸浮透明漸變時間",
        "about.version" to "版本號（組建號）",
        "about.author_repo" to "作者與 GitHub Repo",
        "about.device" to "設備相關資訊",
        "about.uptime" to "執行總時數",
        "about.memory" to "當前記憶體用量",
        "about.disclaimer" to "免責聲明",
        "about.libraries" to "使用之開源函式庫",
        "about.libraries.btn" to "查看函式庫列表",
    )

    private val zhHk = mapOf(
        "menu.feed" to "餵食",
        "menu.activity" to "活動",
        "menu.schedule" to "日程",
        "menu.appearance" to "外觀",
        "menu.mods" to "模組",
        "menu.backup" to "備份",
        "menu.settings" to "設定",
        "menu.title" to "功能選單",
        "settings.search_hint" to "搜尋設定項目（例如：幀率、縮放、置頂、備份、語言、關於...）",
        "settings.cat.all" to "全部",
        "settings.cat.window" to "視窗同外觀",
        "settings.cat.performance" to "效能同音效",
        "settings.cat.backup_lang" to "備份同語言",
        "settings.cat.schedule_social" to "排程同互動",
        "settings.cat.system" to "寵物同系統",
        "settings.cat.about" to "關於",
        "settings.sub.window_behavior" to "視窗行為同透明度",
        "settings.sub.pet_scale" to "大細同縮放",
        "settings.sub.performance" to "效能同幀率上限",
        "settings.sub.audio" to "音效控制",
        "settings.sub.backup" to "自動備份排程",
        "settings.sub.language" to "介面語言",
        "settings.sub.schedule_social" to "排程同社交整合",
        "settings.sub.pet_profile" to "桌寵資料同系統設定",
        "settings.sub.about" to "關於呢個程式",
        "settings.language.title" to "顯示語言",
        "settings.language.auto" to "跟隨系統",
        "settings.hover_fade.title" to "滑鼠移入透明漸變時間",
        "about.version" to "版本號（組建號）",
        "about.author_repo" to "作者同 GitHub Repo",
        "about.device" to "裝置相關資訊",
        "about.uptime" to "累計運行時間",
        "about.memory" to "目前記憶體用量",
        "about.disclaimer" to "免責聲明",
        "about.libraries" to "用到嘅開源函式庫",
        "about.libraries.btn" to "睇函式庫列表",
    )

    private val zhCn = mapOf(
        "menu.feed" to "投喂",
        "menu.activity" to "活动",
        "menu.schedule" to "日程",
        "menu.appearance" to "外观",
        "menu.mods" to "模组",
        "menu.backup" to "备份",
        "menu.settings" to "设置",
        "menu.title" to "功能菜单",
        "settings.search_hint" to "搜索设置项目（例如：帧率、缩放、置顶、备份、语言、关于...）",
        "settings.cat.all" to "全部",
        "settings.cat.window" to "窗口与外观",
        "settings.cat.performance" to "性能与音效",
        "settings.cat.backup_lang" to "备份与语言",
        "settings.cat.schedule_social" to "排程与互动",
        "settings.cat.system" to "宠物与系统",
        "settings.cat.about" to "关于",
        "settings.sub.window_behavior" to "窗口行为与透明度",
        "settings.sub.pet_scale" to "尺寸与缩放",
        "settings.sub.performance" to "性能与帧率限制",
        "settings.sub.audio" to "音效控制",
        "settings.sub.backup" to "自动备份排程",
        "settings.sub.language" to "界面语言",
        "settings.sub.schedule_social" to "排程与社交集成",
        "settings.sub.pet_profile" to "桌宠档案与系统集成",
        "settings.sub.about" to "关于本应用",
        "settings.language.title" to "显示语言",
        "settings.language.auto" to "跟随系统",
        "settings.hover_fade.title" to "鼠标悬停透明渐变时间",
        "about.version" to "版本号（构建号）",
        "about.author_repo" to "作者与 GitHub 仓库",
        "about.device" to "设备相关信息",
        "about.uptime" to "累计运行时长",
        "about.memory" to "当前内存占用",
        "about.disclaimer" to "免责声明",
        "about.libraries" to "使用的开源库",
        "about.libraries.btn" to "查看开源库列表",
    )

    private val en = mapOf(
        "menu.feed" to "Feed",
        "menu.activity" to "Activity",
        "menu.schedule" to "Schedule",
        "menu.appearance" to "Style",
        "menu.mods" to "Mods",
        "menu.backup" to "Backup",
        "menu.settings" to "Settings",
        "menu.title" to "Menu",
        "settings.search_hint" to "Search settings (e.g. FPS, scale, top, backup, language, about...)",
        "settings.cat.all" to "All",
        "settings.cat.window" to "Window & Look",
        "settings.cat.performance" to "Perf & Audio",
        "settings.cat.backup_lang" to "Backup & Lang",
        "settings.cat.schedule_social" to "Schedule & Social",
        "settings.cat.system" to "Pet & System",
        "settings.cat.about" to "About",
        "settings.sub.window_behavior" to "Window Behavior & Opacity",
        "settings.sub.pet_scale" to "Size & Scaling",
        "settings.sub.performance" to "Performance & Frame Rate",
        "settings.sub.audio" to "Audio Controls",
        "settings.sub.backup" to "Auto Backup Schedule",
        "settings.sub.language" to "Display Language",
        "settings.sub.schedule_social" to "Schedule & Social Integration",
        "settings.sub.pet_profile" to "Pet Profile & System",
        "settings.sub.about" to "About NeiLouMei",
        "settings.language.title" to "Language",
        "settings.language.auto" to "Follow System",
        "settings.hover_fade.title" to "Hover Opacity Fade Duration",
        "about.version" to "Version (Build)",
        "about.author_repo" to "Author & GitHub Repo",
        "about.device" to "Device Info",
        "about.uptime" to "Total Runtime",
        "about.memory" to "Current Memory Usage",
        "about.disclaimer" to "Disclaimer",
        "about.libraries" to "Open Source Libraries",
        "about.libraries.btn" to "View Libraries",
    )

    private val builtinTables = mapOf(
        "zh_TW" to zhTw,
        "zh_HK" to zhHk,
        "zh_CN" to zhCn,
        "en" to en,
    )
}
