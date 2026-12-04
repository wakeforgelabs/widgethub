package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.MainActivity
import com.widgethub.app.WidgetHubPrefs
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared helpers for all 12 widgets.
 *
 * Two rules every widget follows:
 *  1. The widget layout root is transparent — no CardView, no solid background.
 *  2. All drawing is dark-on-transparent (black lines/text) so it reads on any
 *     wallpaper, with the user's accent colour used sparingly for highlights.
 */
object WidgetUtils {

    fun dp(context: Context, dp: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics,
        ).toInt()

    /** PendingIntent that opens the app (used as the default tap action). */
    fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** PendingIntent that opens the app on a given tab ("home" / "music" / "settings"). */
    fun openAppTabPendingIntent(context: Context, tab: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_TAB, tab)
        }
        return PendingIntent.getActivity(
            context, tab.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Broadcast PendingIntent for a widget action (music buttons, refresh…). */
    fun broadcastPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
        target: Class<*>,
    ): PendingIntent {
        val intent = Intent(context, target).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Push the given RemoteViews to every instance of the given provider. */
    fun updateAll(context: Context, providerClass: Class<*>, views: RemoteViews) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
        if (ids.isNotEmpty()) manager.updateAppWidget(ids, views)
    }

    /** Push the given RemoteViews to one widget instance. */
    fun updateOne(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        views: RemoteViews,
    ) {
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
    }

    /** Re-draw every widget (used when accent / text size changes, and when
     *  the app comes back to the foreground). */
    fun refreshAll(context: Context) {
        LineClockWidget.refresh(context)
        DigitalClockWidget.refresh(context)
        DateDayWidget.refresh(context)
        WeatherWidget.refresh(context)
        WindCompassWidget.refresh(context)
        CountdownWidget.refresh(context)
        CalendarWidget.refresh(context)
        BatteryWidget.refresh(context)
        MusicWidget.refresh(context)
        SearchWidget.refresh(context)
        StepsWidget.refresh(context)
        NotesWidget.refresh(context)
    }

    /** Text colour for a widget: dark ink, so it reads on any wallpaper. */
    fun inkColor(): Int = Color.BLACK

    /** Secondary text colour: dark grey. */
    fun inkSecondary(): Int = Color.parseColor("#555555")

    // ------------------------------------------------------------------ bitmaps
    // RemoteViews cannot rotate views or draw a clock face, so the analogue
    // faces (line clock, compass, rings) are drawn onto transparent bitmaps.

    private fun paint(color: Int, strokeWidth: Float, style: Paint.Style): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.strokeWidth = strokeWidth
            this.style = style
            strokeCap = Paint.Cap.ROUND
        }

    /** Thin line-clock face: outer circle, 12 tick marks, hour + minute hands. */
    fun drawLineClock(context: Context, sizePx: Int, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        val thin = sizePx * 0.012f
        val now = Calendar.getInstance()

        // Outer circle.
        canvas.drawCircle(cx, cy, radius, paint(Color.BLACK, thin * 1.4f, Paint.Style.STROKE))

        // 12 tick marks.
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble())
            val long = i % 3 == 0
            val r1 = radius - if (long) sizePx * 0.055f else sizePx * 0.035f
            val r2 = radius - sizePx * 0.008f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                paint(Color.BLACK, if (long) thin * 1.6f else thin, Paint.Style.STROKE),
            )
        }

        val hour = now.get(Calendar.HOUR) % 12
        val minute = now.get(Calendar.MINUTE)
        val second = now.get(Calendar.SECOND)

        fun hand(angleDeg: Double, length: Float, width: Float, color: Int) {
            val a = Math.toRadians(angleDeg)
            canvas.drawLine(
                cx, cy,
                (cx + length * sin(a)).toFloat(), (cy - length * cos(a)).toFloat(),
                paint(color, width, Paint.Style.STROKE),
            )
        }
        // Hour + minute hands (black), second hand (accent).
        hand((hour + minute / 60.0) * 30.0, radius * 0.52f, thin * 2.2f, Color.BLACK)
        hand((minute + second / 60.0) * 6.0, radius * 0.78f, thin * 1.6f, Color.BLACK)
        hand(second * 6.0, radius * 0.82f, thin * 0.9f, accent)

        // Centre dot.
        canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.BLACK, 0f, Paint.Style.FILL))
        return bitmap
    }

    /** Minimal compass: thin circle, N/E/S/W letters, wind needle pointing where
     *  the wind is blowing TO (direction the wind comes from + 180). */
    fun drawCompass(context: Context, sizePx: Int, windFromDeg: Float, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.42f
        val thin = sizePx * 0.012f

        canvas.drawCircle(cx, cy, radius, paint(Color.BLACK, thin * 1.4f, Paint.Style.STROKE))

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = sizePx * 0.085f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val labels = listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0)
        for ((label, deg) in labels) {
            val a = Math.toRadians(deg)
            val r = radius + sizePx * 0.075f
            canvas.drawText(
                label,
                (cx + r * sin(a)).toFloat(),
                (cy - r * cos(a)).toFloat() + textPaint.textSize * 0.35f,
                textPaint,
            )
        }

        // Needle: points in the direction the wind blows towards.
        val toDeg = (windFromDeg + 180f) % 360f
        val a = Math.toRadians(toDeg.toDouble())
        val tipX = (cx + radius * 0.8f * sin(a)).toFloat()
        val tipY = (cy - radius * 0.8f * cos(a)).toFloat()
        val tailX = (cx - radius * 0.35f * sin(a)).toFloat()
        val tailY = (cy + radius * 0.35f * cos(a)).toFloat()
        canvas.drawLine(tipX, tipY, tailX, tailY, paint(accent, thin * 2.0f, Paint.Style.STROKE))
        // Arrowhead.
        val head = sizePx * 0.06f
        val left = Math.toRadians(toDeg - 150.0)
        val right = Math.toRadians(toDeg + 150.0)
        canvas.drawLine(tipX, tipY, (tipX + head * sin(left)).toFloat(), (tipY - head * cos(left)).toFloat(), paint(accent, thin * 2.0f, Paint.Style.STROKE))
        canvas.drawLine(tipX, tipY, (tipX + head * sin(right)).toFloat(), (tipY - head * cos(right)).toFloat(), paint(accent, thin * 2.0f, Paint.Style.STROKE))
        canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.BLACK, 0f, Paint.Style.FILL))
        return bitmap
    }

    /**
     * Thin progress ring on a transparent bitmap.
     * @param fraction 0..1 filled portion (accent arc), the rest is a faint track.
     */
    fun drawRing(context: Context, sizePx: Int, fraction: Float, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = sizePx * 0.045f
        val rect = RectF(stroke, stroke, sizePx - stroke, sizePx - stroke)
        // Track.
        canvas.drawArc(rect, 0f, 360f, false, paint(Color.parseColor("#33000000"), stroke, Paint.Style.STROKE))
        // Progress arc, starting at 12 o'clock.
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            canvas.drawArc(rect, -90f, 360f * clamped, false, paint(accent, stroke, Paint.Style.STROKE))
        }
        return bitmap
    }

    /** Scaled text size for widget TextViews (base sp × user scale). */
    fun scaledSp(context: Context, baseSp: Float): Float =
        baseSp * WidgetHubPrefs.textScale(context)

    /** Whether the launcher supports 1-tap pinning (API 26+). */
    fun canPin(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    /**
     * Try 1-tap pinning; returns true if the pin request was shown.
     * Callers show the manual fallback dialog when this returns false.
     */
    fun requestPin(context: Context, providerClass: Class<*>): Boolean {
        if (!canPin(context)) return false
        val manager = AppWidgetManager.getInstance(context)
        return manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
    }
}
