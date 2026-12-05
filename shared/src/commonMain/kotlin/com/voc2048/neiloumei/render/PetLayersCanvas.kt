package com.voc2048.neiloumei.render

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.model.TemperatureTier
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private const val GRID_SIZE = 64f

/**
 * 64x64 分層像素畫布：依序合成鍋後壁、滷水反光氣泡、角色（含互動動態與裂紋）、鍋沿前緣與雙層蒸氣。
 * 64x64 layered pixel-art canvas with integer pixel snapping and interactive action feedback.
 */
@Composable
fun PetLayersCanvas(
    state: PetState,
    modifier: Modifier = Modifier,
) {
    val tier = state.temperatureTier
    val action = state.action
    val transition = rememberInfiniteTransition(label = "brothLoop")
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )
    val effectivePhase = if (tier == TemperatureTier.CHILLED) 0f else animPhase

    // 單擊擠壓回彈與移入／拖曳抬起高度（以整數網格步進，維持像素銳利）
    val targetSquash = when (action) {
        PetAction.POKE -> 1f
        PetAction.DROP -> 0.7f
        else -> 0f
    }
    val squash by animateFloatAsState(
        targetValue = targetSquash,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "eggSquash",
    )
    val targetLift = when (action) {
        PetAction.DRAG -> -3f
        PetAction.HOVER -> -1f
        else -> 0f
    }
    val lift by animateFloatAsState(
        targetValue = targetLift,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "eggLift",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        // 鎖定為整數實體像素，避免非整除導致相鄰方格錯位或半格偏移
        val px = floor(minOf(size.width, size.height) / GRID_SIZE).coerceAtLeast(1f)
        val ox = ((size.width - GRID_SIZE * px) / 2f).roundToInt().toFloat()
        val oy = ((size.height - GRID_SIZE * px) / 2f).roundToInt().toFloat()
        val grid = PixelGridScope(this, px, ox, oy)

        grid.drawPotBack()
        grid.drawBrothAndBubbles(
            tier = tier,
            action = action,
            phase = effectivePhase,
        )

        if (state.presence == Presence.IN_POT) {
            grid.drawTeaEggCharacter(
                cracks = state.cracks,
                action = action,
                squash = squash,
                liftGrid = lift.roundToInt(),
                phase = effectivePhase,
                tier = tier,
            )
        }

        grid.drawPotFront()
        grid.drawSteamLayers(tier = tier, action = action, phase = effectivePhase)
        if (action == PetAction.SLEEP && state.presence == Presence.IN_POT) {
            grid.drawSleepZzz(phase = effectivePhase)
        }
    }
}

private class PixelGridScope(
    private val scope: DrawScope,
    private val px: Float,
    private val ox: Float,
    private val oy: Float,
) {
    fun rect(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
        if (gw <= 0 || gh <= 0) return
        scope.drawRect(
            color = color,
            topLeft = Offset(ox + gx * px, oy + gy * px),
            size = Size(gw * px, gh * px),
        )
    }

    fun dot(gx: Int, gy: Int, color: Color) = rect(gx, gy, 1, 1, color)
}

private fun PixelGridScope.drawPotBack() {
    rect(14, 33, 36, 2, PixelPalette.potRimBack)
    rect(12, 35, 40, 8, PixelPalette.potBack)
}

private fun PixelGridScope.drawBrothAndBubbles(
    tier: TemperatureTier,
    action: PetAction,
    phase: Float,
) {
    val broth = PixelPalette.brothFor(tier)
    rect(13, 35, 38, 6, broth.base)

    val speedMul = when {
        action == PetAction.HOVER || action == PetAction.STOKE -> 2f
        action == PetAction.SLEEP -> 0.5f
        else -> 1f
    }
    val fastPhase = (phase * speedMul) % 1f

    val shift = if (tier == TemperatureTier.BOILING) ((fastPhase * 4f).roundToInt() % 2) else 0
    rect(16 + shift, 37, 3, 1, broth.ripple)
    rect(20, 39, 2, 1, broth.ripple)
    rect(43 - shift, 37, 3, 1, broth.ripple)
    rect(47, 38, 2, 1, broth.ripple)

    if (tier == TemperatureTier.BOILING) {
        val b1y = 38 - ((fastPhase * 5f).roundToInt() % 4)
        val b2y = 39 - (((fastPhase + 0.35f) * 5f).roundToInt() % 4)
        val b3y = 38 - (((fastPhase + 0.65f) * 5f).roundToInt() % 4)
        rect(16, b1y, 2, 2, broth.bubble)
        dot(19, b2y, broth.bubble)
        rect(45, b2y, 2, 2, broth.bubble)
        dot(48, b3y, broth.bubble)
        dot(43, b1y + 1, broth.ripple)
    } else if (tier == TemperatureTier.COOLING) {
        dot(17, 38, broth.bubble)
        dot(46, 38, broth.bubble)
    }

    // 放手落回濺起滷水花
    if (action == PetAction.DROP) {
        dot(16, 32, broth.bubble)
        dot(18, 30, broth.ripple)
        dot(46, 31, broth.bubble)
        dot(48, 33, broth.ripple)
    }
}

