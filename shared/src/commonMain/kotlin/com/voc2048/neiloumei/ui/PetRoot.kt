package com.voc2048.neiloumei.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.expedition.ActivityType
import com.voc2048.neiloumei.core.expedition.ExpeditionLocation
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.render.PetLayersCanvas
import kotlin.math.roundToInt

/**
 * 桌寵共用 UI 組裝根節點：
 * - 鍋身中央：僅在進行活動／出遊時顯示時數、滷汁收益與「提前結束」按鈕
 * - 鍋底安全區（window.shape 內）：僅顯示扣除自動兌換後的剩餘互動次數（無進度條）
 * Shared UI root with activity-only pot center card and unclipped remaining-input counter pill.
 */
@Composable
fun PetRoot(
    state: PetState,
    nowMs: Long = 0L,
    langCode: String = state.languageCode.ifBlank { "zh_TW" },
    cardTheme: PetCardTheme = PetCardTheme(),
    isBirthdayToday: Boolean = false,
    beatPulse: Float = 0f,
    onStopActivity: () -> Unit = {},
    overlayContent: @Composable () -> Unit = {},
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
        val beatTilt = (kotlin.math.sin(nowMs / 150.0).toFloat()) * beatPulse.coerceIn(0f, 1f) * 3.5f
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

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 24.dp, vertical = 6.dp),
        ) {
            overlayContent()
        }

        // 1. 僅在有進行中的活動／出遊時顯示鍋中央卡片（右上角可切換隱藏／顯示）
        var isActivityCardHidden by remember { mutableStateOf(false) }
        val activeExp = state.activeExpedition
        if (activeExp != null && nowMs > 0L) {
            if (isActivityCardHidden) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 26.dp, bottom = 104.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xC41B1817))
                        .border(0.75.dp, Color(0x66FFFFFF), RoundedCornerShape(7.dp))
                        .clickable { isActivityCardHidden = false }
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

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 68.dp)
                        .width(IntrinsicSize.Max)
                        .widthIn(min = 116.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC1B1817))
                        .border(0.85.dp, Color(0x66FFFFFF), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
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
                                .clickable { isActivityCardHidden = true }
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

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt()
    return "${tenths / 10}.${tenths % 10}"
}
