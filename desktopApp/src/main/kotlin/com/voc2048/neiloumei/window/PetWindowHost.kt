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
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowDecoration
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.awt.MouseInfo
import java.awt.Window
import kotlin.math.abs

internal const val PET_WINDOW_TITLE = "NeiLouMei_Pet"

/**
 * 透明無邊框置頂桌寵視窗容器，負責跨平台拖曳、點擊穿透與移入／單擊事件回報。
 * Transparent undecorated always-on-top pet window host handling drag, click-through, hover, and tap.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PetWindowHost(
    visible: Boolean,
    windowState: WindowState,
    onWindowReady: (Window) -> Unit,
    onHoverChanged: (Boolean) -> Unit,
    onPoke: () -> Unit,
    onContextMenu: (localX: Int, localY: Int) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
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
                var lastHover: Boolean? = null
                while (isActive) {
                    val hovered = isCursorInPetHitArea(window)
                    if (hovered != lastHover) {
                        onHoverChanged(hovered)
                        lastHover = hovered
                    }
                    delay(80)
                }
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
                    MacOsWindowBridge.configurePetWindow(nsWindow)
                    var lastIgnore: Boolean? = null
                    var lastHover: Boolean? = null
                    while (isActive) {
                        val inside = isCursorInPetHitArea(window)
                        if (inside != lastHover) {
                            onHoverChanged(inside)
                            lastHover = inside
                        }
                        val shouldIgnore = !isDragging && !inside
                        if (shouldIgnore != lastIgnore) {
                            MacOsWindowBridge.setIgnoresMouseEvents(nsWindow, shouldIgnore)
                            lastIgnore = shouldIgnore
                        }
                        delay(40)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(window) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (currentEvent.buttons.isSecondaryPressed) {
                            down.consume()
                            onContextMenu(
                                down.position.x.toInt(),
                                down.position.y.toInt(),
                            )
                            return@awaitEachGesture
                        }
                        val startMouse = MouseInfo.getPointerInfo()?.location ?: return@awaitEachGesture
                        val startWinX = window.x
                        val startWinY = window.y
                        var moved = false
                        isDragging = true
                        try {
                            drag(down.id) { change ->
                                change.consume()
                                val curMouse = MouseInfo.getPointerInfo()?.location ?: return@drag
                                val dx = curMouse.x - startMouse.x
                                val dy = curMouse.y - startMouse.y
                                if (!moved && (abs(dx) >= 4 || abs(dy) >= 4)) {
                                    moved = true
                                    onDragStart()
                                }
                                if (moved) {
                                    val nextX = startWinX + dx
                                    val nextY = startWinY + dy
                                    window.setLocation(nextX, nextY)
                                    windowState.position = WindowPosition.Absolute(nextX.dp, nextY.dp)
                                }
                            }
                            if (moved) {
                                onDragEnd()
                            } else {
                                onPoke()
                            }
                        } catch (_: Throwable) {
                            if (moved) onDragEnd()
                        } finally {
                            isDragging = false
                        }
                    }
                },
        ) {
            content()
        }
    }
}
