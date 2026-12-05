package com.voc2048.neiloumei.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.economy.GiftRules
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas
import kotlin.math.roundToInt

/**
 * 桌寵共用 UI 組裝根節點：
 * - 鍋身中央：40% 透明深灰掛機／出遊時數卡片（大字體）
 * - 卡片下方：獨立常駐互動計數卡＋進度條＋24dp 水平禮物清單與 CD 倒數
 * Shared UI root with pot-centered AFK/expedition card and separate persistent input-counter + gift row card.
 */
@Composable
fun PetRoot(
    state: PetState,
    nowMs: Long = 0L,
    onOpenGift: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PetLayersCanvas(
            state = state,
            modifier = Modifier.fillMaxSize(),
        )

        // 1. 鍋中央掛機／出遊時數卡片（深灰 40% 透明圓角 + 放大白字）
        val activeExp = state.activeExpedition
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 66.dp)
                .widthIn(min = 112.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x661E1B1A))
                .border(0.75.dp, Color(0x44FFFFFF), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            if (activeExp != null && nowMs > 0L) {
                val elapsedHours = (nowMs - activeExp.startedAtMs).coerceAtLeast(0L) / 3_600_000.0
                val totalHours = activeExp.durationMs / 3_600_000.0
                Text(
                    text = "出遊進行中",
                    color = Color(0xFFEED9B7),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${formatOneDecimal(elapsedHours)} / ${formatOneDecimal(totalHours)} h",
                    color = Color(0xFFFFFFFF),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                val afkHours = state.activeSessionMs / 3_600_000.0
                Text(
                    text = "已掛機時數",
                    color = Color(0xFFEED9B7),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${formatOneDecimal(afkHours)} h",
                    color = Color(0xFFFFFFFF),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "滷汁 +${state.sessionEarnedBroth}",
                    color = Color(0xFFFFD180),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // 2. 獨立計數卡片（常駐於鍋中卡片下方，含進度條、CD 倒數與 24x24 水平禮物清單）
        val cdRemainingMs = if (state.lastGiftGeneratedMs >= 0L && nowMs > 0L) {
            (GiftRules.COOLDOWN_MS - (nowMs - state.lastGiftGeneratedMs)).coerceAtLeast(0L)
        } else {
            0L
        }
        val cdText = if (cdRemainingMs > 0L) {
            val sec = (cdRemainingMs / 1000L).toInt()
            val m = sec / 60
            val s = sec % 60
            "CD ${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
        } else {
            "CD 就緒"
        }
        val counterRatio = (state.inputCounter.toFloat() / GiftRules.INPUT_THRESHOLD.toFloat()).coerceIn(0f, 1f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .widthIn(min = 148.dp, max = 210.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x661E1B1A))
                .border(0.75.dp, Color(0x44FFFFFF), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "互動 ${state.inputCounter}/${GiftRules.INPUT_THRESHOLD}",
                    color = Color(0xFFFFFFFF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = cdText,
                    color = Color(0xFFFFD180),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0x44FFFFFF)),
            ) {
                if (counterRatio > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(counterRatio)
                            .background(Color(0xFFD97925)),
                    )
                }
            }

            if (state.pendingGifts > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(state.pendingGifts) {
                        PixelGiftBoxButton(onClick = onOpenGift)
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelGiftBoxButton(onClick: () -> Unit) {
    Canvas(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
    ) {
        val px = size.width / 8f
        fun block(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
            drawRect(color, Offset(gx * px, gy * px), Size(gw * px, gh * px))
        }
        block(1, 2, 6, 5, Color(0xFFD97925))
        block(0, 2, 8, 2, Color(0xFFE8913A))
        block(3, 2, 2, 5, Color(0xFFFFD180))
        block(0, 4, 8, 1, Color(0xFFFFD180))
        block(2, 1, 1, 1, Color(0xFFFFD180))
        block(5, 1, 1, 1, Color(0xFFFFD180))
    }
}

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
