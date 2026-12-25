package com.cutline.app.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Simple monochrome vector glyphs for the tool grid — no icon-library dependency.
 * 24x24 design space, scaled to the canvas.
 */
@Composable
fun ToolIcon(
    tool: CutlineTool,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified
) {
    Canvas(modifier = modifier) {
        val ink = if (color == Color.Unspecified) androidx.compose.ui.graphics.Color.White else color
        val s = size.minDimension / 24f
        fun u(v: Float): Float = v * s
        val stroke = Stroke(
            width = u(1.8f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (tool) {
            CutlineTool.SPLITTER -> filmSlice(ink, ::u, stroke)
            CutlineTool.TRIMMER -> scissors(ink, ::u, stroke)
            CutlineTool.MERGER -> chain(ink, ::u, stroke)
            CutlineTool.COMPRESSOR -> compressor(ink, ::u, stroke)
            CutlineTool.CROP -> crop(ink, ::u, stroke)
            CutlineTool.ROTATE -> rotate(ink, ::u, stroke)
            CutlineTool.AUDIO -> audioNote(ink, ::u, stroke)
            CutlineTool.SPEED -> gauge(ink, ::u, stroke)
            CutlineTool.GIF -> filmFrame(ink, ::u, stroke)
            CutlineTool.IMAGES -> imageStack(ink, ::u, stroke)
        }
    }
}

/** Splitter: a film frame sliced into two pieces along a zigzag cut. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.filmSlice(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawRoundRect(
        ink, topLeft = Offset(u(4f), u(3.5f)), size = Size(u(16f), u(7f)),
        cornerRadius = CornerRadius(u(2f)), style = stroke
    )
    drawRoundRect(
        ink, topLeft = Offset(u(4f), u(13.5f)), size = Size(u(16f), u(7f)),
        cornerRadius = CornerRadius(u(2f)), style = stroke
    )
    val cut = Path().apply {
        moveTo(u(4f), u(12f))
        lineTo(u(8f), u(10.8f))
        lineTo(u(12f), u(12f))
        lineTo(u(16f), u(10.8f))
        lineTo(u(20f), u(12f))
    }
    drawPath(cut, ink, style = stroke)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.scissors(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawCircle(ink, radius = u(3f), center = Offset(u(7f), u(17f)), style = stroke)
    drawCircle(ink, radius = u(3f), center = Offset(u(17f), u(17f)), style = stroke)
    drawLine(ink, Offset(u(8.5f), u(14.5f)), Offset(u(18f), u(4f)), u(1.8f), StrokeCap.Round)
    drawLine(ink, Offset(u(15.5f), u(14.5f)), Offset(u(6f), u(4f)), u(1.8f), StrokeCap.Round)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.chain(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawRoundRect(
        ink, topLeft = Offset(u(3f), u(9f)), size = Size(u(11f), u(6f)),
        cornerRadius = CornerRadius(u(3f)), style = stroke
    )
    drawRoundRect(
        ink, topLeft = Offset(u(10f), u(9f)), size = Size(u(11f), u(6f)),
        cornerRadius = CornerRadius(u(3f)), style = stroke
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.compressor(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawLine(ink, Offset(u(12f), u(3f)), Offset(u(12f), u(9f)), u(1.8f), StrokeCap.Round)
    val top = Path().apply {
        moveTo(u(8.5f), u(6f)); lineTo(u(12f), u(9.5f)); lineTo(u(15.5f), u(6f))
    }
    drawPath(top, ink, style = stroke)
    drawLine(ink, Offset(u(12f), u(21f)), Offset(u(12f), u(15f)), u(1.8f), StrokeCap.Round)
    val bottom = Path().apply {
        moveTo(u(8.5f), u(18f)); lineTo(u(12f), u(14.5f)); lineTo(u(15.5f), u(18f))
    }
    drawPath(bottom, ink, style = stroke)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.crop(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    val a = Path().apply {
        moveTo(u(7f), u(3f)); lineTo(u(7f), u(17f)); lineTo(u(21f), u(17f))
    }
    val b = Path().apply {
        moveTo(u(3f), u(7f)); lineTo(u(17f), u(7f)); lineTo(u(17f), u(21f))
    }
    drawPath(a, ink, style = stroke)
    drawPath(b, ink, style = stroke)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.rotate(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawArc(
        ink,
        startAngle = -120f,
        sweepAngle = 280f,
        useCenter = false,
        topLeft = Offset(u(4f), u(4f)),
        size = Size(u(16f), u(16f)),
        style = stroke
    )
    val head = Path().apply {
        moveTo(u(14.5f), u(1.5f)); lineTo(u(18.5f), u(5f)); lineTo(u(13.5f), u(7.5f))
    }
    drawPath(head, ink, style = stroke)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.audioNote(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawCircle(ink, radius = u(3f), center = Offset(u(7f), u(17f)), style = stroke)
    drawCircle(ink, radius = u(3f), center = Offset(u(17f), u(14.5f)), style = stroke)
    drawLine(ink, Offset(u(10f), u(17f)), Offset(u(10f), u(5f)), u(1.8f), StrokeCap.Round)
    drawLine(ink, Offset(u(10f), u(5f)), Offset(u(20f), u(2.5f)), u(1.8f), StrokeCap.Round)
    drawLine(ink, Offset(u(20f), u(2.5f)), Offset(u(20f), u(14.5f)), u(1.8f), StrokeCap.Round)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.gauge(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawArc(
        ink,
        startAngle = 150f,
        sweepAngle = 240f,
        useCenter = false,
        topLeft = Offset(u(3f), u(3f)),
        size = Size(u(18f), u(18f)),
        style = stroke
    )
    drawLine(ink, Offset(u(12f), u(12f)), Offset(u(17f), u(7f)), u(1.8f), StrokeCap.Round)
    drawCircle(ink, radius = u(1.2f), center = Offset(u(12f), u(12f)))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.filmFrame(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawRoundRect(
        ink, topLeft = Offset(u(3f), u(6f)), size = Size(u(18f), u(12f)),
        cornerRadius = CornerRadius(u(2f)), style = stroke
    )
    val play = Path().apply {
        moveTo(u(10f), u(9.5f)); lineTo(u(10f), u(14.5f)); lineTo(u(14.5f), u(12f)); close()
    }
    drawPath(play, ink)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.imageStack(
    ink: Color,
    u: (Float) -> Float,
    stroke: Stroke
) {
    drawRoundRect(
        ink, topLeft = Offset(u(3f), u(5f)), size = Size(u(13f), u(10f)),
        cornerRadius = CornerRadius(u(2f)), style = stroke
    )
    drawRoundRect(
        ink, topLeft = Offset(u(8f), u(9f)), size = Size(u(13f), u(10f)),
        cornerRadius = CornerRadius(u(2f)), style = stroke
    )
}
