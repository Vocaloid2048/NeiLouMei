package com.voc2048.neiloumei.platform

import com.voc2048.neiloumei.core.mod.ModRegistry
import java.io.File
import java.util.concurrent.Executors
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.sin

/**
 * 輕量 PCM 合成音效引擎（含靜音開關，免外部音檔，支援 Windows / macOS）。
 * Lightweight synthesized PCM sound engine with mute toggle (no external audio assets required).
 */
internal class DesktopSoundEngine {
    @Volatile
    var muted: Boolean = false

    @Volatile
    var gameModePaused: Boolean = false

    @Volatile
    var masterVolume: Float = 1.0f

    @Volatile
    var petVolume: Float = 1.0f

    @Volatile
    var uiVolume: Float = 1.0f

    @Volatile
    var disabledModIds: Set<String> = emptySet()

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "neiloumei-audio").apply { isDaemon = true }
    }

    fun playPoke() = playCustomOrTone("poke", 520.0, 55, 0.14 * masterVolume * petVolume)

    fun playStoke() = playCustomOrTone("stoke", 340.0, 95, 0.16 * masterVolume * petVolume)

    fun playUiClick() = playToneAsync(freqHz = 660.0, durationMs = 30, volume = 0.10 * masterVolume * uiVolume)

    fun playGift() {
        if (muted || gameModePaused) return
        val volScale = (masterVolume * uiVolume).toDouble()
        if (volScale <= 0.01) return
        val customWav = ModRegistry.activeCustomSoundPath("gift", disabledModIds)
        if (customWav != null) {
            executor.execute {
                if (!playWavSync(customWav, volScale)) {
                    playToneSync(587.0, 65, 0.14 * volScale)
                    playToneSync(880.0, 95, 0.15 * volScale)
                }
            }
            return
        }
        executor.execute {
            playToneSync(587.0, 65, 0.14 * volScale)
            playToneSync(880.0, 95, 0.15 * volScale)
        }
    }

    fun playBubbleSoft() = playCustomOrTone("bubble", 240.0, 40, 0.05 * masterVolume * petVolume)

    private fun playCustomOrTone(eventKey: String, freqHz: Double, durationMs: Int, volume: Double) {
        if (muted || gameModePaused || volume <= 0.001) return
        val customWav = ModRegistry.activeCustomSoundPath(eventKey, disabledModIds)
        if (customWav != null) {
            executor.execute {
                if (!playWavSync(customWav, (masterVolume * petVolume).toDouble())) {
                    playToneSync(freqHz, durationMs, volume)
                }
            }
        } else {
            playToneAsync(freqHz, durationMs, volume)
        }
    }

    private fun playWavSync(path: String, volumeScale: Double): Boolean {
        return runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile) return false
            AudioSystem.getAudioInputStream(file).use { ais ->
                val clip = AudioSystem.getClip()
                clip.open(ais)
                if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    val gain = clip.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                    val db = (20.0 * log10(volumeScale.coerceIn(0.001, 1.0))).toFloat()
                    gain.value = db.coerceIn(gain.minimum, gain.maximum)
                }
                clip.start()
            }
            true
        }.getOrDefault(false)
    }

    private fun playToneAsync(freqHz: Double, durationMs: Int, volume: Double) {
        if (muted || gameModePaused || volume <= 0.001) return
        executor.execute { playToneSync(freqHz, durationMs, volume) }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, volume: Double) {
        if (muted || gameModePaused || volume <= 0.001) return
        runCatching {
            val sampleRate = 22_050f
            val numSamples = ((durationMs / 1000.0) * sampleRate).toInt().coerceAtLeast(1)
            val buf = ByteArray(numSamples)
            for (i in 0 until numSamples) {
                val env = 1.0 - (i.toDouble() / numSamples)
                val angle = 2.0 * PI * i * freqHz / sampleRate
                buf[i] = (sin(angle) * 127.0 * volume * env).toInt().toByte()
            }
            val format = AudioFormat(sampleRate, 8, 1, true, false)
            AudioSystem.getSourceDataLine(format).use { line ->
                line.open(format)
                line.start()
                line.write(buf, 0, buf.size)
                line.drain()
            }
        }
    }

    fun shutdown() {
        executor.shutdownNow()
    }
}
