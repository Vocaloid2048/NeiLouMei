package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object ChenQianyuSkin : SquareDangoSkinBase(
    id = "fang_chenqianyu",
    displayName = "陳千語",
    bodyColor = Color(0xFF697F8C),
    bodyHighlight = Color(0xFF839BA9),
    bodyShade = Color(0xFF516571),
    eyeColor = Color(0xFF8F6B60),
    browColor = Color(0xFFE52267),
    footColor = Color(0xFF282B2E),
    mouthStyle = DangoMouthStyle.TONGUE,
    eyeStyle = DangoEyeStyle.ROUND,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 5 + hornBob
        rect(ctx.x0 + 1, hy, 4, 5, Color(0xFF2D363B))
        rect(ctx.x0 + 1, hy + 2, 4, 2, Color(0xFF0A4D86))
        rect(ctx.x0 + 1, hy + 4, 4, 1, Color(0xFF9E3056))
        rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 5, Color(0xFF2D363B))
        rect(ctx.x0 + ctx.bodyW - 5, hy + 2, 4, 2, Color(0xFF0A4D86))
        rect(ctx.x0 + ctx.bodyW - 5, hy + 4, 4, 1, Color(0xFF9E3056))
    }
}
