package com.voc2048.neiloumei.window

import com.sun.jna.Callback
import com.sun.jna.Function
import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.NativeLibrary
import com.sun.jna.Pointer

/**
 * macOS Objective-C Runtime 橋接：取得對應 NSWindow，動態切換點擊穿透與視窗層級。
 * macOS Objective-C runtime bridge to toggle NSWindow.ignoresMouseEvents and floating level.
 */
internal object MacOsWindowBridge {
    private interface ObjCLib : Library {
        fun objc_getClass(name: String): Pointer?
        fun sel_registerName(name: String): Pointer?
        fun object_getClass(obj: Pointer): Pointer?
        fun class_replaceMethod(cls: Pointer, name: Pointer, imp: Callback, types: String): Pointer?
    }

    private interface AcceptsFirstMouseCallback : Callback {
        fun invoke(self: Pointer, sel: Pointer, event: Pointer?): Int
    }

    private interface DispatchWorkCallback : Callback {
        fun invoke(context: Pointer?)
    }

    private val dispatchMainQueue: Pointer? by lazy {
        if (!DesktopOs.isMac) null
        else runCatching {
            NativeLibrary.getInstance("System").getGlobalVariableAddress("_dispatch_main_q")
        }.getOrNull()
    }

    private val dispatchAsyncF: Function? by lazy {
        if (!DesktopOs.isMac) null
        else runCatching { Function.getFunction("System", "dispatch_async_f") }.getOrNull()
    }

    // 保留進行中的主執行緒任務參考，避免被 GC 提前回收
    private val pendingMainCallbacks = java.util.Collections.synchronizedSet(mutableSetOf<DispatchWorkCallback>())

    private fun runOnMainThread(block: () -> Unit) {
        val queue = dispatchMainQueue
        val asyncF = dispatchAsyncF
        if (queue == null || asyncF == null) {
            block()
            return
        }
        lateinit var cb: DispatchWorkCallback
        cb = object : DispatchWorkCallback {
            override fun invoke(context: Pointer?) {
                try {
                    block()
                } finally {
                    pendingMainCallbacks.remove(cb)
                }
            }
        }
        pendingMainCallbacks.add(cb)
        asyncF.invokeVoid(arrayOf(queue, null, cb))
    }

    // 保留強引用避免 JNA Callback 被 GC 回收
    private val acceptsFirstMouseCb = object : AcceptsFirstMouseCallback {
        override fun invoke(self: Pointer, sel: Pointer, event: Pointer?): Int = 1
    }

    private val objc: ObjCLib? by lazy {
        if (!DesktopOs.isMac) null
        else runCatching { Native.load("objc", ObjCLib::class.java) }.getOrNull()
    }

    private val msgSend: Function? by lazy {
        if (!DesktopOs.isMac) null
        else runCatching { Function.getFunction("objc", "objc_msgSend") }.getOrNull()
    }

    fun findNsWindowByTitle(title: String): Pointer? {
        val lib = objc ?: return null
        val send = msgSend ?: return null
        return runCatching {
            val nsAppCls = lib.objc_getClass("NSApplication") ?: return null
            val sharedAppSel = lib.sel_registerName("sharedApplication") ?: return null
            val nsApp = send.invokePointer(arrayOf(nsAppCls, sharedAppSel)) ?: return null

            val windowsSel = lib.sel_registerName("windows") ?: return null
            val windows = send.invokePointer(arrayOf(nsApp, windowsSel)) ?: return null

            val countSel = lib.sel_registerName("count") ?: return null
            val objectAtIndexSel = lib.sel_registerName("objectAtIndex:") ?: return null
            val titleSel = lib.sel_registerName("title") ?: return null
            val utf8Sel = lib.sel_registerName("UTF8String") ?: return null

            val count = send.invokeLong(arrayOf(windows, countSel))
            var firstVisible: Pointer? = null
            val isVisibleSel = lib.sel_registerName("isVisible")
            for (i in 0 until count) {
                val win = send.invokePointer(arrayOf(windows, objectAtIndexSel, i)) ?: continue
                if (firstVisible == null && isVisibleSel != null && send.invokeInt(arrayOf(win, isVisibleSel)) != 0) {
                    firstVisible = win
                }
                val nsTitle = send.invokePointer(arrayOf(win, titleSel)) ?: continue
                val cStr = send.invokeString(arrayOf(nsTitle, utf8Sel), false)
                if (cStr == title) return win
            }
            firstVisible
        }.getOrNull()
    }

