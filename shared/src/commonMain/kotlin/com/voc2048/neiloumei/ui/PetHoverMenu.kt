package com.voc2048.neiloumei.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.TemperatureTier
import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.roundToInt

/**
 * 懸浮狀態與操作面板：含斜紋進度條、清晰大字體與按鈕操作，點擊後不閃退。
 * Floating status and action panel with striped progress bars and readable typography.
 */
@Composable
fun PetHoverMenu(
    visible: Boolean,
    state: PetState,
    onStoke: () -> Unit,
    onUseCharcoal: () -> Unit,
    onRename: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough)
        val tempColor = when (state.temperatureTier) {
            TemperatureTier.BOILING -> Color(0xFFD97724)
            TemperatureTier.COOLING -> Color(0xFF4B9CD3)
            TemperatureTier.CHILLED -> Color(0xFF7D8590)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xF5FAF6F0))
                .border(1.5.dp, Color(0xFF8C5A3C), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.petName,
                    color = Color(0xFF2B2725),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "滷汁 ${state.broth}",
                    color = Color(0xFF9E531A),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            StripedProgressRow(
                label = "熱度",
                value = state.temperature.roundToInt(),
                max = maxTemp.roundToInt(),
                barColor = tempColor,
            )

            StripedProgressRow(
                label = "心情",
                value = state.mood,
                max = 100,
                barColor = Color(0xFF74B743),
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                HoverMenuChip(label = "添柴", enabled = true, onClick = onStoke, modifier = Modifier.weight(1f))
                HoverMenuChip(
                    label = "炭(${state.charcoalCount})",
                    enabled = state.charcoalCount > 0,
                    onClick = onUseCharcoal,
                    modifier = Modifier.weight(1f),
                )
                HoverMenuChip(label = "改名", enabled = true, onClick = onRename, modifier = Modifier.weight(1f))
                HoverMenuChip(label = "隱藏", enabled = true, onClick = onHide, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StripedProgressRow(
    label: String,
    value: Int,
    max: Int,
    barColor: Color,
) {
    val ratio = if (max > 0) (value.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
    val stripeColor = Color(0x33FFFFFF)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            color = Color(0xFF3A3532),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(34.dp),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(17.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFE5DED4)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fillW = size.width * ratio
                if (fillW > 0f) {
                    drawRect(
                        color = barColor,
                        size = androidx.compose.ui.geometry.Size(fillW, size.height),
                    )
                    // 斜紋進度條紋理
                    var sx = -size.height
                    while (sx < fillW) {
                        drawLine(
                            color = stripeColor,
                            start = Offset(sx, size.height),
                            end = Offset((sx + size.height).coerceAtMost(fillW), 0f),
                            strokeWidth = 3f,
                        )
                        sx += 10f
                    }
                }
            }
            Text(
                text = "$value / $max",
                color = if (ratio > 0.45f) Color(0xFFFFFFFF) else Color(0xFF2B2725),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun HoverMenuChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) Color(0xFF5A534F) else Color(0xFFC9C1B8))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = if (enabled) Color(0xFFFFFBF5) else Color(0xFF7C746D),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
