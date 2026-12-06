package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object LastRiteSkin : SquareDangoSkinBase(
    id = "fang_lastrite",
    displayName = "別禮",
    bodyColor = Color(0xFF7DD8EB),
    bodyHighlight = Color(0xFFA8ECFA),
    bodyShade = Color(0xFF5BB7CB),
    eyeColor = Color(0xFFB62B2B),
    browColor = Color(0xFFFFFFFF),
    footColor = Color(0xFF1A6CA8),
    mouthStyle = DangoMouthStyle.TONGUE,
    eyeStyle = DangoEyeStyle.ROUND,
    hasBlush = true,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 4 + hornBob
        rect(ctx.x0 + 1, hy, 4, 4, Color(0xFFF6F8FA))
        rect(ctx.x0 + ctx.bodyW - 5, hy, 4, 4, Color(0xFFF6F8FA))
        rect(ctx.x0 - 2, ctx.y0 + 3, 2, 10, Color(0xFFB8C7D2))
        rect(ctx.x0 + ctx.bodyW, ctx.y0 + 3, 2, 10, Color(0xFFB8C7D2))
    }
}
