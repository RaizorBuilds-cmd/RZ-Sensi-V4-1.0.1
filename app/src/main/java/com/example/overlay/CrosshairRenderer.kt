package com.example.overlay

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle

/**
 * Shared crosshair geometry renderer for both Jetpack Compose previews and the native
 * WindowManager overlay View so preview and in-game reticle match identically.
 */
object CrosshairRenderer {

    fun drawCompose(
        scope: DrawScope,
        config: CrosshairConfig,
        center: Offset,
        density: Float,
    ) = with(scope) {
        val halfSize = (config.sizeDp * density) / 2f
        val strokePx = (config.thicknessDp * density).coerceAtLeast(1.2f)
        val gapPx = config.gapDp * density
        val mainColor = config.colorOption.color.copy(alpha = config.opacity)
        val outlineColor = Color.Black.copy(alpha = (config.opacity * 0.85f).coerceIn(0f, 1f))
        val outlineStroke = strokePx + (2.2f * density)
        val rotation = if (config.rotate45) 45f else 0f

        rotate(degrees = rotation, pivot = center) {
            if (config.showOutline) {
                drawStyleCompose(
                    style = config.style,
                    center = center,
                    halfSize = halfSize,
                    gapPx = gapPx,
                    strokePx = outlineStroke,
                    color = outlineColor,
                    isOutline = true,
                    density = density,
                )
            }
            drawStyleCompose(
                style = config.style,
                center = center,
                halfSize = halfSize,
                gapPx = gapPx,
                strokePx = strokePx,
                color = mainColor,
                isOutline = false,
                density = density,
            )
        }
    }

    private fun DrawScope.drawStyleCompose(
        style: CrosshairStyle,
        center: Offset,
        halfSize: Float,
        gapPx: Float,
        strokePx: Float,
        color: Color,
        isOutline: Boolean,
        density: Float,
    ) {
        val cx = center.x
        val cy = center.y
        val dotRadius = (strokePx * if (isOutline) 0.72f else 0.75f).coerceAtLeast(2.2f * density * 0.5f)
        val armStart = gapPx.coerceAtMost(halfSize * 0.68f)

        when (style) {
            CrosshairStyle.DOT -> {
                drawCircle(
                    color = color,
                    radius = (halfSize * 0.24f).coerceAtLeast(strokePx * 0.9f) + if (isOutline) 1.2f * density else 0f,
                    center = center,
                )
            }

            CrosshairStyle.CLASSIC_PLUS -> {
                drawPlusArmsCompose(cx, cy, armStart, halfSize, strokePx, color)
            }

            CrosshairStyle.CROSS_DOT -> {
                drawPlusArmsCompose(cx, cy, armStart, halfSize, strokePx, color)
                drawCircle(color = color, radius = dotRadius, center = center)
            }

            CrosshairStyle.CIRCLE -> {
                val radius = (halfSize * 0.68f).coerceAtLeast(6f * density)
                drawCircle(
                    color = color,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokePx),
                )
                drawCircle(color = color, radius = dotRadius, center = center)
            }

            CrosshairStyle.CHEVRON -> {
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx - halfSize * 0.72f, cy + halfSize * 0.5f)
                    lineTo(cx, cy - halfSize * 0.1f)
                    lineTo(cx + halfSize * 0.72f, cy + halfSize * 0.5f)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                drawCircle(color = color, radius = dotRadius * 0.85f, center = Offset(cx, cy - halfSize * 0.1f))
            }

