package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object SnowshineSkin : SquareDangoSkinBase(
    id = "fang_snowshine",
    displayName = "晝雪",
    bodyColor = Color(0xFFBCC7CE),
    bodyHighlight = Color(0xFFD6E0E6),
    bodyShade = Color(0xFF9AA7B0),
    eyeColor = Color(0xFFACDAF8),
    browColor = Color(0xFF9CA6AD),
    footColor = Color(0xFFFFFFFF),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 4 + hornBob
        rect(ctx.x0 + 1, hy, 4, 4, Color(0xFFE0E4E7))
        rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 4, Color(0xFFE0E4E7))
        rect(ctx.x0 + 2, hy + 1, 2, 2, Color(0xFF9FB4C2))
        rect(ctx.x0 + ctx.bodyW - 4, hy + 1, 2, 2, Color(0xFF9FB4C2))
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        // 漸層藍綠護目鏡
        rect(ctx.x0 + 1, ctx.y0, ctx.bodyW - 2, 3, Color(0xFF0E6C6C))
        rect(ctx.x0 + 1, ctx.y0, 6, 3, Color(0xFF155AA8))
    }
}
