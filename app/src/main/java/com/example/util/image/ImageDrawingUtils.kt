package com.example.util.image

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import java.io.File

object ImageDrawingUtils {
    /**
     * Decodes a local image file safely scaled down so its largest side is near [maxDimensionPx].
     * Prevents OutOfMemoryError on high-megapixel camera photos.
     */
    fun decodeSampledBitmap(path: String, maxDimensionPx: Int): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            val maxSrc = maxOf(srcW, srcH)
            while ((maxSrc / sampleSize) > maxDimensionPx) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
        } catch (_: Throwable) {
            null
        }
    }

    fun truncateText(paint: Paint, text: String, maxWidth: Float): String {
        if (maxWidth <= 0f) return ""
        if (paint.measureText(text) <= maxWidth) return text
        var truncated = text
        while (truncated.isNotEmpty() && paint.measureText("$truncated...") > maxWidth) {
            truncated = truncated.dropLast(1)
        }
        return "$truncated..."
    }

    fun drawChecklistIcon(canvas: Canvas, paint: Paint, left: Float, top: Float, size: Float) {
        val iconBox = RectF(left, top, left + size, top + size)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(40, 255, 255, 255)
        canvas.drawRoundRect(iconBox, size * 0.25f, size * 0.25f, paint)

        paint.color = Color.WHITE
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3.5f
        paint.strokeCap = Paint.Cap.ROUND

        val padding = size * 0.22f
        val innerW = size - (padding * 2f)
        val lineSpacing = innerW / 2.5f

        for (i in 0..2) {
            val y = top + padding + (i * lineSpacing)
            canvas.drawLine(left + padding, y + 2f, left + padding + 6f, y + 8f, paint)
            canvas.drawLine(left + padding + 6f, y + 8f, left + padding + 16f, y - 4f, paint)
            canvas.drawLine(left + padding + 22f, y + 2f, left + size - padding, y + 2f, paint)
        }
        paint.style = Paint.Style.FILL
    }
}
