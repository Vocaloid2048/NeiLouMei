package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.voc2048.neiloumei.core.economy.GiftReward
import com.voc2048.neiloumei.core.economy.OfflineSummary
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas
import com.voc2048.neiloumei.tray.createPetWindowIcon
import kotlin.math.roundToInt

private val OfflineCardColors = lightColorScheme(
    primary = Color(0xFF9E531A),
    onPrimary = Color(0xFFFFFBF5),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF2B2118),
)

/**
 * 啟動／重開結算彈窗：統一暖茶 32dp 圓角風格，固定大小且不可隱藏。
 * Startup/restart offline summary popup with unified 32dp rounded tea style (non-resizable, non-hideable).
 */
@Composable
internal fun OfflineSummaryDialog(
    petName: String,
    summary: OfflineSummary,
    onResumeInterrupted: () -> Unit = {},
    onSettleInterrupted: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val dialogHeight = if (summary.hasInterruptedActivity) 356.dp else 280.dp
    val windowState = rememberWindowState(
        size = DpSize(390.dp, dialogHeight),
        position = WindowPosition(Alignment.Center),
    )
    val petIcon = remember { BitmapPainter(createPetWindowIcon(64)) }

    Window(
        onCloseRequest = onDismiss,
        state = windowState,
        title = "$petName · 離線結算",
        icon = petIcon,
        transparent = true,
        undecorated = true,
        resizable = false,
        alwaysOnTop = true,
    ) {
        val windowShape = RoundedCornerShape(32.dp)
        MaterialTheme(colorScheme = OfflineCardColors) {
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
                                text = "$petName · 歡迎回來",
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
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "你離開了 ${formatDuration(summary.elapsedMs)}",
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

                        if (summary.hasInterruptedActivity && summary.interruptedTitle != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF3E6D8))
                                    .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(10.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "偵測到離線前未完成之活動：${summary.interruptedTitle}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2B2118),
                                )
                                Text(
                                    text = "已累積滷汁 +${summary.interruptedEarnedBroth}，是否從先前累積進度繼續？",
                                    fontSize = 11.sp,
                                    color = Color(0xFF5C4738),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (summary.hasInterruptedActivity) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSettleInterrupted()
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("結束並結算", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        onResumeInterrupted()
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("繼續先前進度", fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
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
    }
}

/**
 * 獎勵禮物開啟彈窗：與離線結算採用同款 32dp 圓角暖茶風格，展示禮物圖示與名稱。
 */
@Composable
internal fun GiftRewardDialog(
    petName: String,
    reward: GiftReward,
    onDismiss: () -> Unit,
) {
    val windowState = rememberWindowState(
        size = DpSize(320.dp, 260.dp),
        position = WindowPosition(Alignment.Center),
    )
    val petIcon = remember { BitmapPainter(createPetWindowIcon(64)) }

    Window(
        onCloseRequest = onDismiss,
        state = windowState,
        title = "$petName · 禮物獎勵",
        icon = petIcon,
        transparent = true,
        undecorated = true,
        resizable = false,
        alwaysOnTop = true,
    ) {
        val windowShape = RoundedCornerShape(32.dp)
        MaterialTheme(colorScheme = OfflineCardColors) {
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
                                text = "$petName · 獲得禮物",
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
                        modifier = Modifier.fillMaxSize().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF6EFE6))
                                .border(1.dp, Color(0xFFE0CEBA), RoundedCornerShape(14.dp)),
                        ) {
                            val skinId = reward.unlockedSkinId
                            val item = reward.itemId?.let { id -> ShopCatalog.items.firstOrNull { it.id == id } }
                            when {
                                skinId != null -> PetLayersCanvas(
                                    state = PetState(characterId = skinId, containerId = "lou_mei_pot"),
                                    modifier = Modifier.size(64.dp),
                                    animate = false,
                                )
                                item != null -> CategoryItemIcon(category = item.category)
                                else -> Text("🎁", fontSize = 32.sp)
                            }
                        }

                        Text(
                            text = reward.label,
                            color = Color(0xFF2B2118),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("收下", fontWeight = FontWeight.Bold)
                        }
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
