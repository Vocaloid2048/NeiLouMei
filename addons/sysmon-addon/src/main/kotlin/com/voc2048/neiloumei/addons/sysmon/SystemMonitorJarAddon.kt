package com.voc2048.neiloumei.addons.sysmon

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sun.management.OperatingSystemMXBean
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.NeiLouMeiAddon
import java.io.File
import java.lang.management.ManagementFactory
import java.net.NetworkInterface
import kotlin.math.roundToInt

class SystemMonitorJarAddon : NeiLouMeiAddon {
    override val id: String = "builtin.system_monitor"
    override val name: String = "System Monitor"
    override val version: String = "1.0.0"
    override val author: String = "Vocaloid2048"
    override val description: String = "Real-time CPU, RAM, disk, and network status monitor with high-load pet alerts."
    override val isOfficial: Boolean = true
    override val features: List<String> = listOf("系統監控", "桌寵邏輯")
    override val menuTabTitle: String = "Monitor"

    private var cpuPercent by mutableFloatStateOf(0f)
    private var ramPercent by mutableFloatStateOf(0f)
    private var ramUsedGb by mutableFloatStateOf(0f)
    private var ramTotalGb by mutableFloatStateOf(0f)
    private var diskFreeGb by mutableLongStateOf(0L)
    private var activeNetCount by mutableIntStateOf(0)
    private var cpuHistory by mutableStateOf(List(30) { 0f })
    private var ramHistory by mutableStateOf(List(30) { 0f })

    private var alertsEnabled by mutableStateOf(true)
    private var cpuAlertThreshold by mutableIntStateOf(85)
    private var lastSampleMs = 0L
    private var lastAlertMs = 0L

    override fun localizedName(langCode: String): String = when {
        langCode.startsWith("en") -> "System Monitor"
        langCode == "zh_CN" -> "系统状态小助手"
        else -> "系統狀態小助手"
    }

    override fun localizedDescription(langCode: String): String = when {
        langCode.startsWith("en") -> "Monitors CPU, RAM, disk, and network status with pet reminders during high load."
        langCode == "zh_CN" -> "实时监视 CPU、内存、磁盘与网络状态，高负载时由阿茶跳出提醒。"
        else -> "即時監視 CPU、記憶體、磁碟與網路狀態，高負載時由阿茶跳出提醒。"
    }

    override fun localizedMenuTitle(langCode: String): String = when {
        langCode.startsWith("en") -> "Monitor"
        langCode == "zh_CN" -> "监控"
        else -> "監控"
    }

    override fun onLoad(host: AddonHostContext) {
        val raw = host.readAddonData("sysmon.cfg")
        if (raw != null) {
            raw.lines().forEach { line ->
                val idx = line.indexOf('=')
                if (idx > 0) {
                    val k = line.substring(0, idx).trim()
                    val v = line.substring(idx + 1).trim()
                    when (k) {
                        "alerts" -> alertsEnabled = v == "1"
                        "threshold" -> cpuAlertThreshold = (v.toIntOrNull() ?: 85).coerceIn(50, 98)
                    }
                }
            }
        }
        sampleMetrics()
    }

    override fun onTick(host: AddonHostContext, nowMs: Long) {
        if (nowMs - lastSampleMs < 1500L) return
        lastSampleMs = nowMs
        sampleMetrics()

        if (alertsEnabled && (cpuPercent >= cpuAlertThreshold || ramPercent >= 92f) && nowMs - lastAlertMs >= 180_000L) {
            lastAlertMs = nowMs
            val lang = host.snapshot().langCode
            val msg = when {
                lang.startsWith("en") -> "System load is high! CPU ${cpuPercent.roundToInt()}%, RAM ${ramPercent.roundToInt()}%"
                lang == "zh_CN" -> "电脑有点发烫啦！CPU ${cpuPercent.roundToInt()}% · 内存 ${ramPercent.roundToInt()}%"
                else -> "電腦有點發燙啦！CPU ${cpuPercent.roundToInt()}% · 記憶體 ${ramPercent.roundToInt()}%"
            }
            host.showBubble(msg)
        }
    }

