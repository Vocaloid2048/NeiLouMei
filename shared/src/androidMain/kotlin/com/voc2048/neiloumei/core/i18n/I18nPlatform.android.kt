package com.voc2048.neiloumei.core.i18n

internal actual fun loadBundledI18nJson(code: String): String? {
    val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream("i18n/$code.json")
        ?: return null
    return stream.use { it.readBytes().decodeToString() }
}
