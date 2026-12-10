package com.voc2048.neiloumei.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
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
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.TemperatureTier
import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.roundToInt

/**
 * 懸浮狀態面板：暖茶色調、高對比斜紋進度條、獎勵水平禮物列與「投餵／活動／設定」分組按鈕。
 * Floating status panel with warm tea palette, striped bars, horizontal gift scrolllist, and category buttons.
 */
@Composable
fun PetHoverMenu(
    visible: Boolean,
    state: PetState,
    nowMs: Long = 0L,
    langCode: String = state.languageCode.ifBlank { "zh_TW" },
    onOpenCategory: (MenuCategory) -> Unit,
    onOpenGift: () -> Unit = {},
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
                .wrapContentHeight()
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

            val moodColor = when {
                state.mood <= -80 -> Color(0xFF8C2D19)
                state.mood <= 0 -> Color(0xFFD97925)
                else -> Color(0xFF69AE49)
            }
            val moodText = if (state.mood <= 0) "${state.mood} / 100 · ${state.moodStatusLabel}" else "${state.mood} / 100"
            StripedProgressRow(
                label = "心情",
                value = state.mood.coerceAtLeast(0),
                max = 100,
                displayText = moodText,
                barColor = moodColor,
            )

            val activeExp = state.activeExpedition
            if (activeExp != null && nowMs > 0L && !activeExp.isEndless) {
                val elapsedMin = ((nowMs - activeExp.startedAtMs).coerceAtLeast(0L) / 60_000L).toInt()
                val totalMin = (activeExp.durationMs / 60_000L).toInt().coerceAtLeast(1)
                StripedProgressRow(
                    label = activeExp.displayTitle().take(2),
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

            // 禮物獎勵水平捲動列（24dp x 24dp）與 CD 倒數（滿 5 個後才開始計時）
            val cdRemainingMs = if ((state.pendingGifts >= GiftRules.activeCap || state.lastGiftGeneratedMs >= 0L) &&
                state.lastGiftGeneratedMs >= 0L && nowMs > 0L
            ) {
                (GiftRules.COOLDOWN_MS - (nowMs - state.lastGiftGeneratedMs)).coerceAtLeast(0L)
            } else {
                0L
            }
            val cdText = if (cdRemainingMs > 0L) {
                val sec = (cdRemainingMs / 1000L).toInt()
                "CD ${(sec / 60).toString().padStart(2, '0')}:${(sec % 60).toString().padStart(2, '0')}"
            } else if (state.pendingGifts >= GiftRules.activeCap) {
                "已滿 (${GiftRules.activeCap}/${GiftRules.activeCap})"
            } else {
                "CD 就緒"
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "獎勵禮物 (${state.pendingGifts}/${GiftRules.activeCap})",
                        color = Color(0xFF5C4738),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = cdText,
                        color = Color(0xFF9E4F16),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                val slotCount = maxOf(GiftRules.activeCap, state.pendingGifts)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(slotCount) { idx ->
                        if (idx < state.pendingGifts) {
                            PixelGiftBoxButton(onClick = onOpenGift)
                        } else {
                            EmptyGiftSlot()
                        }
                    }
                }
            }

            val visibleCategories = MenuCategory.entries.filter {
                it != MenuCategory.SCHEDULE || ModRegistry.isScheduleEnabled(state.disabledModIds)
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                visibleCategories.chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowItems.forEach { category ->
                            val labelKey = when (category) {
                                MenuCategory.FEED -> "menu.feed"
                                MenuCategory.ACTIVITY -> "menu.activity"
                                MenuCategory.SCHEDULE -> "menu.schedule"
                                MenuCategory.APPEARANCE -> "menu.appearance"
                                MenuCategory.MODS -> "menu.mods"
                                MenuCategory.BACKUP -> "menu.backup"
                                MenuCategory.SETTINGS -> "menu.settings"
                            }
                            CategoryButton(
                                label = I18n.t(labelKey, langCode),
                                onClick = { onOpenCategory(category) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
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
    displayText: String? = null,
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
                text = displayText ?: "$value / $max",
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
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyGiftSlot() {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFF3EAE0))
            .border(1.dp, Color(0xFFD4BEA7), RoundedCornerShape(4.dp)),
    )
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
