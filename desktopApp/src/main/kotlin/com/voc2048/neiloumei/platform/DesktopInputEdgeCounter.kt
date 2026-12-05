package com.voc2048.neiloumei.platform

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.platform.win32.User32
import com.voc2048.neiloumei.window.DesktopOs

/**
 * 誠實輸入邊緣計數器（30ms 輪詢）：
 * - 僅偵測「放開 → 按下」邊緣，長按只算 1 次、滾輪滾動不算。
 * - 不記錄按鍵內容、不記錄視窗標題、不要求 macOS 輔助使用權限。
 * - 預留未來 PS / Xbox / Switch 手把擴充介面。
 * Honest input edge counter (30ms): counts UP->DOWN transitions only (hold = 1, scroll ignored, no keylogging).
 */
internal class DesktopInputEdgeCounter {

    private interface CoreGraphicsInputLib : Library {
        fun CGEventSourceKeyState(stateId: Int, keyCode: Short): Boolean
        fun CGEventSourceButtonState(stateId: Int, button: Int): Boolean
    }

    private val cgInput: CoreGraphicsInputLib? by lazy {
        if (!DesktopOs.isMac) null
        else runCatching { Native.load("CoreGraphics", CoreGraphicsInputLib::class.java) }.getOrNull()
    }

    private val winPrevDown = BooleanArray(256)
    private val macPrevKeyDown = BooleanArray(128)
    private val macPrevMouseDown = BooleanArray(3)
    private var initialized = false

    fun pollNewPresses(): Int {
        return when {
            DesktopOs.isWindows -> pollWindows()
            DesktopOs.isMac -> pollMac()
            else -> 0
        }
    }

    private fun pollWindows(): Int {
        return runCatching {
            val user32 = User32.INSTANCE
            var count = 0
            // 僅掃描滑鼠左右中鍵 (0x01,0x02,0x04) 與標準鍵盤按鍵 (0x08..0xFE)，不含滾輪
            for (vk in 1..254) {
                if (vk == 0x03 || vk in 0x05..0x07) continue
                val down = (user32.GetAsyncKeyState(vk).toInt() and 0x8000) != 0
                if (initialized && down && !winPrevDown[vk]) {
                    count++
                }
                winPrevDown[vk] = down
            }
            initialized = true
            count
        }.getOrDefault(0)
    }

    private fun pollMac(): Int {
        val cg = cgInput ?: return 0
        return runCatching {
            var count = 0
            for (btn in 0..2) {
                val down = cg.CGEventSourceButtonState(0, btn)
                if (initialized && down && !macPrevMouseDown[btn]) {
                    count++
                }
                macPrevMouseDown[btn] = down
            }
            for (kc in 0..127) {
                val down = cg.CGEventSourceKeyState(0, kc.toShort())
                if (initialized && down && !macPrevKeyDown[kc]) {
                    count++
                }
                macPrevKeyDown[kc] = down
            }
            initialized = true
            count
        }.getOrDefault(0)
    }

    // TODO: 未來支援 PS / Xbox / Switch 手把按鍵邊緣計數 (XInput / HID / GCController)
}