    private fun sampleMetrics() {
        runCatching {
            val osBean = ManagementFactory.getOperatingSystemMXBean() as? OperatingSystemMXBean
            if (osBean != null) {
                val load = osBean.cpuLoad
                val cpu = if (load >= 0.0) (load * 100.0).toFloat().coerceIn(0f, 100f) else cpuPercent
                val totalMem = osBean.totalMemorySize.coerceAtLeast(1L)
                val freeMem = osBean.freeMemorySize.coerceIn(0L, totalMem)
                val usedMem = totalMem - freeMem
                cpuPercent = cpu
                ramTotalGb = totalMem / (1024f * 1024f * 1024f)
                ramUsedGb = usedMem / (1024f * 1024f * 1024f)
                ramPercent = ((usedMem.toDouble() / totalMem.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
                cpuHistory = (cpuHistory.drop(1) + cpuPercent).takeLast(30)
                ramHistory = (ramHistory.drop(1) + ramPercent).takeLast(30)
            }
            val root = File.listRoots().firstOrNull()
            if (root != null) {
                diskFreeGb = root.usableSpace / (1024L * 1024L * 1024L)
            }
            val ifaces = NetworkInterface.getNetworkInterfaces()
            var upCount = 0
            while (ifaces != null && ifaces.hasMoreElements()) {
                val ni = ifaces.nextElement()
                if (ni.isUp && !ni.isLoopback) upCount++
            }
            activeNetCount = upCount
        }
    }

    @Composable
    override fun RenderTabContent(host: AddonHostContext) {
        val snap = host.snapshot()
        val theme = snap.theme
        val lang = snap.langCode
        val isEn = lang.startsWith("en")
        val isCn = lang == "zh_CN"

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard(
                    title = "CPU",
                    valueText = "${cpuPercent.roundToInt()}%",
                    history = cpuHistory,
                    lineColor = theme.primary,
                    bg = theme.card,
                    border = theme.borderColor,
                    onCard = theme.onCard,
                    modifier = Modifier.weight(1f),
                )
                MetricCard(
                    title = if (isEn) "RAM" else if (isCn) "内存" else "記憶體",
                    valueText = "${ramPercent.roundToInt()}% (${String.format("%.1f", ramUsedGb)}/${String.format("%.1f", ramTotalGb)} GB)",
                    history = ramHistory,
                    lineColor = Color(0xFF3E8E7E),
                    bg = theme.card,
                    border = theme.borderColor,
                    onCard = theme.onCard,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                InfoPill(
                    label = if (isEn) "Disk Free" else if (isCn) "磁盘可用" else "磁碟可用",
                    value = "$diskFreeGb GB",
                    bg = theme.card,
                    border = theme.borderColor,
                    onCard = theme.onCard,
                    muted = theme.mutedOnCard,
                    modifier = Modifier.weight(1f),
                )
                InfoPill(
                    label = if (isEn) "Network Interfaces" else if (isCn) "在线网卡" else "線上網卡",
                    value = if (activeNetCount > 0) "$activeNetCount Active" else "Offline",
                    bg = theme.card,
                    border = theme.borderColor,
                    onCard = theme.onCard,
                    muted = theme.mutedOnCard,
                    modifier = Modifier.weight(1f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "High-Load Pet Bubble Alert" else if (isCn) "高负载桌宠气泡提醒" else "高負載桌寵氣泡提醒",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.onCard,
                        )
                        Text(
                            text = if (isEn) "Notify when CPU >= $cpuAlertThreshold% or RAM >= 92%"
                            else if (isCn) "CPU >= $cpuAlertThreshold% 或内存 >= 92% 时提醒"
                            else "CPU >= $cpuAlertThreshold% 或記憶體 >= 92% 時提醒",
                            fontSize = 11.sp,
                            color = theme.mutedOnCard,
                        )
                    }
                    Switch(
                        checked = alertsEnabled,
                        onCheckedChange = {
                            alertsEnabled = it
                            saveConfig(host)
                        },
                    )
                }
                Slider(
                    value = cpuAlertThreshold.toFloat(),
                    onValueChange = {
                        cpuAlertThreshold = it.roundToInt().coerceIn(50, 98)
                        saveConfig(host)
                    },
                    valueRange = 50f..98f,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.primary,
                        activeTrackColor = theme.primary,
                        inactiveTrackColor = theme.borderColor,
                    ),
                )
            }
        }
    }

    private fun saveConfig(host: AddonHostContext) {
        host.writeAddonData(
            "sysmon.cfg",
            "alerts=${if (alertsEnabled) "1" else "0"}\nthreshold=$cpuAlertThreshold\n",
        )
    }
}

@Composable
private fun MetricCard(
    title: String,
    valueText: String,
    history: List<Float>,
    lineColor: Color,
    bg: Color,
    border: Color,
    onCard: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = onCard)
            Text(valueText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = lineColor)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(lineColor.copy(alpha = 0.08f)),
        ) {
            if (history.size < 2) return@Canvas
            val path = Path()
            val stepX = size.width / (history.size - 1).coerceAtLeast(1)
            history.forEachIndexed { i, pct ->
                val x = i * stepX
                val y = size.height - (pct.coerceIn(0f, 100f) / 100f) * size.height
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path = path, color = lineColor, style = Stroke(width = 3f))
            drawLine(
                color = border.copy(alpha = 0.5f),
                start = Offset(0f, size.height * 0.5f),
                end = Offset(size.width, size.height * 0.5f),
                strokeWidth = 1f,
            )
        }
    }
}

@Composable
private fun InfoPill(
    label: String,
    value: String,
    bg: Color,
    border: Color,
    onCard: Color,
    muted: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 12.sp, color = muted)
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = onCard)
    }
}
