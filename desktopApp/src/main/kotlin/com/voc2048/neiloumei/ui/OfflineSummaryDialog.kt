package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberDialogState
import com.voc2048.neiloumei.core.economy.OfflineSummary
import kotlin.math.roundToInt

private val OfflineCardColors = lightColorScheme(
    primary = Color(0xFF9E531A),
    onPrimary = Color(0xFFFFFBF5),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF2B2118),
)

/**
 * 啟動時顯示的單頁離線收益結算卡片。
 * Single-page offline summary dialog shown once on startup.
 */
@Composable
internal fun OfflineSummaryDialog(
    petName: String,
    summary: OfflineSummary,
    onDismiss: () -> Unit,
) {
    val dialogState = rememberDialogState(
        size = DpSize(340.dp, 240.dp),
        position = WindowPosition(Alignment.Center),
    )

    DialogWindow(
        onCloseRequest = onDismiss,
        state = dialogState,
        title = "$petName · 離線結算",
        resizable = false,
        alwaysOnTop = true,
    ) {
        MaterialTheme(colorScheme = OfflineCardColors) {
            Surface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "歡迎回來，你離開了 ${formatDuration(summary.elapsedMs)}",
                        color = Color(0xFF2B2118),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF6EFE6))
                            .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("離線熬煮", fontSize = 11.sp, color = Color(0xFF755D4B))
                            Text("+${summary.earnedBroth} 滷汁", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF9E531A))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("目前熱度", fontSize = 11.sp, color = Color(0xFF755D4B))
                            Text("${summary.currentTemperature.roundToInt()} / 100", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2B2118))
                        }
                    }

                    Text(
                        text = "「${summary.message}」",
                        color = Color(0xFF5C4738),
                        fontSize = 13.sp,
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("收下滷汁", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L && minutes > 0L -> "$hours 小時 $minutes 分鐘"
        hours > 0L -> "$hours 小時"
        else -> "$minutes 分鐘"
    }
}
