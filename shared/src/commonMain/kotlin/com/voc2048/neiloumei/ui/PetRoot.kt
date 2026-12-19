package com.voc2048.neiloumei.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.render.PetLayersCanvas
import kotlin.math.roundToInt
import kotlin.math.sin

data class HoverMediaInfo(
    val title: String = "",
    val artist: String = "",
    val sourceApp: String = "",
    val isPlaying: Boolean = false,
)

private enum class PotCenterCardMode {
    ACTIVITY,
    MUSIC,
    HIDDEN,
}

/**
 * 桌寵共用 UI 組裝根節點：
 * - 鍋身中央卡片（拉寬 30%）：右上角可循環切換「活動倒數 / 音樂卡片 / 隱藏」
 * - 鍋底安全區（window.shape 內）：僅顯示扣除自動兌換後的剩餘互動次數
 */
@Composable
fun PetRoot(
    state: PetState,
    nowMs: Long = 0L,
    langCode: String = state.languageCode.ifBlank { "zh_TW" },
    cardTheme: PetCardTheme = PetCardTheme(),
    isBirthdayToday: Boolean = false,
    beatPulse: Float = 0f,
    mediaInfo: HoverMediaInfo? = null,
    onMediaCommand: (String) -> Unit = {},
    onStopActivity: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var prevPresence by remember { mutableStateOf(state.presence) }
    var returnTarget by remember { mutableFloatStateOf(1f) }
    LaunchedEffect(state.presence) {
        if (prevPresence == Presence.EXPEDITION && state.presence == Presence.IN_POT) {
            returnTarget = 0f
            kotlinx.coroutines.delay(16)
            returnTarget = 1f
        }
        prevPresence = state.presence
    }
    val returnProgress by animateFloatAsState(
        targetValue = returnTarget,
        animationSpec = tween(durationMillis = 550),
        label = "petReturnAnim",
    )

    Box(modifier = modifier.fillMaxSize()) {
        val beatBobY = -beatPulse.coerceIn(0f, 1f) * 5f
        val beatTilt = sin(nowMs / 150.0).toFloat() * beatPulse.coerceIn(0f, 1f) * 3.5f
        PetLayersCanvas(
            state = state,
            isBirthdayToday = isBirthdayToday,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = returnProgress
                    translationY = (1f - returnProgress) * 26f + beatBobY
                    translationX = (1f - returnProgress) * 20f
                    rotationZ = beatTilt
                },
        )

        val activeExp = state.activeExpedition
        val hasActivity = activeExp != null && nowMs > 0L
        val hasMusic = mediaInfo != null

        var cardMode by remember { mutableStateOf(PotCenterCardMode.ACTIVITY) }
        // 若目前選擇的模式沒有內容，自動切到可用的模式
        val effectiveMode = when {
            cardMode == PotCenterCardMode.HIDDEN -> PotCenterCardMode.HIDDEN
            cardMode == PotCenterCardMode.ACTIVITY && hasActivity -> PotCenterCardMode.ACTIVITY
            cardMode == PotCenterCardMode.ACTIVITY && !hasActivity && hasMusic -> PotCenterCardMode.MUSIC
            cardMode == PotCenterCardMode.MUSIC && hasMusic -> PotCenterCardMode.MUSIC
            cardMode == PotCenterCardMode.MUSIC && !hasMusic && hasActivity -> PotCenterCardMode.ACTIVITY
            else -> PotCenterCardMode.HIDDEN
        }

        fun cycleNextMode() {
            cardMode = when (effectiveMode) {
                PotCenterCardMode.ACTIVITY -> if (hasMusic) PotCenterCardMode.MUSIC else PotCenterCardMode.HIDDEN
                PotCenterCardMode.MUSIC -> PotCenterCardMode.HIDDEN
                PotCenterCardMode.HIDDEN -> when {
                    hasActivity -> PotCenterCardMode.ACTIVITY
                    hasMusic -> PotCenterCardMode.MUSIC
                    else -> PotCenterCardMode.HIDDEN
                }
            }
        }

        if (hasActivity || hasMusic) {
            if (effectiveMode == PotCenterCardMode.HIDDEN) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 26.dp, bottom = 104.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xC41B1817))
                        .border(0.75.dp, Color(0x66FFFFFF), RoundedCornerShape(7.dp))
                        .clickable { cycleNextMode() }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = I18n.t("hud.show", langCode),
                        color = Color(0xFFFFFFFF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 68.dp)
                        .widthIn(min = 152.dp, max = 188.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC1B1817))
                        .border(0.85.dp, Color(0x66FFFFFF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    if (effectiveMode == PotCenterCardMode.ACTIVITY && activeExp != null) {
                        val elapsedMs = (nowMs - activeExp.startedAtMs).coerceAtLeast(0L)
                        val elapsedMin = (elapsedMs / 60_000L).toInt()
                        val elapsedHours = elapsedMs / 3_600_000.0
                        val minUnit = I18n.t("hud.min_unit", langCode)
                        val hoursText = if (activeExp.isEndless) {
                            if (elapsedMin < 60) {
                                I18n.t("hud.elapsed", langCode).replace("{0}", "$elapsedMin $minUnit")
                            } else {
                                I18n.t("hud.elapsed", langCode).replace("{0}", "${formatOneDecimal(elapsedHours)} h")
                            }
                        } else {
                            val totalMin = (activeExp.durationMs / 60_000L).toInt().coerceAtLeast(1)
                            if (totalMin < 60 && elapsedMin < 60) {
                                "$elapsedMin / $totalMin $minUnit"
                            } else {
                                val totalHours = activeExp.durationMs / 3_600_000.0
                                "${formatOneDecimal(elapsedHours)} / ${formatOneDecimal(totalHours)} h"
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val expTitle = activeExp.activityId?.let { id ->
                                ActivityType.entries.firstOrNull { it.id == id }?.let { I18n.t("act.${it.id}", langCode) }
                            } ?: ExpeditionLocation.entries.firstOrNull { it.id == activeExp.locationId }?.let {
                                I18n.t("exp.${it.id}", langCode)
                            } ?: activeExp.displayTitle()
                            Text(
                                text = expTitle + if (activeExp.multiplier > 1) " ×${activeExp.multiplier}" else "",
                                color = Color(0xFFEED9B7),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (hasMusic) "♪ / ×" else I18n.t("hud.hide", langCode),
                                color = Color(0xFFFFE0A3),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x99000000))
                                    .clickable { cycleNextMode() }
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        Text(
                            text = hoursText,
                            color = Color(0xFFFFFFFF),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${I18n.t("hud.broth", langCode)} +${activeExp.earnedBroth}",
                            color = Color(0xFFFFD180),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = I18n.t("hud.stop", langCode),
                            color = Color(0xFFFFFFFF),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(cardTheme.primary.copy(alpha = 0.78f))
                                .border(0.75.dp, Color(0x66FFFFFF), RoundedCornerShape(5.dp))
                                .clickable(onClick = onStopActivity)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    } else if (effectiveMode == PotCenterCardMode.MUSIC && mediaInfo != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = mediaInfo.sourceApp.ifBlank { "Music" },
                                color = Color(0xFFEED9B7),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = I18n.t("hud.hide", langCode),
                                color = Color(0xFFFFE0A3),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0x99000000))
                                    .clickable { cycleNextMode() }
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0x55FFFFFF)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(cardTheme.primary.copy(alpha = 0.85f))
                                    .border(0.75.dp, Color(0x66FFFFFF), RoundedCornerShape(7.dp)),
                            ) {
                                Text(
                                    text = "♪",
                                    color = Color(0xFFFFFFFF),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = mediaInfo.title.ifBlank { "No media" },
                                    color = Color(0xFFFFFFFF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    MusicMiniButton("⏮") { onMediaCommand("prev") }
                                    MusicMiniButton(if (mediaInfo.isPlaying) "⏸" else "▶") { onMediaCommand("playpause") }
                                    MusicMiniButton("⏭") { onMediaCommand("next") }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. 鍋底安全區內（bottom >= 34dp，避免被 Windows potShape 裁切）：僅顯示剩餘計數（無進度條，字體放大 1.6x）
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xB81B1817))
                .border(0.75.dp, Color(0x55FFFFFF), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Text(
                text = I18n.t("hud.interactions", langCode).replace("{0}", "${state.inputCounter}"),
                color = Color(0xFFFFFFFF),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun MusicMiniButton(symbol: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0x55FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = symbol,
            color = Color(0xFFFFFFFF),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
