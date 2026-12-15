package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.voc2048.neiloumei.core.model.PetAction
import com.voc2048.neiloumei.core.model.TemperatureTier

internal class PixelGridScope(
    private val scope: DrawScope,
    private val px: Float,
    private val ox: Float,
    private val oy: Float,
) {
    fun rect(gx: Int, gy: Int, gw: Int, gh: Int, color: Color) {
        if (gw <= 0 || gh <= 0 || px <= 0f || px.isNaN() || ox.isNaN() || oy.isNaN()) return
        scope.drawRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(ox + gx * px, oy + gy * px),
            size = androidx.compose.ui.geometry.Size(gw * px, gh * px),
        )
    }

    fun dot(gx: Int, gy: Int, color: Color) = rect(gx, gy, 1, 1, color)
}

internal data class CharacterRenderContext(
    val x0: Int,
    val y0: Int,
    val bodyW: Int,
    val squashDown: Int,
    val dragWiggle: Int,
    val action: PetAction,
    val phase: Float,
    val tier: TemperatureTier,
    val cracks: Int,
    val activeActivityId: String?,
)

internal interface PetSkin {
    val id: String
    val displayName: String
    fun PixelGridScope.drawCharacter(ctx: CharacterRenderContext)
}
