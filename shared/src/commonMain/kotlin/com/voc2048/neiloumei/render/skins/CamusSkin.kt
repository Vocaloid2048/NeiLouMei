package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object CamusSkin : SquareDangoSkinBase(
    id = "fang_camus",
    displayName = "卡繆",
    bodyColor = Color(0xFF476369),
    bodyHighlight = Color(0xFF5C7B82),
    bodyShade = Color(0xFF344B50),
    eyeColor = Color(0xFF4A6064),
    browColor = Color(0xFF141212),
    footColor = Color(0xFF282B2E),
    mouthStyle = DangoMouthStyle.CARET,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 4 + hornBob
        rect(ctx.x0 + 1, hy, 5, 4, Color(0xFF9C0E20))
        rect(ctx.x0 + ctx.bodyW - 6, hy, 5, 4, Color(0xFF141212))
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        rect(ctx.x0 + ctx.bodyW / 2, ctx.y0, ctx.bodyW / 2 + 1, 2, Color(0xFFF6657D))
    }
}
