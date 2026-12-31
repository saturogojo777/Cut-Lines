package com.cutline.app.ui.logo

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.cutline.app.ui.theme.CutlineColors

/**
 * The Cutline logo, drawn as clean vectors:
 * rounded square + horizontal film frame + centered play triangle
 * sliced by ONE diagonal cut line. Pure black & white. Never an X.
 *
 * Premium Ice is dark-first, so the default rendering is the inverted
 * B&W version (white square, black glyph) that stays visible on dark
 * surfaces. Pass `invert = false` for the original obsidian version.
 *
 * @param cutProgress 0f..1f — how far the diagonal cut has swept.
 * @param invert true = white square / black glyph (for dark surfaces).
 */
@Composable
fun CutlineLogo(
    modifier: Modifier = Modifier,
    cutProgress: Float = 1f,
    invert: Boolean = true
) {
    val base = if (invert) CutlineColors.LogoWhite else CutlineColors.LogoBlack
    val glyph = if (invert) CutlineColors.LogoBlack else CutlineColors.LogoWhite
    val border = if (invert) Color(0xFFCBD5E1) else CutlineColors.DarkBorder
    Canvas(modifier = modifier) {
        val unit = size.minDimension / 108f
        val originX = (size.width - 108f * unit) / 2f
        val originY = (size.height - 108f * unit) / 2f
        withTransform({ translate(originX, originY) }) {
            fun u(v: Float): Float = v * unit

            // Obsidian rounded square + subtle border
            drawRoundRect(
                color = base,
                topLeft = Offset(u(2f), u(2f)),
                size = Size(u(104f), u(104f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(u(22f))
            )
            drawRoundRect(
                color = border,
                topLeft = Offset(u(2f), u(2f)),
                size = Size(u(104f), u(104f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(u(22f)),
                style = Stroke(width = u(1f))
            )

            // Film strip
            drawRoundRect(
                color = glyph,
                topLeft = Offset(u(24f), u(30f)),
                size = Size(u(60f), u(48f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(u(6f))
            )

            // Sprocket holes
            val holeW = u(8f)
            val holeH = u(6f)
            listOf(28f, 40f, 52f, 64f).forEach { x ->
                drawRect(
                    color = base,
                    topLeft = Offset(u(x), u(33f)),
                    size = Size(holeW, holeH)
                )
                drawRect(
                    color = base,
                    topLeft = Offset(u(x), u(69f)),
                    size = Size(holeW, holeH)
                )
            }

            // Picture window
            drawRect(
                color = base,
                topLeft = Offset(u(30f), u(42f)),
                size = Size(u(48f), u(24f))
            )

            // Play triangle
            val triangle = Path().apply {
                moveTo(u(47f), u(46f))
                lineTo(u(47f), u(62f))
                lineTo(u(61f), u(54f))
                close()
            }
            drawPath(triangle, color = glyph)

            // ONE diagonal white cut line (animates 0 → 1)
            val start = Offset(u(12f), u(96f))
            val endFull = Offset(u(96f), u(12f))
            val t = cutProgress.coerceIn(0f, 1f)
            val end = Offset(
                start.x + (endFull.x - start.x) * t,
                start.y + (endFull.y - start.y) * t
            )
            if (t > 0f) {
                drawLine(
                    color = glyph,
                    start = start,
                    end = end,
                    strokeWidth = u(4f),
                    cap = StrokeCap.Round
                )
            }

        }
    }
}

/** Draws nothing extra — kept for future draw-scope helpers. */
private fun DrawScope.unusedRect(): Rect = Rect(0f, 0f, 0f, 0f)
