package com.voc2048.neiloumei.platform

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Structure
import com.sun.jna.platform.win32.User32
import com.voc2048.neiloumei.window.DesktopOs

internal data class InputPollCounts(
    val keyPresses: Int = 0,
    val mousePresses: Int = 0,
    val controllerPresses: Int = 0,
) {
    val total: Int get() = keyPresses + mousePresses + controllerPresses
}

/**
 * 誠實輸入邊緣計數器（30ms 輪詢）：
 * - 僅偵測「放開 → 按下」邊緣，長按只算 1 次、滾輪滾動不算、手把搖桿飄移不計數。
 * - 區分鍵盤打字（每 100 字 +1 滷汁）、滑鼠點擊與 PS / Xbox / Switch 手把按鍵（相容 Steam 手把輸入）。
 * - 不記錄按鍵內容、不記錄視窗標題、不要求 macOS 輔助使用權限。
 * Honest input edge counter (30ms): counts UP->DOWN transitions for keyboard, mouse, and gamepads.
 */
internal class DesktopInputEdgeCounter {

    private interface CoreGraphicsInputLib : Library {
        fun CGEventSourceKeyState(stateId: Int, keyCode: Short): Boolean
        fun CGEventSourceButtonState(stateId: Int, button: Int): Boolean
    }

    private interface XInputLib : Library {
        fun XInputGetState(dwUserIndex: Int, pState: XInputState): Int
    }

    private interface WinMmLib : Library {
        fun joyGetPosEx(uJoyID: Int, pji: JoyInfoEx): Int
    }

    @Structure.FieldOrder("wButtons", "bLeftTrigger", "bRightTrigger", "sThumbLX", "sThumbLY", "sThumbRX", "sThumbRY")
    open class XInputGamepad : Structure() {
        @JvmField var wButtons: Short = 0
        @JvmField var bLeftTrigger: Byte = 0
        @JvmField var bRightTrigger: Byte = 0
        @JvmField var sThumbLX: Short = 0
        @JvmField var sThumbLY: Short = 0
        @JvmField var sThumbRX: Short = 0
        @JvmField var sThumbRY: Short = 0
    }

    @Structure.FieldOrder("dwPacketNumber", "Gamepad")
    open class XInputState : Structure() {
        @JvmField var dwPacketNumber: Int = 0
        @JvmField var Gamepad: XInputGamepad = XInputGamepad()
    }

    @Structure.FieldOrder(
        "dwSize", "dwFlags", "dwXpos", "dwYpos", "dwZpos",
        "dwRpos", "dwUpos", "dwVpos", "dwButtons", "dwButtonNumber", "dwPOV", "dwReserved1", "dwReserved2"
    )
    open class JoyInfoEx : Structure() {
        @JvmField var dwSize: Int = 52
        @JvmField var dwFlags: Int = 0xC0 // JOY_RETURNPOV (0x40) | JOY_RETURNBUTTONS (0x80)
        @JvmField var dwXpos: Int = 0
        @JvmField var dwYpos: Int = 0
        @JvmField var dwZpos: Int = 0
        @JvmField var dwRpos: Int = 0
        @JvmField var dwUpos: Int = 0
        @JvmField var dwVpos: Int = 0
        @JvmField var dwButtons: Int = 0
        @JvmField var dwButtonNumber: Int = 0
        @JvmField var dwPOV: Int = 0xFFFF
        @JvmField var dwReserved1: Int = 0
        @JvmField var dwReserved2: Int = 0
    }

    private val cgInput: CoreGraphicsInputLib? by lazy {
        if (!DesktopOs.isMac) null
        else runCatching { Native.load("CoreGraphics", CoreGraphicsInputLib::class.java) }.getOrNull()
    }

    private val xinputLib: XInputLib? by lazy {
        if (!DesktopOs.isWindows) null
        else listOf("xinput1_4", "xinput1_3", "xinput9_1_0").firstNotNullOfOrNull { dll ->
            runCatching { Native.load(dll, XInputLib::class.java) }.getOrNull()
        }
    }

    private val winmmLib: WinMmLib? by lazy {
        if (!DesktopOs.isWindows) null
        else runCatching { Native.load("winmm", WinMmLib::class.java) }.getOrNull()
    }

    private val winPrevDown = BooleanArray(256)
    private val macPrevKeyDown = BooleanArray(128)
    private val macPrevMouseDown = BooleanArray(3)
    private var initialized = false

    // XInput 狀態追蹤（4 組插槽：Xbox / Steam Virtual XInput 手把）
    private val xinputPrevButtons = IntArray(4)
    private val xinputPrevLt = BooleanArray(4)
    private val xinputPrevRt = BooleanArray(4)
    private val xinputInitialized = BooleanArray(4)

    // WinMM 狀態追蹤（16 組插槽：PS4 / PS5 DualSense / Switch Pro 原生 HID）
    private val winmmPrevButtons = IntArray(16)
    private val winmmPrevPovActive = BooleanArray(16)
    private val winmmInitialized = BooleanArray(16)

