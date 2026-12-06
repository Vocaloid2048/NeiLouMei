package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object LinoSkin : SquareDangoSkinBase(
    id = "fang_lino",
    displayName = "梨諾",
    bodyColor = Color(0xFFE5E5E5),
    bodyHighlight = Color(0xFFF6F6F6),
    bodyShade = Color(0xFFC9C9C9),
    eyeColor = Color(0xFFDFADE2),
    browColor = Color(0xFFB3C3FF),
    footColor = Color(0xFF7B57AD),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.STAR,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 3 + hornBob
        rect(ctx.x0 + 2, hy, 4, 3, Color(0xFF8B5AE2))
        rect(ctx.x0 + ctx.bodyW - 6, hy, 4, 3, Color(0xFF8B5AE2))
        rect(ctx.x0 - 1, ctx.y0 + 1, 3, 9, Color(0xFF47494C))
        rect(ctx.x0 + ctx.bodyW - 2, ctx.y0 + 1, 3, 9, Color(0xFF47494C))
    }
}