            CrosshairStyle.DIAMOND -> {
                val r = (halfSize * 0.64f).coerceAtLeast(8f * density)
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                drawCircle(color = color, radius = dotRadius, center = center)
            }
        }
    }

    private fun DrawScope.drawPlusArmsCompose(
        cx: Float,
        cy: Float,
        armStart: Float,
        halfSize: Float,
        strokePx: Float,
        color: Color,
    ) {
        drawLine(color, Offset(cx - halfSize, cy), Offset(cx - armStart, cy), strokePx, StrokeCap.Round)
        drawLine(color, Offset(cx + armStart, cy), Offset(cx + halfSize, cy), strokePx, StrokeCap.Round)
        drawLine(color, Offset(cx, cy - halfSize), Offset(cx, cy - armStart), strokePx, StrokeCap.Round)
        drawLine(color, Offset(cx, cy + armStart), Offset(cx, cy + halfSize), strokePx, StrokeCap.Round)
    }

    fun drawAndroidCanvas(
        canvas: Canvas,
        config: CrosshairConfig,
        width: Int,
        height: Int,
        density: Float,
    ) {
        val cx = width / 2f
        val cy = height / 2f
        val halfSize = (config.sizeDp * density) / 2f
        val strokePx = (config.thicknessDp * density).coerceAtLeast(1.2f)
        val gapPx = config.gapDp * density
        val alpha = (config.opacity.coerceIn(0f, 1f) * 255).toInt()
        val mainColor = (config.colorOption.argb and 0x00FFFFFF) or (alpha shl 24)
        val outlineAlpha = ((config.opacity * 0.85f).coerceIn(0f, 1f) * 255).toInt()
        val outlineColor = (outlineAlpha shl 24) // black with scaled alpha

        canvas.save()
        if (config.rotate45) {
            canvas.rotate(45f, cx, cy)
        }

        if (config.showOutline) {
            drawStyleAndroid(
                canvas = canvas,
                style = config.style,
                cx = cx,
                cy = cy,
                halfSize = halfSize,
                gapPx = gapPx,
                strokePx = strokePx + (2.2f * density),
                color = outlineColor,
                isOutline = true,
                density = density,
            )
        }
        drawStyleAndroid(
            canvas = canvas,
            style = config.style,
            cx = cx,
            cy = cy,
            halfSize = halfSize,
            gapPx = gapPx,
            strokePx = strokePx,
            color = mainColor,
            isOutline = false,
            density = density,
        )

        canvas.restore()
    }

    private fun drawStyleAndroid(
        canvas: Canvas,
        style: CrosshairStyle,
        cx: Float,
        cy: Float,
        halfSize: Float,
        gapPx: Float,
        strokePx: Float,
        color: Int,
        isOutline: Boolean,
        density: Float,
    ) {
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.STROKE
            this.strokeWidth = strokePx
            this.strokeCap = Paint.Cap.ROUND
            this.strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.FILL
        }

        val dotRadius = (strokePx * if (isOutline) 0.72f else 0.75f).coerceAtLeast(2.2f * density * 0.5f)
        val armStart = gapPx.coerceAtMost(halfSize * 0.68f)

        when (style) {
            CrosshairStyle.DOT -> {
                val r = (halfSize * 0.24f).coerceAtLeast(strokePx * 0.9f) + if (isOutline) 1.2f * density else 0f
                canvas.drawCircle(cx, cy, r, fillPaint)
            }

            CrosshairStyle.CLASSIC_PLUS -> {
                drawPlusArmsAndroid(canvas, cx, cy, armStart, halfSize, strokePaint)
            }

            CrosshairStyle.CROSS_DOT -> {
                drawPlusArmsAndroid(canvas, cx, cy, armStart, halfSize, strokePaint)
                canvas.drawCircle(cx, cy, dotRadius, fillPaint)
            }

            CrosshairStyle.CIRCLE -> {
                val radius = (halfSize * 0.68f).coerceAtLeast(6f * density)
                canvas.drawCircle(cx, cy, radius, strokePaint)
                canvas.drawCircle(cx, cy, dotRadius, fillPaint)
            }

            CrosshairStyle.CHEVRON -> {
                val path = Path().apply {
                    moveTo(cx - halfSize * 0.72f, cy + halfSize * 0.5f)
                    lineTo(cx, cy - halfSize * 0.1f)
                    lineTo(cx + halfSize * 0.72f, cy + halfSize * 0.5f)
                }
                canvas.drawPath(path, strokePaint)
                canvas.drawCircle(cx, cy - halfSize * 0.1f, dotRadius * 0.85f, fillPaint)
            }

            CrosshairStyle.DIAMOND -> {
                val r = (halfSize * 0.64f).coerceAtLeast(8f * density)
                val path = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                canvas.drawPath(path, strokePaint)
                canvas.drawCircle(cx, cy, dotRadius, fillPaint)
            }
        }
    }

    private fun drawPlusArmsAndroid(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        armStart: Float,
        halfSize: Float,
        paint: Paint,
    ) {
        canvas.drawLine(cx - halfSize, cy, cx - armStart, cy, paint)
        canvas.drawLine(cx + armStart, cy, cx + halfSize, cy, paint)
        canvas.drawLine(cx, cy - halfSize, cx, cy - armStart, paint)
        canvas.drawLine(cx, cy + armStart, cx, cy + halfSize, paint)
    }
}