    fun pollNewPresses(includeController: Boolean = true): InputPollCounts {
        return when {
            DesktopOs.isWindows -> pollWindows(includeController)
            DesktopOs.isMac -> pollMac()
            else -> InputPollCounts()
        }
    }

    private fun pollWindows(includeController: Boolean): InputPollCounts {
        val base = runCatching {
            val user32 = User32.INSTANCE
            var keys = 0
            var mouse = 0
            // 僅掃描滑鼠左右中鍵 (0x01,0x02,0x04) 與標準鍵盤按鍵 (0x08..0xFE)，不含滾輪
            for (vk in 1..254) {
                if (vk == 0x03 || vk in 0x05..0x07) continue
                val down = (user32.GetAsyncKeyState(vk).toInt() and 0x8000) != 0
                if (initialized && down && !winPrevDown[vk]) {
                    if (vk == 0x01 || vk == 0x02 || vk == 0x04) mouse++ else keys++
                }
                winPrevDown[vk] = down
            }
            initialized = true
            InputPollCounts(keyPresses = keys, mousePresses = mouse)
        }.getOrDefault(InputPollCounts())

        if (!includeController) return base
        val controllerCount = pollWindowsControllers()
        return base.copy(controllerPresses = controllerCount)
    }

    private fun pollWindowsControllers(): Int {
        var xinputConnected = 0
        var xinputPresses = 0
        val xi = xinputLib
        if (xi != null) {
            val state = XInputState()
            for (idx in 0 until 4) {
                val res = runCatching { xi.XInputGetState(idx, state) }.getOrDefault(-1)
                if (res == 0) {
                    xinputConnected++
                    val buttons = state.Gamepad.wButtons.toInt() and 0xFFFF
                    val ltDown = (state.Gamepad.bLeftTrigger.toInt() and 0xFF) > 128
                    val rtDown = (state.Gamepad.bRightTrigger.toInt() and 0xFF) > 128
                    if (xinputInitialized[idx]) {
                        val newlyPressed = buttons and xinputPrevButtons[idx].inv()
                        xinputPresses += Integer.bitCount(newlyPressed)
                        if (ltDown && !xinputPrevLt[idx]) xinputPresses++
                        if (rtDown && !xinputPrevRt[idx]) xinputPresses++
                    }
                    xinputPrevButtons[idx] = buttons
                    xinputPrevLt[idx] = ltDown
                    xinputPrevRt[idx] = rtDown
                    xinputInitialized[idx] = true
                } else {
                    xinputInitialized[idx] = false
                    xinputPrevButtons[idx] = 0
                    xinputPrevLt[idx] = false
                    xinputPrevRt[idx] = false
                }
            }
        }

        var winmmConnected = 0
        var winmmPresses = 0
        val wm = winmmLib
        if (wm != null) {
            val info = JoyInfoEx()
            for (idx in 0 until 16) {
                info.dwSize = 52
                info.dwFlags = 0xC0
                val res = runCatching { wm.joyGetPosEx(idx, info) }.getOrDefault(-1)
                if (res == 0) {
                    winmmConnected++
                    val buttons = info.dwButtons
                    val povActive = info.dwPOV != 0xFFFF && (info.dwPOV and 0xFFFF) != 0xFFFF
                    if (winmmInitialized[idx]) {
                        val newlyPressed = buttons and winmmPrevButtons[idx].inv()
                        winmmPresses += Integer.bitCount(newlyPressed)
                        if (povActive && !winmmPrevPovActive[idx]) winmmPresses++
                    }
                    winmmPrevButtons[idx] = buttons
                    winmmPrevPovActive[idx] = povActive
                    winmmInitialized[idx] = true
                } else {
                    winmmInitialized[idx] = false
                    winmmPrevButtons[idx] = 0
                    winmmPrevPovActive[idx] = false
                }
            }
        }

        // 若 Steam 手把輸入同時將 PS/Switch 實體手把映射為 XInput 虛擬手把，避免同按一下被雙重計數
        return when {
            xinputConnected == 0 -> winmmPresses
            winmmConnected <= xinputConnected -> maxOf(xinputPresses, winmmPresses)
            else -> xinputPresses + winmmPresses
        }
    }

    private fun pollMac(): InputPollCounts {
        val cg = cgInput ?: return InputPollCounts()
        return runCatching {
            var keys = 0
            var mouse = 0
            for (btn in 0..2) {
                val down = cg.CGEventSourceButtonState(0, btn)
                if (initialized && down && !macPrevMouseDown[btn]) {
                    mouse++
                }
                macPrevMouseDown[btn] = down
            }
            for (kc in 0..127) {
                val down = cg.CGEventSourceKeyState(0, kc.toShort())
                if (initialized && down && !macPrevKeyDown[kc]) {
                    keys++
                }
                macPrevKeyDown[kc] = down
            }
            initialized = true
            InputPollCounts(keyPresses = keys, mousePresses = mouse)
        }.getOrDefault(InputPollCounts())
    }
}
