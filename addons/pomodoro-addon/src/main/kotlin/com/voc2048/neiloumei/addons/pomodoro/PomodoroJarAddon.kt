package com.voc2048.neiloumei.addons.pomodoro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.NeiLouMeiAddon

/**
 * 官方番茄鐘專注計時器 .jar 附加模組：
 * 專注期間觸發阿茶讀書／編程動畫，完成一輪獎勵 +25 滷汁並彈出休息提醒氣泡。
 */
class PomodoroJarAddon : NeiLouMeiAddon {
    override val id: String = "builtin_neiloumei_pomodoro"
    override val name: String = "番茄鐘專注模組"
    override val version: String = "1.0.0"
    override val author: String = "Vocaloid2048"
    override val description: String = "獨立 .jar 附加模組：設定專注與休息倒數，專注完成獎勵滷汁並提醒休息。"
    override val isOfficial: Boolean = true
    override val features: List<String> = listOf("活動", "桌寵邏輯", "經濟與獎勵")
    override val menuTabTitle: String = "番茄鐘"

    private var focusMinutes by mutableIntStateOf(25)
    private var breakMinutes by mutableIntStateOf(5)
    private var isRunning by mutableStateOf(false)
    private var isBreakPhase by mutableStateOf(false)
    private var phaseEndMs by mutableLongStateOf(0L)
    private var remainingSec by mutableIntStateOf(25 * 60)
    private var completedRounds by mutableIntStateOf(0)

    override fun localizedName(langCode: String): String = when (langCode) {
        "en" -> "Pomodoro Focus (.jar)"
        "zh_CN" -> "番茄钟专注模组 (.jar)"
        else -> "番茄鐘專注模組 (.jar)"
    }

    override fun localizedDescription(langCode: String): String = when (langCode) {
        "en" -> "Standalone .jar addon with focus/break timer, study animation, +25 Broth reward, and rest bubbles."
        "zh_CN" -> "独立 .jar 附加模组：设定专注与休息倒数，专注完成奖励卤汁并提醒休息。"
        else -> "獨立 .jar 附加模組：設定專注與休息倒數，專注完成獎勵滷汁並提醒休息。"
    }

    override fun localizedMenuTitle(langCode: String): String = when (langCode) {
        "en" -> "Pomodoro"
        "zh_CN" -> "番茄钟"
        else -> "番茄鐘"
    }

    override fun onTick(host: AddonHostContext, nowMs: Long) {
        if (!isRunning || phaseEndMs <= 0L) return
        val remMs = (phaseEndMs - nowMs).coerceAtLeast(0L)
        remainingSec = (remMs / 1000L).toInt()
        if (remMs <= 0L) {
            val lang = host.snapshot().langCode
            if (!isBreakPhase) {
                completedRounds++
                host.grantBroth(25)
                host.stopActivityEarly()
                host.showBubble(
                    if (lang == "en") "🍅 Focus complete! +25 Broth! Take a $breakMinutes min break~"
                    else "🍅 專注完成！獲得 +25 滷汁，休息 $breakMinutes 分鐘吧～",
                )
                host.showToast(if (lang == "en") "🍅 Focus Complete +25 Broth" else "🍅 專注完成 +25 滷汁")
                isBreakPhase = true
                phaseEndMs = nowMs + breakMinutes * 60_000L
                remainingSec = breakMinutes * 60
            } else {
                isRunning = false
                isBreakPhase = false
                phaseEndMs = 0L
                remainingSec = focusMinutes * 60
                host.showBubble(if (lang == "en") "⏰ Break over! Ready for next focus?" else "⏰ 休息結束！準備好開始下一輪嗎？")
            }
        }
    }

    override fun onUnload() {
        isRunning = false
        phaseEndMs = 0L
    }

    @Composable
    override fun RenderTabContent(host: AddonHostContext) {
        val snap = host.snapshot()
        val theme = snap.theme
        val lang = snap.langCode
        val totalSec = (if (isBreakPhase) breakMinutes else focusMinutes) * 60
        val progress = if (totalSec > 0) 1f - (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f) else 0f
        val mm = (remainingSec / 60).toString().padStart(2, '0')
        val ss = (remainingSec % 60).toString().padStart(2, '0')

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(theme.card)
                .border(1.dp, theme.borderColor, RoundedCornerShape(12.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (isBreakPhase) {
                    if (lang == "en") "☕ Break Time" else "☕ 休息時間"
                } else {
                    if (lang == "en") "🍅 Focus Session" else "🍅 專注計時"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = theme.onCard,
            )
            Text(
                text = "$mm:$ss",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = theme.primary,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45, 60).forEach { mins ->
                    val active = focusMinutes == mins && !isRunning
                    Text(
                        text = "${mins}m",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) theme.onPrimary else theme.onCard,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) theme.primary else theme.background)
                            .border(1.dp, theme.borderColor, RoundedCornerShape(7.dp))
                            .clickable(enabled = !isRunning) {
                                focusMinutes = mins
                                remainingSec = mins * 60
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!isRunning) {
                            isRunning = true
                            isBreakPhase = false
                            val now = System.currentTimeMillis()
                            phaseEndMs = now + focusMinutes * 60_000L
                            remainingSec = focusMinutes * 60
                            host.startActivity("study", focusMinutes, multiplier = 1, overrideActive = true)
                        } else {
                            isRunning = false
                            phaseEndMs = 0L
                            remainingSec = focusMinutes * 60
                            host.stopActivityEarly()
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = if (isRunning) {
                            if (lang == "en") "Stop" else "停止"
                        } else {
                            if (lang == "en") "Start Focus" else "開始專注"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        isBreakPhase = false
                        phaseEndMs = 0L
                        remainingSec = focusMinutes * 60
                    },
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(if (lang == "en") "Reset" else "重設")
                }
            }
            Text(
                text = if (lang == "en") "Completed rounds: $completedRounds" else "已完成番茄輪數：$completedRounds",
                fontSize = 12.sp,
                color = theme.mutedOnCard,
            )
        }
    }
}
