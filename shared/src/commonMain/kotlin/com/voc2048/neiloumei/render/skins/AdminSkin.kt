package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object AdminSkin : SquareDangoSkinBase(
    id = "fang_admin",
    displayName = "管理員",
    bodyColor = Color(0xFFE7E8EA),
    bodyHighlight = Color(0xFFF7F8FA),
    bodyShade = Color(0xFFA4A8AE),
    bodyTopColor = Color(0xFF8C9096),
    eyeColor = Color(0xFF7CA5B8),
    browColor = Color(0xFF141212),
    footColor = Color(0xFFF3EB38),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.ROUND,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val hy = ctx.y0 - 4 + hornBob
        val ear = Color(0xFF6B707B)
        rect(ctx.x0 + 2, hy, 3, 4, ear)
        rect(ctx.x0 + ctx.bodyW - 5, hy, 3, 4, ear)
    }
}
