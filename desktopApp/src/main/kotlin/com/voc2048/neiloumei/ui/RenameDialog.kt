package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.tray.createPetWindowIcon

private val RenameCardColors = lightColorScheme(
    primary = Color(0xFF9E531A),
    onPrimary = Color(0xFFFFFBF5),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF2B2118),
)

/**
 * 免費無限次改名對話框：統一暖茶 32dp 圓角風格，固定大小且不可隱藏。
 * Free unlimited rename dialog with unified 32dp rounded tea style (non-resizable, non-hideable).
 */
@Composable
internal fun RenameDialog(
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(currentName) { mutableStateOf(currentName) }
    val windowState = rememberWindowState(
        size = DpSize(340.dp, 215.dp),
        position = WindowPosition(Alignment.Center),
    )
    val petIcon = remember { BitmapPainter(createPetWindowIcon(64)) }

    Window(
        onCloseRequest = onDismiss,
        state = windowState,
        title = "替寵物改名",
        icon = petIcon,
        transparent = true,
        undecorated = true,
        resizable = false,
        alwaysOnTop = true,
    ) {
        val windowShape = RoundedCornerShape(32.dp)
        MaterialTheme(colorScheme = RenameCardColors) {
            Surface(
                shape = windowShape,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(windowShape)
                    .border(1.5.dp, Color(0xFFCBB49D), windowShape),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    WindowDraggableArea {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF8C4A1C))
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "寵物改名",
                                color = Color(0xFFFFFBF5),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFB84A39))
                                    .clickable(onClick = onDismiss),
                            ) {
                                Text("×", color = Color(0xFFFFFBF5), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxSize().padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { if (it.length <= 16) text = it },
                            singleLine = true,
                            label = { Text("寵物名稱") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = onDismiss) {
                                Text("取消")
                            }
                            Button(
                                onClick = { onConfirm(text) },
                                enabled = text.trim().isNotEmpty(),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text("確定", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
