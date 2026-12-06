package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object TangtangSkin : SquareDangoSkinBase(
    id = "fang_tangtang",
    displayName = "湯湯",
    bodyColor = Color(0xFF72747E),
    bodyHighlight = Color(0xFF8E909B),
    bodyShade = Color(0xFF565862),
    eyeColor = Color(0xFF7D90F2),
    browColor = Color(0xFFD5D5D5),
    footColor = Color(0xFFD7D7D7),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.EYEPATCH_RIGHT,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 3 + hornBob
        rect(ctx.x0 + 2, hy, 4, 3, Color(0xFF72747E))
        rect(ctx.x0 + ctx.bodyW - 6, hy, 4, 3, Color(0xFF72747E))
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        rect(ctx.x0, ctx.y0 + 2, 2, 6, Color(0xFFE63973))
    }
}
