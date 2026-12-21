package org.fossify.messages.adapters

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/** Rounded chat bubble with an optional tail that sticks out past its bottom corner. */
class BubbleDrawable(
    color: Int,
    private val isSent: Boolean,
    private val hasTail: Boolean,
    private val density: Float
) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        val d = density
        val radius = minOf(18 * d, h / 2)
        canvas.drawRoundRect(0f, 0f, w, h, radius, radius, paint)
        if (!hasTail) return

        // Drawn for the right side, then mirrored for received messages
        val tail = Path().apply {
            moveTo(w, h - 17 * d)
            cubicTo(w, h - 7 * d, w + 2 * d, h - 2 * d, w + 6 * d, h)
            cubicTo(w + 1 * d, h + 1 * d, w - 5 * d, h - 1 * d, w - 9 * d, h - 4 * d)
            close()
        }
        canvas.save()
        if (!isSent) canvas.scale(-1f, 1f, w / 2, 0f)
        canvas.drawPath(tail, paint)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
