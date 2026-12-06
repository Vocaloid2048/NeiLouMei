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

        val isMeadow = state.containerId == "meadow_mat"
        if (isMeadow) {
            grid.drawMeadowBack()
        } else {
            grid.drawPotBack()
            grid.drawBrothAndBubbles(
                tier = tier,
                action = action,
                phase = effectivePhase,
            )
        }

        val activeActivityId = state.activeExpedition?.takeIf { it.isActivity }?.activityId
        if (state.presence == Presence.IN_POT) {
            grid.drawTeaEggCharacter(
                characterId = state.characterId,
                cracks = state.cracks,
                action = action,
                squash = squash,
                liftGrid = lift.roundToInt(),
                phase = effectivePhase,
                tier = tier,
                activeActivityId = activeActivityId,
                equippedHatId = state.equippedHatId,
                equippedGlassesId = state.equippedGlassesId,
                equippedNeckId = state.equippedNeckId,
            )
        }

        if (isMeadow) {
            grid.drawMeadowFront()
        } else {
            grid.drawPotFront()
            grid.drawSteamLayers(tier = tier, action = action, phase = effectivePhase)
        }
        if (state.presence == Presence.IN_POT && activeActivityId != null && activeActivityId != "endless") {
            grid.drawActivityOverlay(activeActivityId = activeActivityId, phase = animPhase)
        }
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
    characterId: String = "tea_egg",
    cracks: Int,
    action: PetAction,
    squash: Float,
    liftGrid: Int,
    phase: Float,
    tier: TemperatureTier,
    activeActivityId: String? = null,
    equippedHatId: String? = null,
    equippedGlassesId: String? = null,
    equippedNeckId: String? = null,
) {
    val bob = when {
        activeActivityId == "gaming" -> if (sin(phase * 6.0 * Math.PI) > 0.0) -1 else 0
        activeActivityId == "workout" -> if (sin(phase * 4.0 * Math.PI) > 0.2) -1 else 0
        activeActivityId == "study" -> if (sin(phase * 2.0 * Math.PI) > 0.6) 1 else 0
        tier == TemperatureTier.BOILING && action == PetAction.IDLE && sin(phase * 2.0 * Math.PI) > 0.35 -> -1
        else -> 0
    }
    val rollWiggle = if (activeActivityId == "rolling") (sin(phase * 4.0 * Math.PI) * 3.0).roundToInt() else 0
    val dragWiggle = (if (action == PetAction.DRAG && sin(phase * 8.0 * Math.PI) > 0.0) 1 else 0) + rollWiggle
    val squashDown = (squash * 2f).roundToInt().coerceIn(0, 2)
    val squashOut = (squash * 1f).roundToInt().coerceIn(0, 1)

    val x0 = 21 - squashOut + dragWiggle
    val bodyW = 22 + squashOut * 2
    val y0 = 16 + bob + liftGrid + squashDown

    val isEndchi = characterId == "endchi_lv1"
    if (isEndchi) {
        drawFangTuanTuan(
            x0 = x0,
            y0 = y0,
            bodyW = bodyW,
            squashDown = squashDown,
            dragWiggle = dragWiggle,
            action = action,
            phase = phase,
            activeActivityId = activeActivityId,
        )
    } else {
        // 1. 方圓茶葉蛋輪廓（無深色外描邊）
        rect(x0 + 3, y0, bodyW - 6, 1, PixelPalette.eggShellHighlight)
        rect(x0 + 2, y0 + 1, bodyW - 4, 1, PixelPalette.eggShellHighlight)
        rect(x0 + 1, y0 + 2, bodyW - 2, 2, PixelPalette.eggShell)
        rect(x0, y0 + 4, bodyW, 21 - squashDown, PixelPalette.eggShell)

        // 亮面與陰影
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

        // 3. Minecraft 方塊大眼
        val eyeY = y0 + 10
        if (action == PetAction.SLEEP || activeActivityId == "slack") {
            rect(25 + dragWiggle, eyeY + 2, 4, 1, PixelPalette.eggEye)
            rect(35 + dragWiggle, eyeY + 2, 4, 1, PixelPalette.eggEye)
        } else {
            rect(25 + dragWiggle, eyeY, 4, 4, PixelPalette.eggEye)
            rect(35 + dragWiggle, eyeY, 4, 4, PixelPalette.eggEye)
            dot(25 + dragWiggle, eyeY, PixelPalette.eggEyeHighlight)
            dot(35 + dragWiggle, eyeY, PixelPalette.eggEyeHighlight)
            if (activeActivityId == "workout") {
                rect(25 + dragWiggle, eyeY - 2, 4, 1, PixelPalette.eggCrack)
                rect(35 + dragWiggle, eyeY - 2, 4, 1, PixelPalette.eggCrack)
            }
        }

        // 4. 嘴巴（唱歌時張口、其餘為微微笑 ω 嘴）
        val mouthY = y0 + 15
        if (activeActivityId == "singing" && sin(phase * 6.0 * Math.PI) > -0.2) {
            rect(30 + dragWiggle, mouthY, 4, 3, PixelPalette.eggMouth)
            rect(31 + dragWiggle, mouthY + 1, 2, 1, Color(0xFFD9796C))
        } else {
            dot(29 + dragWiggle, mouthY, PixelPalette.eggMouth)
            dot(30 + dragWiggle, mouthY + 1, PixelPalette.eggMouth)
            rect(31 + dragWiggle, mouthY, 2, 1, PixelPalette.eggMouth)
            dot(33 + dragWiggle, mouthY + 1, PixelPalette.eggMouth)
            dot(34 + dragWiggle, mouthY, PixelPalette.eggMouth)
        }
    }
    val eyeY = y0 + 10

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

    // 6. 三槽位飾物渲染（頭飾、眼鏡、頸飾）
    when (equippedHatId) {
        "acc_leaf_hat" -> {
            rect(31 + dragWiggle, y0 - 3, 2, 3, Color(0xFF4C8C38))
            rect(28 + dragWiggle, y0 - 4, 3, 2, Color(0xFF72BA56))
            rect(33 + dragWiggle, y0 - 5, 3, 2, Color(0xFF8CD16D))
        }
        "acc_chef_hat" -> {
            rect(25 + dragWiggle, y0 - 2, 14, 2, Color(0xFFEAEAEA))
            rect(26 + dragWiggle, y0 - 7, 12, 5, Color(0xFFFFFFFF))
            rect(28 + dragWiggle, y0 - 8, 8, 1, Color(0xFFFFFFFF))
        }
    }
    when (equippedGlassesId) {
        "acc_round_glasses" -> {
            val gy = eyeY - 1
            rect(24 + dragWiggle, gy, 6, 1, Color(0xFFD6A84C))
            rect(24 + dragWiggle, gy + 5, 6, 1, Color(0xFFD6A84C))
            rect(24 + dragWiggle, gy, 1, 6, Color(0xFFD6A84C))
            rect(29 + dragWiggle, gy, 1, 6, Color(0xFFD6A84C))
            rect(30 + dragWiggle, gy + 2, 4, 1, Color(0xFFD6A84C))
            rect(34 + dragWiggle, gy, 6, 1, Color(0xFFD6A84C))
            rect(34 + dragWiggle, gy + 5, 6, 1, Color(0xFFD6A84C))
            rect(34 + dragWiggle, gy, 1, 6, Color(0xFFD6A84C))
            rect(39 + dragWiggle, gy, 1, 6, Color(0xFFD6A84C))
        }
        "acc_cool_shades" -> {
            val gy = eyeY
            rect(23 + dragWiggle, gy, 7, 4, Color(0xFF1F2226))
            rect(30 + dragWiggle, gy + 1, 4, 1, Color(0xFF1F2226))
            rect(34 + dragWiggle, gy, 7, 4, Color(0xFF1F2226))
            dot(24 + dragWiggle, gy + 1, Color(0xFF88B4DC))
            dot(35 + dragWiggle, gy + 1, Color(0xFF88B4DC))
        }
    }
    when (equippedNeckId) {
        "acc_red_scarf" -> {
            val ny = y0 + 18 - squashDown
            rect(x0 + 1, ny, bodyW - 2, 3, Color(0xFFC94436))
            rect(x0 + 4, ny + 3, 4, 4, Color(0xFFB3382B))
        }
        "acc_gold_bell_neck" -> {
            val ny = y0 + 18 - squashDown
            rect(x0 + 1, ny, bodyW - 2, 2, Color(0xFF8C4A1C))
            rect(30 + dragWiggle, ny + 2, 4, 3, Color(0xFFFFD15C))
            dot(31 + dragWiggle, ny + 4, Color(0xFFB87B1E))
        }
    }
}

