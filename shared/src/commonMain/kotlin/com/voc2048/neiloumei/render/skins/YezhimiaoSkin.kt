package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object YezhimiaoSkin : SquareDangoSkinBase(
    id = "fang_yezhimiao",
    displayName = "夜芷喵",
    bodyColor = Color(0xFFF3C6C9),
    bodyHighlight = Color(0xFFFFE0E2),
    bodyShade = Color(0xFFDBA7AB),
    eyeColor = Color(0xFFC47D83),
    browColor = Color(0xFFDBA7AB),
    footColor = Color(0xFFF7E0CE),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.ROUND,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 4 + hornBob
        rect(ctx.x0 + 1, hy, 4, 4, Color(0xFFF3C6C9))
        rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 4, Color(0xFFF3C6C9))
        rect(ctx.x0 + 2, hy + 1, 2, 3, Color(0xFFF4F4F4))
        rect(ctx.x0 + ctx.bodyW - 4, hy + 1, 2, 3, Color(0xFFF4F4F4))
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        // 珍珠奶茶杯與吸管
        val cx = 30 + ctx.dragWiggle
        val cy = ctx.y0 + 16 - ctx.squashDown
        dot(cx + 1, cy - 1, Color(0xFFB5BAC0))
        rect(cx, cy, 4, 5, Color(0xFFF9B63E))
        rect(cx, cy, 4, 2, Color(0xFFFFFFFF))
    }
}
