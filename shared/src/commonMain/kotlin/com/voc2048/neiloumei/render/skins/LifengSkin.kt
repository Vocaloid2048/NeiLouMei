package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object LifengSkin : SquareDangoSkinBase(
    id = "fang_lifeng",
    displayName = "黎風",
    bodyColor = Color(0xFFF9C8CE),
    bodyHighlight = Color(0xFFFFDFE3),
    bodyShade = Color(0xFFDDA5AC),
    eyeColor = Color(0xFFE84F4A),
    browColor = Color(0xFFFAF5EA),
    footColor = Color(0xFF395F81),
    mouthStyle = DangoMouthStyle.CARET,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 5 + hornBob
        val horn = Color(0xFF395F81)
        rect(ctx.x0 + 1, hy, 4, 5, horn)
        rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 5, horn)
    }
}