/**
 * 方團團（莊方宜 SVG 像素化）：米白圓角方體、暗紅雙鹿角、右上交叉 OK 繃、半睜薄荷綠眼與 ω 嘴，
 * 完整支援基礎動畫與全部 8 種日常活動動畫。
 * FangTuanTuan pixel-art renderer adapted from 莊方宜.svg with full base and activity animation support.
 */
private fun PixelGridScope.drawFangTuanTuan(
    x0: Int,
    y0: Int,
    bodyW: Int,
    squashDown: Int,
    dragWiggle: Int,
    action: PetAction,
    phase: Float,
    activeActivityId: String?,
) {
    val outline = Color(0xFF141212)
    val cream = Color(0xFFF4F1DB)
    val creamHi = Color(0xFFFFFDF0)
    val creamShade = Color(0xFFDBD6BA)
    val horn = Color(0xFF9C3E42)
    val hairpin = Color(0xFFB4B09D)
    val eyeMint = Color(0xFFA9DFCD)
    val footGrey = Color(0xFF606366)

    // 1. 頭頂雙暗紅鹿角（會隨角色微幅晃動）
    val hornBob = if (activeActivityId == "gaming" || activeActivityId == "singing") {
        if (sin(phase * 6.0 * Math.PI) > 0.0) -1 else 0
    } else 0
    val lx = x0 + 2
    val rx = x0 + bodyW - 6
    val hy = y0 - 5 + hornBob
    rect(lx, hy + 2, 4, 3, horn)
    rect(lx - 1, hy, 2, 3, horn)
    rect(lx + 2, hy + 1, 2, 2, horn)
    rect(lx + 1, hy + 5, 3, 1, outline)

    rect(rx, hy + 2, 4, 3, horn)
    rect(rx + 3, hy, 2, 3, horn)
    rect(rx, hy + 1, 2, 2, horn)
    rect(rx, hy + 5, 3, 1, outline)

    // 2. 圓角方體輪廓與米白填色
    val h = 23 - squashDown
    rect(x0 + 2, y0, bodyW - 4, 1, outline)
    rect(x0 + 1, y0 + 1, bodyW - 2, 1, outline)
    rect(x0, y0 + 2, bodyW, h - 2, outline)
    rect(x0 + 2, y0 + 1, bodyW - 4, 1, creamHi)
    rect(x0 + 1, y0 + 2, bodyW - 2, h - 3, cream)
    rect(x0 + 2, y0 + 2, 4, 2, creamHi)
    rect(x0 + bodyW - 3, y0 + 3, 2, h - 5, creamShade)

    // 3. 右上角交叉 OK 繃／髮飾
    val bx = x0 + bodyW - 4
    val by = y0 + 1
    dot(bx, by, hairpin)
    dot(bx + 2, by, hairpin)
    dot(bx + 1, by + 1, hairpin)
    dot(bx, by + 2, hairpin)
    dot(bx + 2, by + 2, hairpin)

    // 4. 短斜眉與半睜薄荷綠大眼
    val eyeY = y0 + 8
    rect(25 + dragWiggle, eyeY - 2, 3, 1, outline)
    rect(36 + dragWiggle, eyeY - 2, 3, 1, outline)
    if (action == PetAction.SLEEP || activeActivityId == "slack") {
        rect(24 + dragWiggle, eyeY + 2, 5, 1, outline)
        rect(35 + dragWiggle, eyeY + 2, 5, 1, outline)
    } else {
        // 眼白與薄荷綠虹膜 + 上眼瞼
        rect(24 + dragWiggle, eyeY, 6, 5, Color(0xFFFFFFFF))
        rect(34 + dragWiggle, eyeY, 6, 5, Color(0xFFFFFFFF))
        rect(25 + dragWiggle, eyeY + 1, 4, 4, eyeMint)
        rect(35 + dragWiggle, eyeY + 1, 4, 4, eyeMint)
        rect(24 + dragWiggle, eyeY, 6, 1, outline)
        rect(34 + dragWiggle, eyeY, 6, 1, outline)
    }

    // 5. ω 嘴（唱歌時張口）
    val mouthY = y0 + 15
    if (activeActivityId == "singing" && sin(phase * 6.0 * Math.PI) > -0.2) {
        rect(30 + dragWiggle, mouthY, 4, 3, outline)
        rect(31 + dragWiggle, mouthY + 1, 2, 1, horn)
    } else {
        dot(29 + dragWiggle, mouthY, outline)
        dot(30 + dragWiggle, mouthY + 1, outline)
        rect(31 + dragWiggle, mouthY, 2, 1, outline)
        dot(33 + dragWiggle, mouthY + 1, outline)
        dot(34 + dragWiggle, mouthY, outline)
    }

    // 6. 底部圓形小腳
    val fy = y0 + h - 2
    rect(x0 + 4, fy, 4, 3, outline)
    rect(x0 + 5, fy + 1, 2, 2, footGrey)
    rect(x0 + bodyW - 8, fy, 4, 3, outline)
    rect(x0 + bodyW - 7, fy + 1, 2, 2, footGrey)
}

