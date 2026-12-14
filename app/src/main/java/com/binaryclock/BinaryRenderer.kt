package com.binaryclock

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.text.format.DateFormat
import java.util.Calendar

/**
 * What to draw: the digits (H H M M, or H H M M S S) and, in 12-hour mode,
 * whether it is afternoon (pm = null in 24-hour mode).
 */
data class ClockFace(val digits: List<Int>, val pm: Boolean?)

/**
 * Draws the binary clock as an alpha mask; the widget and app tint it with the chosen colour.
 * Each column is one digit of the time; top to bottom the marks are the 8, 4, 2 and 1 bits.
 * Filled = 1, empty = 0. In 12-hour mode a small extra dot at the bottom right is lit after noon.
 */
object BinaryRenderer {
    private const val CELL = 100f
    private const val GROUP_GAP = 60f   // space between the hour, minute and second pairs
    private const val PM_SPACE = 70f
    private const val HEIGHT = (4 * CELL).toInt()

    fun uses24Hour(context: Context, hourMode: HourMode) = when (hourMode) {
        HourMode.SYSTEM -> DateFormat.is24HourFormat(context)
        HourMode.H12 -> false
        HourMode.H24 -> true
    }

    fun faceNow(
        context: Context,
        hourMode: HourMode,
        withSeconds: Boolean = false,
        now: Calendar = Calendar.getInstance(),
    ): ClockFace {
        val use24 = uses24Hour(context, hourMode)
        val h24 = now.get(Calendar.HOUR_OF_DAY)
        val hour = if (use24) h24 else (h24 % 12).let { if (it == 0) 12 else it }
        val minute = now.get(Calendar.MINUTE)
        val digits = mutableListOf(hour / 10, hour % 10, minute / 10, minute % 10)
        if (withSeconds) {
            val second = now.get(Calendar.SECOND)
            digits += listOf(second / 10, second % 10)
        }
        return ClockFace(digits, if (use24) null else h24 >= 12)
    }

    fun render(style: ClockStyle, face: ClockFace): Bitmap {
        val columns = face.digits.size
        val gridWidth = columns * CELL + (columns / 2 - 1) * GROUP_GAP
        val width = gridWidth + if (face.pm != null) PM_SPACE else 0f

        // ALPHA_8 keeps the image small enough to send to the home screen 3 times a minute.
        val bitmap = Bitmap.createBitmap(width.toInt(), HEIGHT, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bitmap)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
        val stroke = Paint(fill).apply { this.style = Paint.Style.STROKE }

        face.digits.forEachIndexed { col, value ->
            val cx = CELL / 2 + col * CELL + (col / 2) * GROUP_GAP
            intArrayOf(8, 4, 2, 1).forEachIndexed { row, bit ->
                val cy = CELL / 2 + row * CELL
                drawMark(canvas, style, cx, cy, value and bit != 0, fill, stroke)
            }
        }

        face.pm?.let { pm ->
            val cx = gridWidth + PM_SPACE / 2
            val cy = CELL / 2 + 3 * CELL
            if (pm) canvas.drawCircle(cx, cy, 16f, fill)
            else canvas.drawCircle(cx, cy, 13.5f, stroke.apply { strokeWidth = 5f })
        }
        return bitmap
    }

    private fun drawMark(c: Canvas, style: ClockStyle, x: Float, y: Float, on: Boolean, fill: Paint, stroke: Paint) {
        when (style) {
            ClockStyle.DOTS ->
                if (on) c.drawCircle(x, y, 38f, fill)
                else c.drawCircle(x, y, 33.5f, stroke.apply { strokeWidth = 9f })

            ClockStyle.PIXELS ->
                if (on) c.drawRect(x - 38f, y - 38f, x + 38f, y + 38f, fill)
                else c.drawRect(x - 33f, y - 33f, x + 33f, y + 33f, stroke.apply { strokeWidth = 10f })

            ClockStyle.BULBS ->
                if (on) {
                    c.drawCircle(x, y, 31f, fill)
                    c.drawCircle(x, y, 43f, stroke.apply { strokeWidth = 6f })
                } else c.drawCircle(x, y, 11f, fill)
        }
    }
}
