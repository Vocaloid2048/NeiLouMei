package com.voc2048.neiloumei.addons.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.NeiLouMeiAddon
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.TargetDataLine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

internal enum class OverlayPlacement(val id: String) {
    MENU_ONLY("menu_only"),
    PET_TOP("pet_top"),
    PET_BOTTOM("pet_bottom"),
}

internal data class MediaTrackInfo(
    val title: String = "",
    val artist: String = "",
    val sourceApp: String = "",
    val isPlaying: Boolean = false,
)

class MusicRhythmJarAddon : NeiLouMeiAddon {
    override val id: String = "builtin.music_rhythm"
    override val name: String = "Music Rhythm"
    override val version: String = "1.0.0"
    override val author: String = "Vocaloid2048"
    override val description: String = "System media controls, frequency spectrum graph, and beat-reactive pet dance."
    override val isOfficial: Boolean = true
    override val features: List<String> = listOf("桌寵邏輯", "音樂互動")
    override val menuTabTitle: String = "Music"

    private val isWindows = System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)
    private val isMac = System.getProperty("os.name").orEmpty().contains("Mac", ignoreCase = true)

    private var trackInfo by mutableStateOf(MediaTrackInfo())
    private var spectrumBands by mutableStateOf(FloatArray(24) { 0.08f })
    private var beatIntensity by mutableFloatStateOf(0f)
    private var beatReactionEnabled by mutableStateOf(true)
    private var showSpectrumGraph by mutableStateOf(true)
    private var showMediaControls by mutableStateOf(true)
    private var showNowPlaying by mutableStateOf(true)
    private var overlayPlacement by mutableStateOf(OverlayPlacement.PET_TOP)

    private var scheduler: ScheduledExecutorService? = null
    private var audioThread: Thread? = null
    @Volatile
    private var running = false
    @Volatile
    private var liveBands: FloatArray? = null
    @Volatile
    private var lastAudioSampleMs = 0L

    override fun localizedName(langCode: String): String = when {
        langCode.startsWith("en") -> "Music Rhythm"
        langCode == "zh_CN" -> "音乐节奏互动"
        else -> "音樂節奏互動"
    }

    override fun localizedDescription(langCode: String): String = when {
        langCode.startsWith("en") -> "Supports Spotify, YouTube Music, Apple Music, Groovy with live frequency graph and beat-reactive pet dance."
        langCode == "zh_CN" -> "支持 Spotify、YouTube Music、Apple Music、Groovy 等媒体控制、频域频谱图与节拍摇摆互动。"
        else -> "支援 Spotify、YouTube Music、Apple Music、Groovy 等媒體控制、頻域頻譜圖與節拍搖擺互動。"
    }

    override fun localizedMenuTitle(langCode: String): String = when {
        langCode.startsWith("en") -> "Music"
        langCode == "zh_CN" -> "音乐"
        else -> "音樂"
    }

    override fun onLoad(host: AddonHostContext) {
        loadConfig(host)
        running = true
        startAudioCaptureThread()
        val exec = Executors.newSingleThreadScheduledExecutor { r ->
            Thread(r, "NeiLouMei-MusicPoller").apply { isDaemon = true }
        }
        scheduler = exec
        exec.scheduleAtFixedRate({
            if (running) {
                runCatching { trackInfo = queryCurrentMediaSession() }
            }
        }, 0L, 2500L, TimeUnit.MILLISECONDS)
    }

    override fun onUnload() {
        running = false
        scheduler?.shutdownNow()
        scheduler = null
        audioThread?.interrupt()
        audioThread = null
    }

    override fun onTick(host: AddonHostContext, nowMs: Long) {
        val bands = liveBands
        if (bands != null && nowMs - lastAudioSampleMs < 600L) {
            spectrumBands = bands.copyOf()
        } else {
            // 若無系統 Loopback 音訊裝置，當媒體播放中時以柔和律動頻譜示意
            val playing = trackInfo.isPlaying
            val t = nowMs / 180.0
            spectrumBands = FloatArray(24) { idx ->
                if (!playing) 0.06f
                else {
                    val wave = (sin(t + idx * 0.45) * 0.35 + cos(t * 1.4 - idx * 0.25) * 0.25 + 0.45)
                    wave.toFloat().coerceIn(0.08f, 0.95f)
                }
            }
        }
        val bassAvg = ((spectrumBands[0] + spectrumBands[1] + spectrumBands[2] + spectrumBands[3]) / 4f)
            .coerceIn(0f, 1f)
        beatIntensity = bassAvg
        host.setBeatPulse(if (beatReactionEnabled && (trackInfo.isPlaying || bassAvg > 0.18f)) bassAvg else 0f)
    }

    private fun startAudioCaptureThread() {
        audioThread = Thread({
            val format = AudioFormat(16000f, 16, 1, true, false)
            val line = findLoopbackOrInputLine(format) ?: return@Thread
            runCatching {
                line.open(format, 2048)
                line.start()
                val buf = ByteArray(1024)
                val samples = DoubleArray(256)
                while (running && !Thread.currentThread().isInterrupted) {
                    val read = line.read(buf, 0, buf.size)
                    if (read >= 512) {
                        for (i in 0 until 256) {
                            val lo = buf[i * 2].toInt() and 0xFF
                            val hi = buf[i * 2 + 1].toInt()
                            val sample = (hi shl 8) or lo
                            samples[i] = sample / 32768.0
                        }
                        val fftBands = compute24BandsDft(samples)
                        val peak = fftBands.maxOrNull() ?: 0f
                        if (peak > 0.02f) {
                            liveBands = fftBands
                            lastAudioSampleMs = System.currentTimeMillis()
                        }
                    }
                }
            }
            runCatching {
                line.stop()
                line.close()
            }
        }, "NeiLouMei-AudioSpectrum").apply {
            isDaemon = true
            start()
        }
    }

    private fun findLoopbackOrInputLine(format: AudioFormat): TargetDataLine? {
        val info = DataLine.Info(TargetDataLine::class.java, format)
        val mixers = AudioSystem.getMixerInfo()
        val preferred = mixers.firstOrNull {
            val n = "${it.name} ${it.description}".lowercase()
            n.contains("stereo mix") || n.contains("loopback") || n.contains("what u hear") || n.contains("立體聲混音")
        }
        if (preferred != null) {
            runCatching {
                val mixer = AudioSystem.getMixer(preferred)
                if (mixer.isLineSupported(info)) {
                    return mixer.getLine(info) as TargetDataLine
                }
            }
        }
        return null
    }

    private fun compute24BandsDft(samples: DoubleArray): FloatArray {
        val n = samples.size
        val bands = FloatArray(24)
        for (b in 0 until 24) {
            val k = 2 + b * 4
            var real = 0.0
            var imag = 0.0
            val angleStep = 2.0 * PI * k / n
            for (i in 0 until n) {
                val angle = angleStep * i
                real += samples[i] * cos(angle)
                imag -= samples[i] * sin(angle)
            }
            val mag = sqrt(real * real + imag * imag) / (n * 0.18)
            bands[b] = mag.toFloat().coerceIn(0.05f, 1.0f)
        }
        return bands
    }

    @Composable
    override fun RenderTabContent(host: AddonHostContext) {
        val snap = host.snapshot()
        val theme = snap.theme
        val lang = snap.langCode
        val isEn = lang.startsWith("en")
        val isCn = lang == "zh_CN"

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (isEn) "Music & Rhythm Companion" else if (isCn) "音乐节奏互动面板" else "音樂節奏互動面板",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.onCard,
                )
                Text(
                    text = if (isEn) "Supports Spotify, YouTube Music (Browser), Apple Music, Groovy"
                    else if (isCn) "支持 Spotify、网页版 YouTube Music、Apple Music、Groovy"
                    else "支援 Spotify、瀏覽器 YouTube Music、Apple Music、Groovy",
                    fontSize = 12.sp,
                    color = theme.mutedOnCard,
                )

                if (showNowPlaying) {
                    NowPlayingCard(trackInfo, theme.background, theme.onCard, theme.mutedOnCard, theme.borderColor, lang)
                }

                if (showSpectrumGraph) {
                    FrequencySpectrumGraph(
                        bands = spectrumBands,
                        barColor = theme.primary,
                        bgColor = theme.background,
                        borderColor = theme.borderColor,
                        heightDp = 76,
                    )
                }

                if (showMediaControls) {
                    MediaControlsRow(
                        isPlaying = trackInfo.isPlaying,
                        primary = theme.primary,
                        onPrimary = theme.onPrimary,
                        onPrev = { sendMediaCommand("prev") },
                        onPlayPause = { sendMediaCommand("playpause") },
                        onNext = { sendMediaCommand("next") },
                        lang = lang,
                    )
                }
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
                Text(
                    text = if (isEn) "Panel Visibility & Placement" else if (isCn) "显示面板与位置设定" else "顯示面板與位置設定",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.onCard,
                )
                ToggleRow(
                    label = if (isEn) "Pet Beat Dance" else if (isCn) "桌宠随节拍摇摆" else "桌寵隨節拍搖擺",
                    checked = beatReactionEnabled,
                    onColor = theme.onCard,
                ) { beatReactionEnabled = it; saveConfig(host) }
                ToggleRow(
                    label = if (isEn) "Frequency-Domain Graph" else if (isCn) "显示频域频谱图" else "顯示頻域頻譜圖",
                    checked = showSpectrumGraph,
                    onColor = theme.onCard,
                ) { showSpectrumGraph = it; saveConfig(host) }
                ToggleRow(
                    label = if (isEn) "Media Control Buttons" else if (isCn) "显示音乐控制面板" else "顯示音樂控制面板",
                    checked = showMediaControls,
                    onColor = theme.onCard,
                ) { showMediaControls = it; saveConfig(host) }
                ToggleRow(
                    label = if (isEn) "Now Playing Track Info" else if (isCn) "显示当前播放资讯" else "顯示目前播放資訊",
                    checked = showNowPlaying,
                    onColor = theme.onCard,
                ) { showNowPlaying = it; saveConfig(host) }

                Text(
                    text = if (isEn) "Overlay Position" else if (isCn) "桌面悬浮展示位置" else "桌面懸浮展示位置",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.mutedOnCard,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OverlayPlacement.entries.forEach { place ->
                        val selected = overlayPlacement == place
                        val label = when (place) {
                            OverlayPlacement.MENU_ONLY -> if (isEn) "Menu Only" else if (isCn) "仅选单内" else "僅選單內"
                            OverlayPlacement.PET_TOP -> if (isEn) "Above Pet" else if (isCn) "桌宠上方" else "桌寵上方"
                            OverlayPlacement.PET_BOTTOM -> if (isEn) "Below Pet" else if (isCn) "锅底下方" else "鍋底下方"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) theme.primary else theme.background)
                                .border(1.dp, theme.borderColor, RoundedCornerShape(8.dp))
                                .clickable {
                                    overlayPlacement = place
                                    saveConfig(host)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) theme.onPrimary else theme.onCard,
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    override fun RenderOverlayWidget(host: AddonHostContext) {
        if (overlayPlacement == OverlayPlacement.MENU_ONLY) return
        if (!showNowPlaying && !showSpectrumGraph && !showMediaControls) return
        val snap = host.snapshot()
        val theme = snap.theme
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xD61B1817))
                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showNowPlaying) {
                Text(
                    text = trackInfo.title.ifBlank { "♪ No active media" },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showSpectrumGraph) {
                FrequencySpectrumGraph(
                    bands = spectrumBands,
                    barColor = theme.primary,
                    bgColor = Color(0x44000000),
                    borderColor = Color(0x33FFFFFF),
                    heightDp = 26,
                )
            }
            if (showMediaControls) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    MiniControlBtn("⏮") { sendMediaCommand("prev") }
                    MiniControlBtn(if (trackInfo.isPlaying) "⏸" else "▶") { sendMediaCommand("playpause") }
                    MiniControlBtn("⏭") { sendMediaCommand("next") }
                }
            }
        }
    }

    private fun queryCurrentMediaSession(): MediaTrackInfo {
        if (isWindows) {
            val ps = """
                Add-Type -AssemblyName System.Runtime.WindowsRuntime
                ${'$'}asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | ? { ${'$'}_.Name -eq 'AsTask' -and ${'$'}_.GetParameters().Count -eq 1 -and ${'$'}_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
                Function Await(${'$'}WinRtTask, ${'$'}ResultType) {
                    ${'$'}netTask = ${'$'}asTaskGeneric.MakeGenericMethod(${'$'}ResultType).Invoke(${'$'}null, @(${'$'}WinRtTask))
                    ${'$'}netTask.Wait(-1) | Out-Null
                    ${'$'}netTask.Result
                }
                [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime] | Out-Null
                ${'$'}mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
                ${'$'}s = ${'$'}mgr.GetCurrentSession()
                if (${'$'}s -ne ${'$'}null) {
                    ${'$'}props = Await (${'$'}s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
                    ${'$'}pb = ${'$'}s.GetPlaybackInfo()
                    Write-Output "${'$'}(${'$'}props.Title)|${'$'}(${'$'}props.Artist)|${'$'}(${'$'}s.SourceAppUserModelId)|${'$'}(${'$'}pb.PlaybackStatus)"
                }
            """.trimIndent()
            val out = runProcess(listOf("powershell", "-NoProfile", "-Command", ps)) ?: return trackInfo
            val parts = out.trim().split('|')
            if (parts.size >= 4) {
                return MediaTrackInfo(
                    title = parts[0].trim(),
                    artist = parts[1].trim(),
                    sourceApp = parts[2].trim().substringBefore('!').substringAfterLast('.'),
                    isPlaying = parts[3].trim().equals("Playing", ignoreCase = true),
                )
            }
        } else if (isMac) {
            val script = """
                if application "Spotify" is running then
                    tell application "Spotify"
                        if player state is playing then return (name of current track) & "|" & (artist of current track) & "|Spotify|Playing"
                    end tell
                end if
                if application "Music" is running then
                    tell application "Music"
                        if player state is playing then return (name of current track) & "|" & (artist of current track) & "|Apple Music|Playing"
                    end tell
                end if
            """.trimIndent()
            val out = runProcess(listOf("osascript", "-e", script)) ?: return trackInfo
            val parts = out.trim().split('|')
            if (parts.size >= 4) {
                return MediaTrackInfo(parts[0], parts[1], parts[2], parts[3].equals("Playing", ignoreCase = true))
            }
        }
        return trackInfo.copy(isPlaying = false)
    }

    private fun sendMediaCommand(action: String) {
        Thread {
            if (isWindows) {
                val method = when (action) {
                    "prev" -> "TrySkipPreviousAsync"
                    "next" -> "TrySkipNextAsync"
                    else -> "TryTogglePlayPauseAsync"
                }
                val ps = """
                    Add-Type -AssemblyName System.Runtime.WindowsRuntime
                    ${'$'}asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | ? { ${'$'}_.Name -eq 'AsTask' -and ${'$'}_.GetParameters().Count -eq 1 -and ${'$'}_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
                    Function Await(${'$'}WinRtTask, ${'$'}ResultType) {
                        ${'$'}netTask = ${'$'}asTaskGeneric.MakeGenericMethod(${'$'}ResultType).Invoke(${'$'}null, @(${'$'}WinRtTask))
                        ${'$'}netTask.Wait(-1) | Out-Null
                        ${'$'}netTask.Result
                    }
                    [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime] | Out-Null
                    ${'$'}mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
                    ${'$'}s = ${'$'}mgr.GetCurrentSession()
                    if (${'$'}s -ne ${'$'}null) {
                        Await (${'$'}s.$method()) ([bool]) | Out-Null
                    }
                """.trimIndent()
                runProcess(listOf("powershell", "-NoProfile", "-Command", ps))
                trackInfo = queryCurrentMediaSession()
            } else if (isMac) {
                val verb = when (action) {
                    "prev" -> "previous track"
                    "next" -> "next track"
                    else -> "playpause"
                }
                val script = """
                    if application "Spotify" is running then
                        tell application "Spotify" to $verb
                    else if application "Music" is running then
                        tell application "Music" to $verb
                    end if
                """.trimIndent()
                runProcess(listOf("osascript", "-e", script))
                trackInfo = queryCurrentMediaSession()
            }
        }.apply { isDaemon = true }.start()
    }

    private fun runProcess(cmd: List<String>): String? = runCatching {
        val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
        val text = proc.inputStream.bufferedReader().readText()
        if (proc.waitFor(4, TimeUnit.SECONDS)) text else null
    }.getOrNull()

    private fun loadConfig(host: AddonHostContext) {
        val raw = host.readAddonData("music_rhythm.cfg") ?: return
        raw.lines().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val k = line.substring(0, idx).trim()
                val v = line.substring(idx + 1).trim()
                when (k) {
                    "beat" -> beatReactionEnabled = v == "1"
                    "spectrum" -> showSpectrumGraph = v == "1"
                    "controls" -> showMediaControls = v == "1"
                    "nowPlaying" -> showNowPlaying = v == "1"
                    "placement" -> overlayPlacement = OverlayPlacement.entries.firstOrNull { it.id == v } ?: OverlayPlacement.PET_TOP
                }
            }
        }
    }

    private fun saveConfig(host: AddonHostContext) {
        val content = buildString {
            appendLine("beat=${if (beatReactionEnabled) "1" else "0"}")
            appendLine("spectrum=${if (showSpectrumGraph) "1" else "0"}")
            appendLine("controls=${if (showMediaControls) "1" else "0"}")
            appendLine("nowPlaying=${if (showNowPlaying) "1" else "0"}")
            appendLine("placement=${overlayPlacement.id}")
        }
        host.writeAddonData("music_rhythm.cfg", content)
    }
}

