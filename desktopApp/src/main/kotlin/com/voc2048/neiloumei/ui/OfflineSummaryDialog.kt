package com.voc2048.neiloumei.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.core.economy.GiftReward
import com.voc2048.neiloumei.core.economy.OfflineSummary
import com.voc2048.neiloumei.core.economy.ShopCatalog
import com.voc2048.neiloumei.core.i18n.I18n
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.render.PetLayersCanvas
import kotlin.math.roundToInt

/**
 * 啟動／重開結算彈窗：使用統一 TeaPopupWindow。
 */
@Composable
internal fun OfflineSummaryDialog(
    petName: String,
    summary: OfflineSummary,
    theme: AppThemePalette = AppThemeRegistry.presets.first(),
    langCode: String = "zh_TW",
    onResumeInterrupted: () -> Unit = {},
    onSettleInterrupted: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val dialogHeight = if (summary.hasInterruptedActivity) 356.dp else 280.dp
    TeaPopupWindow(
        title = I18n.t("offline.title", langCode).replace("{0}", petName),
        windowTitle = I18n.t("offline.window_title", langCode).replace("{0}", petName),
        size = DpSize(390.dp, dialogHeight),
        alwaysOnTop = true,
        theme = theme,
        langCode = langCode,
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = I18n.t("offline.away", langCode).replace("{0}", formatDuration(summary.elapsedMs, langCode)),
                color = theme.onCard,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.background)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(I18n.t("offline.simmered", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
                    Text(
                        I18n.t("offline.broth_gain", langCode).replace("{0}", "${summary.earnedBroth}"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.primary,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(I18n.t("offline.current_heat", langCode), fontSize = 11.sp, color = theme.mutedOnCard)
                    Text("${summary.currentTemperature.roundToInt()} / 100", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = theme.onCard)
                }
            }

            val msgKey = when {
                summary.currentTemperature < 10.0 -> "offline.msg_cold"
                summary.elapsedMs >= 8 * 3_600_000L -> "offline.msg_long"
                summary.elapsedMs >= 3_600_000L -> "offline.msg_hour"
                else -> "offline.msg_short"
            }
            Text(
                text = "「${I18n.t(msgKey, langCode)}」",
                color = theme.mutedOnCard,
                fontSize = 13.sp,
            )

            val interruptedTitle = summary.interruptedTitle
            if (summary.hasInterruptedActivity && interruptedTitle != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.background)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = I18n.t("offline.interrupted_title", langCode).replace("{0}", interruptedTitle),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.onCard,
                    )
                    Text(
                        text = I18n.t("offline.interrupted_desc", langCode).replace("{0}", "${summary.interruptedEarnedBroth}"),
                        fontSize = 11.sp,
                        color = theme.mutedOnCard,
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
                        Text(I18n.t("offline.btn_settle", langCode), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onResumeInterrupted()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(I18n.t("offline.btn_resume", langCode), fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(I18n.t("offline.btn_claim", langCode), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * 獎勵禮物開啟彈窗：使用統一 TeaPopupWindow，展示禮物圖示與名稱。
 */
@Composable
internal fun GiftRewardDialog(
    petName: String,
    reward: GiftReward,
    theme: AppThemePalette = AppThemeRegistry.presets.first(),
    langCode: String = "zh_TW",
    onDismiss: () -> Unit,
) {
    TeaPopupWindow(
        title = I18n.t("gift_popup.title", langCode).replace("{0}", petName),
        windowTitle = I18n.t("gift_popup.window_title", langCode).replace("{0}", petName),
        size = DpSize(320.dp, 260.dp),
        alwaysOnTop = true,
        theme = theme,
        langCode = langCode,
        onDismiss = onDismiss,
    ) {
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
                    .background(theme.background)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(14.dp)),
            ) {
                val containerId = reward.unlockedContainerId
                val item = reward.itemId?.let { id -> ShopCatalog.items.firstOrNull { it.id == id } }
                when {
                    containerId != null -> PetLayersCanvas(
                        state = PetState(containerId = containerId, temperature = 80.0),
                        modifier = Modifier.size(64.dp),
                        animate = false,
                    )
                    item != null -> CategoryItemIcon(category = item.category)
                    else -> Text("🎁", fontSize = 32.sp)
                }
            }

            val rewardTitle = reward.i18nKey?.let { key ->
                val translated = I18n.t(key, langCode)
                if (translated == key) reward.label else translated
            } ?: reward.label

            Text(
                text = rewardTitle,
                color = theme.onCard,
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
                Text(I18n.t("gift_popup.claim", langCode), fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatDuration(ms: Long, langCode: String): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    val hourUnit = I18n.t("offline.hour_unit", langCode)
    val minUnit = I18n.t("hud.min_unit", langCode)
    return when {
        hours > 0L && minutes > 0L -> "$hours $hourUnit $minutes $minUnit"
        hours > 0L -> "$hours $hourUnit"
        else -> "$minutes $minUnit"
    }
}
