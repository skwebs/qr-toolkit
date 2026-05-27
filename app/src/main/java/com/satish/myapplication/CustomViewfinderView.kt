package com.satish.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import com.journeyapps.barcodescanner.ViewfinderView

class CustomViewfinderView(context: Context, attrs: AttributeSet?) : ViewfinderView(context, attrs) {

    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#99000000") // 60% black mask
        style = Paint.Style.FILL
    }

    private val cornerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6750A4") // Purple primary color
        style = Paint.Style.STROKE
        strokeWidth = 12f // Thicker, modern corner brackets
        strokeCap = Paint.Cap.ROUND
    }

    private val laserPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private var laserSpeed = 8f
    private var currentLaserY = 0f
    private var goingDown = true
    private val laserHeight = 24f // Height of the glowing gradient bar

    override fun onDraw(canvas: Canvas) {
        // Update sizing info from CameraPreview/ViewfinderView parent logic
        refreshSizes()
        
        val framingRect = framingRect ?: return
        
        val width = width.toFloat()
        val height = height.toFloat()

        // 1. Draw custom mask (area outside framingRect)
        canvas.drawRect(0f, 0f, width, framingRect.top.toFloat(), maskPaint)
        canvas.drawRect(0f, framingRect.bottom.toFloat(), width, height, maskPaint)
        canvas.drawRect(0f, framingRect.top.toFloat(), framingRect.left.toFloat(), framingRect.bottom.toFloat(), maskPaint)
        canvas.drawRect(framingRect.right.toFloat(), framingRect.top.toFloat(), width, framingRect.bottom.toFloat(), maskPaint)

        // Adjust boundary dimensions for drawing corners to align exactly
        val offset = cornerPaint.strokeWidth / 2f
        val left = framingRect.left.toFloat() + offset
        val top = framingRect.top.toFloat() + offset
        val right = framingRect.right.toFloat() - offset
        val bottom = framingRect.bottom.toFloat() - offset
        val cornerLength = 64f // Length of the brackets

        // 2. Draw modern corner brackets
        // Top-Left corner
        canvas.drawLine(left, top, left + cornerLength, top, cornerPaint)
        canvas.drawLine(left, top, left, top + cornerLength, cornerPaint)

        // Top-Right corner
        canvas.drawLine(right, top, right - cornerLength, top, cornerPaint)
        canvas.drawLine(right, top, right, top + cornerLength, cornerPaint)

        // Bottom-Left corner
        canvas.drawLine(left, bottom, left + cornerLength, bottom, cornerPaint)
        canvas.drawLine(left, bottom, left, bottom - cornerLength, cornerPaint)

        // Bottom-Right corner
        canvas.drawLine(right, bottom, right - cornerLength, bottom, cornerPaint)
        canvas.drawLine(right, bottom, right, bottom - cornerLength, cornerPaint)

        // 3. Draw animating glowing laser line inside the framingRect
        if (currentLaserY < top || currentLaserY > bottom) {
            currentLaserY = top
        }

        val colors = intArrayOf(
            Color.TRANSPARENT,
            Color.parseColor("#336750A4"), // Fade-in glowing edge
            Color.parseColor("#FF6750A4"), // Solid laser line
            Color.parseColor("#336750A4"), // Fade-out glowing edge
            Color.TRANSPARENT
        )
        val positions = floatArrayOf(0.0f, 0.2f, 0.5f, 0.8f, 1.0f)
        
        laserPaint.shader = LinearGradient(
            0f, currentLaserY - laserHeight / 2f,
            0f, currentLaserY + laserHeight / 2f,
            colors,
            positions,
            Shader.TileMode.CLAMP
        )

        // Draw the laser rectangle
        canvas.drawRect(left, currentLaserY - laserHeight / 2f, right, currentLaserY + laserHeight / 2f, laserPaint)

        // Move the laser Y
        if (goingDown) {
            currentLaserY += laserSpeed
            if (currentLaserY >= bottom) {
                currentLaserY = bottom
                goingDown = false
            }
        } else {
            currentLaserY -= laserSpeed
            if (currentLaserY <= top) {
                currentLaserY = top
                goingDown = true
            }
        }

        // Request a redraw on the scanning area (~60 fps)
        postInvalidateDelayed(16L, framingRect.left, framingRect.top, framingRect.right, framingRect.bottom)
    }
}
