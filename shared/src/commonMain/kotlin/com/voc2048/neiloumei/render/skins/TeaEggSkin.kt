package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color
import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.render.PixelPalette
import kotlin.math.PI
import kotlin.math.sin

internal object TeaEggSkin : PetSkin {
    override val id: String = "tea_egg"
    override val displayName: String = "阿茶"

    override fun PixelGridScope.drawCharacter(ctx: CharacterRenderContext) {
        val x0 = ctx.x0
        val y0 = ctx.y0
        val bodyW = ctx.bodyW
        val squashDown = ctx.squashDown
        val dragWiggle = ctx.dragWiggle

        rect(x0 + 3, y0, bodyW - 6, 1, PixelPalette.eggShellHighlight)
        rect(x0 + 2, y0 + 1, bodyW - 4, 1, PixelPalette.eggShellHighlight)
        rect(x0 + 1, y0 + 2, bodyW - 2, 2, PixelPalette.eggShell)
        rect(x0, y0 + 4, bodyW, 21 - squashDown, PixelPalette.eggShell)

        rect(x0 + 2, y0 + 2, 4, 1, PixelPalette.eggShellHighlight)
        rect(x0 + 1, y0 + 3, 2, 4, PixelPalette.eggShellHighlight)
        rect(x0 + bodyW - 2, y0 + 4, 2, 19 - squashDown, PixelPalette.eggShellShade)
        rect(x0 + bodyW - 3, y0 + 2, 2, 2, PixelPalette.eggShellShade)

        rect(x0 + 2, y0 + 3, 3, 1, PixelPalette.eggTeaVein)
        dot(x0 + 5, y0 + 4, PixelPalette.eggTeaVein)
        dot(x0 + 4, y0 + 5, PixelPalette.eggTeaVeinDark)

        rect(x0 + bodyW - 6, y0 + 5, 3, 1, PixelPalette.eggTeaVein)
        rect(x0 + bodyW - 4, y0 + 6, 2, 1, PixelPalette.eggTeaVeinDark)
        dot(x0 + bodyW - 5, y0 + 7, PixelPalette.eggTeaVein)

        rect(x0 + 1, y0 + 16 - squashDown, 2, 1, PixelPalette.eggTeaVein)
        dot(x0 + 3, y0 + 17 - squashDown, PixelPalette.eggTeaVeinDark)

        val eyeY = y0 + 10
        if (ctx.action == PetAction.SLEEP || ctx.activeActivityId == "slack") {
            rect(25 + dragWiggle, eyeY + 2, 4, 1, PixelPalette.eggEye)
            rect(35 + dragWiggle, eyeY + 2, 4, 1, PixelPalette.eggEye)
        } else {
            rect(25 + dragWiggle, eyeY, 4, 4, PixelPalette.eggEye)
            rect(35 + dragWiggle, eyeY, 4, 4, PixelPalette.eggEye)
            dot(25 + dragWiggle, eyeY, PixelPalette.eggEyeHighlight)
            dot(35 + dragWiggle, eyeY, PixelPalette.eggEyeHighlight)
            if (ctx.activeActivityId == "workout") {
                rect(25 + dragWiggle, eyeY - 2, 4, 1, PixelPalette.eggCrack)
                rect(35 + dragWiggle, eyeY - 2, 4, 1, PixelPalette.eggCrack)
            }
        }

        val mouthY = y0 + 15
        if (ctx.activeActivityId == "singing" && sin(ctx.phase * 6.0 * PI) > -0.2) {
            rect(30 + dragWiggle, mouthY, 4, 3, PixelPalette.eggMouth)
            rect(31 + dragWiggle, mouthY + 1, 2, 1, Color(0xFFD9796C))
        } else {
            dot(29 + dragWiggle, mouthY, PixelPalette.eggMouth)
            dot(30 + dragWiggle, mouthY + 1, PixelPalette.eggMouth)
            rect(31 + dragWiggle, mouthY, 2, 1, PixelPalette.eggMouth)
            dot(33 + dragWiggle, mouthY + 1, PixelPalette.eggMouth)
            dot(34 + dragWiggle, mouthY, PixelPalette.eggMouth)
        }
    }
}
