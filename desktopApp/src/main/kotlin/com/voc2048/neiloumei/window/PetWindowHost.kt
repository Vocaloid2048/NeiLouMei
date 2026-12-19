package com.voc2048.neiloumei.window

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.SwingWindow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.WindowDecoration
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.tray.createPetWindowIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.awt.Dimension
import java.awt.MouseInfo
import java.awt.Rectangle
import java.awt.Window
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import kotlin.math.abs
import kotlin.math.roundToInt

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
    langCode: String = "zh_TW",
    visible: Boolean,
    petScale: Float,
    alwaysOnTop: Boolean = true,
    hoverOpacity: Float = 0.4f,
    hoverFadeSeconds: Float = 0.5f,
    toastText: String? = null,
    bubbleText: String? = null,
    hasFourthBar: Boolean = false,
    hasSystemStats: Boolean = false,
    isHoverMenuPinned: Boolean = false,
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
    val windowTitle = I18n.t("app.window_title", langCode).let { if (it == "app.window_title") "你滷味 - 阿茶" else it }
    var isDragging by remember { mutableStateOf(false) }
    var isPetHovered by remember { mutableStateOf(false) }
    var showHoverMenu by remember { mutableStateOf(false) }
    var petWindow by remember { mutableStateOf<Window?>(null) }
    var menuWindow by remember { mutableStateOf<Window?>(null) }
    var macNsWindow by remember { mutableStateOf<com.sun.jna.Pointer?>(null) }

    val clampedScale = petScale.coerceIn(0.5f, 2.0f)
    val petSizeInt = (BASE_PET_SIZE_DP * clampedScale).roundToInt()
    val petSizeDp = petSizeInt.dp
    val menuBaseH = (if (hasFourthBar) BASE_MENU_HEIGHT_4BAR_DP else BASE_MENU_HEIGHT_DP) +
        (if (hasSystemStats) 54f else 0f)
    val menuWInt = BASE_MENU_WIDTH_DP.roundToInt()
    val menuHInt = menuBaseH.roundToInt()
    val menuWidthDp = menuWInt.dp
    val menuHeightDp = menuHInt.dp
    val menuWindowState = rememberWindowState(
        size = DpSize(menuWidthDp, menuHeightDp),
    )
    val petIcon = remember { BitmapPainter(createPetWindowIcon(64)) }

    fun syncMenuPosition(win: Window) {
        // 懸浮資訊卡維持清晰固定大小，並依實際頭頂距離固定間距（空間不足自動改放下方）
        val gapPx = 8
        val eggTopY = win.y + (win.height * 0.25f).roundToInt()
        val monitorBounds = win.graphicsConfiguration?.bounds ?: Rectangle(0, 0, 1920, 1080)
        val minX = monitorBounds.x + 4
        val maxX = (monitorBounds.x + monitorBounds.width - menuWInt - 4).coerceAtLeast(minX)
        val minY = monitorBounds.y + 4
        val maxY = (monitorBounds.y + monitorBounds.height - menuHInt - 4).coerceAtLeast(minY)
        val targetX = (win.x + (win.width - menuWInt) / 2).coerceIn(minX, maxX)
        val aboveY = eggTopY - menuHInt - gapPx
        val targetY = if (aboveY >= minY) {
            aboveY
        } else {
            (win.y + win.height + gapPx).coerceIn(minY, maxY)
        }
        if (menuWindowState.size != DpSize(menuWidthDp, menuHeightDp)) {
            menuWindowState.size = DpSize(menuWidthDp, menuHeightDp)
        }
        menuWindowState.position = WindowPosition.Absolute(targetX.dp, targetY.dp)
        menuWindow?.let { mw ->
            if (mw.width != menuWInt || mw.height != menuHInt) {
                mw.preferredSize = Dimension(menuWInt, menuHInt)
                mw.setSize(menuWInt, menuHInt)
                mw.validate()
            }
            mw.setLocation(targetX, targetY)
        }
    }

    LaunchedEffect(showHoverMenu, clampedScale, hasFourthBar, hasSystemStats, alwaysOnTop, visible) {
        windowState.size = DpSize(petSizeDp, petSizeDp)
        menuWindowState.size = DpSize(menuWidthDp, menuHeightDp)
        petWindow?.let { win ->
            if (win.width != petSizeInt || win.height != petSizeInt) {
                win.preferredSize = Dimension(petSizeInt, petSizeInt)
                win.setSize(petSizeInt, petSizeInt)
                win.validate()
            }
            if (DesktopOs.isMac) {
                win.isAlwaysOnTop = alwaysOnTop
                macNsWindow?.let { MacOsWindowBridge.setAlwaysOnTop(it, alwaysOnTop && visible) }
            } else {
                // Windows 隱藏再顯示（如退出遊戲模式）後需重設 alwaysOnTop 才能恢復 HWND_TOPMOST
                if (visible && alwaysOnTop && win.isAlwaysOnTop) {
                    win.isAlwaysOnTop = false
                }
                win.isAlwaysOnTop = alwaysOnTop
            }
            if (DesktopOs.isWindows) {
                delay(30)
                applyWindowsPetHitShape(win)
            }
            if (showHoverMenu) {
                syncMenuPosition(win)
            }
        }
        menuWindow?.let { mw ->
            if (visible && alwaysOnTop && mw.isAlwaysOnTop) {
                mw.isAlwaysOnTop = false
            }
            mw.isAlwaysOnTop = alwaysOnTop
        }
    }

    SwingWindow(
        onCloseRequest = onCloseRequest,
        visible = visible,
        state = windowState,
        title = windowTitle,
        icon = petIcon,
        decoration = WindowDecoration.Undecorated(),
        transparent = true,
        alwaysOnTop = alwaysOnTop,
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
                    nsWindow = MacOsWindowBridge.findNsWindowByTitle(windowTitle)
                    if (nsWindow == null) delay(50)
                    attempts++
                }
                if (nsWindow != null) {
                    macNsWindow = nsWindow
                    MacOsWindowBridge.configurePetWindow(nsWindow, alwaysOnTop)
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
                    isHoverMenuPinned -> true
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
                    isPetHovered = insidePet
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
            Box(modifier = Modifier.fillMaxSize()) {
                CompositionLocalProvider(
                    LocalDensity provides Density(
                        density = petBaseDensity.density * clampedScale,
                        fontScale = petBaseDensity.fontScale,
                    ),
                ) {
                    val animatedPetAlpha by animateFloatAsState(
                        targetValue = if (isPetHovered) hoverOpacity.coerceIn(0.2f, 1.0f) else 1f,
                        animationSpec = tween(durationMillis = (hoverFadeSeconds.coerceIn(0f, 2f) * 1000f).roundToInt()),
                        label = "petHoverOpacity",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = animatedPetAlpha
                            },
                    ) {
                        petContent()
                    }
                }
                if (toastText != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp, start = 10.dp, end = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xEB8C4A1C))
                            .border(1.dp, Color(0xFFFFD180), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = toastText,
                            color = Color(0xFFFFFBF5),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (bubbleText != null && !showHoverMenu) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp, start = 10.dp, end = 10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xF5FFFDF9))
                            .border(1.5.dp, Color(0xFF9E531A), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = bubbleText,
                            color = Color(0xFF2B2118),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }

    // 獨立懸浮選單視窗：固定清晰大小，不受桌寵本體懸浮透明度影響
    SwingWindow(
        onCloseRequest = { showHoverMenu = false },
        visible = visible && showHoverMenu,
        state = menuWindowState,
        title = "NeiLouMei_HoverMenu",
        decoration = WindowDecoration.Undecorated(),
        transparent = true,
        alwaysOnTop = alwaysOnTop,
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
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp),
        ) {
            hoverMenuContent(true)
        }
    }
}
