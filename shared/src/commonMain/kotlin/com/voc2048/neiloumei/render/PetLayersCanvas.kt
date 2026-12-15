package com.voc2048.neiloumei.render

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.voc2048.neiloumei.core.mod.ModRegistry
import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.model.TemperatureTier
import com.voc2048.neiloumei.render.skins.CharacterRenderContext
import com.voc2048.neiloumei.render.skins.PetSkinRegistry
import com.voc2048.neiloumei.render.skins.PixelGridScope
import kotlin.math.PI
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
    animate: Boolean = true,
    isBirthdayToday: Boolean = false,
) {
    val tier = state.temperatureTier
    val action = state.action
    val fpsCap = state.fpsCap.coerceIn(10, 120)
    var animPhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate, fpsCap, tier != TemperatureTier.CHILLED) {
        if (!animate || tier == TemperatureTier.CHILLED) {
            animPhase = 0f
            return@LaunchedEffect
        }
        val frameDelayMs = (1000L / fpsCap).coerceAtLeast(8L)
        while (isActive) {
            delay(frameDelayMs)
            animPhase = (animPhase + frameDelayMs / 2400f) % 1f
        }
    }
    val effectivePhase = if (!animate || tier == TemperatureTier.CHILLED) 0f else animPhase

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
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val minDim = minOf(size.width, size.height)
        if (minDim <= 0f || minDim.isNaN()) return@Canvas
        // 鎖定為整數實體像素，避免非整除導致相鄰方格錯位或半格偏移
        val px = floor(minDim / GRID_SIZE).coerceAtLeast(1f)
        val ox = ((size.width - GRID_SIZE * px) / 2f).roundToInt().toFloat()
        val oy = ((size.height - GRID_SIZE * px) / 2f).roundToInt().toFloat()
        if (ox.isNaN() || oy.isNaN()) return@Canvas
        val grid = PixelGridScope(this, px, ox, oy)

        when (state.containerId) {
            "meadow_mat" -> grid.drawMeadowBack()
            "bamboo_steamer" -> grid.drawBambooSteamerBack()
            "porcelain_bowl" -> grid.drawPorcelainBowlBack()
            "hot_spring" -> grid.drawHotSpringBack()
            else -> {
                grid.drawPotBack()
                grid.drawBrothAndBubbles(tier = tier, action = action, phase = effectivePhase)
            }
        }

        val activeActivityId = state.activeExpedition?.takeIf { it.isActivity }?.activityId
        if (state.presence == Presence.IN_POT) {
            val customSkin = ModRegistry.findCustomSkin(state.characterId)
            val customBitmap = customSkin?.spriteSheetPath?.let { path -> ModRegistry.spriteImageLoader?.invoke(path) }
            if (customSkin != null && customBitmap != null) {
                val frameCount = customSkin.frameCount.coerceAtLeast(1)
                val fw = customSkin.frameWidth.coerceAtLeast(1).coerceAtMost(customBitmap.width)
                val fh = customSkin.frameHeight.coerceAtLeast(1).coerceAtMost(customBitmap.height)
                val frameIdx = if (frameCount <= 1) 0 else ((effectivePhase * frameCount).toInt() % frameCount)
                val srcX = (frameIdx * fw).coerceIn(0, (customBitmap.width - fw).coerceAtLeast(0))
                val liftPx = (lift.roundToInt() * px).roundToInt()
                val dstSizePx = (GRID_SIZE * px).roundToInt()
                drawImage(
                    image = customBitmap,
                    srcOffset = IntOffset(srcX, 0),
                    srcSize = IntSize(fw, fh),
                    dstOffset = IntOffset(ox.roundToInt(), oy.roundToInt() + liftPx),
                    dstSize = IntSize(dstSizePx, dstSizePx),
                    filterQuality = FilterQuality.None,
                )
            } else {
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
                    isBirthdayToday = isBirthdayToday,
                )
            }
        }

        when (state.containerId) {
            "meadow_mat" -> grid.drawMeadowFront()
            "bamboo_steamer" -> {
                grid.drawBambooSteamerFront()
                grid.drawSteamLayers(tier = tier, action = action, phase = effectivePhase)
            }
            "porcelain_bowl" -> grid.drawPorcelainBowlFront()
            "hot_spring" -> {
                grid.drawHotSpringFront()
                grid.drawSteamLayers(tier = tier, action = action, phase = effectivePhase)
            }
            else -> {
                grid.drawPotFront()
                grid.drawSteamLayers(tier = tier, action = action, phase = effectivePhase)
            }
        }
        if (state.presence == Presence.IN_POT && activeActivityId != null && activeActivityId != "endless") {
            grid.drawActivityOverlay(activeActivityId = activeActivityId, phase = animPhase)
        }
        if (action == PetAction.SLEEP && state.presence == Presence.IN_POT) {
            grid.drawSleepZzz(phase = effectivePhase)
        }
    }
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
    isBirthdayToday: Boolean = false,
) {
    val bob = when {
        activeActivityId == "gaming" -> if (sin(phase * 6.0 * PI) > 0.0) -1 else 0
        activeActivityId == "workout" -> if (sin(phase * 4.0 * PI) > 0.2) -1 else 0
        activeActivityId == "study" -> if (sin(phase * 2.0 * PI) > 0.6) 1 else 0
        tier == TemperatureTier.BOILING && action == PetAction.IDLE && sin(phase * 2.0 * PI) > 0.35 -> -1
        else -> 0
    }
    val rollWiggle = if (activeActivityId == "rolling") (sin(phase * 4.0 * PI) * 3.0).roundToInt() else 0
    val dragWiggle = (if (action == PetAction.DRAG && sin(phase * 8.0 * PI) > 0.0) 1 else 0) + rollWiggle
    val squashDown = (squash * 2f).roundToInt().coerceIn(0, 2)
    val squashOut = (squash * 1f).roundToInt().coerceIn(0, 1)

    val x0 = 21 - squashOut + dragWiggle
    val bodyW = 22 + squashOut * 2
    val y0 = 16 + bob + liftGrid + squashDown

    with(PetSkinRegistry.findById(characterId)) {
        drawCharacter(
            CharacterRenderContext(
                x0 = x0,
                y0 = y0,
                bodyW = bodyW,
                squashDown = squashDown,
                dragWiggle = dragWiggle,
                action = action,
                phase = phase,
                tier = tier,
                cracks = cracks,
                activeActivityId = activeActivityId,
            ),
        )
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
        "acc_beret" -> {
            rect(24 + dragWiggle, y0 - 2, 16, 2, Color(0xFF8C4A1C))
            rect(25 + dragWiggle, y0 - 5, 14, 3, Color(0xFFB36226))
            rect(31 + dragWiggle, y0 - 6, 2, 1, Color(0xFF6B3612))
        }
        "acc_crown" -> {
            rect(26 + dragWiggle, y0 - 2, 12, 2, Color(0xFFE6B43C))
            rect(26 + dragWiggle, y0 - 5, 2, 3, Color(0xFFFFD866))
            rect(31 + dragWiggle, y0 - 6, 2, 4, Color(0xFFFFD866))
            rect(36 + dragWiggle, y0 - 5, 2, 3, Color(0xFFFFD866))
            dot(31 + dragWiggle, y0 - 2, Color(0xFFD64545))
        }
    }
    if (isBirthdayToday) {
        val hatOffsetY = if (equippedHatId != null) y0 - 11 else y0 - 2
        // 像素慶生派對帽與閃亮彩點
        rect(28 + dragWiggle, hatOffsetY, 8, 2, Color(0xFFFFD166))
        rect(29 + dragWiggle, hatOffsetY - 2, 6, 2, Color(0xFFEF476F))
        rect(30 + dragWiggle, hatOffsetY - 4, 4, 2, Color(0xFF06D6A0))
        rect(31 + dragWiggle, hatOffsetY - 6, 2, 2, Color(0xFFFFD166))
        dot(24 + dragWiggle, hatOffsetY - 4, Color(0xFFFFD166))
        dot(39 + dragWiggle, hatOffsetY - 3, Color(0xFFEF476F))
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
        "acc_monocle" -> {
            val gy = eyeY - 1
            rect(34 + dragWiggle, gy, 6, 1, Color(0xFFE6B84C))
            rect(34 + dragWiggle, gy + 5, 6, 1, Color(0xFFE6B84C))
            rect(34 + dragWiggle, gy, 1, 6, Color(0xFFE6B84C))
            rect(39 + dragWiggle, gy, 1, 6, Color(0xFFE6B84C))
            rect(40 + dragWiggle, gy + 4, 1, 5, Color(0xFFE6B84C))
        }
        "acc_star_glasses" -> {
            val gy = eyeY - 1
            rect(24 + dragWiggle, gy, 6, 5, Color(0xFFFFD15C))
            rect(30 + dragWiggle, gy + 2, 4, 1, Color(0xFFFFA834))
            rect(34 + dragWiggle, gy, 6, 5, Color(0xFFFFD15C))
            rect(25 + dragWiggle, gy + 1, 4, 3, Color(0xFF4AD2FF))
            rect(35 + dragWiggle, gy + 1, 4, 3, Color(0xFF4AD2FF))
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
        "acc_bowtie" -> {
            val ny = y0 + 18 - squashDown
            rect(27 + dragWiggle, ny, 3, 3, Color(0xFF5A311A))
            rect(34 + dragWiggle, ny, 3, 3, Color(0xFF5A311A))
            rect(30 + dragWiggle, ny + 1, 4, 2, Color(0xFF8C4A1C))
        }
        "acc_pearl_necklace" -> {
            val ny = y0 + 18 - squashDown
            for (px in (x0 + 2)..(x0 + bodyW - 3) step 2) {
                dot(px, ny + if (px in 28..35) 1 else 0, Color(0xFFFFFBF2))
            }
        }
    }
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

private fun PixelGridScope.drawBambooSteamerBack() {
    rect(12, 34, 40, 6, Color(0xFFB68952))
    rect(14, 35, 36, 4, Color(0xFFF2E2C4))
}

private fun PixelGridScope.drawBambooSteamerFront() {
    rect(11, 39, 42, 2, Color(0xFFE0B87E))
    rect(11, 41, 42, 11, Color(0xFFC7975A))
    rect(13, 44, 38, 2, Color(0xFFA6783F))
    rect(13, 52, 38, 3, Color(0xFF916532))
}

private fun PixelGridScope.drawPorcelainBowlBack() {
    rect(12, 35, 40, 5, Color(0xFFF2F6FA))
    rect(14, 36, 36, 4, Color(0xFFCFE3F2))
}

private fun PixelGridScope.drawPorcelainBowlFront() {
    rect(11, 39, 42, 2, Color(0xFF3B6EA8))
    rect(12, 41, 40, 9, Color(0xFFF7FAFC))
    rect(15, 50, 34, 4, Color(0xFFE4ECF2))
    rect(18, 54, 28, 2, Color(0xFF3B6EA8))
    rect(18, 44, 6, 2, Color(0xFF4E84BE))
    rect(40, 44, 6, 2, Color(0xFF4E84BE))
}

private fun PixelGridScope.drawHotSpringBack() {
    rect(12, 34, 40, 6, Color(0xFF8C5A34))
    rect(14, 36, 36, 4, Color(0xFF88CBE0))
}

private fun PixelGridScope.drawHotSpringFront() {
    rect(11, 39, 42, 2, Color(0xFFB07848))
    rect(11, 41, 42, 12, Color(0xFF946138))
    rect(11, 44, 42, 2, Color(0xFF5A524C))
    rect(11, 50, 42, 2, Color(0xFF5A524C))
    rect(14, 53, 36, 3, Color(0xFF704828))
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
            val dy = 24 + if (sin(phase * 4.0 * PI) > 0.2) -3 else 1
            rect(13, dy, 2, 5, Color(0xFF3B3F45))
            rect(15, dy + 2, 5, 1, Color(0xFF8C96A3))
            rect(49, dy, 2, 5, Color(0xFF3B3F45))
            rect(44, dy + 2, 5, 1, Color(0xFF8C96A3))
            dot(42, 18 + (step % 2), Color(0xFF78C2FF))
        }
    }
}
