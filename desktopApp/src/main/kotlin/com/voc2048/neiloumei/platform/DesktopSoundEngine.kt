package com.voc2048.neiloumei.platform

import java.util.concurrent.Executors
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import kotlin.math.PI
import kotlin.math.sin

/**
 * 輕量 PCM 合成音效引擎（含靜音開關，免外部音檔，支援 Windows / macOS）。
 * Lightweight synthesized PCM sound engine with mute toggle (no external audio assets required).
 */
internal class DesktopSoundEngine {
    @Volatile
    var muted: Boolean = false

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "neiloumei-audio").apply { isDaemon = true }
    }

    fun playPoke() = playToneAsync(freqHz = 520.0, durationMs = 55, volume = 0.14)

    fun playStoke() = playToneAsync(freqHz = 340.0, durationMs = 95, volume = 0.16)

    fun playGift() {
        if (muted) return
        executor.execute {
            playToneSync(587.0, 65, 0.14)
            playToneSync(880.0, 95, 0.15)
        }
    }

    fun playBubbleSoft() = playToneAsync(freqHz = 240.0, durationMs = 40, volume = 0.05)

    private fun playToneAsync(freqHz: Double, durationMs: Int, volume: Double) {
        if (muted) return
        executor.execute { playToneSync(freqHz, durationMs, volume) }
    }

    private fun playToneSync(freqHz: Double, durationMs: Int, volume: Double) {
        if (muted) return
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
