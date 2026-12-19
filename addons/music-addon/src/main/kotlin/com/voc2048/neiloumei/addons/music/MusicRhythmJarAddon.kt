package com.voc2048.neiloumei.addons.music

import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.AddonMediaState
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

class MusicRhythmJarAddon : NeiLouMeiAddon {
    override val id: String = "builtin.music_rhythm"
    override val name: String = "Music Rhythm"
    override val version: String = "1.1.0"
    override val author: String = "Vocaloid2048"
    override val description: String = "System media controls, now-playing card inside the pot, and beat-reactive pet dance."
    override val isOfficial: Boolean = true
    override val features: List<String> = listOf("桌寵邏輯", "音樂互動")
    override val menuTabTitle: String? = null

    private val isWindows = System.getProperty("os.name").orEmpty().contains("Windows", ignoreCase = true)
    private val isMac = System.getProperty("os.name").orEmpty().contains("Mac", ignoreCase = true)

    @Volatile
    private var mediaState = AddonMediaState()
    private var scheduler: ScheduledExecutorService? = null
    private var audioThread: Thread? = null
    @Volatile
    private var running = false
    @Volatile
    private var liveBassLevel = 0f
    @Volatile
    private var lastAudioSampleMs = 0L

    override fun localizedName(langCode: String): String = when {
        langCode.startsWith("en") -> "Music Rhythm"
        langCode == "zh_CN" -> "音乐节奏互动"
        else -> "音樂節奏互動"
    }

    override fun localizedDescription(langCode: String): String = when {
        langCode.startsWith("en") -> "Supports Spotify, YouTube Music, Apple Music, Groovy inside the pot card with beat-reactive dance."
        langCode == "zh_CN" -> "在锅中卡片提供 Spotify、YouTube Music、Apple Music、Groovy 音乐控制与节拍摇摆互动。"
        else -> "於鍋中卡片提供 Spotify、YouTube Music、Apple Music、Groovy 音樂控制與節拍搖擺互動。"
    }

    override fun localizedMenuTitle(langCode: String): String? = null

    override fun onLoad(host: AddonHostContext) {
        running = true
        startAudioCaptureThread()
        val exec = Executors.newSingleThreadScheduledExecutor { r ->
            Thread(r, "NeiLouMei-MusicPoller").apply { isDaemon = true }
        }
        scheduler = exec
        exec.scheduleAtFixedRate({
            if (running) {
                runCatching {
                    val next = queryCurrentMediaSession()
                    mediaState = next
                    host.updateMediaState(next) { cmd -> sendMediaCommand(cmd) }
                }
            }
        }, 0L, 2000L, TimeUnit.MILLISECONDS)
    }

    override fun onUnload() {
        running = false
        scheduler?.shutdownNow()
        scheduler = null
        audioThread?.interrupt()
        audioThread = null
    }

    override fun onTick(host: AddonHostContext, nowMs: Long) {
        host.updateMediaState(mediaState) { cmd -> sendMediaCommand(cmd) }
        val bass = if (nowMs - lastAudioSampleMs < 600L) {
            liveBassLevel
        } else if (mediaState.isPlaying) {
            ((sin(nowMs / 180.0) * 0.35 + cos(nowMs / 130.0) * 0.25 + 0.45)).toFloat().coerceIn(0.15f, 0.9f)
        } else {
            0f
        }
        host.setBeatPulse(if (mediaState.isPlaying || bass > 0.18f) bass else 0f)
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
                            samples[i] = ((hi shl 8) or lo) / 32768.0
                        }
                        val bass = computeBassEnergy(samples)
                        if (bass > 0.02f) {
                            liveBassLevel = bass
                            lastAudioSampleMs = System.currentTimeMillis()
                        }
                    }
                }
            }
            runCatching {
                line.stop()
                line.close()
            }
        }, "NeiLouMei-AudioBeat").apply {
            isDaemon = true
            start()
        }
    }

    private fun findLoopbackOrInputLine(format: AudioFormat): TargetDataLine? {
        val info = DataLine.Info(TargetDataLine::class.java, format)
        val preferred = AudioSystem.getMixerInfo().firstOrNull {
            val n = "${it.name} ${it.description}".lowercase()
            n.contains("stereo mix") || n.contains("loopback") || n.contains("what u hear") || n.contains("立體聲混音")
        } ?: return null
        return runCatching {
            val mixer = AudioSystem.getMixer(preferred)
            if (mixer.isLineSupported(info)) mixer.getLine(info) as TargetDataLine else null
        }.getOrNull()
    }

    private fun computeBassEnergy(samples: DoubleArray): Float {
        val n = samples.size
        var sum = 0f
        for (b in 0 until 4) {
            val k = 2 + b * 4
            var real = 0.0
            var imag = 0.0
            val step = 2.0 * PI * k / n
            for (i in 0 until n) {
                val a = step * i
                real += samples[i] * cos(a)
                imag -= samples[i] * sin(a)
            }
            sum += (sqrt(real * real + imag * imag) / (n * 0.18)).toFloat().coerceIn(0f, 1f)
        }
        return (sum / 4f).coerceIn(0f, 1f)
    }

    private fun queryCurrentMediaSession(): AddonMediaState {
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
            val out = runProcess(listOf("powershell", "-NoProfile", "-Command", ps)) ?: return mediaState
            val parts = out.trim().split('|')
            if (parts.size >= 4) {
                return AddonMediaState(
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
            val out = runProcess(listOf("osascript", "-e", script)) ?: return mediaState
            val parts = out.trim().split('|')
            if (parts.size >= 4) {
                return AddonMediaState(parts[0], parts[1], parts[2], parts[3].equals("Playing", ignoreCase = true))
            }
        }
        return mediaState.copy(isPlaying = false)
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
                mediaState = queryCurrentMediaSession()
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
                mediaState = queryCurrentMediaSession()
            }
        }.apply { isDaemon = true }.start()
    }

    private fun runProcess(cmd: List<String>): String? = runCatching {
        val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
        val text = proc.inputStream.bufferedReader().readText()
        if (proc.waitFor(4, TimeUnit.SECONDS)) text else null
    }.getOrNull()
}
