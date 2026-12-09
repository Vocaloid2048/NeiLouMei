package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object RossiSkin : SquareDangoSkinBase(
    id = "fang_rossi",
    displayName = "洛茜",
    bodyColor = Color(0xFFE4D6C3),
    bodyHighlight = Color(0xFFF5EBDC),
    bodyShade = Color(0xFFC8B8A2),
    eyeColor = Color(0xFFF2D661),
    browColor = Color(0xFF8E7E73),
    footColor = Color(0xFF3E3B3E),
    mouthStyle = DangoMouthStyle.CARET,
    eyeStyle = DangoEyeStyle.ROUND,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 5 + hornBob
        val red = Color(0xFFC35847)
        rect(ctx.x0 + 1, hy, 5, 5, red)
        rect(ctx.x0 + ctx.bodyW - 6, hy, 5, 5, red)
        rect(ctx.x0 + 2, hy + 1, 3, 3, Color(0xFFD6CAB6))
        rect(ctx.x0 + ctx.bodyW - 5, hy + 1, 3, 3, Color(0xFFD6CAB6))
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        rect(ctx.x0 + 1, ctx.y0, ctx.bodyW - 2, 3, Color(0xFFC35847))
        rect(ctx.x0 - 1, ctx.y0 + 2, 4, 2, Color(0xFF6B6D70))
        rect(ctx.x0 + 3, ctx.y0 + 1, 6, 1, Color(0xFF2E79B8))
    }
}
