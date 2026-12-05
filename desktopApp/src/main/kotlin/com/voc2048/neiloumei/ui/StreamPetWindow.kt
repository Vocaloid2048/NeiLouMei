package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas
import kotlin.math.roundToInt

private enum class StreamBackdrop(val label: String, val color: Color, val textColor: Color) {
    CHROMA_GREEN("綠幕", Color(0xFF00B140), Color(0xFFFFFFFF)),
    STUDIO_DARK("深色", Color(0xFF231F1E), Color(0xFFFCE8D2)),
    WARM_CREAM("暖米", Color(0xFFFAF6F0), Color(0xFF2B2118)),
}

/**
 * 直播專用視窗：一般可擷取視窗（支援 OBS / Discord 畫面分享），可切換綠幕與純色背景。
 * Dedicated streamable window for OBS / screen sharing with selectable chroma-key or solid backdrops.
 */
@Composable
internal fun StreamPetWindow(
    state: PetState,
    onCloseRequest: () -> Unit,
) {
    var backdrop by remember { mutableStateOf(StreamBackdrop.CHROMA_GREEN) }
    val windowState = rememberWindowState(
        size = DpSize(480.dp, 520.dp),
        position = WindowPosition(Alignment.Center),
    )

    Window(
        onCloseRequest = onCloseRequest,
        state = windowState,
        title = "你滷味 - 直播視窗 (${state.petName})",
        resizable = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backdrop.color)
                .padding(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Lv ${state.levelProgress.level} ${state.petName} · 熱度 ${state.temperature.roundToInt()} · 心情 ${state.mood}",
                    color = backdrop.textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StreamBackdrop.entries.forEach { option ->
                        val active = option == backdrop
                        Text(
                            text = option.label,
                            color = if (active) Color(0xFFFFFBF5) else Color(0xFF2B2118),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) Color(0xFF8C4A1C) else Color(0xCCFFFDF9))
                                .clickable { backdrop = option }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                PetLayersCanvas(
                    state = state,
                    modifier = Modifier.fillMaxSize(0.88f),
                )
            }
        }
    }
}
