package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.tray.createPetWindowIcon

internal val LocalAppLang = androidx.compose.runtime.compositionLocalOf { "zh_TW" }

/**
 * 統一 32dp 圓角彈窗容器：所有桌面彈窗（功能選單、離線結算、禮物領取、改名等）共用同一套外框與主題色彩。
 * Unified 32dp rounded popup window container shared across all desktop popups.
 */
@Composable
internal fun TeaPopupWindow(
    title: String,
    windowTitle: String = title,
    size: DpSize,
    resizable: Boolean = false,
    alwaysOnTop: Boolean = false,
    bringToFrontKey: Any? = null,
    theme: AppThemePalette = AppThemeRegistry.presets.first(),
    langCode: String = "zh_TW",
    windowState: WindowState = rememberWindowState(size = size, position = WindowPosition(Alignment.Center)),
    headerControls: (@Composable RowScope.() -> Unit)? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val petIcon = remember { BitmapPainter(createPetWindowIcon(64)) }

    Window(
        onCloseRequest = onDismiss,
        state = windowState,
        title = windowTitle,
        icon = petIcon,
        transparent = true,
        undecorated = true,
        resizable = resizable,
        alwaysOnTop = alwaysOnTop,
    ) {
        LaunchedEffect(window) {
            if (resizable) {
                window.minimumSize = java.awt.Dimension(800, 640)
            }
        }
        if (bringToFrontKey != null) {
            LaunchedEffect(bringToFrontKey) {
                window.toFront()
                window.requestFocus()
            }
        }
        val windowShape = RoundedCornerShape(32.dp)
        CompositionLocalProvider(
            LocalAppTheme provides theme,
            LocalAppLang provides langCode,
        ) {
            MaterialTheme(colorScheme = theme.toColorScheme()) {
                Surface(
                    shape = windowShape,
                    color = theme.card,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(windowShape)
                        .border(1.5.dp, theme.borderColor, windowShape),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        WindowDraggableArea {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(theme.primary)
                                    .padding(horizontal = 24.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = title,
                                    color = theme.onPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (headerControls != null) {
                                        headerControls()
                                    } else {
                                        PopupCloseButton(onClick = onDismiss)
                                    }
                                }
                            }
                        }
                        content()
                    }
                }
            }
        }
    }
}

@Composable
internal fun PopupCloseButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFB84A39))
            .clickable(onClick = onClick),
    ) {
        Text("×", color = Color(0xFFFFFBF5), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}
