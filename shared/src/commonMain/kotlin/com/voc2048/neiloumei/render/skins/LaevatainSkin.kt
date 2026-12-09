package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object LaevatainSkin : SquareDangoSkinBase(
    id = "fang_laevatain",
    displayName = "萊萬汀",
    bodyColor = Color(0xFFCB4A4D),
    bodyHighlight = Color(0xFFE0696C),
    bodyShade = Color(0xFFA73235),
    eyeColor = Color(0xFFC3A9E0),
    browColor = Color(0xFF70241A),
    footColor = Color(0xFFCB4A4D),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 5 + hornBob
        val horn = Color(0xFF39323D)
        rect(ctx.x0 + 1, hy, 4, 5, horn)
        rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 5, horn)
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        rect(ctx.x0 + ctx.bodyW - 5, ctx.y0, 5, 2, Color(0xFF45434F))
    }
}
