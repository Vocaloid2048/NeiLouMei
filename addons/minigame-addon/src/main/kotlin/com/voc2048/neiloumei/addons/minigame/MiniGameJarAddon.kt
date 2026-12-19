package com.voc2048.neiloumei.addons.minigame

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voc2048.neiloumei.addon.AddonHostContext
import com.voc2048.neiloumei.addon.NeiLouMeiAddon
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.random.Random

private enum class DropKind(val points: Int, val color: Color) {
    TEA_EGG(10, Color(0xFFD99B52)),
    TOFU(15, Color(0xFFF2D399)),
    STAR_ANISE(25, Color(0xFFB55D2B)),
    BURNT_COAL(-20, Color(0xFF333130)),
}

private data class FallingDrop(
    val xNorm: Float,
    val yNorm: Float,
    val speed: Float,
    val kind: DropKind,
)

class MiniGameJarAddon : NeiLouMeiAddon {
    override val id: String = "builtin.minigame_catch"
    override val name: String = "LouMei Catch"
    override val version: String = "1.0.0"
    override val author: String = "Vocaloid2048"
    override val description: String = "Catch falling braised ingredients in the pot and avoid burnt coal to earn Broth!"
    override val isOfficial: Boolean = true
    override val features: List<String> = listOf("休閒小遊戲", "經濟與獎勵")
    override val menuTabTitle: String = "MiniGame"

    private var isPlaying by mutableStateOf(false)
    private var score by mutableIntStateOf(0)
    private var highScore by mutableIntStateOf(0)
    private var timeLeftSec by mutableIntStateOf(30)
    private var lastRewardBroth by mutableIntStateOf(0)
    private var potXNorm by mutableFloatStateOf(0.5f)
    private var drops by mutableStateOf(emptyList<FallingDrop>())

    override fun localizedName(langCode: String): String = when {
        langCode.startsWith("en") -> "LouMei Catch"
        langCode == "zh_CN" -> "接卤味小游戏"
        else -> "接滷味小遊戲"
    }

    override fun localizedDescription(langCode: String): String = when {
        langCode.startsWith("en") -> "Move the pot to catch falling braised ingredients and avoid burnt coal to earn Broth!"
        langCode == "zh_CN" -> "移动卤锅接住掉落的卤蛋、豆干与香料，避开焦炭赚取卤汁！"
        else -> "移動滷鍋接住掉落的滷蛋、豆干與香料，避開焦炭賺取滷汁！"
    }

    override fun localizedMenuTitle(langCode: String): String = when {
        langCode.startsWith("en") -> "Game"
        langCode == "zh_CN" -> "小游戏"
        else -> "小遊戲"
    }

    override fun onLoad(host: AddonHostContext) {
        highScore = host.readAddonData("minigame_highscore.txt")?.trim()?.toIntOrNull() ?: 0
    }

