package com.voc2048.neiloumei.render

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import com.voc2048.neiloumei.core.model.PetState
import com.voc2048.neiloumei.core.model.Presence
import com.voc2048.neiloumei.core.model.TemperatureTier
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

private const val GRID_SIZE = 64f

/**
 * 64x64 分層像素畫布：依序合成鍋後壁、滷水反光氣泡、角色（預留未來擴充 Endchi）、裂紋、鍋沿前緣與雙層蒸氣。
 * 64x64 layered pixel-art canvas: pot back, broth + bubbles, character + cracks, pot front rim, and steam.
 */
@Composable
fun PetLayersCanvas(
    state: PetState,
    modifier: Modifier = Modifier,
) {
    val tier = state.temperatureTier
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

    Canvas(modifier = modifier.fillMaxSize()) {
        // 鎖定為整數實體像素，避免 280dp/64 非整除導致相鄰方格錯位或半格偏移
        val px = floor(minOf(size.width, size.height) / GRID_SIZE).coerceAtLeast(1f)
        val ox = ((size.width - GRID_SIZE * px) / 2f).roundToInt().toFloat()
        val oy = ((size.height - GRID_SIZE * px) / 2f).roundToInt().toFloat()
        val grid = PixelGridScope(this, px, ox, oy)

        grid.drawPotBack()
        grid.drawBrothAndBubbles(tier = tier, phase = effectivePhase)

        if (state.presence == Presence.IN_POT) {
            grid.drawTeaEggCharacter(cracks = state.cracks, phase = effectivePhase, tier = tier)
        }

        grid.drawPotFront()
        grid.drawSteamLayers(tier = tier, phase = effectivePhase)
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

private fun PixelGridScope.drawBrothAndBubbles(tier: TemperatureTier, phase: Float) {
    val broth = PixelPalette.brothFor(tier)
    rect(13, 35, 38, 6, broth.base)

    // 2-6 點液面反光波紋
    val shift = if (tier == TemperatureTier.BOILING) ((phase * 4f).roundToInt() % 2) else 0
    rect(16 + shift, 37, 3, 1, broth.ripple)
    rect(20, 39, 2, 1, broth.ripple)
    rect(43 - shift, 37, 3, 1, broth.ripple)
    rect(47, 38, 2, 1, broth.ripple)

    if (tier == TemperatureTier.BOILING) {
        // 活潑冒泡：左右兩側多顆氣泡輪流上升
        val b1y = 38 - ((phase * 5f).roundToInt() % 4)
        val b2y = 39 - (((phase + 0.35f) * 5f).roundToInt() % 4)
        val b3y = 38 - (((phase + 0.65f) * 5f).roundToInt() % 4)
        rect(16, b1y, 2, 2, broth.bubble)
        dot(19, b2y, broth.bubble)
        rect(45, b2y, 2, 2, broth.bubble)
        dot(48, b3y, broth.bubble)
        dot(43, b1y + 1, broth.ripple)
    } else if (tier == TemperatureTier.COOLING) {
        dot(17, 38, broth.bubble)
        dot(46, 38, broth.bubble)
    }
}

/**
 * 繪製阿茶本體（方圓團子形、無外描邊、Minecraft 方塊大眼、ω 嘴、大理石茶葉細紋與失敗裂紋）。
 * Draws A-Cha tea-egg (rounded-square dango silhouette, lineless shading, blocky eyes, ω mouth, marble veins, cracks).
 */
private fun PixelGridScope.drawTeaEggCharacter(
    cracks: Int,
    phase: Float,
    tier: TemperatureTier,
) {
    // 沸騰時微微上下輕晃 1px，呈現活潑感
    val bob = if (tier == TemperatureTier.BOILING && sin(phase * 2.0 * Math.PI) > 0.35) -1 else 0
    val y0 = 16 + bob

    // 1. 方圓團子輪廓（無深色外描邊，以柔和明暗層次表現立體感）
    rect(24, y0, 16, 1, PixelPalette.eggShellHighlight)
    rect(23, y0 + 1, 18, 1, PixelPalette.eggShellHighlight)
    rect(22, y0 + 2, 20, 2, PixelPalette.eggShell)
    rect(21, y0 + 4, 22, 21, PixelPalette.eggShell)

    // 左上柔和亮面與右側茶色陰影
    rect(23, y0 + 2, 4, 1, PixelPalette.eggShellHighlight)
    rect(22, y0 + 3, 2, 4, PixelPalette.eggShellHighlight)
    rect(41, y0 + 4, 2, 19, PixelPalette.eggShellShade)
    rect(40, y0 + 2, 2, 2, PixelPalette.eggShellShade)

    // 2. 大理石茶葉滲色細紋
    rect(23, y0 + 3, 3, 1, PixelPalette.eggTeaVein)
    dot(26, y0 + 4, PixelPalette.eggTeaVein)
    dot(25, y0 + 5, PixelPalette.eggTeaVeinDark)

    rect(37, y0 + 5, 3, 1, PixelPalette.eggTeaVein)
    rect(39, y0 + 6, 2, 1, PixelPalette.eggTeaVeinDark)
    dot(38, y0 + 7, PixelPalette.eggTeaVein)

    rect(22, y0 + 16, 2, 1, PixelPalette.eggTeaVein)
    dot(24, y0 + 17, PixelPalette.eggTeaVeinDark)
    dot(23, y0 + 18, PixelPalette.eggTeaVein)

    // 3. Minecraft 方塊大眼（4x4 + 1px 白色高光，無腮紅）
    rect(25, y0 + 10, 4, 4, PixelPalette.eggEye)
    rect(35, y0 + 10, 4, 4, PixelPalette.eggEye)
    dot(25, y0 + 10, PixelPalette.eggEyeHighlight)
    dot(35, y0 + 10, PixelPalette.eggEyeHighlight)

    // 4. 微微笑 ω 嘴
    dot(29, y0 + 15, PixelPalette.eggMouth)
    dot(30, y0 + 16, PixelPalette.eggMouth)
    rect(31, y0 + 15, 2, 1, PixelPalette.eggMouth)
    dot(33, y0 + 16, PixelPalette.eggMouth)
    dot(34, y0 + 15, PixelPalette.eggMouth)

    // 5. 失敗永久裂紋（深色粗鋸齒裂縫，0-2 級）
    if (cracks >= 1) {
        rect(28, y0 + 1, 2, 2, PixelPalette.eggCrack)
        rect(29, y0 + 3, 2, 2, PixelPalette.eggCrack)
        rect(28, y0 + 5, 2, 1, PixelPalette.eggCrack)
        rect(30, y0 + 6, 2, 2, PixelPalette.eggCrack)
    }
    if (cracks >= 2) {
        rect(39, y0 + 9, 2, 2, PixelPalette.eggCrack)
        rect(38, y0 + 11, 2, 2, PixelPalette.eggCrack)
        rect(37, y0 + 13, 2, 2, PixelPalette.eggCrack)
        rect(36, y0 + 15, 2, 2, PixelPalette.eggCrack)
    }
}

private fun PixelGridScope.drawPotFront() {
    // 鍋沿前緣（遮住蛋底部形成「坐在鍋裡」）
    rect(12, 39, 40, 1, PixelPalette.potRimHighlight)
    rect(11, 40, 42, 2, PixelPalette.potFrontRim)

    // 圓潤鑄鐵鍋身與立體明暗
    rect(11, 42, 42, 8, PixelPalette.potBody)
    rect(12, 50, 40, 2, PixelPalette.potBody)
    rect(13, 52, 38, 2, PixelPalette.potBody)
    rect(15, 54, 34, 2, PixelPalette.potBodyShadow)
    rect(18, 56, 28, 1, PixelPalette.potBase)

    // 左側高光與右側陰影
    rect(13, 43, 2, 7, PixelPalette.potBodyHighlight)
    rect(14, 50, 2, 2, PixelPalette.potBodyHighlight)
    rect(50, 42, 3, 8, PixelPalette.potBodyShadow)
    rect(49, 50, 3, 2, PixelPalette.potBodyShadow)

    // 鑄鐵雙耳
    rect(7, 40, 4, 1, PixelPalette.potRimHighlight)
    rect(7, 41, 4, 3, PixelPalette.potRimBack)
    rect(8, 44, 3, 1, PixelPalette.potBodyShadow)

    rect(53, 40, 4, 1, PixelPalette.potRimHighlight)
    rect(53, 41, 4, 3, PixelPalette.potRimBack)
    rect(53, 44, 3, 1, PixelPalette.potBodyShadow)
}

private fun PixelGridScope.drawSteamLayers(tier: TemperatureTier, phase: Float) {
    if (tier == TemperatureTier.CHILLED) return

    val step = (phase * 14f).roundToInt()
    val swayLeft = if ((step / 3) % 2 == 0) 0 else 1
    val swayRight = if (((step + 2) / 3) % 2 == 0) 0 else -1

    if (tier == TemperatureTier.BOILING) {
        // 雙層蒸氣：左右各一縷較活躍的像素霧氣往上飄
        val l1y = 33 - (step % 14)
        val l2y = 33 - ((step + 7) % 14)
        val r1y = 33 - ((step + 4) % 14)
        val r2y = 33 - ((step + 11) % 14)

        if (l1y in 12..33) rect(15 + swayLeft, l1y, 2, 2, PixelPalette.steamLight)
        if (l2y in 10..33) rect(17 - swayLeft, l2y, 2, 2, PixelPalette.steamSoft)
        if (r1y in 12..33) rect(46 + swayRight, r1y, 2, 2, PixelPalette.steamLight)
        if (r2y in 10..33) rect(44 - swayRight, r2y, 2, 2, PixelPalette.steamSoft)
    } else {
        // 冷卻中：極微弱單縷淡霧
        val ly = 33 - (step % 10)
        if (ly in 20..33) dot(16 + swayLeft, ly, PixelPalette.steamSoft)
    }
}
