package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object TyphonSkin : SquareDangoSkinBase(
    id = "fang_typhon",
    displayName = "提弗洛斯",
    bodyColor = Color(0xFFDFCDE4),
    bodyHighlight = Color(0xFFF3E6F7),
    bodyShade = Color(0xFFC2AED0),
    eyeColor = Color(0xFFF27EA2),
    browColor = Color(0xFFFFFFFF),
    footColor = Color(0xFFFFFFFF),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.ROUND,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 5 + hornBob
        val horn = Color(0xFF2B2D30)
        rect(ctx.x0 - 1, hy, 4, 6, horn)
        rect(ctx.x0 + ctx.bodyW - 3, hy, 4, 6, horn)
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        rect(ctx.x0 + 1, ctx.y0 + 1, 3, 2, Color(0xFFFFFFFF))
        rect(ctx.x0 + ctx.bodyW - 4, ctx.y0 + 1, 3, 2, Color(0xFFFFFFFF))
    }
}
