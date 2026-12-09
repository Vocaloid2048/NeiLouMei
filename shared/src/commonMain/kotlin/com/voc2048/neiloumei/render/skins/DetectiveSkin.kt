package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object DetectiveSkin : SquareDangoSkinBase(
    id = "fang_detective",
    displayName = "偵探",
    bodyColor = Color(0xFFC5A8EB),
    bodyHighlight = Color(0xFFDDC9F7),
    bodyShade = Color(0xFFA686CE),
    eyeColor = Color(0xFF4F607D),
    browColor = Color(0xFFB5A0B6),
    footColor = Color(0xFF3E3D43),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.ROUND,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 6 + hornBob
        val hatDark = Color(0xFF56545D)
        val hatBand = Color(0xFFDFDCE3)
        rect(ctx.x0 - 2, hy + 4, ctx.bodyW + 4, 2, hatDark)
        rect(ctx.x0 + 2, hy, ctx.bodyW - 4, 4, Color(0xFF6B6973))
        rect(ctx.x0 + 2, hy + 3, ctx.bodyW - 4, 1, hatBand)
    }
}