private fun PixelGridScope.drawTeaEggCharacter(
    cracks: Int,
    action: PetAction,
    squash: Float,
    liftGrid: Int,
    phase: Float,
    tier: TemperatureTier,
) {
    val bob = if (tier == TemperatureTier.BOILING && action == PetAction.IDLE && sin(phase * 2.0 * Math.PI) > 0.35) -1 else 0
    val dragWiggle = if (action == PetAction.DRAG && sin(phase * 8.0 * Math.PI) > 0.0) 1 else 0
    val squashDown = (squash * 2f).roundToInt().coerceIn(0, 2)
    val squashOut = (squash * 1f).roundToInt().coerceIn(0, 1)

    val x0 = 21 - squashOut + dragWiggle
    val bodyW = 22 + squashOut * 2
    val y0 = 16 + bob + liftGrid + squashDown

    // 1. 方圓團子輪廓（無深色外描邊）
    rect(x0 + 3, y0, bodyW - 6, 1, PixelPalette.eggShellHighlight)
    rect(x0 + 2, y0 + 1, bodyW - 4, 1, PixelPalette.eggShellHighlight)
    rect(x0 + 1, y0 + 2, bodyW - 2, 2, PixelPalette.eggShell)
    rect(x0, y0 + 4, bodyW, 21 - squashDown, PixelPalette.eggShell)

    // 亮面與茶色陰影
    rect(x0 + 2, y0 + 2, 4, 1, PixelPalette.eggShellHighlight)
    rect(x0 + 1, y0 + 3, 2, 4, PixelPalette.eggShellHighlight)
    rect(x0 + bodyW - 2, y0 + 4, 2, 19 - squashDown, PixelPalette.eggShellShade)
    rect(x0 + bodyW - 3, y0 + 2, 2, 2, PixelPalette.eggShellShade)

    // 2. 大理石茶葉滲色細紋
    rect(x0 + 2, y0 + 3, 3, 1, PixelPalette.eggTeaVein)
    dot(x0 + 5, y0 + 4, PixelPalette.eggTeaVein)
    dot(x0 + 4, y0 + 5, PixelPalette.eggTeaVeinDark)

    rect(x0 + bodyW - 6, y0 + 5, 3, 1, PixelPalette.eggTeaVein)
    rect(x0 + bodyW - 4, y0 + 6, 2, 1, PixelPalette.eggTeaVeinDark)
    dot(x0 + bodyW - 5, y0 + 7, PixelPalette.eggTeaVein)

    rect(x0 + 1, y0 + 16 - squashDown, 2, 1, PixelPalette.eggTeaVein)
    dot(x0 + 3, y0 + 17 - squashDown, PixelPalette.eggTeaVeinDark)

    // 3. Minecraft 方塊大眼（睡眠時閉眼）
    val eyeY = y0 + 10
    if (action == PetAction.SLEEP) {
        rect(25 + dragWiggle, eyeY + 2, 4, 1, PixelPalette.eggEye)
        rect(35 + dragWiggle, eyeY + 2, 4, 1, PixelPalette.eggEye)
    } else {
        rect(25 + dragWiggle, eyeY, 4, 4, PixelPalette.eggEye)
        rect(35 + dragWiggle, eyeY, 4, 4, PixelPalette.eggEye)
        dot(25 + dragWiggle, eyeY, PixelPalette.eggEyeHighlight)
        dot(35 + dragWiggle, eyeY, PixelPalette.eggEyeHighlight)
    }

    // 4. 微微笑 ω 嘴
    val mouthY = y0 + 15
    dot(29 + dragWiggle, mouthY, PixelPalette.eggMouth)
    dot(30 + dragWiggle, mouthY + 1, PixelPalette.eggMouth)
    rect(31 + dragWiggle, mouthY, 2, 1, PixelPalette.eggMouth)
    dot(33 + dragWiggle, mouthY + 1, PixelPalette.eggMouth)
    dot(34 + dragWiggle, mouthY, PixelPalette.eggMouth)

    // 5. 失敗永久裂紋（0-2 級）
    if (cracks >= 1) {
        rect(28 + dragWiggle, y0 + 1, 2, 2, PixelPalette.eggCrack)
        rect(29 + dragWiggle, y0 + 3, 2, 2, PixelPalette.eggCrack)
        rect(28 + dragWiggle, y0 + 5, 2, 1, PixelPalette.eggCrack)
        rect(30 + dragWiggle, y0 + 6, 2, 2, PixelPalette.eggCrack)
    }
    if (cracks >= 2) {
        rect(39 + dragWiggle, y0 + 9, 2, 2, PixelPalette.eggCrack)
        rect(38 + dragWiggle, y0 + 11, 2, 2, PixelPalette.eggCrack)
        rect(37 + dragWiggle, y0 + 13, 2, 2, PixelPalette.eggCrack)
        rect(36 + dragWiggle, y0 + 15, 2, 2, PixelPalette.eggCrack)
    }
}

