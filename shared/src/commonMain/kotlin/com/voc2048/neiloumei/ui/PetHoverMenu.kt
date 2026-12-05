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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.TemperatureTier
import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.roundToInt

private enum class MenuCategory { FEED, ACTIVITY, SETTINGS }

/**
 * 懸浮狀態與操作面板：顯示 Lv 文字、經驗／熱度／心情斜紋進度條與「投餵／活動／設定」分組選單。
 * Floating status and action panel with level text, striped XP/heat/mood bars, and grouped menus.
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
    var activeCategory by remember { mutableStateOf<MenuCategory?>(null) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        val levelInfo = state.levelProgress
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
                    text = "Lv ${levelInfo.level}  ${state.petName}",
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
                label = "經驗",
                value = levelInfo.currentInLevel,
                max = levelInfo.requiredForNext,
                barColor = Color(0xFF4A90E2),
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
                barColor = Color(0xFF74B743),
            )

            when (activeCategory) {
                MenuCategory.FEED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        MenuActionButton("添柴", true, onStoke, Modifier.weight(1f))
                        MenuActionButton(
                            "炭(${state.charcoalCount})",
                            state.charcoalCount > 0,
                            onUseCharcoal,
                            Modifier.weight(1f),
                        )
                    }
                }
                MenuCategory.ACTIVITY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        MenuActionButton("出遊 (即將推出)", false, {}, Modifier.weight(1f))
                    }
                }
                MenuCategory.SETTINGS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        MenuActionButton("改名", true, onRename, Modifier.weight(1f))
                        MenuActionButton("隱藏", true, onHide, Modifier.weight(1f))
                    }
                }
                null -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                CategoryTabButton(
                    label = "投餵",
                    selected = activeCategory == MenuCategory.FEED,
                    onClick = {
                        activeCategory = if (activeCategory == MenuCategory.FEED) null else MenuCategory.FEED
                    },
                    modifier = Modifier.weight(1f),
                )
                CategoryTabButton(
                    label = "活動",
                    selected = activeCategory == MenuCategory.ACTIVITY,
                    onClick = {
                        activeCategory = if (activeCategory == MenuCategory.ACTIVITY) null else MenuCategory.ACTIVITY
                    },
                    modifier = Modifier.weight(1f),
                )
                CategoryTabButton(
                    label = "設定",
                    selected = activeCategory == MenuCategory.SETTINGS,
                    onClick = {
                        activeCategory = if (activeCategory == MenuCategory.SETTINGS) null else MenuCategory.SETTINGS
                    },
                    modifier = Modifier.weight(1f),
                )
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
                        size = Size(fillW, size.height),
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
private fun CategoryTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) Color(0xFF8C5A3C) else Color(0xFF5A534F))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = Color(0xFFFFFBF5),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun MenuActionButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (enabled) Color(0xFF6F6660) else Color(0xFFC9C1B8))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = if (enabled) Color(0xFFFFFBF5) else Color(0xFF7C746D),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
