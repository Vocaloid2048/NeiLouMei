package com.voc2048.neiloumei.window

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingWindow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowDecoration
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.awt.MouseInfo
import java.awt.Window

internal const val PET_WINDOW_TITLE = "NeiLouMei_Pet"

/**
 * 透明無邊框置頂桌寵視窗容器，負責跨平台拖曳與點擊穿透。
 * Transparent undecorated always-on-top pet window host handling drag and click-through.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PetWindowHost(
    visible: Boolean,
    windowState: WindowState,
    onWindowReady: (Window) -> Unit,
    onCloseRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    SwingWindow(
        onCloseRequest = onCloseRequest,
        visible = visible,
        state = windowState,
        title = PET_WINDOW_TITLE,
        decoration = WindowDecoration.Undecorated(),
        transparent = true,
        alwaysOnTop = true,
        resizable = false,
        init = { composeWindow ->
            if (DesktopOs.isWindows) {
                composeWindow.type = Window.Type.UTILITY
            }
        },
    ) {
        var isDragging by remember { mutableStateOf(false) }

        LaunchedEffect(window) {
            onWindowReady(window)
            if (DesktopOs.isWindows) {
                applyWindowsPetHitShape(window)
            } else if (DesktopOs.isMac) {
                while ((window.width <= 10 || window.height <= 10) && isActive) {
                    delay(50)
                }
                var nsWindow = MacOsWindowBridge.findNsWindowByTitle(PET_WINDOW_TITLE)
                var attempts = 0
                while (nsWindow == null && attempts < 20 && isActive) {
                    delay(50)
                    nsWindow = MacOsWindowBridge.findNsWindowByTitle(PET_WINDOW_TITLE)
                    attempts++
                }
                if (nsWindow != null) {
                    println("[MacOS] Attached NSWindow=$nsWindow bounds=(${window.x},${window.y},${window.width},${window.height})")
                    MacOsWindowBridge.configurePetWindow(nsWindow)
                    var lastIgnore: Boolean? = null
                    while (isActive) {
                        val shouldIgnore = !isDragging && !isCursorInPetHitArea(window)
                        if (shouldIgnore != lastIgnore) {
                            val actual = MacOsWindowBridge.setIgnoresMouseEvents(nsWindow, shouldIgnore)
                            println("[MacOS] ignoresMouseEvents want=$shouldIgnore actual=$actual mouse=${MouseInfo.getPointerInfo()?.location} win=(${window.x},${window.y})")
                            lastIgnore = shouldIgnore
                        }
                        delay(40)
                    }
                } else {
                    println("[MacOS] NSWindow not found for title=$PET_WINDOW_TITLE")
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(window) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startMouse = MouseInfo.getPointerInfo()?.location ?: return@awaitEachGesture
                        val startWinX = window.x
                        val startWinY = window.y
                        isDragging = true
                        if (DesktopOs.isMac) {
                            println("[MacOS] pointerDown at win=($startWinX,$startWinY) mouse=($startMouse)")
                        }
                        try {
                            drag(down.id) { change ->
                                change.consume()
                                val curMouse = MouseInfo.getPointerInfo()?.location ?: return@drag
                                val nextX = startWinX + (curMouse.x - startMouse.x)
                                val nextY = startWinY + (curMouse.y - startMouse.y)
                                window.setLocation(nextX, nextY)
                                windowState.position = WindowPosition.Absolute(nextX.dp, nextY.dp)
                            }
                        } finally {
                            isDragging = false
                            if (DesktopOs.isMac) {
                                println("[MacOS] pointerUp at win=(${window.x},${window.y})")
                            }
                        }
                    }
                },
        ) {
            content()
        }
    }
}
