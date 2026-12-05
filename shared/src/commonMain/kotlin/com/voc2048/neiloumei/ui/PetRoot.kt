package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas
import kotlin.math.roundToInt

/**
 * 桌寵共用 UI 組裝根節點：渲染分層畫布並於鍋身中央顯示掛機／出遊時數與收益膠囊。
 * Shared UI root: renders layered pet canvas and a 40%-alpha dark status pill centered on the pot.
 */
@Composable
fun PetRoot(
    state: PetState,
    nowMs: Long = 0L,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PetLayersCanvas(
            state = state,
            modifier = Modifier.fillMaxSize(),
        )

        val activeExp = state.activeExpedition
        val line1: String
        val line2: String?
        if (activeExp != null && nowMs > 0L) {
            val elapsedHours = ((nowMs - activeExp.startedAtMs).coerceAtLeast(0L) / 3_600_000.0)
            val totalHours = (activeExp.durationMs / 3_600_000.0)
            line1 = "出遊 ${formatOneDecimal(elapsedHours)}h / ${formatOneDecimal(totalHours)}h"
            line2 = if (state.pendingGifts > 0) "禮物 ×${state.pendingGifts}" else null
        } else {
            val afkHours = state.activeSessionMs / 3_600_000.0
            line1 = "掛機 ${formatOneDecimal(afkHours)}h · +${state.sessionEarnedBroth}"
            line2 = if (state.pendingGifts > 0) "禮物 ×${state.pendingGifts}" else null
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x661E1B1A))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                text = line1,
                color = Color(0xFFFFFFFF),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (line2 != null) {
                Text(
                    text = line2,
                    color = Color(0xFFFFD180),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
