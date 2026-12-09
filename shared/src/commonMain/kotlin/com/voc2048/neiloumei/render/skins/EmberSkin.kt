package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

internal object EmberSkin : SquareDangoSkinBase(
    id = "fang_ember",
    displayName = "餘燼",
    bodyColor = Color(0xFFE0736C),
    bodyHighlight = Color(0xFFF3948E),
    bodyShade = Color(0xFFC0534C),
    eyeColor = Color(0xFFF5D867),
    browColor = Color(0xFFAC413A),
    footColor = Color(0xFF2B2E33),
    mouthStyle = DangoMouthStyle.CARET,
    eyeStyle = DangoEyeStyle.HALF_LID,
) {
    override fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {
        val halo = Color(0xFF42454A)
        val cx = ctx.x0 + ctx.bodyW / 2
        val hy = ctx.y0 - 6 + hornBob
        rect(cx - 5, hy, 10, 1, halo)
        rect(cx - 6, hy + 1, 2, 4, halo)
        rect(cx + 4, hy + 1, 2, 4, halo)
        rect(cx - 1, hy - 3, 2, 3, halo)
    }

    override fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {
        rect(ctx.x0, ctx.y0 + 5, 2, 9, Color(0xFF42454A))
    }
}
