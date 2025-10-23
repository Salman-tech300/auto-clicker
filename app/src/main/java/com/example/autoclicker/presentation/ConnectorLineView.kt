package com.example.autoclicker.presentation

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

class ConnectorLineView(
    context: Context,
    private val viewA: View,
    private val viewB: View
) : View(context)
{

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY
        strokeWidth = 22f
        strokeCap = Paint.Cap.ROUND
        style = Paint.Style.STROKE
    }

    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GREEN
        style = Paint.Style.FILL
    }

    private val arrowPath = Path()
    private val locA = IntArray(2)
    private val locB = IntArray(2)
    private val selfOffset = IntArray(2)

    init {
        setWillNotDraw(false)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        try {
            // Get positions on screen
            viewA.getLocationOnScreen(locA)
            viewB.getLocationOnScreen(locB)
            getLocationOnScreen(selfOffset)

            // Translate to local coordinates (inside this overlay)
            val aRect = RectF(
                (locA[0] - selfOffset[0]).toFloat(),
                (locA[1] - selfOffset[1]).toFloat(),
                (locA[0] - selfOffset[0] + viewA.width).toFloat(),
                (locA[1] - selfOffset[1] + viewA.height).toFloat()
            )

            val bRect = RectF(
                (locB[0] - selfOffset[0]).toFloat(),
                (locB[1] - selfOffset[1]).toFloat(),
                (locB[0] - selfOffset[0] + viewB.width).toFloat(),
                (locB[1] - selfOffset[1] + viewB.height).toFloat()
            )

            // Find center points
            val ax = aRect.centerX()
            val ay = aRect.centerY()
            val bx = bRect.centerX()
            val by = bRect.centerY()

            // Vector between centers
            val dx = bx - ax
            val dy = by - ay
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < 1f) return

            // Normalized direction
            val nx = dx / dist
            val ny = dy / dist

            // Adjust to edge instead of center (move out by radius)
            val radiusA = max(viewA.width, viewA.height) / 2f
            val radiusB = max(viewB.width, viewB.height) / 2f

            val startX = ax + nx * radiusA
            val startY = ay + ny * radiusA
            val endX = bx - nx * radiusB
            val endY = by - ny * radiusB

            // Draw line
            canvas.drawLine(startX, startY, endX, endY, linePaint)

            // Draw arrow (middle of line)
            val midX = (startX + endX) / 2f
            val midY = (startY + endY) / 2f
            drawArrow(canvas, midX, midY, atan2(dy, dx))

            // Remove postInvalidateOnAnimation() to avoid unnecessary redraws
            // postInvalidateOnAnimation()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun drawArrow(canvas: Canvas, x: Float, y: Float, angle: Float) {
        val length = 45f
        val width = 25f
        arrowPath.reset()
        arrowPath.moveTo(0f, 0f)
        arrowPath.lineTo(-width / 2, -length)
        arrowPath.lineTo(width / 2, -length)
        arrowPath.close()
        canvas.save()
        canvas.translate(x, y)
        // Rotate arrow along line vector
        canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat() + 90f)
        canvas.drawPath(arrowPath, arrowPaint)
        canvas.restore()
    }
}




