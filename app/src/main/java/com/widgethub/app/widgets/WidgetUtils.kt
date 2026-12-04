package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ContentUris
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import android.os.Build
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.MainActivity
import com.widgethub.app.WidgetHubPrefs
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared helpers for all 51 widgets.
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

    /** Same, with extras on the intent (e.g. a calculator key or list index). */
    fun broadcastPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
        target: Class<*>,
        extras: Intent.() -> Unit,
    ): PendingIntent {
        val intent = Intent(context, target).apply {
            this.action = action
            extras()
        }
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
        PixelSignatureWidget.refresh(context)
        PixelOutlineWidget.refresh(context)
        AnalogWhiteWidget.refresh(context)
        AnalogDarkWidget.refresh(context)
        AnalogScallopedDarkWidget.refresh(context)
        AnalogScallopedMintWidget.refresh(context)
        DigitalDateWidget.refresh(context)
        AnalogDateWidget.refresh(context)
        NothingDotClockWidget.refresh(context)
        NothingCpuWidget.refresh(context)
        NothingWorldClockWidget.refresh(context)
        NothingSunriseWidget.refresh(context)
        NothingPomodoroWidget.refresh(context)
        NothingMusicWidget.refresh(context)
        NothingClipboardWidget.refresh(context)
        NothingCountdownWidget.refresh(context)
        NothingFidgetWidget.refresh(context)
        WeatherWidget.refresh(context)
        WindCompassWidget.refresh(context)
        CountdownWidget.refresh(context)
        CalendarWidget.refresh(context)
        BatteryWidget.refresh(context)
        MusicWidget.refresh(context)
        SearchWidget.refresh(context)
        StepsWidget.refresh(context)
        NotesWidget.refresh(context)
        SpotifyMusicWidget.refresh(context)
        YtMusicWidget.refresh(context)
        MinimalMusicWidget.refresh(context)
        BannerMusicWidget.refresh(context)
        VinylMusicWidget.refresh(context)
        QuickNoteWidget.refresh(context)
        ChecklistWidget.refresh(context)
        CalculatorWidget.refresh(context)
        TorchWidget.refresh(context)
        WifiToggleWidget.refresh(context)
        BluetoothToggleWidget.refresh(context)
        StopwatchWidget.refresh(context)
        TimerWidget.refresh(context)
        SoundModeWidget.refresh(context)
        BrightnessWidget.refresh(context)
        ShortcutsWidget.refresh(context)
        ToolsClipboardWidget.refresh(context)
        TodayAlarmWidget.refresh(context)
        StorageWidget.refresh(context)
        MoonPhaseWidget.refresh(context)
        PhotoFrameWidget.refresh(context)
        DailyQuoteWidget.refresh(context)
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

    /**
 * Shared analogue-hand drawing: hour + minute hands (thick) and an optional
 * thin second hand, from the current time. Used by every analogue face so
 * all clocks show the same time the same way.
 */
private fun analogHands(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    hourColor: Int,
    minuteColor: Int,
    secondColor: Int?,
    hourWidth: Float,
    minuteWidth: Float,
    secondWidth: Float,
) {
    val now = Calendar.getInstance()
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
    hand((hour + minute / 60.0) * 30.0, radius * 0.52f, hourWidth, hourColor)
    hand((minute + second / 60.0) * 6.0, radius * 0.78f, minuteWidth, minuteColor)
    if (secondColor != null) {
        hand(second * 6.0, radius * 0.82f, secondWidth, secondColor)
    }
}

/** Bold number paint for clock faces (12 / 3 / 6 / 9). */
private fun numberPaint(color: Int, textSize: Float): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

/** Draw "12", "3", "6", "9" around a face at the given radius. */
private fun faceNumbers(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    textSize: Float,
    color: Int,
) {
    val textPaint = numberPaint(color, textSize)
    val positions = listOf("12" to 0.0, "3" to 90.0, "6" to 180.0, "9" to 270.0)
    for ((label, deg) in positions) {
        val a = Math.toRadians(deg)
        canvas.drawText(
            label,
            (cx + radius * sin(a)).toFloat(),
            (cy - radius * cos(a)).toFloat() + textSize * 0.35f,
            textPaint,
        )
    }
}

/**
 * Wavy (scalloped) circle path: radius oscillates with [bumps] lobes.
 * Used by the two scalloped analogue clocks (Jeetu's reference images 4 & 5).
 */
private fun scallopedPath(
    cx: Float,
    cy: Float,
    radius: Float,
    bumps: Int,
    depth: Float,
): android.graphics.Path {
    val path = android.graphics.Path()
    val steps = 360
    for (i in 0..steps) {
        val angle = Math.toRadians(i.toDouble())
        val wobble = 0.5 + 0.5 * cos(bumps * angle)
        val r = radius - depth * wobble.toFloat()
        val x = (cx + r * sin(angle)).toFloat()
        val y = (cy - r * cos(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Pixel-style analogue: solid white face, accent-coloured 12/3/6/9,
 * black hands, accent second hand. Follows the user's accent colour.
 */
fun drawAnalogWhite(context: Context, sizePx: Int, accent: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    canvas.drawCircle(cx, cy, radius, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, radius, paint(Color.parseColor("#22000000"), thin, Paint.Style.STROKE))
    faceNumbers(canvas, cx, cy, radius * 0.72f, sizePx * 0.13f, accent)
    analogHands(canvas, cx, cy, radius, Color.BLACK, Color.BLACK, accent, thin * 2.4f, thin * 1.8f, thin)
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.BLACK, 0f, Paint.Style.FILL))
    return bitmap
}

/** Dark round analogue: dark green-black face, light numbers and hands,
 *  mint second hand (Jeetu's reference image 3). */
fun drawAnalogDark(context: Context, sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val face = Color.parseColor("#1F2A24")
    val light = Color.parseColor("#C9D6CC")
    val mint = Color.parseColor("#8FE3B0")
    canvas.drawCircle(cx, cy, radius, paint(face, 0f, Paint.Style.FILL))
    faceNumbers(canvas, cx, cy, radius * 0.70f, sizePx * 0.16f, light)
    analogHands(canvas, cx, cy, radius, light, light, mint, thin * 2.6f, thin * 2.0f, thin * 1.1f)
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(mint, 0f, Paint.Style.FILL))
    return bitmap
}

/** Scalloped-edge dark analogue: dark face, grey-lavender scalloped rim,
 *  lavender hands, pink dot at 9 o'clock (Jeetu's reference image 4). */
fun drawAnalogScallopedDark(context: Context, sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val rim = Color.parseColor("#6E6E7E")
    val lavender = Color.parseColor("#DCDCF2")
    val hourGrey = Color.parseColor("#9A9AB0")
    val pink = Color.parseColor("#F2A0B5")
    val path = scallopedPath(cx, cy, radius, 12, sizePx * 0.035f)
    canvas.drawPath(path, paint(Color.parseColor("#2A2A32"), 0f, Paint.Style.FILL))
    canvas.drawPath(path, paint(rim, thin * 1.6f, Paint.Style.STROKE))
    analogHands(canvas, cx, cy, radius * 0.92f, hourGrey, lavender, null, thin * 2.6f, thin * 2.2f, thin)
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(lavender, 0f, Paint.Style.FILL))
    // Pink dot at 9 o'clock.
    canvas.drawCircle(cx - radius * 0.72f, cy, sizePx * 0.035f, paint(pink, 0f, Paint.Style.FILL))
    return bitmap
}

/** Scalloped mint-outline analogue: mint scalloped rim, pale mint fill,
 *  white hands with a mint edge, small ring dot at 6 o'clock
 *  (Jeetu's reference image 5). */
fun drawAnalogScallopedMint(context: Context, sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val mint = Color.parseColor("#6FAF7E")
    val paleMint = Color.parseColor("#D9EDDC")
    val path = scallopedPath(cx, cy, radius, 12, sizePx * 0.035f)
    canvas.drawPath(path, paint(paleMint, 0f, Paint.Style.FILL))
    canvas.drawPath(path, paint(mint, thin * 2.2f, Paint.Style.STROKE))
    // White hands with a mint edge: draw the mint line slightly wider first.
    val now = Calendar.getInstance()
    val hour = now.get(Calendar.HOUR) % 12
    val minute = now.get(Calendar.MINUTE)
    fun hand(angleDeg: Double, length: Float, width: Float) {
        val a = Math.toRadians(angleDeg)
        val x2 = (cx + length * sin(a)).toFloat()
        val y2 = (cy - length * cos(a)).toFloat()
        canvas.drawLine(cx, cy, x2, y2, paint(mint, width + thin * 1.2f, Paint.Style.STROKE))
        canvas.drawLine(cx, cy, x2, y2, paint(Color.WHITE, width, Paint.Style.STROKE))
    }
    hand((hour + minute / 60.0) * 30.0, radius * 0.45f, thin * 2.2f)
    hand(minute * 6.0, radius * 0.62f, thin * 1.8f)
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(mint, thin * 0.8f, Paint.Style.STROKE))
    // Small ring dot at 6 o'clock.
    canvas.drawCircle(cx, cy + radius * 0.72f, sizePx * 0.03f, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy + radius * 0.72f, sizePx * 0.03f, paint(mint, thin * 0.9f, Paint.Style.STROKE))
    return bitmap
}

