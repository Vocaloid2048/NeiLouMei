package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color
import com.voc2048.neiloumei.core.model.PetAction
import kotlin.math.PI
import kotlin.math.sin

internal enum class DangoMouthStyle { OMEGA, CARET, TRIANGLE, TONGUE }
internal enum class DangoEyeStyle { HALF_LID, ROUND, WINK_RIGHT, STAR, EYEPATCH_RIGHT }

/**
 * 方團團系列角色共用基底類別：提供圓角方體、多種眼型／嘴型／腳部繪製與可覆寫的耳飾插槽。
 * Shared base class for all Square-Dango characters, supporting per-character overrides and full animations.
 */
internal abstract class SquareDangoSkinBase(
    override val id: String,
    override val displayName: String,
    private val bodyColor: Color,
    private val bodyHighlight: Color,
    private val bodyShade: Color,
    private val bodyTopColor: Color = bodyColor,
    private val eyeColor: Color,
    private val browColor: Color,
    private val footColor: Color,
    private val mouthStyle: DangoMouthStyle = DangoMouthStyle.OMEGA,
    private val eyeStyle: DangoEyeStyle = DangoEyeStyle.HALF_LID,
    private val hasBlush: Boolean = false,
) : PetSkin {
    protected val outline = Color(0xFF141212)

    protected open fun PixelGridScope.drawEarsAndTopDecor(ctx: CharacterRenderContext, hornBob: Int) {}
    protected open fun PixelGridScope.drawForegroundProps(ctx: CharacterRenderContext) {}

    override fun PixelGridScope.drawCharacter(ctx: CharacterRenderContext) {
        val x0 = ctx.x0
        val y0 = ctx.y0
        val bodyW = ctx.bodyW
        val h = 23 - ctx.squashDown
        val dragWiggle = ctx.dragWiggle
        val hornBob = if (ctx.activeActivityId == "gaming" || ctx.activeActivityId == "singing") {
            if (sin(ctx.phase * 6.0 * PI) > 0.0) -1 else 0
        } else 0

        drawEarsAndTopDecor(ctx, hornBob)

        // 圓角方體輪廓與色塊填色
        rect(x0 + 2, y0, bodyW - 4, 1, outline)
        rect(x0 + 1, y0 + 1, bodyW - 2, 1, outline)
        rect(x0, y0 + 2, bodyW, h - 2, outline)
        rect(x0 + 2, y0 + 1, bodyW - 4, 1, bodyHighlight)
        rect(x0 + 1, y0 + 2, bodyW - 2, (h - 3) / 2, bodyTopColor)
        rect(x0 + 1, y0 + 2 + (h - 3) / 2, bodyW - 2, h - 3 - (h - 3) / 2, bodyColor)
        rect(x0 + 2, y0 + 2, 4, 2, bodyHighlight)
        rect(x0 + bodyW - 3, y0 + 3, 2, h - 5, bodyShade)

        // 眉毛
        val eyeY = y0 + 8
        rect(25 + dragWiggle, eyeY - 2, 3, 1, browColor)
        rect(36 + dragWiggle, eyeY - 2, 3, 1, browColor)

        // 眼睛
        if (ctx.action == PetAction.SLEEP || ctx.activeActivityId == "slack") {
            rect(24 + dragWiggle, eyeY + 2, 5, 1, outline)
            rect(35 + dragWiggle, eyeY + 2, 5, 1, outline)
        } else {
            // 左眼
            drawSingleEye(24 + dragWiggle, eyeY, isRight = false)
            // 右眼
            when (eyeStyle) {
                DangoEyeStyle.WINK_RIGHT -> {
                    rect(34 + dragWiggle, eyeY + 2, 5, 1, outline)
                    dot(34 + dragWiggle, eyeY + 1, outline)
                    dot(34 + dragWiggle, eyeY + 3, outline)
                }
                DangoEyeStyle.EYEPATCH_RIGHT -> {
                    rect(34 + dragWiggle, eyeY, 6, 5, Color(0xFF33313B))
                    rect(35 + dragWiggle, eyeY + 2, 4, 1, Color(0xFFB7BCC4))
                }
                else -> drawSingleEye(34 + dragWiggle, eyeY, isRight = true)
            }
        }

        if (hasBlush) {
            rect(23 + dragWiggle, eyeY + 6, 3, 1, Color(0xFFF0989D))
            rect(38 + dragWiggle, eyeY + 6, 3, 1, Color(0xFFF0989D))
        }

        // 嘴巴
        val mouthY = y0 + 15
        if (ctx.activeActivityId == "singing" && sin(ctx.phase * 6.0 * PI) > -0.2) {
            rect(30 + dragWiggle, mouthY, 4, 3, outline)
            rect(31 + dragWiggle, mouthY + 1, 2, 1, Color(0xFFD9796C))
        } else {
            when (mouthStyle) {
                DangoMouthStyle.OMEGA -> {
                    dot(29 + dragWiggle, mouthY, outline)
                    dot(30 + dragWiggle, mouthY + 1, outline)
                    rect(31 + dragWiggle, mouthY, 2, 1, outline)
                    dot(33 + dragWiggle, mouthY + 1, outline)
                    dot(34 + dragWiggle, mouthY, outline)
                }
                DangoMouthStyle.CARET -> {
                    dot(30 + dragWiggle, mouthY + 1, outline)
                    rect(31 + dragWiggle, mouthY, 2, 1, outline)
                    dot(33 + dragWiggle, mouthY + 1, outline)
                }
                DangoMouthStyle.TRIANGLE -> {
                    rect(31 + dragWiggle, mouthY, 2, 1, outline)
                    rect(30 + dragWiggle, mouthY + 1, 4, 1, outline)
                    rect(31 + dragWiggle, mouthY + 1, 2, 1, Color(0xFFD64545))
                }
                DangoMouthStyle.TONGUE -> {
                    dot(29 + dragWiggle, mouthY, outline)
                    rect(31 + dragWiggle, mouthY, 2, 1, outline)
                    dot(34 + dragWiggle, mouthY, outline)
                    rect(30 + dragWiggle, mouthY + 1, 4, 3, Color(0xFFF2928B))
                }
            }
        }

        // 底部圓腳
        val fy = y0 + h - 2
        rect(x0 + 4, fy, 4, 3, outline)
        rect(x0 + 5, fy + 1, 2, 2, footColor)
        rect(x0 + bodyW - 8, fy, 4, 3, outline)
        rect(x0 + bodyW - 7, fy + 1, 2, 2, footColor)

        drawForegroundProps(ctx)
    }

    private fun PixelGridScope.drawSingleEye(ex: Int, ey: Int, isRight: Boolean) {
        rect(ex, ey, 6, 5, Color(0xFFFFFFFF))
        rect(ex + 1, ey + 1, 4, 4, eyeColor)
        if (eyeStyle == DangoEyeStyle.HALF_LID) {
            rect(ex, ey, 6, 1, outline)
        } else if (eyeStyle == DangoEyeStyle.STAR) {
            dot(ex + 2, ey + 2, Color(0xFFFFFFFF))
            dot(ex + 3, ey + 2, Color(0xFFFFFFFF))
            dot(ex + 2, ey + 1, Color(0xFFFFFFFF))
            dot(ex + 2, ey + 3, Color(0xFFFFFFFF))
        }
        if (isRight && eyeStyle == DangoEyeStyle.ROUND) {
            dot(ex + 1, ey + 1, Color(0xFFFFFFFF))
        }
    }
}
