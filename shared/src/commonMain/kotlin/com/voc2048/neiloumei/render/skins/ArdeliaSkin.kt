package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object ArdeliaSkin : SquareDangoSkinBase(
    id = "fang_ardelia",
    displayName = "艾爾黛拉",
    bodyColor = Color(0xFFD5A9A2),
    bodyHighlight = Color(0xFFE8C4BE),
    bodyShade = Color(0xFFB78881),
    eyeColor = Color(0xFFE0716F),
    browColor = Color(0xFF754242),
    footColor = Color(0xFF6B5959),
    mouthStyle = DangoMouthStyle.TONGUE,
    eyeStyle = DangoEyeStyle.ROUND,
    hasBlush = true,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 3 + hornBob
        val earCream = Color(0xFFFAF1ED)
        rect(ctx.x0 - 2, hy + 2, 4, 5, earCream)
        rect(ctx.x0 + ctx.bodyW - 2, hy + 2, 4, 5, earCream)
        dot(ctx.x0, hy + 4, Color(0xFF7395CE))
        dot(ctx.x0 + 1, hy + 4, Color(0xFFCF4842))
    }
}
