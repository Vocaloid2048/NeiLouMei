package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object SiSkin : SquareDangoSkinBase(
    id = "fang_si",
    displayName = "祀",
    bodyColor = Color(0xFFC9D4BF),
    bodyHighlight = Color(0xFFDFE8D6),
    bodyShade = Color(0xFFAAB89E),
    eyeColor = Color(0xFF7CA0B5),
    browColor = Color(0xFF535D56),
    footColor = Color(0xFF25282A),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.ROUND,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 5 + hornBob
        rect(ctx.x0 + 1, hy, 4, 5, Color(0xFF2A3238))
        rect(ctx.x0 + 2, hy + 1, 2, 3, Color(0xFFE6CE5C))
        rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 5, Color(0xFF2A3238))
        rect(ctx.x0 + ctx.bodyW - 4, hy + 1, 2, 3, Color(0xFFE6CE5C))
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        rect(ctx.x0 + 2, ctx.y0 + 1, ctx.bodyW - 4, 3, Color(0xFF4C504A))
        rect(ctx.x0 + 6, ctx.y0, ctx.bodyW - 12, 4, Color(0xFF9EA296))
    }
}
