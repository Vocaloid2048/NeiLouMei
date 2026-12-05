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
import kotlin.math.abs

internal const val PET_WINDOW_TITLE = "NeiLouMei_Pet"
private const val MENU_HIDE_GRACE_MS = 450L

/**
 * 透明無邊框置頂桌寵視窗容器，負責跨平台拖曳、點擊穿透與上方懸浮選單顯示控制。
 * Transparent always-on-top pet window host handling drag, click-through, and hover menu visibility.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PetWindowHost(
    visible: Boolean,
    windowState: WindowState,
    onWindowReady: (Window) -> Unit,
    onHoverChanged: (Boolean) -> Unit,
    onPoke: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onCloseRequest: () -> Unit,
    content: @Composable (showHoverMenu: Boolean) -> Unit,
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
        var showHoverMenu by remember { mutableStateOf(false) }

        LaunchedEffect(window) {
            onWindowReady(window)
            var nsWindow: com.sun.jna.Pointer? = null
            if (DesktopOs.isWindows) {
                applyWindowsPetHitShape(window, includeMenu = false)
            } else if (DesktopOs.isMac) {
                while ((window.width <= 10 || window.height <= 10) && isActive) {
                    delay(50)
                }
                var attempts = 0
                while (nsWindow == null && attempts < 20 && isActive) {
                    nsWindow = MacOsWindowBridge.findNsWindowByTitle(PET_WINDOW_TITLE)
                    if (nsWindow == null) delay(50)
                    attempts++
                }
                if (nsWindow != null) {
                    MacOsWindowBridge.configurePetWindow(nsWindow)
                }
            }

            var lastIgnore: Boolean? = null
            var lastHover: Boolean? = null
            var lastShapeWithMenu: Boolean? = null
            var lastInsideAtMs = 0L

            while (isActive) {
                val now = System.currentTimeMillis()
                val insidePet = isCursorInPetHitArea(window, includeMenu = false)
                val insideAny = isCursorInPetHitArea(window, includeMenu = showHoverMenu)

                if (insideAny) {
                    lastInsideAtMs = now
                }

                val nextShowMenu = when {
                    isDragging -> false
                    insidePet -> true
                    showHoverMenu && (insideAny || now - lastInsideAtMs < MENU_HIDE_GRACE_MS) -> true
                    else -> false
                }
                if (nextShowMenu != showHoverMenu) {
                    showHoverMenu = nextShowMenu
                }

                if (insidePet != lastHover) {
                    onHoverChanged(insidePet)
                    lastHover = insidePet
                }

                if (DesktopOs.isWindows && showHoverMenu != lastShapeWithMenu) {
                    applyWindowsPetHitShape(window, includeMenu = showHoverMenu)
                    lastShapeWithMenu = showHoverMenu
                } else if (DesktopOs.isMac && nsWindow != null) {
                    val shouldIgnore = !isDragging && !isCursorInPetHitArea(window, includeMenu = showHoverMenu)
                    if (shouldIgnore != lastIgnore) {
                        MacOsWindowBridge.setIgnoresMouseEvents(nsWindow, shouldIgnore)
                        lastIgnore = shouldIgnore
                    }
                }
                delay(40)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(window) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // 若點擊在上方懸浮選單區域，交由按鈕處理，不觸發拖曳或關閉選單
                        if (showHoverMenu && down.position.y < 172.dp.toPx()) {
                            return@awaitEachGesture
                        }
                        val startMouse = MouseInfo.getPointerInfo()?.location ?: return@awaitEachGesture
                        val startWinX = window.x
                        val startWinY = window.y
                        var moved = false
                        try {
                            drag(down.id) { change ->
                                change.consume()
                                val curMouse = MouseInfo.getPointerInfo()?.location ?: return@drag
                                val dx = curMouse.x - startMouse.x
                                val dy = curMouse.y - startMouse.y
                                if (!moved && (abs(dx) >= 4 || abs(dy) >= 4)) {
                                    moved = true
                                    isDragging = true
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
            content(showHoverMenu)
        }
    }
}
