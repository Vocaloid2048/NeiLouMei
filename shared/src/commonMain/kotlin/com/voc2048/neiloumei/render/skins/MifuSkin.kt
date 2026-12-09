package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object MifuSkin : SquareDangoSkinBase(
    id = "fang_mifu",
    displayName = "弭弗",
    bodyColor = Color(0xFFF3F3DF),
    bodyHighlight = Color(0xFFFFFFFF),
    bodyShade = Color(0xFFD6D6BC),
    eyeColor = Color(0xFF836B9E),
    browColor = Color(0xFF8A8B84),
    footColor = Color(0xFF7D7E7A),
    mouthStyle = DangoMouthStyle.CARET,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 5 + hornBob
        val ear = Color(0xFF605F5E)
        rect(ctx.x0 + 1, hy, 4, 5, ear)
        rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 5, ear)
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        // 側邊竹簡捲軸掛飾
        rect(ctx.x0 - 1, ctx.y0 + 3, 3, 8, Color(0xFFBEC3AC))
        dot(ctx.x0, ctx.y0 + 2, Color(0xFFDF2F67))
        dot(ctx.x0, ctx.y0 + 11, Color(0xFFDF2F67))
    }
}
