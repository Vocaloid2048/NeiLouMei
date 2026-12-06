package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object YvonneSkin : SquareDangoSkinBase(
    id = "fang_yvonne",
    displayName = "伊馮",
    bodyColor = Color(0xFFF9B6CD),
    bodyHighlight = Color(0xFFFFD3E2),
    bodyShade = Color(0xFFE193AF),
    eyeColor = Color(0xFF87CBEB),
    browColor = Color(0xFFCC789A),
    footColor = Color(0xFF6D8089),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 5 + hornBob
        val hornPink = Color(0xFFE95E6D)
        val earDark = Color(0xFF423B43)
        rect(ctx.x0 + 2, hy, 3, 5, hornPink); rect(ctx.x0 - 1, hy + 3, 3, 2, earDark)
        rect(ctx.x0 + ctx.bodyW - 5, hy, 3, 5, hornPink); rect(ctx.x0 + ctx.bodyW - 2, hy + 3, 3, 2, earDark)
    }
}
