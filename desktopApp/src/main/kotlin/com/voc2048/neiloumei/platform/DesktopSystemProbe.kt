package com.voc2048.neiloumei.platform

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.platform.win32.Kernel32
import com.sun.jna.platform.win32.User32
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.platform.win32.WinDef.RECT
import com.sun.jna.platform.win32.WinUser
import com.voc2048.neiloumei.window.DesktopOs
import java.awt.GraphicsEnvironment
import java.awt.Window

/**
 * 桌面系統能力探針：查詢 OS 閒置秒數與前景全螢幕應用狀態。
 * 嚴格遵守隱私承諾：不監聽全域鍵鼠、不讀取視窗標題或應用名稱、不要求輔助使用權限。
 * Desktop system probe: queries OS idle seconds and fullscreen state without input hooks or window titles.
 */
internal object DesktopSystemProbe : IdleTimeProvider {

    private interface CoreGraphicsLib : Library {
        fun CGEventSourceSecondsSinceLastEventType(stateId: Int, eventType: Int): Double
    }

    private val coreGraphics: CoreGraphicsLib? by lazy {
        if (!DesktopOs.isMac) null
        else runCatching { Native.load("CoreGraphics", CoreGraphicsLib::class.java) }.getOrNull()
    }

    override fun getIdleSeconds(): Double {
        return when {
            DesktopOs.isWindows -> getWindowsIdleSeconds()
            DesktopOs.isMac -> getMacIdleSeconds()
            else -> 0.0
        }
    }

    fun isFullscreenAppActive(petWindow: Window?): Boolean {
        if (DesktopOs.isWindows) {
            return isWindowsFullscreenActive(petWindow)
        }
        return false
    }

    private fun getWindowsIdleSeconds(): Double {
        return runCatching {
            val info = WinUser.LASTINPUTINFO()
            if (!User32.INSTANCE.GetLastInputInfo(info)) return 0.0
            val tickCount = Kernel32.INSTANCE.GetTickCount()
            val idleMs = (tickCount.toLong() and 0xFFFFFFFFL) - (info.dwTime.toLong() and 0xFFFFFFFFL)
            (idleMs.coerceAtLeast(0L)) / 1000.0
        }.getOrDefault(0.0)
    }

    private fun getMacIdleSeconds(): Double {
        val cg = coreGraphics ?: return 0.0
        return runCatching {
            cg.CGEventSourceSecondsSinceLastEventType(0, -1).coerceAtLeast(0.0)
        }.getOrDefault(0.0)
    }

    private fun isWindowsFullscreenActive(petWindow: Window?): Boolean {
        return runCatching {
            val user32 = User32.INSTANCE
            val fg: HWND = user32.GetForegroundWindow() ?: return false

            if (petWindow != null) {
                val ownPtr = runCatching { Native.getWindowPointer(petWindow) }.getOrNull()
                if (ownPtr != null && fg.pointer == ownPtr) return false
            }
            // 忽略本程式自身的所有視窗（包含功能選單、懸浮卡片與彈窗）
            val pidRef = com.sun.jna.ptr.IntByReference()
            user32.GetWindowThreadProcessId(fg, pidRef)
            if (pidRef.value == Kernel32.INSTANCE.GetCurrentProcessId()) {
                return false
            }

            val classBuf = CharArray(64)
            val len = user32.GetClassName(fg, classBuf, classBuf.size)
            val className = if (len > 0) String(classBuf, 0, len) else ""
            if (className == "Progman" || className == "WorkerW" || className == "Shell_TrayWnd" || className == "Shell_SecondaryTrayWnd") {
                return false
            }

            val fgRect = RECT()
            if (!user32.GetWindowRect(fg, fgRect)) return false

            val monitor = user32.MonitorFromWindow(fg, WinUser.MONITOR_DEFAULTTONEAREST)
            val monitorInfo = WinUser.MONITORINFO()
            if (!user32.GetMonitorInfo(monitor, monitorInfo).booleanValue()) {
                val bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().defaultScreenDevice.defaultConfiguration.bounds
                return fgRect.left <= bounds.x &&
                    fgRect.top <= bounds.y &&
                    fgRect.right >= bounds.x + bounds.width &&
                    fgRect.bottom >= bounds.y + bounds.height
            }

            val mr = monitorInfo.rcMonitor
            fgRect.left <= mr.left &&
                fgRect.top <= mr.top &&
                fgRect.right >= mr.right &&
                fgRect.bottom >= mr.bottom
        }.getOrDefault(false)
    }
}
