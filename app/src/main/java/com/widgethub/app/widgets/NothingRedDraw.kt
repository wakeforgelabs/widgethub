package com.widgethub.app.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Nothing Red — the 6 black/white/red widgets from the reference images
 * (dot-matrix digits, red accents, black cards, white faces).
 *
 * Everything here is drawn on a black rounded-rect face on a transparent
 * bitmap, using the existing 5x7 dot-matrix helpers in WidgetUtils
 * (drawDotText / drawDotTextLeft / dotTextWidth / fitPitch) so the
 * preview PNGs and the live widgets use the same glyphs. No functions
 * were added to WidgetUtils — this object calls the existing helpers.
 */
object NothingRedDraw {

    private val WHITE = Color.WHITE
    private val RED = WidgetUtils.nothingRed()
    private val BLACK = WidgetUtils.nothingBlack()

    private fun fillPaint(color: Int): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

    private fun strokePaint(color: Int, width: Float): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            this.strokeWidth = width
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

    private fun textPaint(color: Int, size: Float, bold: Boolean, stroke: Boolean): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            typeface = Typeface.create(
                Typeface.DEFAULT,
                if (bold) Typeface.BOLD else Typeface.NORMAL,
            )
            style = if (stroke) Paint.Style.STROKE else Paint.Style.FILL
            if (stroke) strokeWidth = size * 0.045f
        }

    /** Black rounded-rect face on a transparent bitmap with a crisp Nothing OS hairline rim. */
    private fun face(width: Int, height: Int): Pair<Bitmap, Canvas> {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val corner = min(width, height) * 0.12f
        val rect = RectF(1f, 1f, width - 1f, height - 1f)
        canvas.drawRoundRect(rect, corner, corner, fillPaint(BLACK))
        canvas.drawRoundRect(
            rect, corner, corner,
            strokePaint(Color.argb(48, 255, 255, 255), maxOf(2f, min(width, height) * 0.004f)),
        )
        return bitmap to canvas
    }

    /** Stamp dots along a segment, one dot per [pitch] — used for the
     *  dotted running figure and the dotted sun icon. */
    private fun dotLine(
        canvas: Canvas,
        x1: Float, y1: Float, x2: Float, y2: Float,
        pitch: Float, color: Int,
    ) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = kotlin.math.sqrt(dx * dx + dy * dy)
        val paint = fillPaint(color)
        val r = pitch * 0.32f
        var d = 0f
        while (d <= len) {
            val t = if (len == 0f) 0f else d / len
            canvas.drawCircle(x1 + dx * t, y1 + dy * t, r, paint)
            d += pitch
        }
    }

    /** Dotted circle outline (sun disc / runner head). */
    private fun dotCircle(canvas: Canvas, cx: Float, cy: Float, radius: Float, pitch: Float, color: Int) {
        val paint = fillPaint(color)
        val r = pitch * 0.32f
        val steps = maxOf(8, (2 * Math.PI * radius / pitch).toInt())
        for (i in 0 until steps) {
            val a = 2 * Math.PI * i / steps
            canvas.drawCircle(
                (cx + radius * cos(a)).toFloat(),
                (cy + radius * sin(a)).toFloat(),
                r, paint,
            )
        }
    }

    /** Shrink [paint]'s text size until [text] fits [maxWidth]. */
    private fun fitTextSize(paint: Paint, text: String, maxWidth: Float, startSize: Float): Float {
        var size = startSize
        paint.textSize = size
        while (size > 8f && paint.measureText(text) > maxWidth) {
            size *= 0.92f
            paint.textSize = size
        }
        return size
    }

    private fun daySuffix(day: Int): String = when (day) {
        1, 21, 31 -> "ST"
        2, 22 -> "ND"
        3, 23 -> "RD"
        else -> "TH"
    }

    private fun now(): Calendar = Calendar.getInstance()

    /**
     * 1. Dot Matrix Clock — big white dot-matrix HH:MM with the date
     * underneath in smaller white dots and a red dot divider.
     */
    fun drawRedDotClock(width: Int, height: Int, is24: Boolean = true): Bitmap {
        val (bitmap, canvas) = face(width, height)
        val cal = now()
        val time = WidgetUtils.timeText(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24)
        val date = SimpleDateFormat("EEE, d MMM", Locale.US).format(cal.time).uppercase(Locale.US)
        val cx = width / 2f
        val timePitch = WidgetUtils.fitPitch(time, width * 0.88f, height * 0.115f)
        val timeTop = height * 0.16f
        WidgetUtils.drawDotText(canvas, time, cx, timeTop, timePitch, WHITE)
        // Red dot divider.
        val divY = timeTop + 7f * timePitch + height * 0.055f
        canvas.drawCircle(cx, divY, timePitch * 0.32f, fillPaint(RED))
        val datePitch = WidgetUtils.fitPitch(date, width * 0.72f, height * 0.055f)
        WidgetUtils.drawDotText(
            canvas, date, cx, divY + height * 0.055f, datePitch, WHITE,
        )
        return bitmap
    }

    /**
     * 2. Outline Date Clock — date in thin white outline type, time in
     * solid red, like the "THU 31ST 02:30 AM" reference.
     */
    fun drawRedOutlineDate(width: Int, height: Int, is24: Boolean = true): Bitmap {
        val (bitmap, canvas) = face(width, height)
        val cal = now()
        val dow = SimpleDateFormat("EEE", Locale.US).format(cal.time).uppercase(Locale.US)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val date = "$dow ${day}${daySuffix(day)}"
        // 12-hour (the face's default, like the reference): "02:30 AM".
        // 24-hour: "14:30", no AM/PM.
        val time = if (is24) {
            "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        } else {
            val hour12 = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
            val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
            "%02d:%02d %s".format(hour12, cal.get(Calendar.MINUTE), amPm)
        }
        val cx = width / 2f
        val datePaint = textPaint(WHITE, height * 0.30f, false, true)
        fitTextSize(datePaint, date, width * 0.86f, height * 0.30f)
        val dateY = height * 0.38f
        canvas.drawText(date, cx, dateY, datePaint.apply { textAlign = Paint.Align.CENTER })
        val timePaint = textPaint(RED, height * 0.34f, true, false)
        fitTextSize(timePaint, time, width * 0.86f, height * 0.34f)
        canvas.drawText(time, cx, height * 0.82f, timePaint.apply { textAlign = Paint.Align.CENTER })
        return bitmap
    }

    /**
     * 3. Black Analog Clock — black face, white ticks, white hour/minute
     * hands, red second hand, date in small white dots at the bottom.
     */
    fun drawRedAnalog(sizePx: Int): Bitmap {
        val (bitmap, canvas) = face(sizePx, sizePx)
        val cx = sizePx / 2f
        val cy = sizePx * 0.46f
        val radius = sizePx * 0.37f
        val thin = sizePx * 0.012f
        // Outer circle.
        canvas.drawCircle(cx, cy, radius, strokePaint(WHITE, thin * 1.4f))
        // 12 tick marks.
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble())
            val long = i % 3 == 0
            val r1 = radius - if (long) sizePx * 0.055f else sizePx * 0.035f
            val r2 = radius - sizePx * 0.008f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                strokePaint(WHITE, if (long) thin * 1.6f else thin),
            )
        }
        val cal = now()
        val hour = cal.get(Calendar.HOUR) % 12
        val minute = cal.get(Calendar.MINUTE)
        val second = cal.get(Calendar.SECOND)
        fun hand(angleDeg: Double, length: Float, width: Float, color: Int) {
            val a = Math.toRadians(angleDeg)
            canvas.drawLine(
                cx, cy,
                (cx + length * sin(a)).toFloat(), (cy - length * cos(a)).toFloat(),
                strokePaint(color, width),
            )
        }
        hand((hour + minute / 60.0) * 30.0, radius * 0.52f, thin * 2.2f, WHITE)
        hand((minute + second / 60.0) * 6.0, radius * 0.78f, thin * 1.6f, WHITE)
        hand(second * 6.0, radius * 0.82f, thin * 0.9f, RED)
        canvas.drawCircle(cx, cy, thin * 1.6f, fillPaint(RED))
        // Date in small white dots below the face, clear of the circle.
        val date = SimpleDateFormat("EEE d MMM", Locale.US).format(cal.time).uppercase(Locale.US)
        val datePitch = WidgetUtils.fitPitch(date, sizePx * 0.62f, sizePx * 0.020f)
        WidgetUtils.drawDotText(canvas, date, cx, sizePx * 0.85f, datePitch, WHITE)
        return bitmap
    }

    /**
     * 4. Battery "Still Going Strong" — big white dot-matrix %, a red
     * battery icon filled to the level, and the red tagline in dots.
     */
    fun drawRedBattery(sizePx: Int, percent: Int, charging: Boolean): Bitmap {
        val (bitmap, canvas) = face(sizePx, sizePx)
        val cx = sizePx / 2f
        val pctText = if (percent >= 0) "$percent%" else "—"
        val pctPitch = WidgetUtils.fitPitch(pctText, sizePx * 0.80f, sizePx * 0.052f)
        WidgetUtils.drawDotText(canvas, pctText, cx, sizePx * 0.10f, pctPitch, WHITE)
        // Red battery icon: outline + fill to the level.
        val bw = sizePx * 0.52f
        val bh = sizePx * 0.17f
        val bx = cx - bw / 2f
        val by = sizePx * 0.42f
        val nubW = sizePx * 0.03f
        canvas.drawRoundRect(
            RectF(bx, by, bx + bw, by + bh), sizePx * 0.02f, sizePx * 0.02f,
            strokePaint(RED, sizePx * 0.012f),
        )
        canvas.drawRoundRect(
            RectF(bx + bw, by + bh * 0.30f, bx + bw + nubW, by + bh * 0.70f),
            sizePx * 0.01f, sizePx * 0.01f, fillPaint(RED),
        )
        if (percent > 0) {
            val fillW = (bw - sizePx * 0.03f) * percent / 100f
            canvas.drawRoundRect(
                RectF(bx + sizePx * 0.015f, by + sizePx * 0.015f,
                    bx + sizePx * 0.015f + fillW, by + bh - sizePx * 0.015f),
                sizePx * 0.012f, sizePx * 0.012f, fillPaint(RED),
            )
        }
        val tag = if (charging) "CHARGING" else "STILL GOING STRONG"
        val tagPitch = WidgetUtils.fitPitch(tag, sizePx * 0.84f, sizePx * 0.026f)
        WidgetUtils.drawDotText(canvas, tag, cx, sizePx * 0.72f, tagPitch, RED)
        return bitmap
    }

    /**
     * 5. Steps Dot — dotted running figure, total steps in big white
     * dots, "TOTAL STEPS TODAY" underneath. [available] false means the
     * phone has no step-counter sensor — the widget says so instead of
     * faking a number.
     */
    fun drawRedSteps(sizePx: Int, steps: Int, available: Boolean): Bitmap {
        val (bitmap, canvas) = face(sizePx, sizePx)
        val cx = sizePx / 2f
        if (!available) {
            WidgetUtils.drawDotText(canvas, "NO SENSOR", cx, sizePx * 0.40f, sizePx * 0.030f, WHITE)
            val subPitch = WidgetUtils.fitPitch(
                "THIS PHONE HAS NO STEP SENSOR", sizePx * 0.84f, sizePx * 0.018f,
            )
            WidgetUtils.drawDotText(canvas, "THIS PHONE HAS NO STEP SENSOR", cx, sizePx * 0.58f, subPitch, RED)
            return bitmap
        }
        // Dotted running figure, drawn in the top third of the face.
        val figCx = cx
        val figTop = sizePx * 0.10f
        val figH = sizePx * 0.30f
        val pitch = sizePx * 0.016f
        fun px(fx: Float) = figCx + (fx - 0.5f) * figH * 1.15f
        fun py(fy: Float) = figTop + fy * figH
        dotCircle(canvas, px(0.52f), py(0.10f), figH * 0.09f, pitch, WHITE)
        dotLine(canvas, px(0.50f), py(0.22f), px(0.44f), py(0.52f), pitch, WHITE)
        dotLine(canvas, px(0.48f), py(0.30f), px(0.68f), py(0.38f), pitch, WHITE)
        dotLine(canvas, px(0.48f), py(0.30f), px(0.28f), py(0.42f), pitch, WHITE)
        dotLine(canvas, px(0.44f), py(0.52f), px(0.62f), py(0.66f), pitch, WHITE)
        dotLine(canvas, px(0.62f), py(0.66f), px(0.56f), py(0.88f), pitch, WHITE)
        dotLine(canvas, px(0.44f), py(0.52f), px(0.26f), py(0.68f), pitch, WHITE)
        dotLine(canvas, px(0.26f), py(0.68f), px(0.34f), py(0.90f), pitch, WHITE)
        // Total steps, big white dots.
        val stepsText = "%,d".format(Locale.US, steps)
        val stepsPitch = WidgetUtils.fitPitch(stepsText, sizePx * 0.84f, sizePx * 0.048f)
        WidgetUtils.drawDotText(canvas, stepsText, cx, sizePx * 0.50f, stepsPitch, WHITE)
        val labelPitch = WidgetUtils.fitPitch("TOTAL STEPS TODAY", sizePx * 0.80f, sizePx * 0.022f)
        WidgetUtils.drawDotText(canvas, "TOTAL STEPS TODAY", cx, sizePx * 0.72f, labelPitch, WHITE)
        return bitmap
    }

    /**
     * 6. Weather Dark — black card, red dot-matrix temperature, a dotted
     * sun icon, city + condition in white dots.
     */
    fun drawRedWeather(width: Int, height: Int, tempC: Int, condition: String, city: String): Bitmap {
        val (bitmap, canvas) = face(width, height)
        val temp = "$tempC°"
        val tempPitch = WidgetUtils.fitPitch(temp, width * 0.42f, height * 0.16f)
        WidgetUtils.drawDotTextLeft(canvas, temp, width * 0.07f, height * 0.14f, tempPitch, RED)
        // Dotted sun, top-right.
        val sunCx = width * 0.82f
        val sunCy = height * 0.30f
        val sunR = height * 0.13f
        val dotPitch = height * 0.035f
        dotCircle(canvas, sunCx, sunCy, sunR, dotPitch, WHITE)
        for (k in 0 until 8) {
            val a = Math.toRadians((k * 45).toDouble())
            val r1 = sunR * 1.45f
            val r2 = sunR * 1.95f
            dotLine(
                canvas,
                (sunCx + r1 * sin(a)).toFloat(), (sunCy - r1 * cos(a)).toFloat(),
                (sunCx + r2 * sin(a)).toFloat(), (sunCy - r2 * cos(a)).toFloat(),
                dotPitch, WHITE,
            )
        }
        // City + condition, bottom-left in white dots.
        val cityPitch = WidgetUtils.fitPitch(city.uppercase(Locale.US), width * 0.60f, height * 0.075f)
        WidgetUtils.drawDotTextLeft(canvas, city, width * 0.07f, height * 0.56f, cityPitch, WHITE)
        val condPitch = WidgetUtils.fitPitch(condition.uppercase(Locale.US), width * 0.60f, height * 0.05f)
        WidgetUtils.drawDotTextLeft(canvas, condition, width * 0.07f, height * 0.78f, condPitch, WHITE)
        return bitmap
    }
}