@Composable
private fun NowPlayingCard(
    info: MediaTrackInfo,
    bg: Color,
    onCard: Color,
    muted: Color,
    border: Color,
    lang: String,
) {
    val emptyLabel = if (lang.startsWith("en")) "No media playing" else if (lang == "zh_CN") "未检测到正在播放的媒体" else "未偵測到播放中的媒體"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = info.title.ifBlank { emptyLabel },
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = onCard,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val sub = listOfNotNull(
            info.artist.takeIf { it.isNotBlank() },
            info.sourceApp.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (sub.isNotBlank()) {
            Text(text = sub, fontSize = 11.sp, color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FrequencySpectrumGraph(
    bands: FloatArray,
    barColor: Color,
    bgColor: Color,
    borderColor: Color,
    heightDp: Int,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        val count = bands.size.coerceAtLeast(1)
        val gap = 3f
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        for (i in 0 until count) {
            val h = (size.height * bands[i].coerceIn(0.05f, 1f)).coerceAtLeast(2f)
            val x = i * (barW + gap)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }
    }
}

@Composable
private fun MediaControlsRow(
    isPlaying: Boolean,
    primary: Color,
    onPrimary: Color,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    lang: String,
) {
    val isEn = lang.startsWith("en")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onPrev, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) {
            Text(if (isEn) "⏮ Prev" else "⏮ 上一首", fontWeight = FontWeight.Bold)
        }
        Button(
            onClick = onPlayPause,
            colors = ButtonDefaults.buttonColors(containerColor = primary, contentColor = onPrimary),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = if (isPlaying) (if (isEn) "⏸ Pause" else "⏸ 暫停") else (if (isEn) "▶ Play" else "▶ 播放"),
                fontWeight = FontWeight.Bold,
            )
        }
        OutlinedButton(onClick = onNext, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) {
            Text(if (isEn) "Next ⏭" else "下一首 ⏭", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onColor: Color, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, fontSize = 13.sp, color = onColor)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MiniControlBtn(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x55FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(text = symbol, fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
    }
}