/**
 * Pixel Signature outline digital: huge stacked HH over MM drawn as
 * outlines only (stroke, no fill) in the accent colour — "or go Bolder!"
 * (Jeetu's reference image 8). RemoteViews TextViews cannot stroke text,
 * so this is drawn on a transparent bitmap.
 */
fun drawPixelOutlineDigital(context: Context, sizePx: Int, accent: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val now = Calendar.getInstance()
    val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
    val minute = "%02d".format(now.get(Calendar.MINUTE))
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        textSize = sizePx * 0.40f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        style = Paint.Style.STROKE
        strokeWidth = sizePx * 0.022f
        strokeJoin = Paint.Join.ROUND
    }
    val hourY = sizePx * 0.44f
    val minuteY = sizePx * 0.86f
    canvas.drawText(hour, sizePx / 2f, hourY, textPaint)
    canvas.drawText(minute, sizePx / 2f, minuteY, textPaint)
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

    // ------------------------------------------------------- Nothing style
    // Nothing-style widgets: black faces, white dot-matrix text, red accent.
    // The dot font is drawn by hand on a 5×7 dot grid (NOT a copied font) —
    // every Nothing widget writes through drawDotText so the whole section
    // shares one look. Faces are black, but the widget root stays
    // transparent: there is no background block behind the face itself.

    /**
     * 5×7 dot-matrix glyphs. Each row is a 5-bit string ('1' = dot on).
     * Only the characters the Nothing widgets actually use are defined;
     * unknown characters render as a blank (same as a space).
     */
    private val DOT_FONT: Map<Char, Array<String>> = mapOf(
        '0' to arrayOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to arrayOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to arrayOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
        '3' to arrayOf("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
        '4' to arrayOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to arrayOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to arrayOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
        '7' to arrayOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to arrayOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to arrayOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
        ':' to arrayOf("00000", "00100", "00000", "00000", "00000", "00100", "00000"),
        '%' to arrayOf("11001", "11010", "00010", "00100", "01000", "01011", "10011"),
        '.' to arrayOf("00000", "00000", "00000", "00000", "00000", "01100", "01100"),
        '-' to arrayOf("00000", "00000", "00000", "01110", "00000", "00000", "00000"),
        '/' to arrayOf("00001", "00010", "00010", "00100", "01000", "01000", "10000"),
        '+' to arrayOf("00000", "00100", "00100", "01110", "00100", "00100", "00000"),
        '°' to arrayOf("01100", "10010", "10010", "01100", "00000", "00000", "00000"),
        'A' to arrayOf("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
        'B' to arrayOf("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
        'C' to arrayOf("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
        'D' to arrayOf("11100", "10010", "10001", "10001", "10001", "10010", "11100"),
        'E' to arrayOf("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
        'F' to arrayOf("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
        'G' to arrayOf("01110", "10001", "10000", "10111", "10001", "10001", "01111"),
        'H' to arrayOf("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
        'I' to arrayOf("01110", "00100", "00100", "00100", "00100", "00100", "01110"),
        'K' to arrayOf("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
        'L' to arrayOf("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
        'M' to arrayOf("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
        'N' to arrayOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
        'O' to arrayOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
        'P' to arrayOf("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
        'R' to arrayOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
        'S' to arrayOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
        'T' to arrayOf("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
        'U' to arrayOf("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
        'W' to arrayOf("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
        'Y' to arrayOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
        ' ' to arrayOf("00000", "00000", "00000", "00000", "00000", "00000", "00000"),
    )

    /** Width in px of [text] drawn with a dot pitch of [pitch]. */
    fun dotTextWidth(text: String, pitch: Float): Float =
        if (text.isEmpty()) 0f else text.length * 6f * pitch - pitch

    /**
     * Dot pitch that fits [text] into [maxWidth] px, capped at [preferred].
     * Dot text has no wrapping — without this, long labels (SUNRISE AT,
     * CLIPBOARD, DD:HH:MM:SS) overflow the face they are drawn on.
     */
    fun fitPitch(text: String, maxWidth: Float, preferred: Float): Float {
        if (text.isEmpty()) return preferred
        val atOne = dotTextWidth(text, 1f)
        return minOf(preferred, maxWidth / atOne)
    }

    /**
     * Draw [text] in the dot font, centred on [centerX], top edge at [topY].
     * [pitch] is the distance between dot centres; each dot is a filled
     * circle of radius pitch * 0.32. Text is upper-cased first (the font
     * only has capitals).
     */
    fun drawDotText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        topY: Float,
        pitch: Float,
        color: Int,
    ) {
        val upper = text.uppercase()
        val width = dotTextWidth(upper, pitch)
        var x = centerX - width / 2f
        val dotPaint = paint(color, 0f, Paint.Style.FILL)
        for (ch in upper) {
            val glyph = DOT_FONT[ch] ?: DOT_FONT[' ']!!
            for (row in 0 until 7) {
                for (col in 0 until 5) {
                    if (glyph[row][col] == '1') {
                        val cx = x + col * pitch
                        val cy = topY + row * pitch
                        canvas.drawCircle(cx, cy, pitch * 0.32f, dotPaint)
                    }
                }
            }
            x += 6f * pitch
        }
    }

    /** Left-aligned dot text: [leftX] is the left edge of the first dot. */
    fun drawDotTextLeft(
        canvas: Canvas,
        text: String,
        leftX: Float,
        topY: Float,
        pitch: Float,
        color: Int,
    ) {
        val width = dotTextWidth(text.uppercase(), pitch)
        drawDotText(canvas, text, leftX + width / 2f, topY, pitch, color)
    }

    /** Nothing black: the face colour for every Nothing widget. */
    fun nothingBlack(): Int = Color.parseColor("#111111")

    /** Nothing red: the single accent used in the Nothing section. */
    fun nothingRed(): Int = Color.parseColor("#D90007")

    /** Black rounded-rect face on a transparent bitmap. */
    private fun nothingFace(width: Int, height: Int, corner: Float): Pair<Bitmap, Canvas> {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, corner, corner, paint(nothingBlack(), 0f, Paint.Style.FILL))
        return bitmap to canvas
    }

    /** 1. Nothing Dot Clock — black circle, dot-matrix HH:MM. */
    fun drawNothingDotClock(context: Context, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        canvas.drawCircle(cx, cy, radius, paint(nothingBlack(), 0f, Paint.Style.FILL))
        val now = Calendar.getInstance()
        val time = "%02d:%02d".format(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val pitch = sizePx * 0.030f
        val textHeight = 7f * pitch
        drawDotText(canvas, time, cx, cy - textHeight / 2f, pitch, Color.WHITE)
        return bitmap
    }

    /**
     * 2. Nothing CPU — black rounded square: CPU % + SoC model + battery
     * temperature, with a dot bar graph of the last 12 CPU samples.
     * CPU % comes from /proc/stat (a real snapshot, not a made-up number);
     * temperature is the real battery temperature; SoC is the real chip
     * model (Build.SOC_MODEL / HARDWARE).
     */
    fun drawNothingCpu(
        context: Context,
        sizePx: Int,
        cpuPercent: Int,
        tempC: Float,
        socModel: String,
        samples: List<Int>,
    ): Bitmap {
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val white = Color.WHITE
        val pad = sizePx * 0.09f
        // "CPU" top-left, "41%" top-right.
        drawDotTextLeft(canvas, "CPU", pad, pad, sizePx * 0.022f, white)
        val pct = "$cpuPercent%"
        drawDotText(canvas, pct, sizePx - pad - dotTextWidth(pct, sizePx * 0.022f) / 2f,
            pad, sizePx * 0.022f, white)
        // SoC model + temperature, one line below (pitch fitted to the face).
        val sub = (socModel.take(10) + "  " + "%d°C".format(tempC.toInt())).uppercase()
        val subPitch = fitPitch(sub, sizePx * 0.82f, sizePx * 0.016f)
        drawDotTextLeft(canvas, sub, pad, pad + sizePx * 0.20f, subPitch, white)
        // Dot bar graph: 12 bars across the bottom half.
        val graphTop = sizePx * 0.44f
        val graphBottom = sizePx * 0.88f
        val graphLeft = pad
        val graphRight = sizePx - pad
        val barPitch = (graphRight - graphLeft) / 12f
        val dotPitch = sizePx * 0.016f
        for (i in samples.indices) {
            val value = samples[i].coerceIn(0, 100)
            val barHeight = (graphBottom - graphTop) * value / 100f
            val barCx = graphLeft + barPitch * i + barPitch / 2f
            var y = graphBottom - dotPitch / 2f
            while (y > graphBottom - barHeight) {
                canvas.drawCircle(barCx, y, dotPitch * 0.32f, paint(white, 0f, Paint.Style.FILL))
                y -= dotPitch
            }
        }
        return bitmap
    }

    /** 3. Nothing World Clock — 3 cities in one black bar, each with a
     *  day/night icon, dot-matrix time + city code + offset from this
     *  phone's timezone, and a day timeline with a dot at "now". */
    fun drawNothingWorldClock(context: Context, widthPx: Int, heightPx: Int): Bitmap {
        val (bitmap, canvas) = nothingFace(widthPx, heightPx, heightPx * 0.12f)
        val white = Color.WHITE
        val cities = listOf(
            Triple("KOC", "Asia/Kolkata", "Kochi"),
            Triple("NYC", "America/New_York", "New York"),
            Triple("DUB", "Europe/Dublin", "Dublin"),
        )
        val deviceOffset = java.util.TimeZone.getDefault().rawOffset
        val colW = widthPx / 3f
        val pitch = widthPx * 0.011f
        for ((index, city) in cities.withIndex()) {
            val (code, zoneId, _) = city
            val zone = java.util.TimeZone.getTimeZone(zoneId)
            val cal = Calendar.getInstance(zone)
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val minute = cal.get(Calendar.MINUTE)
            val cx = colW * index + colW / 2f
            // Day (sun) or night (moon) icon.
            val iconCy = heightPx * 0.20f
            if (hour in 6..17) {
                canvas.drawCircle(cx, iconCy, heightPx * 0.045f, paint(white, 0f, Paint.Style.FILL))
                for (k in 0 until 8) {
                    val a = Math.toRadians((k * 45).toDouble())
                    val r1 = heightPx * 0.075f
                    val r2 = heightPx * 0.105f
                    canvas.drawLine(
                        (cx + r1 * sin(a)).toFloat(), (iconCy - r1 * cos(a)).toFloat(),
                        (cx + r2 * sin(a)).toFloat(), (iconCy - r2 * cos(a)).toFloat(),
                        paint(white, heightPx * 0.012f, Paint.Style.STROKE),
                    )
                }
            } else {
                // Crescent: white circle with a black bite taken out of it
                // (black on the black face is invisible — it reads as a cut).
                canvas.drawCircle(cx, iconCy, heightPx * 0.05f, paint(white, 0f, Paint.Style.FILL))
                canvas.drawCircle(
                    cx + heightPx * 0.025f, iconCy - heightPx * 0.015f,
                    heightPx * 0.045f, paint(nothingBlack(), 0f, Paint.Style.FILL),
                )
            }
            val time = "%02d:%02d".format(hour, minute)
            val colMax = colW * 0.92f
            drawDotText(canvas, time, cx, heightPx * 0.34f,
                fitPitch(time, colMax, pitch), white)
            drawDotText(canvas, code, cx, heightPx * 0.52f,
                fitPitch(code, colMax, pitch), white)
            val offsetHours = (zone.rawOffset - deviceOffset) / 3600000.0
            val offsetText = when {
                offsetHours == 0.0 -> "SAME TIME"
                offsetHours > 0 -> "+${trimOffset(offsetHours)} HRS"
                else -> "${trimOffset(offsetHours)} HRS"
            }
            drawDotText(canvas, offsetText, cx, heightPx * 0.68f,
                fitPitch(offsetText, colW * 0.92f, widthPx * 0.008f), white)
        }
        // Day timeline: 0:00 on the left, now-dot, device time on the right.
        val lineY = heightPx * 0.86f
        val lineLeft = widthPx * 0.06f
        val lineRight = widthPx * 0.94f
        canvas.drawLine(lineLeft, lineY, lineRight, lineY,
            paint(Color.parseColor("#555555"), heightPx * 0.008f, Paint.Style.STROKE))
        val now = Calendar.getInstance()
        val frac = (now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)) / 1440f
        val dotX = lineLeft + (lineRight - lineLeft) * frac
        canvas.drawCircle(dotX, lineY, heightPx * 0.02f, paint(white, 0f, Paint.Style.FILL))
        val timeLabel = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            .format(now.time)
        val timelinePitch = fitPitch("0:00 HRS", (lineRight - lineLeft) * 0.42f,
            widthPx * 0.007f)
        drawDotTextLeft(canvas, "0:00 HRS", lineLeft, lineY + heightPx * 0.04f,
            timelinePitch, white)
        val rightLabel = timeLabel.uppercase()
        val rightPitch = fitPitch(rightLabel, (lineRight - lineLeft) * 0.42f,
            widthPx * 0.007f)
        drawDotText(canvas, rightLabel,
            lineRight - dotTextWidth(rightLabel, rightPitch) / 2f,
            lineY + heightPx * 0.04f, rightPitch, white)
        return bitmap
    }

    private fun trimOffset(hours: Double): String {
        val whole = hours.toInt()
        val frac = kotlin.math.abs(hours - whole)
        return if (frac < 0.01) whole.toString()
        else String.format(java.util.Locale.US, "%.1f", hours)
    }

    /** 4. Nothing Sunrise — black circle, sun icon, dot-matrix sunrise time.
     *  The time is computed, not fixed: see SunriseCalculator (solar
     *  algorithm from the stored weather latitude/longitude, ±~10 min). */
    fun drawNothingSunrise(context: Context, sizePx: Int, sunriseText: String): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        canvas.drawCircle(cx, cy, radius, paint(nothingBlack(), 0f, Paint.Style.FILL))
        val white = Color.WHITE
        // Sun icon: filled circle + 8 rays.
        val sunCy = cy - radius * 0.32f
        canvas.drawCircle(cx, sunCy, radius * 0.10f, paint(white, 0f, Paint.Style.FILL))
        for (k in 0 until 8) {
            val a = Math.toRadians((k * 45).toDouble())
            val r1 = radius * 0.17f
            val r2 = radius * 0.24f
            canvas.drawLine(
                (cx + r1 * sin(a)).toFloat(), (sunCy - r1 * cos(a)).toFloat(),
                (cx + r2 * sin(a)).toFloat(), (sunCy - r2 * cos(a)).toFloat(),
                paint(white, sizePx * 0.012f, Paint.Style.STROKE),
            )
        }
        val maxText = radius * 2f * 0.82f
        drawDotText(canvas, "SUNRISE AT", cx, cy - radius * 0.02f,
            fitPitch("SUNRISE AT", maxText, sizePx * 0.018f), white)
        drawDotText(canvas, sunriseText, cx, cy + radius * 0.28f,
            fitPitch(sunriseText, maxText, sizePx * 0.026f), white)
        return bitmap
    }

    /** 5. Nothing Pomodoro — tall black pill with PO / MO / DO / RO stacked
     *  in dot letters; while a session runs it shows the time left instead.
     *  Tap toggles a 25-minute session (see NothingPomodoroWidget). */
    fun drawNothingPomodoro(
        context: Context,
        sizePx: Int,
        running: Boolean,
        remainingMs: Long,
    ): Bitmap {
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.16f)
        val white = Color.WHITE
        if (!running) {
            // 4 rows x 8 pitch per row must fit in ~78% of the face height.
            val pitch = minOf(sizePx * 0.045f, sizePx * 0.78f / 31f)
            val rows = listOf("PO", "MO", "DO", "RO")
            val rowHeight = 8f * pitch
            val total = rows.size * rowHeight
            var y = (sizePx - total) / 2f
            for (row in rows) {
                drawDotText(canvas, row, sizePx / 2f, y, pitch, white)
                y += rowHeight
            }
        } else {
            val mins = (remainingMs / 60000L).coerceAtLeast(0L)
            val secs = ((remainingMs % 60000L) / 1000L).coerceAtLeast(0L)
            val time = "%02d:%02d".format(mins, secs)
            val maxText = sizePx * 0.82f
            drawDotText(canvas, "POMODORO", sizePx / 2f, sizePx * 0.28f,
                fitPitch("POMODORO", maxText, sizePx * 0.02f), white)
            drawDotText(canvas, time, sizePx / 2f, sizePx * 0.44f,
                fitPitch(time, maxText, sizePx * 0.042f), nothingRed())
            drawDotText(canvas, "TAP TO STOP", sizePx / 2f, sizePx * 0.68f,
                fitPitch("TAP TO STOP", maxText, sizePx * 0.016f), white)
        }
        return bitmap
    }

    /** 6. Nothing Music — black face with a dark screen strip showing the
     *  current song in dot text, and a dot grid. The big red round button
     *  is a separate ImageView (circle_red drawable) so it can be tapped
     *  for play / pause. */
    fun drawNothingMusic(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        title: String,
    ): Bitmap {
        val (bitmap, canvas) = nothingFace(widthPx, heightPx, heightPx * 0.10f)
        val white = Color.WHITE
        val pad = widthPx * 0.06f
        // Screen strip.
        val screen = RectF(pad, pad, widthPx - pad, heightPx * 0.34f)
        canvas.drawRoundRect(screen, heightPx * 0.04f, heightPx * 0.04f,
            paint(Color.parseColor("#222222"), 0f, Paint.Style.FILL))
        val label = title.uppercase().take(16).ifBlank { "NO SONGS" }
        val labelPitch = fitPitch(label, widthPx * 0.78f, widthPx * 0.014f)
        drawDotTextLeft(canvas, label, pad * 1.6f, heightPx * 0.14f,
            labelPitch, white)
        // Dot grid decoration, bottom-left (the red button sits bottom-right).
        val dotPitch = widthPx * 0.022f
        var y = heightPx * 0.48f
        for (row in 0 until 5) {
            var x = pad * 1.6f
            for (col in 0 until 8) {
                canvas.drawCircle(x, y, dotPitch * 0.30f, paint(white, 0f, Paint.Style.FILL))
                x += dotPitch
            }
            y += dotPitch
        }
        return bitmap
    }

    /** 7. Nothing Clipboard — black square, white lock outline, dot text.
     *  Tap opens the quick-note editor (clipboard notes live there). */
    fun drawNothingClipboard(context: Context, sizePx: Int): Bitmap {
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val white = Color.WHITE
        val cx = sizePx / 2f
        val lockW = sizePx * 0.20f
        val lockTop = sizePx * 0.24f
        val lockBottom = sizePx * 0.52f
        val stroke = sizePx * 0.014f
        // Shackle: half-circle arc above the body.
        val shackle = RectF(cx - lockW / 2f, lockTop - lockW * 0.45f,
            cx + lockW / 2f, lockTop + lockW * 0.45f)
        canvas.drawArc(shackle, 180f, 180f, false, paint(white, stroke, Paint.Style.STROKE))
        // Body: rounded rect outline + keyhole dot.
        val body = RectF(cx - lockW / 2f, lockTop, cx + lockW / 2f, lockBottom)
        canvas.drawRoundRect(body, sizePx * 0.02f, sizePx * 0.02f,
            paint(white, stroke, Paint.Style.STROKE))
        canvas.drawCircle(cx, (lockTop + lockBottom) / 2f, stroke * 0.9f,
            paint(white, 0f, Paint.Style.FILL))
        drawDotText(canvas, "CLIPBOARD", cx, sizePx * 0.62f,
            fitPitch("CLIPBOARD", sizePx * 0.82f, sizePx * 0.02f), white)
        return bitmap
    }

    /** 8. Nothing Countdown — black wide pill, dot-matrix DD:HH:MM:SS.
     *  Shares the countdown target with the normal Countdown widget
     *  (same per-widget prefs key); tap opens the same config screen. */
    fun drawNothingCountdown(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        label: String,
        days: Long,
        hours: Long,
        minutes: Long,
        seconds: Long,
    ): Bitmap {
        val (bitmap, canvas) = nothingFace(widthPx, heightPx, heightPx * 0.45f)
        val white = Color.WHITE
        val digits = "%02d:%02d:%02d:%02d".format(days, hours, minutes, seconds)
        val shownLabel = label.uppercase().take(14)
        // Label at 0.08H and digits at 0.44H: at 0.14H/0.38H the label's
        // bottom dot row and the digits' top dot row shared the same y and
        // collided on the home screen (found on the preview sheet).
        drawDotText(canvas, shownLabel, widthPx / 2f,
            heightPx * 0.08f,
            fitPitch(shownLabel, widthPx * 0.90f, widthPx * 0.010f), white)
        drawDotText(canvas, digits, widthPx / 2f, heightPx * 0.44f,
            fitPitch(digits, widthPx * 0.92f, widthPx * 0.016f), white)
        return bitmap
    }

    /** 9. Nothing Fidget Spinner — black circle, 3 grey lobes with bearings,
     *  rotated by [angleDeg]. Tap spins it +120° (see NothingFidgetWidget). */
    fun drawFidget(context: Context, sizePx: Int, angleDeg: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        canvas.drawCircle(cx, cy, radius, paint(nothingBlack(), 0f, Paint.Style.FILL))
        val lobe = Color.parseColor("#8A8A8A")
        val bearing = Color.parseColor("#3A3A3A")
        val lobeR = sizePx * 0.155f
        val orbit = radius * 0.52f
        for (k in 0 until 3) {
            val a = Math.toRadians((angleDeg + k * 120.0).toDouble())
            val lx = (cx + orbit * sin(a)).toFloat()
            val ly = (cy - orbit * cos(a)).toFloat()
            canvas.drawCircle(lx, ly, lobeR, paint(lobe, 0f, Paint.Style.FILL))
            canvas.drawCircle(lx, ly, lobeR * 0.45f, paint(bearing, 0f, Paint.Style.FILL))
            canvas.drawCircle(lx, ly, lobeR * 0.18f, paint(lobe, 0f, Paint.Style.FILL))
        }
        canvas.drawCircle(cx, cy, sizePx * 0.11f, paint(lobe, 0f, Paint.Style.FILL))
        canvas.drawCircle(cx, cy, sizePx * 0.05f, paint(bearing, 0f, Paint.Style.FILL))
        return bitmap
    }

    // ------------------------------------------------------- music players
    // Shared by every music widget (old MusicWidget, the 5 new styles and
    // Nothing Music) so they all control the same player and show the same
    // "stopped" state. Two sources exist:
    //  - "local": WidgetHub's own player (MediaStore songs, MusicPlaybackService)
    //  - "external": whatever is playing in another app (Spotify, YT Music…)
    //    via MediaControlService (notification access). External mode only
    //    applies when the user picked it AND a session is actually active;
    //    otherwise the buttons fall back to the local player so they are
    //    never dead.

    /** Which source the music widgets currently control ("local" default). */
    fun musicSource(context: Context): String =
        com.widgethub.app.WidgetHubPrefs.prefs(context)
            .getString(com.widgethub.app.WidgetHubPrefs.KEY_MUSIC_SOURCE, "local")
            ?: "local"

    /** True when the widgets should drive the external session right now. */
    fun useExternal(context: Context): Boolean =
        musicSource(context) == "external" &&
            com.widgethub.app.MediaControlService.hasActiveSession()

    /** One PendingIntent for a music button: local → the playback service,
     *  external → a broadcast back to the widget provider, which forwards
     *  it to the active media session (see MusicWidgetActions). */
    fun musicButtonIntent(
        context: Context,
        localAction: String,
        extAction: String,
        requestCode: Int,
        providerClass: Class<*>,
    ): PendingIntent {
        return if (useExternal(context)) {
            broadcastPendingIntent(context, extAction, requestCode, providerClass)
        } else {
            val intent = Intent(context, com.widgethub.app.MusicPlaybackService::class.java).apply {
                action = localAction
            }
            PendingIntent.getService(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }

    /** Everything a music widget needs to draw, from either source. */
    data class MusicUiState(
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val progress: Int,          // 0..100
        val positionText: String,   // "1:23 / 3:45" (local only)
        val art: Bitmap?,
        val external: Boolean,
        val hasSongs: Boolean,
    )

    fun musicUiState(context: Context): MusicUiState {
        if (useExternal(context)) {
            val ext = com.widgethub.app.MediaControlService.state()
            if (ext != null) {
                return MusicUiState(
                    title = ext.title,
                    artist = ext.artist,
                    isPlaying = ext.isPlaying,
                    progress = 0,
                    positionText = ext.appName,
                    art = ext.art,
                    external = true,
                    hasSongs = true,
                )
            }
        }
        val service = com.widgethub.app.MusicPlaybackService
        val songs = service.playlist.ifEmpty {
            com.widgethub.app.MusicRepository.getSongs(context)
        }
        val index = service.currentIndex
        val song = if (index in songs.indices) songs[index] else null
        if (songs.isEmpty()) {
            return MusicUiState(
                title = "No songs on this phone",
                artist = "Add music files first",
                isPlaying = false, progress = 0, positionText = "",
                art = null, external = false, hasSongs = false,
            )
        }
        if (song == null) {
            return MusicUiState(
                title = "${songs.size} songs found",
                artist = "Tap play to start",
                isPlaying = false, progress = 0, positionText = "",
                art = null, external = false, hasSongs = true,
            )
        }
        val duration = service.lastDurationMs.takeIf { it > 0 } ?: song.durationMs
        val position = service.lastPositionMs
        val progress = if (duration > 0) {
            ((position * 100) / duration).toInt().coerceIn(0, 100)
        } else 0
        return MusicUiState(
            title = song.title,
            artist = song.artist,
            isPlaying = service.isPlaying,
            progress = progress,
            positionText = "${com.widgethub.app.MusicRepository.formatDuration(position)} / " +
                com.widgethub.app.MusicRepository.formatDuration(duration),
            art = com.widgethub.app.MusicRepository.albumArt(context, song),
            external = false,
            hasSongs = true,
        )
    }

    /** Re-draw every music widget (used by the playback service on every
     *  state change, and after Stop so all of them show "stopped"). */
    fun refreshMusicWidgets(context: Context) {
        MusicWidget.refresh(context)
        SpotifyMusicWidget.refresh(context)
        YtMusicWidget.refresh(context)
        MinimalMusicWidget.refresh(context)
        BannerMusicWidget.refresh(context)
        VinylMusicWidget.refresh(context)
        NothingMusicWidget.refresh(context)
    }

    /** Accent placeholder banner shown when a song has no embedded art:
     *  solid accent with a white music note. Never a blank/empty banner. */
    fun drawAlbumPlaceholder(context: Context, widthPx: Int, heightPx: Int, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
            paint(accent, 0f, Paint.Style.FILL))
        val white = Color.WHITE
        val cx = widthPx / 2f
        val cy = heightPx / 2f
        val r = minOf(widthPx, heightPx) * 0.16f
        // Quaver: two note heads + stem + flag.
        canvas.drawOval(RectF(cx - r * 1.5f, cy + r * 0.2f, cx - r * 0.5f, cy + r * 0.9f),
            paint(white, 0f, Paint.Style.FILL))
        canvas.drawOval(RectF(cx + r * 0.5f, cy - r * 0.1f, cx + r * 1.5f, cy + r * 0.6f),
            paint(white, 0f, Paint.Style.FILL))
        canvas.drawLine(cx - r * 0.55f, cy + r * 0.5f, cx - r * 0.55f, cy - r * 1.1f,
            paint(white, r * 0.28f, Paint.Style.STROKE))
        canvas.drawLine(cx + r * 1.45f, cy + r * 0.2f, cx + r * 1.45f, cy - r * 1.4f,
            paint(white, r * 0.28f, Paint.Style.STROKE))
        canvas.drawLine(cx + r * 1.45f, cy - r * 1.4f, cx + r * 0.5f, cy - r * 0.9f,
            paint(white, r * 0.28f, Paint.Style.STROKE))
        return bitmap
    }

    /** Centre-crop a bitmap to exactly [widthPx] × [heightPx]. */
    fun centerCrop(bitmap: Bitmap, widthPx: Int, heightPx: Int): Bitmap {
        val srcW = bitmap.width
        val srcH = bitmap.height
        val scale = maxOf(widthPx.toFloat() / srcW, heightPx.toFloat() / srcH)
        val scaled = Bitmap.createScaledBitmap(
            bitmap, (srcW * scale).toInt(), (srcH * scale).toInt(), true,
        )
        val x = (scaled.width - widthPx) / 2
        val y = (scaled.height - heightPx) / 2
        return Bitmap.createBitmap(scaled, x, y, widthPx, heightPx)
    }

    /**
     * Vinyl disc: black disc with grooves, centre label from the album art
     * (or the accent colour), and a centre hole. Rotation is fixed — a
     * home-screen widget cannot animate; the disc is a still image.
     */
    fun drawVinyl(context: Context, sizePx: Int, art: Bitmap?, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.46f
        canvas.drawCircle(cx, cy, radius, paint(Color.parseColor("#111111"), 0f, Paint.Style.FILL))
        // Grooves: faint concentric rings.
        val groove = paint(Color.parseColor("#33FFFFFF"), sizePx * 0.004f, Paint.Style.STROKE)
        var r = radius * 0.92f
        while (r > radius * 0.38f) {
            canvas.drawCircle(cx, cy, r, groove)
            r -= sizePx * 0.045f
        }
        // Centre label: album art clipped to a circle, or accent.
        val labelR = radius * 0.34f
        canvas.save()
        val clip = android.graphics.Path().apply {
            addCircle(cx, cy, labelR, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(clip)
        if (art != null) {
            val cropped = centerCrop(art, (labelR * 2).toInt(), (labelR * 2).toInt())
            canvas.drawBitmap(cropped, cx - labelR, cy - labelR, null)
        } else {
            canvas.drawCircle(cx, cy, labelR, paint(accent, 0f, Paint.Style.FILL))
        }
        canvas.restore()
        canvas.drawCircle(cx, cy, sizePx * 0.02f, paint(Color.WHITE, 0f, Paint.Style.FILL))
        return bitmap
    }


    // ------------------------------------------------------------------ moon phase
    // Moon phase from the date alone (synodic month 29.530588853 days from
    // the known new moon of 2000-01-06 18:14 UTC). No network, no location.
    // Returns (phase name, illumination %, age in days).
    fun moonPhaseInfo(nowMs: Long = System.currentTimeMillis()): Triple<String, Int, Double> {
        val synodic = 29.530588853
        val knownNewMoonMs = 947182440000L // 2000-01-06 18:14 UTC
        val rawAge = ((nowMs - knownNewMoonMs) / 86400000.0) % synodic
        val age = if (rawAge < 0) rawAge + synodic else rawAge
        val illumination = ((1 - cos(2 * Math.PI * age / synodic)) / 2 * 100).toInt()
        val name = when {
            age < 1.84 || age > 27.69 -> "New Moon"
            age < 5.53 -> "Waxing Crescent"
            age < 9.22 -> "First Quarter"
            age < 12.91 -> "Waxing Gibbous"
            age < 16.61 -> "Full Moon"
            age < 20.30 -> "Waning Gibbous"
            age < 23.99 -> "Last Quarter"
            else -> "Waning Crescent"
        }
        return Triple(name, illumination, age)
    }

    /** Moon disc with a terminator shadow carved out (CLEAR xfermode). */
    fun drawMoon(context: Context, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.42f
        val (_, illumination, age) = moonPhaseInfo()
        val fraction = illumination / 100.0
        val synodic = 29.530588853
        canvas.drawCircle(
            cx, cy, radius,
            paint(Color.parseColor("#EDE8D6"), 0f, Paint.Style.FILL),
        )
        // Dark side: waxing = shadow on the left, waning = shadow on the right.
        val t = (radius * (2 * fraction - 1)).toFloat()
        val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        if (age < synodic / 2) {
            canvas.drawOval(RectF(cx - radius, cy - radius, cx - t, cy + radius), clearPaint)
        } else {
            canvas.drawOval(RectF(cx + t, cy - radius, cx + radius, cy + radius), clearPaint)
        }
        canvas.drawCircle(
            cx, cy, radius,
            paint(Color.parseColor("#CFC8B4"), sizePx * 0.008f, Paint.Style.STROKE),
        )
        return bitmap
    }

    // ------------------------------------------------------------------ gallery
    /** How many photos are in the phone's gallery (0 without permission). */
    fun galleryPhotoCount(context: Context): Int {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, permission) !=
            PackageManager.PERMISSION_GRANTED
        ) return 0
        val cursor = context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            null, null, null,
        ) ?: return 0
        cursor.use { return it.count }
    }

    /** The [index]-th newest gallery photo, centre-cropped to [sizePx]. */
    fun loadGalleryPhoto(context: Context, index: Int, sizePx: Int): Bitmap? {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, permission) !=
            PackageManager.PERMISSION_GRANTED
        ) return null
        val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(MediaStore.Images.Media._ID),
            null, null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        ) ?: return null
        val id: Long
        cursor.use {
            if (it.count == 0) return null
            val safeIndex = ((index % it.count) + it.count) % it.count
            it.moveToPosition(safeIndex)
            id = it.getLong(0)
        }
        val photoUri = ContentUris.withAppendedId(uri, id)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(photoUri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: return null
        val scale = maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / sizePx)
        val opts = BitmapFactory.Options().apply { inSampleSize = scale }
        val decoded = context.contentResolver.openInputStream(photoUri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null
        return centerCrop(decoded, sizePx, sizePx)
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
