package com.voc2048.neiloumei.ui

import java.util.Properties

internal object AppVersionInfo {
    val version: String
    val buildNumber: Int

    init {
        val props = Properties()
        val stream = Thread.currentThread().contextClassLoader?.getResourceAsStream("version.properties")
            ?: AppVersionInfo::class.java.classLoader?.getResourceAsStream("version.properties")
        if (stream != null) {
            stream.use { props.load(it) }
        }
        version = props.getProperty("appVersion")?.takeIf { it.isNotBlank() } ?: "1.0.0"
        buildNumber = props.getProperty("buildNumber")?.toIntOrNull() ?: 100
    }

    val formatted: String
        get() = "v$version (Build $buildNumber)"
}
