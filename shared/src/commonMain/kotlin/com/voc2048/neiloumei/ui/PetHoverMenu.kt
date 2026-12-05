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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.TemperatureTier
import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.roundToInt

/**
 * 懸浮狀態面板：暖茶色調、高對比斜紋進度條與「投餵／活動／設定」分組按鈕。
 * Floating status panel with warm tea palette, high-contrast striped bars, and category buttons.
 */
@Composable
fun PetHoverMenu(
    visible: Boolean,
    state: PetState,
    nowMs: Long = 0L,
    onOpenCategory: (MenuCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        val levelInfo = state.levelProgress
        val maxTemp = TemperatureRules.maxTemperature(state.cracks, state.chilledThrough)
        val tempColor = when (state.temperatureTier) {
            TemperatureTier.BOILING -> Color(0xFFD97925)
            TemperatureTier.COOLING -> Color(0xFF5B9BD5)
            TemperatureTier.CHILLED -> Color(0xFF8A9099)
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFAFFFDF9))
                .border(1.5.dp, Color(0xFFD4BEA7), RoundedCornerShape(12.dp))
                .padding(horizontal = 11.dp, vertical = 9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Lv ${levelInfo.level}",
                        color = Color(0xFF7A3E15),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFF3E4D2))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    Text(
                        text = state.petName,
                        color = Color(0xFF2B2118),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "滷汁 ${state.broth}",
                    color = Color(0xFF9E4F16),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFFF7EDE1))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }

            StripedProgressRow(
                label = "經驗",
                value = levelInfo.currentInLevel,
                max = levelInfo.requiredForNext,
                barColor = Color(0xFF4D8FD6),
            )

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
                barColor = Color(0xFF69AE49),
            )

            val activeExp = state.activeExpedition
            if (activeExp != null && nowMs > 0L) {
                val elapsedMin = ((nowMs - activeExp.startedAtMs).coerceAtLeast(0L) / 60_000L).toInt()
                val totalMin = (activeExp.durationMs / 60_000L).toInt().coerceAtLeast(1)
                StripedProgressRow(
                    label = "出遊",
                    value = elapsedMin.coerceAtMost(totalMin),
                    max = totalMin,
                    barColor = Color(0xFF9E531A),
                )
            } else if (state.chilledThrough) {
                val reviveMin = (state.naturalReviveProgressMs / 60_000L).toInt()
                val totalReviveMin = (ExpeditionRules.NATURAL_REVIVE_DURATION_MS / 60_000L).toInt()
                StripedProgressRow(
                    label = "回暖",
                    value = reviveMin.coerceAtMost(totalReviveMin),
                    max = totalReviveMin,
                    barColor = Color(0xFFB84A39),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MenuCategory.entries.forEach { category ->
                    CategoryButton(
                        label = category.title,
                        onClick = { onOpenCategory(category) },
                        modifier = Modifier.weight(1f),
                    )
                }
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
    val stripeColor = Color(0x2EFFFFFF)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(
            text = label,
            color = Color(0xFF4A382B),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(34.dp),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFFEDE4D8))
                .border(0.75.dp, Color(0xFFD9CBB9), RoundedCornerShape(5.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fillW = size.width * ratio
                if (fillW > 0f) {
                    drawRect(
                        color = barColor,
                        size = Size(fillW, size.height),
                    )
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
                color = if (ratio > 0.52f) Color(0xFFFFFFFF) else Color(0xFF2B2118),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CategoryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color(0xFFF1E6D8))
            .border(1.dp, Color(0xFFD3BCA4), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = Color(0xFF473222),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}
