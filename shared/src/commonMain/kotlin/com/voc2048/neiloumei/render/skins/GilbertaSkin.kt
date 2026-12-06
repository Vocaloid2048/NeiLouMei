package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object GilbertaSkin : SquareDangoSkinBase(
    id = "fang_gilberta",
    displayName = "偈爾佩塔",
    bodyColor = Color(0xFFB5A492),
    bodyHighlight = Color(0xFFCBBBA9),
    bodyShade = Color(0xFF968573),
    eyeColor = Color(0xFFAE683A),
    browColor = Color(0xFF7D6B59),
    footColor = Color(0xFFB5A492),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.WINK_RIGHT,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 4 + hornBob
        val ear = Color(0xFFB5A492)
        rect(ctx.x0 + 1, hy, 5, 4, ear)
        rect(ctx.x0 + ctx.bodyW - 6, hy, 5, 4, ear)
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        rect(ctx.x0, ctx.y0 + 3, 3, 2, Color(0xFFD85E45))
        rect(ctx.x0 + ctx.bodyW - 3, ctx.y0 + 3, 3, 2, Color(0xFF45474A))
    }
}