    fun configurePetWindow(nsWindow: Pointer, alwaysOnTop: Boolean = true) {
        val lib = objc ?: return
        val send = msgSend ?: return
        runOnMainThread {
            runCatching {
                lib.sel_registerName("setHasShadow:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, 0))
                }
                lib.sel_registerName("setHidesOnDeactivate:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, 0))
                }
                // NSFloatingWindowLevel = 3 (置頂) / NSNormalWindowLevel = 0 (一般層級)
                lib.sel_registerName("setLevel:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, if (alwaysOnTop) 3L else 0L))
                }
                // 補上 Titled + FullSizeContentView 並隱藏標題列與三顆交通燈按鈕，讓 Discord 將其辨識為標準可擷取視窗
                lib.sel_registerName("setStyleMask:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, 1L or 32768L))
                }
                lib.sel_registerName("setTitlebarAppearsTransparent:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, 1))
                }
                lib.sel_registerName("setTitleVisibility:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, 1L))
                }
                lib.sel_registerName("standardWindowButton:")?.let { btnSel ->
                    val hideSel = lib.sel_registerName("setHidden:")
                    if (hideSel != null) {
                        for (btnType in 0L..2L) {
                            val btn = send.invokePointer(arrayOf(nsWindow, btnSel, btnType))
                            if (btn != null) send.invokeVoid(arrayOf(btn, hideSel, 1))
                        }
                    }
                }
                // NSWindowSharingReadOnly = 1：允許 macOS Discord / ScreenCaptureKit 擷取此視窗
                lib.sel_registerName("setSharingType:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, 1L))
                }
                // 確保視窗出現在 macOS Window 清單與各桌面空間
                lib.sel_registerName("setExcludedFromWindowsMenu:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, 0))
                }
                // NSWindowCollectionBehaviorCanJoinAllSpaces (1) | FullScreenAuxiliary (256)
                lib.sel_registerName("setCollectionBehavior:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, 257L))
                }
                // 讓 AWTView 在 App 處於背景（其他視窗為前景）時仍接收第一次 mouseDown 與拖曳
                lib.sel_registerName("contentView")?.let { contentViewSel ->
                    val contentView = send.invokePointer(arrayOf(nsWindow, contentViewSel))
                    if (contentView != null) {
                        val viewCls = lib.object_getClass(contentView)
                        val acceptsSel = lib.sel_registerName("acceptsFirstMouse:")
                        if (viewCls != null && acceptsSel != null) {
                            lib.class_replaceMethod(viewCls, acceptsSel, acceptsFirstMouseCb, "c@:@")
                        }
                    }
                }
            }
        }
    }

    fun setAlwaysOnTop(nsWindow: Pointer, alwaysOnTop: Boolean) {
        val lib = objc ?: return
        val send = msgSend ?: return
        runOnMainThread {
            runCatching {
                lib.sel_registerName("setLevel:")?.let { sel ->
                    send.invokeVoid(arrayOf(nsWindow, sel, if (alwaysOnTop) 3L else 0L))
                }
                if (alwaysOnTop) {
                    lib.sel_registerName("orderFrontRegardless")?.let { sel ->
                        send.invokeVoid(arrayOf(nsWindow, sel))
                    }
                }
            }
        }
    }

    fun setIgnoresMouseEvents(nsWindow: Pointer, ignore: Boolean): Boolean {
        val lib = objc ?: return false
        val send = msgSend ?: return false
        runOnMainThread {
            runCatching {
                val setSel = lib.sel_registerName("setIgnoresMouseEvents:") ?: return@runOnMainThread
                send.invokeVoid(arrayOf(nsWindow, setSel, if (ignore) 1 else 0))
                if (!ignore) {
                    lib.sel_registerName("orderFrontRegardless")?.let { sel ->
                        send.invokeVoid(arrayOf(nsWindow, sel))
                    }
                }
            }
        }
        return ignore
    }
}