private fun PixelGridScope.drawMeadowBack() {
    rect(12, 36, 40, 6, Color(0xFF6BA84F))
    rect(10, 40, 44, 4, Color(0xFF568E3E))
}

private fun PixelGridScope.drawMeadowFront() {
    rect(11, 40, 42, 8, Color(0xFF639E48))
    rect(13, 48, 38, 6, Color(0xFF4F8238))
    rect(16, 54, 32, 3, Color(0xFF3E692B))
    dot(18, 43, Color(0xFFFFE066))
    dot(45, 44, Color(0xFFFF9EBB))
    dot(31, 46, Color(0xFFFFFFFF))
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

/**
 * 8 種日常活動專屬像素道具與動態效果（無盡模式維持預設動畫）。
 * Dedicated pixel-art prop animations for each non-endless daily activity.
 */
private fun PixelGridScope.drawActivityOverlay(
    activeActivityId: String,
    phase: Float,
) {
    val step = (phase * 8f).roundToInt()
    val bob = if (step % 2 == 0) 0 else -1
    when (activeActivityId) {
        "study" -> {
            // 展開書本與翻頁閃動
            rect(24, 35, 16, 6, Color(0xFF7A4B2A))
            rect(25, 35, 6, 5, Color(0xFFFFF8EC))
            rect(33, 35, 6, 5, Color(0xFFFFF8EC))
            rect(31, 35, 2, 6, Color(0xFF5A361C))
            if (step % 4 == 0) rect(26, 36, 4, 1, Color(0xFFB08D6A)) else rect(34, 37, 4, 1, Color(0xFFB08D6A))
        }
        "slack" -> {
            // 浮空小魚與摸魚泡泡
            val fx = 44 + (step % 3)
            val fy = 15 + bob
            rect(fx, fy, 4, 2, Color(0xFF78B7E6))
            dot(fx + 4, fy, Color(0xFF78B7E6))
            dot(fx + 4, fy + 1, Color(0xFF78B7E6))
            dot(fx - 2, fy - 2, PixelPalette.steamLight)
        }
        "coding" -> {
            // 筆電螢幕發光與游標閃爍
            rect(25, 33, 14, 8, Color(0xFF2D3136))
            rect(26, 34, 12, 6, Color(0xFF1D2C3A))
            rect(27, 35, 7, 1, Color(0xFF69AE49))
            if (step % 2 == 0) rect(27, 37, 5, 1, Color(0xFF78C2FF))
            rect(24, 41, 16, 2, Color(0xFF525860))
        }
        "gaming" -> {
            // 手把與螢幕亮光
            rect(26, 36 + bob, 12, 5, Color(0xFF2F3338))
            rect(27, 38 + bob, 3, 1, Color(0xFFFFD180))
            dot(35, 37 + bob, Color(0xFFE86A58))
            dot(36, 38 + bob, Color(0xFF69AE49))
        }
        "drawing" -> {
            // 小畫架與移動畫筆
            rect(44, 27, 9, 9, Color(0xFFFFF8EC))
            rect(45, 28, 7, 7, Color(0xFF9ED2F5))
            rect(46 + (step % 3), 30, 3, 2, Color(0xFFE87A4A))
            rect(43, 36, 11, 2, Color(0xFF8C5630))
        }
        "singing" -> {
            // 飄動音符 ♪
            val ny = 12 - (step % 4)
            rect(45, ny, 2, 4, Color(0xFFFFD180))
            rect(46, ny, 3, 1, Color(0xFFFFD180))
            rect(43, ny + 3, 3, 2, Color(0xFFFFD180))
            dot(18, 15 - ((step + 2) % 3), Color(0xFFFFB76B))
        }
        "rolling" -> {
            // 鍋內滾動水花
            val sx = if (step % 2 == 0) 16 else 45
            rect(sx, 33, 3, 2, Color(0xFFFFD180))
            dot(sx + 1, 31, PixelPalette.steamLight)
        }
        "workout" -> {
            // 上下舉起的啞鈴與汗珠
            val dy = 24 + if (sin(phase * 4.0 * Math.PI) > 0.2) -3 else 1
            rect(13, dy, 2, 5, Color(0xFF3B3F45))
            rect(15, dy + 2, 5, 1, Color(0xFF8C96A3))
            rect(49, dy, 2, 5, Color(0xFF3B3F45))
            rect(44, dy + 2, 5, 1, Color(0xFF8C96A3))
            dot(42, 18 + (step % 2), Color(0xFF78C2FF))
        }
    }
}