private fun PixelGridScope.drawPotFront() {
    rect(12, 39, 40, 1, PixelPalette.potRimHighlight)
    rect(11, 40, 42, 2, PixelPalette.potFrontRim)

    rect(11, 42, 42, 8, PixelPalette.potBody)
    rect(12, 50, 40, 2, PixelPalette.potBody)
    rect(13, 52, 38, 2, PixelPalette.potBody)
    rect(15, 54, 34, 2, PixelPalette.potBodyShadow)
    rect(18, 56, 28, 1, PixelPalette.potBase)

    rect(13, 43, 2, 7, PixelPalette.potBodyHighlight)
    rect(14, 50, 2, 2, PixelPalette.potBodyHighlight)
    rect(50, 42, 3, 8, PixelPalette.potBodyShadow)
    rect(49, 50, 3, 2, PixelPalette.potBodyShadow)

    rect(7, 40, 4, 1, PixelPalette.potRimHighlight)
    rect(7, 41, 4, 3, PixelPalette.potRimBack)
    rect(8, 44, 3, 1, PixelPalette.potBodyShadow)

    rect(53, 40, 4, 1, PixelPalette.potRimHighlight)
    rect(53, 41, 4, 3, PixelPalette.potRimBack)
    rect(53, 44, 3, 1, PixelPalette.potBodyShadow)
}

private fun PixelGridScope.drawSteamLayers(
    tier: TemperatureTier,
    action: PetAction,
    phase: Float,
) {
    if (tier == TemperatureTier.CHILLED) return

    val stepMul = if (action == PetAction.SLEEP) 0.5f else 1f
    val step = ((phase * stepMul) * 14f).roundToInt()
    val swayLeft = if ((step / 3) % 2 == 0) 0 else 1
    val swayRight = if (((step + 2) / 3) % 2 == 0) 0 else -1

    if (tier == TemperatureTier.BOILING) {
        val l1y = 33 - (step % 14)
        val l2y = 33 - ((step + 7) % 14)
        val r1y = 33 - ((step + 4) % 14)
        val r2y = 33 - ((step + 11) % 14)

        if (l1y in 12..33) rect(15 + swayLeft, l1y, 2, 2, PixelPalette.steamLight)
        if (l2y in 10..33) rect(17 - swayLeft, l2y, 2, 2, PixelPalette.steamSoft)
        if (r1y in 12..33) rect(46 + swayRight, r1y, 2, 2, PixelPalette.steamLight)
        if (r2y in 10..33) rect(44 - swayRight, r2y, 2, 2, PixelPalette.steamSoft)
    } else {
        val ly = 33 - (step % 10)
        if (ly in 20..33) dot(16 + swayLeft, ly, PixelPalette.steamSoft)
    }
}

private fun PixelGridScope.drawSleepZzz(phase: Float) {
    val floatY = (phase * 4f).roundToInt() % 3
    val zy = 11 - floatY
    // 小像素 Z
    rect(44, zy, 3, 1, PixelPalette.steamLight)
    dot(45, zy + 1, PixelPalette.steamLight)
    rect(44, zy + 2, 3, 1, PixelPalette.steamLight)
}
