package com.voc2048.neiloumei.addons.sysmon

import com.sun.management.OperatingSystemMXBean
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.AddonSystemStats
import com.voc2048.neiloumei.addon.NeiLouMeiAddon
import java.lang.management.ManagementFactory
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class SystemMonitorJarAddon : NeiLouMeiAddon {
    override val id: String = "builtin.system_monitor"
    override val name: String = "System Monitor"
    override val version: String = "1.1.0"
    override val author: String = "Vocaloid2048"
    override val description: String = "Displays system CPU/GPU usage & temperature and RAM/VRAM usage inside the hover card."
    override val isOfficial: Boolean = true
    override val features: List<String> = listOf("系統監控", "桌寵邏輯")
    override val menuTabTitle: String? = null

    private val isWindows = System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)

    @Volatile
    private var latestStats: AddonSystemStats? = null
    @Volatile
    private var running = false
    private var scheduler: ScheduledExecutorService? = null
    private var lastAlertMs = 0L

    override fun localizedName(langCode: String): String = when {
        langCode.startsWith("en") -> "System Monitor"
        langCode == "zh_CN" -> "系统状态监视"
        else -> "系統狀態監視"
    }

    override fun localizedDescription(langCode: String): String = when {
        langCode.startsWith("en") -> "Displays system CPU/GPU usage & temperature and RAM/VRAM usage in the hover status card."
        langCode == "zh_CN" -> "在悬浮卡片中显示系统 CPU/GPU 使用率与温度、RAM 与 VRAM 用量。"
        else -> "於懸浮卡片中顯示系統 CPU/GPU 使用率與溫度、RAM 與 VRAM 用量。"
    }

    override fun localizedMenuTitle(langCode: String): String? = null

    override fun onLoad(host: AddonHostContext) {
        running = true
        val exec = Executors.newSingleThreadScheduledExecutor { r ->
            Thread(r, "NeiLouMei-SysMonPoller").apply { isDaemon = true }
        }
        scheduler = exec
        exec.scheduleAtFixedRate({
            if (running) {
                runCatching {
                    val stats = sampleSystemStats()
                    latestStats = stats
                    host.updateSystemStats(stats)
                }
            }
        }, 0L, 2500L, TimeUnit.MILLISECONDS)
    }

    override fun onUnload() {
        running = false
        scheduler?.shutdownNow()
        scheduler = null
        latestStats = null
    }

    override fun onTick(host: AddonHostContext, nowMs: Long) {
        val stats = latestStats ?: return
        host.updateSystemStats(stats)
        val ramPct = if (stats.ramTotalGb > 0f) (stats.ramUsedGb / stats.ramTotalGb) * 100f else 0f
        if ((stats.cpuPercent >= 88f || ramPct >= 92f) && nowMs - lastAlertMs >= 180_000L) {
            lastAlertMs = nowMs
            val lang = host.snapshot().langCode
            val msg = when {
                lang.startsWith("en") -> "High system load! CPU ${stats.cpuPercent.roundToInt()}%, RAM ${ramPct.roundToInt()}%"
                lang == "zh_CN" -> "系统负载偏高！CPU ${stats.cpuPercent.roundToInt()}% · RAM ${ramPct.roundToInt()}%"
                else -> "系統負載偏高！CPU ${stats.cpuPercent.roundToInt()}% · RAM ${ramPct.roundToInt()}%"
            }
            host.showBubble(msg)
        }
    }

    private fun sampleSystemStats(): AddonSystemStats {
        var cpuPct = 0f
        var ramUsedGb = 0f
        var ramTotalGb = 0f
        val osBean = ManagementFactory.getOperatingSystemMXBean() as? OperatingSystemMXBean
        if (osBean != null) {
            val load = osBean.cpuLoad
            cpuPct = if (load >= 0.0) (load * 100.0).toFloat().coerceIn(0f, 100f) else (latestStats?.cpuPercent ?: 0f)
            val totalMem = osBean.totalMemorySize.coerceAtLeast(1L)
            val freeMem = osBean.freeMemorySize.coerceIn(0L, totalMem)
            ramTotalGb = totalMem / (1024f * 1024f * 1024f)
            ramUsedGb = (totalMem - freeMem) / (1024f * 1024f * 1024f)
        }

        var gpuPct: Float? = null
        var gpuTemp: Float? = null
        var vramUsedGb: Float? = null
        var vramTotalGb: Float? = null
        var cpuTemp: Float? = null

        if (isWindows) {
            val nv = queryNvidiaSmi()
            if (nv != null) {
                gpuPct = nv.gpuPct
                gpuTemp = nv.gpuTemp
                vramUsedGb = nv.vramUsedGb
                vramTotalGb = nv.vramTotalGb
            } else {
                val wmiGpu = queryWindowsGpuWmi()
                gpuPct = wmiGpu.first
                vramUsedGb = wmiGpu.second
                vramTotalGb = wmiGpu.third
            }
            cpuTemp = queryWindowsCpuTemp()
        }

        return AddonSystemStats(
            cpuPercent = cpuPct,
            cpuTempC = cpuTemp,
            ramUsedGb = ramUsedGb,
            ramTotalGb = ramTotalGb,
            gpuPercent = gpuPct,
            gpuTempC = gpuTemp,
            vramUsedGb = vramUsedGb,
            vramTotalGb = vramTotalGb,
        )
    }

    private data class NvidiaSample(
        val gpuPct: Float?,
        val gpuTemp: Float?,
        val vramUsedGb: Float?,
        val vramTotalGb: Float?,
    )

    private fun queryNvidiaSmi(): NvidiaSample? = runCatching {
        val proc = ProcessBuilder(
            "nvidia-smi",
            "--query-gpu=utilization.gpu,temperature.gpu,memory.used,memory.total",
            "--format=csv,noheader,nounits",
        ).redirectErrorStream(true).start()
        val out = proc.inputStream.bufferedReader().readText()
        if (!proc.waitFor(1500, TimeUnit.MILLISECONDS) || proc.exitValue() != 0) return null
        val firstLine = out.lines().firstOrNull { it.contains(',') } ?: return null
        val parts = firstLine.split(',').map { it.trim().toFloatOrNull() }
        if (parts.size < 4) return null
        NvidiaSample(
            gpuPct = parts[0],
            gpuTemp = parts[1],
            vramUsedGb = parts[2]?.let { it / 1024f },
            vramTotalGb = parts[3]?.let { it / 1024f },
        )
    }.getOrNull()

    private fun queryWindowsGpuWmi(): Triple<Float?, Float?, Float?> = runCatching {
        val ps = """
            ${'$'}eng = (Get-CimInstance Win32_PerfFormattedData_GPUPerformanceCounters_GPUEngine -ErrorAction SilentlyContinue | Measure-Object -Property UtilizationPercentage -Sum).Sum
            ${'$'}mem = Get-CimInstance Win32_PerfFormattedData_GPUPerformanceCounters_GPUAdapterMemory -ErrorAction SilentlyContinue | Sort-Object DedicatedUsage -Descending | Select-Object -First 1
            ${'$'}used = if (${'$'}mem) { [math]::Round(${'$'}mem.DedicatedUsage / 1GB, 2) } else { '' }
            ${'$'}vid = Get-CimInstance Win32_VideoController -ErrorAction SilentlyContinue | Sort-Object AdapterRAM -Descending | Select-Object -First 1
            ${'$'}tot = if (${'$'}vid -and ${'$'}vid.AdapterRAM -gt 0) { [math]::Round(${'$'}vid.AdapterRAM / 1GB, 2) } else { '' }
            Write-Output "${'$'}eng|${'$'}used|${'$'}tot"
        """.trimIndent()
        val proc = ProcessBuilder("powershell", "-NoProfile", "-Command", ps).redirectErrorStream(true).start()
        val out = proc.inputStream.bufferedReader().readText()
        if (!proc.waitFor(2500, TimeUnit.MILLISECONDS)) return Triple(null, null, null)
        val parts = out.trim().split('|')
        if (parts.size < 3) return Triple(null, null, null)
        Triple(
            parts[0].trim().toFloatOrNull()?.coerceIn(0f, 100f),
            parts[1].trim().toFloatOrNull(),
            parts[2].trim().toFloatOrNull(),
        )
    }.getOrDefault(Triple(null, null, null))

    private fun queryWindowsCpuTemp(): Float? = runCatching {
        val ps = """
            ${'$'}t = Get-CimInstance -Namespace root/wmi -ClassName MSAcpi_ThermalZoneTemperature -ErrorAction SilentlyContinue | Select-Object -First 1
            if (${'$'}t) { [math]::Round((${'$'}t.CurrentTemperature / 10.0) - 273.15, 1) }
        """.trimIndent()
        val proc = ProcessBuilder("powershell", "-NoProfile", "-Command", ps).redirectErrorStream(true).start()
        val out = proc.inputStream.bufferedReader().readText()
        if (!proc.waitFor(1800, TimeUnit.MILLISECONDS)) return null
        out.trim().toFloatOrNull()?.takeIf { it in 10f..125f }
    }.getOrNull()
}
