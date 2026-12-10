package com.voc2048.neiloumei.core.i18n

import java.nio.charset.StandardCharsets

internal actual fun loadBundledI18nJson(code: String): String? {
    val path = "i18n/$code.json"
    val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream(path)
        ?: I18n::class.java.classLoader?.getResourceAsStream(path)
        ?: return null
    return stream.use { it.readBytes().toString(StandardCharsets.UTF_8) }
}
