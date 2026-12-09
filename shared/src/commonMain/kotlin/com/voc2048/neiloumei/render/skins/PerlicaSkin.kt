package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object PerlicaSkin : SquareDangoSkinBase(
    id = "fang_perlica",
    displayName = "佩麗卡",
    bodyColor = Color(0xFFF2F2F2),
    bodyHighlight = Color(0xFFFFFFFF),
    bodyShade = Color(0xFFDADADA),
    eyeColor = Color(0xFF6BAEE8),
    browColor = Color(0xFFB5B8BD),
    footColor = Color(0xFFF2CF22),
    mouthStyle = DangoMouthStyle.TRIANGLE,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 4 + hornBob
        val wing = Color(0xFFF2F2F2)
        rect(ctx.x0 - 3, hy + 1, 4, 4, wing)
        rect(ctx.x0 + ctx.bodyW - 1, hy + 1, 4, 4, wing)
        dot(ctx.x0 + ctx.bodyW, hy + 2, Color(0xFF6D7FA8))
        dot(ctx.x0 + ctx.bodyW + 1, hy + 1, Color(0xFFE27C8B))
    }
}
