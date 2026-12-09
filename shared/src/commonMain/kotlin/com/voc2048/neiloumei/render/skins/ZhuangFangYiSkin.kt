package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object ZhuangFangYiSkin : SquareDangoSkinBase(
    id = "endchi_lv1",
    displayName = "莊方宜",
    bodyColor = Color(0xFFF4F1DB),
    bodyHighlight = Color(0xFFFFFDF0),
    bodyShade = Color(0xFFDBD6BA),
    eyeColor = Color(0xFFA9DFCD),
    browColor = Color(0xFF141212),
    footColor = Color(0xFF606366),
    mouthStyle = DangoMouthStyle.OMEGA,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val x0 = ctx.x0
        val hy = ctx.y0 - 5 + hornBob
        val horn = Color(0xFF9C3E42)
        val lx = x0 + 2
        val rx = x0 + ctx.bodyW - 6
        rect(lx, hy + 2, 4, 3, horn); rect(lx - 1, hy, 2, 3, horn); rect(lx + 2, hy + 1, 2, 2, horn)
        rect(rx, hy + 2, 4, 3, horn); rect(rx + 3, hy, 2, 3, horn); rect(rx, hy + 1, 2, 2, horn)
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        val bx = ctx.x0 + ctx.bodyW - 4
        val by = ctx.y0 + 1
        val hairpin = Color(0xFFB4B09D)
        dot(bx, by, hairpin); dot(bx + 2, by, hairpin)
        dot(bx + 1, by + 1, hairpin)
        dot(bx, by + 2, hairpin); dot(bx + 2, by + 2, hairpin)
    }
}
