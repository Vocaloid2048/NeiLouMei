package com.voc2048.neiloumei.window

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingWindow
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowDecoration
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.tray.createPetWindowIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.awt.Dimension
import java.awt.MouseInfo
import java.awt.Toolkit
import java.awt.Window
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

internal const val PET_WINDOW_TITLE = "你滷味 - 阿茶"
private const val MENU_HIDE_GRACE_MS = 450L

/**
 * 透明無邊框置頂桌寵視窗容器：
 * - 主視窗緊貼阿茶與鍋體（不含懸浮選單高度），Windows 下隱藏工作列但保留於 Alt+Tab
 * - 懸浮選單以獨立透明視窗顯示於正上方並依 petScale 等比放大
 * Transparent pet window host tightly sized to the pet, with a separate proportionally scaled hover menu window.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun PetWindowHost(
    visible: Boolean,
    petScale: Float,
    windowState: WindowState,
    onWindowReady: (Window) -> Unit,
    onHoverChanged: (Boolean) -> Unit,
    onPoke: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onCloseRequest: () -> Unit,
    hoverMenuContent: @Composable (visible: Boolean) -> Unit,
    petContent: @Composable () -> Unit,
) {
    var isDragging by remember { mutableStateOf(false) }
    var showHoverMenu by remember { mutableStateOf(false) }
    var petWindow by remember { mutableStateOf<Window?>(null) }
    var menuWindow by remember { mutableStateOf<Window?>(null) }
    var measuredMenuHeightPx by remember { mutableIntStateOf(0) }
    val baseDensity = LocalDensity.current

    val petSizeDp = (BASE_PET_SIZE_DP * petScale).roundToInt().dp
    val menuWidthDp = (BASE_MENU_WIDTH_DP * petScale).roundToInt().dp
    val fallbackMenuHeightDp = (BASE_MENU_HEIGHT_DP * petScale).roundToInt()
    val resolvedMenuHeightInt = if (measuredMenuHeightPx > 0) {
        ceil(measuredMenuHeightPx / baseDensity.density).toInt().coerceAtLeast(80)
    } else {
        fallbackMenuHeightDp
    }
    val menuHeightDp = resolvedMenuHeightInt.dp
    val menuWindowState = rememberWindowState(
        size = DpSize(menuWidthDp, menuHeightDp),
    )
    val petIcon = remember { BitmapPainter(createPetWindowIcon(64)) }

    fun syncMenuPosition(win: Window) {
        val menuW = (BASE_MENU_WIDTH_DP * petScale).roundToInt()
        val menuH = resolvedMenuHeightInt
        // 距離縮減為原本的 3/4，水平置中於阿茶視窗並夾緊螢幕邊界，同步強制更新視窗尺寸
        val fixedGap = 8
        val eggTopY = win.y + (win.height * 0.20f).roundToInt()
        val screenW = runCatching { Toolkit.getDefaultToolkit().screenSize.width }.getOrDefault(1920)
        val targetX = (win.x + (win.width - menuW) / 2).coerceIn(4, (screenW - menuW - 4).coerceAtLeast(4))
        val targetY = (eggTopY - menuH - fixedGap).coerceAtLeast(4)
        menuWindowState.size = DpSize(menuW.dp, menuH.dp)
        menuWindowState.position = WindowPosition.Absolute(targetX.dp, targetY.dp)
        menuWindow?.let { mw ->
            if (mw.width != menuW || mw.height != menuH) {
                mw.preferredSize = Dimension(menuW, menuH)
                mw.setSize(menuW, menuH)
                mw.validate()
            }
            mw.setLocation(targetX, targetY)
        }
    }

    LaunchedEffect(showHoverMenu, petScale, resolvedMenuHeightInt) {
        windowState.size = DpSize(petSizeDp, petSizeDp)
        menuWindowState.size = DpSize(menuWidthDp, menuHeightDp)
        petWindow?.let { win ->
            if (DesktopOs.isWindows) {
                delay(30)
                applyWindowsPetHitShape(win)
            }
            if (showHoverMenu) {
                syncMenuPosition(win)
            }
        }
    }

    SwingWindow(
        onCloseRequest = onCloseRequest,
        visible = visible,
        state = windowState,
        title = PET_WINDOW_TITLE,
        icon = petIcon,
        decoration = WindowDecoration.Undecorated(),
        transparent = true,
        alwaysOnTop = true,
        resizable = false,
        init = { },
    ) {
        LaunchedEffect(window) {
            petWindow = window
            onWindowReady(window)
            var nsWindow: com.sun.jna.Pointer? = null
            if (DesktopOs.isWindows) {
                hideWindowsTaskbarKeepAltTab(window)
                applyWindowsPetHitShape(window)
                window.addComponentListener(
                    object : ComponentAdapter() {
                        override fun componentResized(e: ComponentEvent?) {
                            applyWindowsPetHitShape(window)
                        }
                    },
                )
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
            var lastInsideAtMs = 0L

            while (isActive) {
                val now = System.currentTimeMillis()
                val insidePet = isCursorInPetHitArea(window)
                val insideMenu = showHoverMenu && isCursorInsideWindow(menuWindow)
                val insideAny = insidePet || insideMenu

                if (insideAny) {
                    lastInsideAtMs = now
                }

                val nextShowMenu = when {
                    !visible || isDragging -> false
                    insidePet -> true
                    showHoverMenu && (insideMenu || now - lastInsideAtMs < MENU_HIDE_GRACE_MS) -> true
                    else -> false
                }
                if (nextShowMenu != showHoverMenu) {
                    showHoverMenu = nextShowMenu
                    if (nextShowMenu) {
                        syncMenuPosition(window)
                    }
                } else if (showHoverMenu) {
                    syncMenuPosition(window)
                }

                if (insidePet != lastHover) {
                    onHoverChanged(insidePet)
                    lastHover = insidePet
                }

                if (DesktopOs.isMac && nsWindow != null) {
                    val shouldIgnore = !isDragging && !insidePet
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
                        val down = awaitFirstDown(requireUnconsumed = true)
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
            val petBaseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = petBaseDensity.density * petScale,
                    fontScale = petBaseDensity.fontScale,
                ),
            ) {
                petContent()
            }
        }
    }

    // 獨立懸浮選單視窗：不計入阿茶主視窗高度，並依 petScale 等比縮放
    SwingWindow(
        onCloseRequest = { showHoverMenu = false },
        visible = visible && showHoverMenu,
        state = menuWindowState,
        title = "NeiLouMei_HoverMenu",
        decoration = WindowDecoration.Undecorated(),
        transparent = true,
        alwaysOnTop = true,
        focusable = false,
        resizable = false,
        init = { composeWindow ->
            if (DesktopOs.isWindows) {
                composeWindow.type = Window.Type.UTILITY
            }
        },
    ) {
        LaunchedEffect(window) {
            menuWindow = window
        }
        val windowBaseDensity = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(
                density = windowBaseDensity.density * petScale,
                fontScale = windowBaseDensity.fontScale,
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight(unbounded = true, align = Alignment.Top)
                    .padding(2.dp)
                    .onSizeChanged { size ->
                        if (size.height > 0 && size.height != measuredMenuHeightPx) {
                            measuredMenuHeightPx = size.height
                        }
                    },
            ) {
                hoverMenuContent(true)
            }
        }
    }
}