    @Composable
    override fun RenderTabContent(host: AddonHostContext) {
        val snap = host.snapshot()
        val theme = snap.theme
        val lang = snap.langCode
        val isEn = lang.startsWith("en")
        val isCn = lang == "zh_CN"

        LaunchedEffect(isPlaying) {
            if (!isPlaying) return@LaunchedEffect
            var accumMs = 0L
            var spawnMs = 0L
            while (isActive && isPlaying) {
                delay(32L)
                accumMs += 32L
                spawnMs += 32L
                if (accumMs >= 1000L) {
                    accumMs -= 1000L
                    timeLeftSec = (timeLeftSec - 1).coerceAtLeast(0)
                    if (timeLeftSec == 0) {
                        isPlaying = false
                        val reward = (score / 10).coerceIn(0, 50)
                        lastRewardBroth = reward
                        if (score > highScore) {
                            highScore = score
                            host.writeAddonData("minigame_highscore.txt", highScore.toString())
                        }
                        if (reward > 0) {
                            host.grantBroth(reward)
                            val msg = if (isEn) "Mini-game reward: +$reward Broth!"
                            else if (isCn) "小游戏结算：获得 +$reward 卤汁！"
                            else "小遊戲結算：獲得 +$reward 滷汁！"
                            host.showToast(msg)
                            host.showBubble(msg)
                        }
                        break
                    }
                }
                val updated = drops.mapNotNull { d ->
                    val nextY = d.yNorm + d.speed * 0.032f
                    if (nextY in 0.80f..0.92f && abs(d.xNorm - potXNorm) <= 0.14f) {
                        score = (score + d.kind.points).coerceAtLeast(0)
                        null
                    } else if (nextY > 1.02f) {
                        null
                    } else {
                        d.copy(yNorm = nextY)
                    }
                }.toMutableList()
                if (spawnMs >= 520L) {
                    spawnMs = 0L
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.22f -> DropKind.BURNT_COAL
                        roll < 0.40f -> DropKind.STAR_ANISE
                        roll < 0.70f -> DropKind.TOFU
                        else -> DropKind.TEA_EGG
                    }
                    updated.add(
                        FallingDrop(
                            xNorm = Random.nextFloat() * 0.84f + 0.08f,
                            yNorm = 0f,
                            speed = Random.nextFloat() * 0.25f + 0.34f,
                            kind = kind,
                        ),
                    )
                }
                drops = updated
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(theme.card)
                    .border(1.dp, theme.borderColor, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = localizedName(lang),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.onCard,
                        )
                        Text(
                            text = if (isEn) "Drag or tap inside the arena to move the pot"
                            else if (isCn) "在游戏区内点击或拖曳移动卤锅"
                            else "在遊戲區內點擊或拖曳移動滷鍋",
                            fontSize = 12.sp,
                            color = theme.mutedOnCard,
                        )
                    }
                    Button(
                        onClick = {
                            score = 0
                            timeLeftSec = 30
                            lastRewardBroth = 0
                            drops = emptyList()
                            isPlaying = true
                        },
                        enabled = !isPlaying,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primary, contentColor = theme.onPrimary),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (isPlaying) "${timeLeftSec}s" else (if (isEn) "Start (30s)" else if (isCn) "开始 (30秒)" else "開始 (30秒)"),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = (if (isEn) "Score: " else if (isCn) "分数：" else "分數：") + "$score",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.primary,
                    )
                    Text(
                        text = (if (isEn) "Best: " else if (isCn) "最高：" else "最高：") + "$highScore",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.onCard,
                    )
                    if (lastRewardBroth > 0 && !isPlaying) {
                        Text(
                            text = "+$lastRewardBroth Broth",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3E8E7E),
                        )
                    }
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.background)
                        .border(1.5.dp, theme.borderColor, RoundedCornerShape(10.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                potXNorm = (offset.x / size.width.toFloat()).coerceIn(0.1f, 0.9f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                potXNorm = (change.position.x / size.width.toFloat()).coerceIn(0.1f, 0.9f)
                            }
                        },
                ) {
                    drops.forEach { d ->
                        val cx = d.xNorm * size.width
                        val cy = d.yNorm * size.height
                        drawCircle(color = d.kind.color, radius = 14f, center = Offset(cx, cy))
                        drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = 14f, center = Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                    }
                    val potW = size.width * 0.22f
                    val potH = 26f
                    val potLeft = (potXNorm * size.width - potW / 2f).coerceIn(4f, size.width - potW - 4f)
                    val potTop = size.height - potH - 14f
                    drawRoundRect(
                        color = Color(0xFF3B3532),
                        topLeft = Offset(potLeft, potTop),
                        size = Size(potW, potH),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    drawRoundRect(
                        color = theme.primary,
                        topLeft = Offset(potLeft + 6f, potTop + 4f),
                        size = Size(potW - 12f, 6f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                }
            }
        }
    }
}
