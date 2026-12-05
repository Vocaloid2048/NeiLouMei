package com.voc2048.neiloumei.window

import com.sun.jna.Function
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.platform.win32.COM.COMUtils
import com.sun.jna.platform.win32.Guid.CLSID
import com.sun.jna.platform.win32.Guid.GUID
import com.sun.jna.platform.win32.Ole32
import com.sun.jna.platform.win32.WTypes
import com.sun.jna.platform.win32.WinDef.HWND
import com.sun.jna.ptr.PointerByReference
import java.awt.Window
import java.awt.geom.Area
import java.awt.geom.RoundRectangle2D

/**
 * Windows 視窗輔助：透過 ITaskbarList.DeleteTab 隱藏工作列圖示（同時保留在 Alt+Tab 中），
 * 並設定蛋與鍋體的點擊穿透形狀區域。
 * Windows helper: hides taskbar button via ITaskbarList (keeping Alt+Tab) and sets hit shape.
 */
internal fun applyWindowsPetHitShape(window: Window, fallbackSizeDp: Double = 280.0) {
    if (!DesktopOs.isWindows) return
    val w = window.width.toDouble().takeIf { it > 0 } ?: fallbackSizeDp
    val h = window.height.toDouble().takeIf { it > 0 } ?: fallbackSizeDp
    val unit = minOf(w, h) / 32.0
    val ox = (w - 32.0 * unit) / 2.0
    val oy = (h - 32.0 * unit) / 2.0

    val eggShape = RoundRectangle2D.Double(
        ox + 10.0 * unit,
        oy + 5.0 * unit,
        12.0 * unit,
        14.0 * unit,
        4.0 * unit,
        4.0 * unit,
    )
    val potShape = RoundRectangle2D.Double(
        ox + 3.0 * unit,
        oy + 13.5 * unit,
        26.0 * unit,
        15.5 * unit,
        4.0 * unit,
        4.0 * unit,
    )

    val hitArea = Area(eggShape).apply { add(Area(potShape)) }
    runCatching { window.shape = hitArea }
}

/**
 * 透過 Win32 ITaskbarList::DeleteTab 移除工作列按鈕，但保留 Alt+Tab 切換與視窗擷取能力。
 * Removes the Windows taskbar button via COM ITaskbarList::DeleteTab while keeping Alt+Tab visibility.
 */
internal fun hideWindowsTaskbarKeepAltTab(window: Window) {
    if (!DesktopOs.isWindows) return
    runCatching {
        val hwndPtr = Native.getWindowPointer(window) ?: return
        val hwnd = HWND(hwndPtr)
        Ole32.INSTANCE.CoInitializeEx(Pointer.NULL, Ole32.COINIT_APARTMENTTHREADED)
        val clsidTaskbarList = CLSID("56FDF344-FD6D-11d0-958A-006097C9A090")
        val iidTaskbarList = GUID("56FDF342-FD6D-11d0-958A-006097C9A090")
        val ppv = PointerByReference()
        val hr = Ole32.INSTANCE.CoCreateInstance(
            clsidTaskbarList,
            null,
            WTypes.CLSCTX_INPROC_SERVER,
            iidTaskbarList,
            ppv,
        )
        if (!COMUtils.SUCCEEDED(hr)) return
        val taskbarPtr = ppv.value ?: return
        val vtable = taskbarPtr.getPointer(0)
        val ptrSize = Native.POINTER_SIZE.toLong()
        // ITaskbarList vtable: 0=QI, 1=AddRef, 2=Release, 3=HrInit, 4=AddTab, 5=DeleteTab
        val hrInit = Function.getFunction(vtable.getPointer(3L * ptrSize), Function.ALT_CONVENTION)
        val deleteTab = Function.getFunction(vtable.getPointer(5L * ptrSize), Function.ALT_CONVENTION)
        val release = Function.getFunction(vtable.getPointer(2L * ptrSize), Function.ALT_CONVENTION)
        hrInit.invokeInt(arrayOf(taskbarPtr))
        deleteTab.invokeInt(arrayOf(taskbarPtr, hwnd))
        release.invokeInt(arrayOf(taskbarPtr))
    }
}
