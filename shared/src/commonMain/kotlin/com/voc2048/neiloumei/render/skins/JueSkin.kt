package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object JueSkin : SquareDangoSkinBase(
    id = "fang_jue",
    displayName = "訣",
    bodyColor = Color(0xFFF6F1E6),
    bodyHighlight = Color(0xFFFFFFFF),
    bodyShade = Color(0xFFDDD5C6),
    eyeColor = Color(0xFFB5A4DA),
    browColor = Color(0xFFAAD2DC),
    footColor = Color(0xFFC44F4B),
    mouthStyle = DangoMouthStyle.CARET,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 4 + hornBob
        val teal = Color(0xFF83B8C2)
        rect(ctx.x0 + 2, hy, 5, 4, teal)
        rect(ctx.x0 + ctx.bodyW - 7, hy, 5, 4, teal)
        rect(ctx.x0 - 3, ctx.y0 + 2, 3, 5, Color(0xFFFAF6EC))
        rect(ctx.x0 + ctx.bodyW, ctx.y0 + 2, 3, 5, Color(0xFFFAF6EC))
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        // 額頭紅菱印
        val cx = ctx.x0 + ctx.bodyW / 2 - 1
        val fy = ctx.y0 + 2
        dot(cx, fy, Color(0xFFC95A52))
        rect(cx - 1, fy + 1, 3, 1, Color(0xFFC95A52))
        dot(cx, fy + 2, Color(0xFFC95A52))
    }
}
