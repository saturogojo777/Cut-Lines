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
 * rounded obsidian square + horizontal film frame + centered play triangle
 * sliced by ONE diagonal white cut line + subtle warm-orange spark. Never an X.
 *
 * @param cutProgress 0f..1f — how far the diagonal cut has swept (splash animates this).
 * @param sparkAlpha  0f..1f — spark visibility (fades in as the cut lands).
 */
@Composable
fun CutlineLogo(
    modifier: Modifier = Modifier,
    cutProgress: Float = 1f,
    sparkAlpha: Float = 1f
) {
    Canvas(modifier = modifier) {
        val unit = size.minDimension / 108f
        val originX = (size.width - 108f * unit) / 2f
        val originY = (size.height - 108f * unit) / 2f
        withTransform({ translate(originX, originY) }) {
            fun u(v: Float): Float = v * unit

            // Obsidian rounded square + subtle border
            drawRoundRect(
                color = CutlineColors.DarkCanvas,
                topLeft = Offset(u(2f), u(2f)),
                size = Size(u(104f), u(104f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(u(22f))
            )
            drawRoundRect(
                color = CutlineColors.DarkBorder,
                topLeft = Offset(u(2f), u(2f)),
                size = Size(u(104f), u(104f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(u(22f)),
                style = Stroke(width = u(1f))
            )

            // Film strip
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(u(24f), u(30f)),
                size = Size(u(60f), u(48f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(u(6f))
            )

            // Sprocket holes
            val holeW = u(8f)
            val holeH = u(6f)
            listOf(28f, 40f, 52f, 64f).forEach { x ->
                drawRect(
                    color = CutlineColors.DarkCanvas,
                    topLeft = Offset(u(x), u(33f)),
                    size = Size(holeW, holeH)
                )
                drawRect(
                    color = CutlineColors.DarkCanvas,
                    topLeft = Offset(u(x), u(69f)),
                    size = Size(holeW, holeH)
                )
            }

            // Picture window
            drawRect(
                color = CutlineColors.DarkCanvas,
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
            drawPath(triangle, color = Color.White)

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
                    color = Color.White,
                    start = start,
                    end = end,
                    strokeWidth = u(4f),
                    cap = StrokeCap.Round
                )
            }

            // Warm-orange spark where the cut crosses the play triangle
            if (sparkAlpha > 0f && t > 0.7f) {
                drawCircle(
                    color = CutlineColors.StatusAmber.copy(alpha = sparkAlpha.coerceIn(0f, 1f)),
                    radius = u(4.5f),
                    center = Offset(u(54f), u(54f))
                )
            }
        }
    }
}

/** Draws nothing extra — kept for future draw-scope helpers. */
private fun DrawScope.unusedRect(): Rect = Rect(0f, 0f, 0f, 0f)
