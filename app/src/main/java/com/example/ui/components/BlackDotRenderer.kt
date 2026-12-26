package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.CoreStyle
import com.example.game.NeedleShape
import com.example.game.NeedleTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable zero-allocation drawing primitives for BLACK DOT Canvas rendering.
 * Keeps all geometry strictly monochrome and razor sharp across all densities.
 */
class BlackDotPainter {

    private val diamondPath = Path()

    val coreTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val needleTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    fun DrawScope.drawCore(
        center: Offset,
        radius: Float,
        theme: NeedleTheme,
        ink: Color,
        bg: Color,
        centerLabel: String? = null,
        labelSizePx: Float = radius * 0.62f,
    ) {
        when (theme.coreStyle) {
            CoreStyle.SOLID -> {
                drawCircle(color = ink, radius = radius, center = center)
            }
            CoreStyle.HOLLOW_RING -> {
                drawCircle(color = bg, radius = radius, center = center)
                drawCircle(
                    color = ink,
                    radius = radius,
                    center = center,
                    style = Stroke(width = (radius * 0.14f).coerceAtLeast(3f)),
                )
            }
            CoreStyle.DOUBLE_RING -> {
                drawCircle(color = ink, radius = radius, center = center)
                drawCircle(
                    color = bg,
                    radius = radius * 0.78f,
                    center = center,
                    style = Stroke(width = (radius * 0.055f).coerceAtLeast(1.8f)),
                )
            }
        }

        if (!centerLabel.isNullOrEmpty()) {
            coreTextPaint.color = if (theme.coreStyle == CoreStyle.HOLLOW_RING) {
                if (theme.isInverted) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            } else {
                if (theme.isInverted) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
            coreTextPaint.textSize = labelSizePx
            val baseline = center.y - (coreTextPaint.descent() + coreTextPaint.ascent()) * 0.5f
            drawContext.canvas.nativeCanvas.drawText(centerLabel, center.x, baseline, coreTextPaint)
        }
    }

    fun DrawScope.drawNeedle(
        center: Offset,
        angleDeg: Float,
        coreRadius: Float,
        attachRadius: Float,
        headRadius: Float,
        stemWidth: Float,
        theme: NeedleTheme,
        ink: Color,
        bg: Color,
        numberLabel: String? = null,
        isHighlightedCollision: Boolean = false,
        alpha: Float = 1f,
    ) {
        val rad = angleDeg * (PI.toFloat() / 180f)
        val cosA = cos(rad)
        val sinA = sin(rad)

        val startX = center.x + cosA * (coreRadius - 1.5f)
        val startY = center.y + sinA * (coreRadius - 1.5f)
        val tipX = center.x + cosA * attachRadius
        val tipY = center.y + sinA * attachRadius

        val stemDrawColor = ink.copy(alpha = alpha)
        val headStopX = tipX - cosA * headRadius * 0.75f
        val headStopY = tipY - sinA * headRadius * 0.75f

        drawLine(
            color = stemDrawColor,
            start = Offset(startX, startY),
            end = Offset(headStopX, headStopY),
            strokeWidth = if (isHighlightedCollision) stemWidth * 1.45f else stemWidth,
        )

        drawNeedleHead(
            tipCenter = Offset(tipX, tipY),
            headRadius = if (isHighlightedCollision) headRadius * 1.18f else headRadius,
            angleRad = rad,
            shape = theme.needleShape,
            ink = ink.copy(alpha = alpha),
            bg = bg,
            isInverted = theme.isInverted,
            label = numberLabel,
            isHighlightedCollision = isHighlightedCollision,
        )
    }

    fun DrawScope.drawNeedleHead(
        tipCenter: Offset,
        headRadius: Float,
        angleRad: Float,
        shape: NeedleShape,
        ink: Color,
        bg: Color,
        isInverted: Boolean,
        label: String? = null,
        isHighlightedCollision: Boolean = false,
    ) {
        val strokeW = (headRadius * 0.22f).coerceAtLeast(2f)
        when (shape) {
            NeedleShape.SOLID_DOT -> {
                drawCircle(color = ink, radius = headRadius, center = tipCenter)
            }
            NeedleShape.RING -> {
                drawCircle(color = bg, radius = headRadius, center = tipCenter)
                drawCircle(
                    color = ink,
                    radius = headRadius,
                    center = tipCenter,
                    style = Stroke(width = strokeW),
                )
            }
            NeedleShape.DIAMOND -> {
                buildDiamondPath(tipCenter, headRadius * 1.18f, angleRad)
                drawPath(path = diamondPath, color = ink)
            }
            NeedleShape.HOLLOW_DIAMOND -> {
                buildDiamondPath(tipCenter, headRadius * 1.18f, angleRad)
                drawPath(path = diamondPath, color = bg)
                drawPath(path = diamondPath, color = ink, style = Stroke(width = strokeW))
            }
        }

        if (isHighlightedCollision) {
            drawCircle(
                color = ink,
                radius = headRadius * 1.65f,
                center = tipCenter,
                style = Stroke(width = strokeW * 1.1f),
            )
        }

        if (!label.isNullOrEmpty() && headRadius >= 7f) {
            val isHollow = shape == NeedleShape.RING || shape == NeedleShape.HOLLOW_DIAMOND
            needleTextPaint.color = when {
                isHollow && isInverted -> android.graphics.Color.WHITE
                isHollow && !isInverted -> android.graphics.Color.BLACK
                !isHollow && isInverted -> android.graphics.Color.BLACK
                else -> android.graphics.Color.WHITE
            }
            needleTextPaint.textSize = headRadius * (if (label.length >= 2) 0.92f else 1.08f)
            val baseline = tipCenter.y - (needleTextPaint.descent() + needleTextPaint.ascent()) * 0.5f
            drawContext.canvas.nativeCanvas.drawText(label, tipCenter.x, baseline, needleTextPaint)
        }
    }

    private fun buildDiamondPath(center: Offset, radius: Float, angleRad: Float) {
        diamondPath.reset()
        for (i in 0 until 4) {
            val a = angleRad + i * (PI.toFloat() * 0.5f)
            val px = center.x + cos(a) * radius
            val py = center.y + sin(a) * radius
            if (i == 0) diamondPath.moveTo(px, py) else diamondPath.lineTo(px, py)
        }
        diamondPath.close()
    }
}
