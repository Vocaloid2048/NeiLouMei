package com.voc2048.neiloumei.platform

import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.state.TemperatureRules
import com.voc2048.neiloumei.window.DesktopOs
import java.io.RandomAccessFile
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.SocketChannel
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlin.math.roundToInt

internal const val DEFAULT_DISCORD_APP_ID = "1568217404968931328"

/**
 * 輕量級 Discord Rich Presence (IPC) 客戶端：無需外部原生函式庫，
 * 透過 Windows Named Pipe 或 macOS/Linux Unix Domain Socket 傳送等級、活動、心情與熱度。
 * Zero-dependency Discord Rich Presence IPC client reporting level, activity, mood, and heat.
 */
internal class DiscordIpcClient {

    private var pipe: RandomAccessFile? = null
    private var unixChannel: SocketChannel? = null
    private var connectedClientId: String? = null
    private val startEpochSec: Long = System.currentTimeMillis() / 1000L

    var statusText: String = "未連線"
        private set

    fun updatePresence(clientId: String, state: PetState): Boolean {
        val trimmedId = clientId.trim().ifEmpty { DEFAULT_DISCORD_APP_ID }
        if (!ensureConnected(trimmedId)) {
            return false
        }

        val activityLabel = when (state.presence) {
            Presence.EXPEDITION -> "出遊探索中"
            Presence.ROAMING -> "桌面漫遊中"
            Presence.IN_POT -> when (state.action) {
                PetAction.SLEEP -> "鍋內打盹中"
                PetAction.STOKE, PetAction.HAPPY -> "加溫開心泡湯"
                PetAction.POKE -> "被戳一下"
                PetAction.DRAG -> "被拎起來了"
                else -> "鍋內泡滷汁"
            }
        }
        val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough).roundToInt()
        val details = "Lv ${state.levelProgress.level} ${escapeJson(state.petName)} | $activityLabel"
        val statusLine = "熱度 ${state.temperature.roundToInt()}/$maxTemp · 心情 ${state.mood}/100"
        val pid = ProcessHandle.current().pid()
        val nonce = UUID.randomUUID().toString()

        val payload = """
            {"cmd":"SET_ACTIVITY","args":{"pid":$pid,"activity":{"details":"$details","state":"$statusLine","timestamps":{"start":$startEpochSec}}},"nonce":"$nonce"}
        """.trimIndent()

        if (!sendFrame(op = 1, json = payload)) {
            disconnect("傳送失敗，已中斷")
            return false
        }
        val reply = readFrameString()
        if (reply != null && reply.contains("\"evt\":\"ERROR\"")) {
            disconnect("Discord 回傳錯誤（請確認 Application ID）")
            return false
        }
        statusText = "已連線 Discord"
        return true
    }

    fun disconnect(reason: String = "已停用") {
        runCatching { pipe?.close() }
        runCatching { unixChannel?.close() }
        pipe = null
        unixChannel = null
        connectedClientId = null
        statusText = reason
    }

    private fun ensureConnected(clientId: String): Boolean {
        if ((pipe != null || unixChannel != null) && connectedClientId == clientId) {
            return true
        }
        disconnect("連線中...")

        val opened = if (DesktopOs.isWindows) openWindowsPipe() else openUnixSocket()
        if (!opened) {
            statusText = "未偵測到本機 Discord 桌面端"
            return false
        }

        val handshake = """{"v":1,"client_id":"${escapeJson(clientId)}"}"""
        if (!sendFrame(op = 0, json = handshake)) {
            disconnect("Handshake 傳送失敗")
            return false
        }
        val reply = readFrameString()
        if (reply == null || reply.contains("\"evt\":\"ERROR\"")) {
            disconnect("Handshake 被拒（請確認 Application ID）")
            return false
        }
        connectedClientId = clientId
        statusText = "已連線 Discord"
        return true
    }

    private fun openWindowsPipe(): Boolean {
        for (i in 0..9) {
            val file = runCatching { RandomAccessFile("\\\\.\\pipe\\discord-ipc-$i", "rw") }.getOrNull()
            if (file != null) {
                pipe = file
                return true
            }
        }
        return false
    }

    private fun openUnixSocket(): Boolean {
        val baseDirs = listOfNotNull(
            System.getenv("XDG_RUNTIME_DIR"),
            System.getenv("TMPDIR"),
            "/tmp",
        )
        for (dir in baseDirs) {
            for (i in 0..9) {
                val path = java.nio.file.Path.of(dir, "discord-ipc-$i")
                val channel = runCatching {
                    val ch = SocketChannel.open(StandardProtocolFamily.UNIX)
                    ch.connect(UnixDomainSocketAddress.of(path))
                    ch
                }.getOrNull()
                if (channel != null) {
                    unixChannel = channel
                    return true
                }
            }
        }
        return false
    }

    private fun sendFrame(op: Int, json: String): Boolean {
        val bytes = json.toByteArray(StandardCharsets.UTF_8)
        val buffer = ByteBuffer.allocate(8 + bytes.size)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(op)
            .putInt(bytes.size)
            .put(bytes)
        val raw = buffer.array()

        return runCatching {
            val p = pipe
            val ch = unixChannel
            if (p != null) {
                p.write(raw)
                true
            } else if (ch != null) {
                val wb = ByteBuffer.wrap(raw)
                while (wb.hasRemaining()) ch.write(wb)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun readFrameString(): String? {
        return runCatching {
            val header = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
            val p = pipe
            val ch = unixChannel
            if (p != null) {
                val hdrBytes = ByteArray(8)
                p.readFully(hdrBytes)
                header.put(hdrBytes).flip()
                header.int // op
                val len = header.int.coerceIn(0, 65536)
                val body = ByteArray(len)
                if (len > 0) p.readFully(body)
                String(body, StandardCharsets.UTF_8)
            } else if (ch != null) {
                while (header.hasRemaining()) ch.read(header)
                header.flip()
                header.int // op
                val len = header.int.coerceIn(0, 65536)
                val body = ByteBuffer.allocate(len)
                while (body.hasRemaining()) ch.read(body)
                String(body.array(), StandardCharsets.UTF_8)
            } else {
                null
            }
        }.getOrNull()
    }

    private fun escapeJson(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
    }
}
