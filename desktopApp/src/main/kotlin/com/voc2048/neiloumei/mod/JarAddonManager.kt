package com.voc2048.neiloumei.mod

import androidx.compose.runtime.Composable
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.NeiLouMeiAddon
import java.io.File
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.ServiceLoader

internal data class LoadedJarAddon(
    val addon: NeiLouMeiAddon,
    val jarFile: File,
    val classLoader: URLClassLoader,
    val cachedJarCopy: File,
    var lastError: String? = null,
)

/**
 * .jar 附加模組熱重載與異常隔離管理器：
 * - 掃描 mods 目錄下的 .jar 並以獨立 URLClassLoader 載入 ServiceLoader<NeiLouMeiAddon>
 * - 透過暫存副本載入避免 Windows 鎖定原 .jar 檔案，支援執行期免重啟熱重載／卸載
 * - 所有生命週期與 UI 呼叫皆包覆 runCatching 異常隔離，單一模組錯誤不影響主程式
 */
internal class JarAddonManager {
    private val loaded = mutableListOf<LoadedJarAddon>()

    fun allLoaded(): List<LoadedJarAddon> = loaded.toList()

    fun activeAddons(disabledModIds: Set<String>): List<LoadedJarAddon> =
        loaded.filter { it.addon.id !in disabledModIds }

    fun ensureBundledAddonsExtracted(modsDir: File) {
        modsDir.mkdirs()
        val bundled = listOf(
            "schedule-addon.jar",
            "pomodoro-addon.jar",
            "music-addon.jar",
            "sysmon-addon.jar",
            "minigame-addon.jar",
        )
        val cl = Thread.currentThread().contextClassLoader ?: JarAddonManager::class.java.classLoader
        bundled.forEach { fileName ->
            val target = File(modsDir, fileName)
            runCatching {
                cl.getResourceAsStream("addons/$fileName")?.use { input ->
                    val bytes = input.readBytes()
                    if (!target.exists() || target.length() != bytes.size.toLong()) {
                        target.writeBytes(bytes)
                    }
                }
            }
        }
    }

    fun reloadAll(modsDir: File, host: AddonHostContext, disabledModIds: Set<String>) {
        unloadAll()
        if (!modsDir.exists() || !modsDir.isDirectory) return
        val jars = modsDir.listFiles { f -> f.isFile && f.extension.equals("jar", ignoreCase = true) }
            ?.sortedBy { it.name.lowercase() }
            ?: return

        jars.forEach { jarFile ->
            runCatching {
                val tempCopy = Files.createTempFile("neiloumei-addon-", ".jar").toFile().apply {
                    deleteOnExit()
                }
                Files.copy(jarFile.toPath(), tempCopy.toPath(), StandardCopyOption.REPLACE_EXISTING)
                val cl = URLClassLoader(arrayOf(tempCopy.toURI().toURL()), JarAddonManager::class.java.classLoader)
                val services = ServiceLoader.load(NeiLouMeiAddon::class.java, cl).toList()
                if (services.isEmpty()) {
                    cl.close()
                    tempCopy.delete()
                } else {
                    services.forEach { addon ->
                        val entry = LoadedJarAddon(
                            addon = addon,
                            jarFile = jarFile,
                            classLoader = cl,
                            cachedJarCopy = tempCopy,
                        )
                        if (addon.id !in disabledModIds) {
                            runCatching { addon.onLoad(host) }
                                .onFailure { entry.lastError = it.message ?: it.javaClass.simpleName }
                        }
                        loaded.add(entry)
                    }
                }
            }
        }
    }

    fun onModToggled(modId: String, enabled: Boolean, host: AddonHostContext) {
        loaded.filter { it.addon.id == modId }.forEach { entry ->
            runCatching {
                if (enabled) entry.addon.onLoad(host) else entry.addon.onUnload()
            }.onFailure {
                entry.lastError = it.message ?: it.javaClass.simpleName
            }
        }
    }

    fun tickAll(host: AddonHostContext, nowMs: Long, disabledModIds: Set<String>) {
        activeAddons(disabledModIds).forEach { entry ->
            runCatching { entry.addon.onTick(host, nowMs) }
                .onFailure { entry.lastError = it.message ?: it.javaClass.simpleName }
        }
    }

    @Composable
    fun RenderSafeTab(entry: LoadedJarAddon, host: AddonHostContext) {
        entry.addon.RenderTabContent(host)
    }

    @Composable
    fun RenderOverlayWidgets(disabledModIds: Set<String>, host: AddonHostContext) {
        activeAddons(disabledModIds).forEach { entry ->
            entry.addon.RenderOverlayWidget(host)
        }
    }

    fun unloadAll() {
        loaded.forEach { entry ->
            runCatching { entry.addon.onUnload() }
            runCatching { entry.classLoader.close() }
            runCatching { entry.cachedJarCopy.delete() }
        }
        loaded.clear()
    }
}
