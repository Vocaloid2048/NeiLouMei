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
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.expedition.ExpeditionRules
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.TemperatureTier
import com.voc2048.neiloumei.core.state.TemperatureRules
import kotlin.math.roundToInt

data class HoverSystemStats(
    val cpuPercent: Float = 0f,
    val cpuTempC: Float? = null,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val gpuPercent: Float? = null,
    val gpuTempC: Float? = null,
    val vramUsedGb: Float? = null,
    val vramTotalGb: Float? = null,
)

data class PetCardTheme(
    val card: Color = Color(0xFFFFFDF9),
    val onCard: Color = Color(0xFF2B2118),
    val mutedOnCard: Color = Color(0xFF7D6654),
    val primary: Color = Color(0xFF9E531A),
    val onPrimary: Color = Color(0xFFFFFBF5),
    val secondary: Color = Color(0xFFF3E4D2),
    val borderColor: Color = Color(0xFFD4BEA7),
    val background: Color = Color(0xFFEDE4D8),
)

/**
 * 懸浮狀態面板：支援動態佈景主題、高對比斜紋進度條、獎勵水平禮物列與功能分組按鈕。
 * Floating status panel with dynamic theme, striped bars, horizontal gift scrolllist, and category buttons.
 */
@Composable
fun PetHoverMenu(
    visible: Boolean,
    state: PetState,
    nowMs: Long = 0L,
    langCode: String = state.languageCode.ifBlank { "zh_TW" },
    cardTheme: PetCardTheme = PetCardTheme(),
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    systemStats: HoverSystemStats? = null,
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
                .background(cardTheme.card.copy(alpha = 0.98f))
                .border(1.5.dp, cardTheme.borderColor, RoundedCornerShape(12.dp))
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
                        color = cardTheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(cardTheme.secondary.copy(alpha = 0.25f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    Text(
                        text = state.petName,
                        color = cardTheme.onCard,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${I18n.t("hud.broth", langCode)} ${state.broth}",
                        color = cardTheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(cardTheme.secondary.copy(alpha = 0.22f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                    Text(
                        text = if (isPinned) "📌" else "📍",
                        color = if (isPinned) cardTheme.onPrimary else cardTheme.mutedOnCard,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isPinned) cardTheme.primary else cardTheme.background)
                            .border(0.75.dp, cardTheme.borderColor, RoundedCornerShape(5.dp))
                            .clickable(onClick = onTogglePin)
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

            StripedProgressRow(
                label = I18n.t("hud.exp", langCode),
                value = levelInfo.currentInLevel,
                max = levelInfo.requiredForNext,
                barColor = Color(0xFF4D8FD6),
                cardTheme = cardTheme,
            )

            StripedProgressRow(
                label = I18n.t("hud.heat", langCode),
                value = state.temperature.roundToInt(),
                max = maxTemp.roundToInt(),
                barColor = tempColor,
                cardTheme = cardTheme,
            )

            val moodColor = when {
                state.mood <= -80 -> Color(0xFF8C2D19)
                state.mood <= 0 -> Color(0xFFD97925)
                else -> Color(0xFF69AE49)
            }
            val moodText = if (state.mood <= 0) "${state.mood} / 100 · ${I18n.t(state.moodStatusKey, langCode)}" else "${state.mood} / 100"
            StripedProgressRow(
                label = I18n.t("hud.mood", langCode),
                value = state.mood.coerceAtLeast(0),
                max = 100,
                displayText = moodText,
                barColor = moodColor,
                cardTheme = cardTheme,
            )

            val activeExp = state.activeExpedition
            if (activeExp != null && nowMs > 0L && !activeExp.isEndless) {
                val elapsedMin = ((nowMs - activeExp.startedAtMs).coerceAtLeast(0L) / 60_000L).toInt()
                val totalMin = (activeExp.durationMs / 60_000L).toInt().coerceAtLeast(1)
                val expLabel = activeExp.activityId?.let { id ->
                    ActivityType.entries.firstOrNull { it.id == id }?.let { I18n.t("act.${it.id}", langCode) }
                } ?: ExpeditionLocation.entries.firstOrNull { it.id == activeExp.locationId }?.let {
                    I18n.t("exp.${it.id}", langCode)
                } ?: activeExp.displayTitle()
                StripedProgressRow(
                    label = expLabel.take(4),
                    value = elapsedMin.coerceAtMost(totalMin),
                    max = totalMin,
                    barColor = cardTheme.primary,
                    cardTheme = cardTheme,
                )
            } else if (state.chilledThrough) {
                val reviveMin = (state.naturalReviveProgressMs / 60_000L).toInt()
                val totalReviveMin = (ExpeditionRules.NATURAL_REVIVE_DURATION_MS / 60_000L).toInt()
                StripedProgressRow(
                    label = I18n.t("hud.warm_up", langCode),
                    value = reviveMin.coerceAtMost(totalReviveMin),
                    max = totalReviveMin,
                    barColor = Color(0xFFB84A39),
                    cardTheme = cardTheme,
                )
            }

            if (systemStats != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(cardTheme.borderColor.copy(alpha = 0.7f)),
                )
                SystemStatsSection(systemStats = systemStats, cardTheme = cardTheme)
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
                "${I18n.t("hud.cd_full", langCode)} (${GiftRules.activeCap}/${GiftRules.activeCap})"
            } else {
                I18n.t("hud.cd_ready", langCode)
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
                        text = "${I18n.t("hud.gifts", langCode)} (${state.pendingGifts}/${GiftRules.activeCap})",
                        color = cardTheme.mutedOnCard,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = cdText,
                        color = cardTheme.primary,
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
                            EmptyGiftSlot(cardTheme)
                        }
                    }
                }
            }

            val scheduleEnabled = ModRegistry.isScheduleEnabled(state.disabledModIds)
            val configuredCategories = state.hoverMenuCategories
                .mapNotNull { name -> MenuCategory.entries.firstOrNull { it.name == name } }
                .distinct()
                .filter { it != MenuCategory.SCHEDULE || scheduleEnabled }
            if (configuredCategories.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    configuredCategories.chunked(4).forEach { rowItems ->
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
                                MenuCategory.CODEX -> "menu.codex"
                                MenuCategory.MODS -> "menu.mods"
                                MenuCategory.BACKUP -> "menu.backup"
                                MenuCategory.SETTINGS -> "menu.settings"
                            }
                            CategoryButton(
                                label = I18n.t(labelKey, langCode),
                                cardTheme = cardTheme,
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
}

@Composable
private fun StripedProgressRow(
    label: String,
    value: Int,
    max: Int,
    barColor: Color,
    cardTheme: PetCardTheme,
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
            color = cardTheme.onCard,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.width(38.dp),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .height(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(cardTheme.background)
                .border(0.75.dp, cardTheme.borderColor, RoundedCornerShape(5.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val fillW = (size.width * ratio.coerceIn(0f, 1f)).coerceIn(0f, size.width)
                if (fillW > 0f && !fillW.isNaN() && size.height > 0f) {
                    drawRect(
                        color = barColor,
                        size = Size(fillW, size.height),
                    )
                    var sx = -size.height
                    val step = 10f
                    while (sx < fillW) {
                        val endX = (sx + size.height).coerceAtMost(fillW)
                        if (endX > sx) {
                            drawLine(
                                color = stripeColor,
                                start = Offset(sx, size.height),
                                end = Offset(endX, 0f),
                                strokeWidth = 3f,
                            )
                        }
                        sx += step
                    }
                }
            }
            Text(
                text = displayText ?: "$value / $max",
                color = if (ratio > 0.52f) Color(0xFFFFFFFF) else cardTheme.onCard,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun CategoryButton(
    label: String,
    cardTheme: PetCardTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(cardTheme.background)
            .border(1.dp, cardTheme.borderColor, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = cardTheme.onCard,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyGiftSlot(cardTheme: PetCardTheme) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(cardTheme.background)
            .border(1.dp, cardTheme.borderColor, RoundedCornerShape(4.dp)),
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
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val px = size.width / 8f
        if (px <= 0f || px.isNaN()) return@Canvas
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

@Composable
private fun SystemStatsSection(
    systemStats: HoverSystemStats,
    cardTheme: PetCardTheme,
) {
    val cpuTemp = systemStats.cpuTempC?.let { "${it.roundToInt()}°C" } ?: "--°C"
    val gpuPct = systemStats.gpuPercent?.let { "${it.roundToInt()}%" } ?: "--%"
    val gpuTemp = systemStats.gpuTempC?.let { "${it.roundToInt()}°C" } ?: "--°C"
    val ramText = "${formatTenths(systemStats.ramUsedGb)}/${formatTenths(systemStats.ramTotalGb)}G"
    val vramText = if (systemStats.vramUsedGb != null && systemStats.vramTotalGb != null) {
        "${formatTenths(systemStats.vramUsedGb)}/${formatTenths(systemStats.vramTotalGb)}G"
    } else {
        "--"
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "CPU ${systemStats.cpuPercent.roundToInt()}% · $cpuTemp",
                color = cardTheme.onCard,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "GPU $gpuPct · $gpuTemp",
                color = cardTheme.onCard,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "RAM $ramText",
                color = cardTheme.mutedOnCard,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "VRAM $vramText",
                color = cardTheme.mutedOnCard,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

private fun formatTenths(v: Float): String {
    val t = (v.coerceAtLeast(0f) * 10f).roundToInt()
    return "${t / 10}.${t % 10}"
}
