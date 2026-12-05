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
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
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
        DateDayWidget.refresh(context)
        PixelSignatureWidget.refresh(context)
        PixelOutlineWidget.refresh(context)
        PixelSignatureBlueWidget.refresh(context)
        PixelSignaturePinkWidget.refresh(context)
        PixelSignatureWhiteWidget.refresh(context)
        PixelSignatureMintWidget.refresh(context)
        ActivityWidget.refresh(context)
        RetroPixelClockWidget.refresh(context)
        WaterIntakeWidget.refresh(context)
        ScreenTimeWidget.refresh(context)
        QuickDialWidget.refresh(context)
        TodayScheduleWidget.refresh(context)
        HabitStreakWidget.refresh(context)
        AnalogWhiteWidget.refresh(context)
        AnalogDarkWidget.refresh(context)
        AnalogScallopedDarkWidget.refresh(context)
        AnalogScallopedMintWidget.refresh(context)
        AnalogDateWidget.refresh(context)
        Digital3DBlockWidget.refresh(context)
        DigitalNeon3DWidget.refresh(context)
        DigitalGlass3DWidget.refresh(context)
        DigitalMetal3DWidget.refresh(context)
        DigitalClay3DWidget.refresh(context)
        DigitalMinimal3DWidget.refresh(context)
        DigitalAurora3DWidget.refresh(context)
        DigitalGold3DWidget.refresh(context)
        DigitalOutlineNeon3DWidget.refresh(context)
        DigitalWood3DWidget.refresh(context)
        AnalogRoman3DWidget.refresh(context)
        AnalogSunset3DWidget.refresh(context)
        RamMemoryWidget.refresh(context)
        NetworkSpeedWidget.refresh(context)
        DataUsageWidget.refresh(context)
        VolumeControlWidget.refresh(context)
        SketchChecklistWidget.refresh(context)
        NothingDotClockWidget.refresh(context)
        NothingCpuWidget.refresh(context)
        NothingWorldClockWidget.refresh(context)
        NothingSunriseWidget.refresh(context)
        NothingPomodoroWidget.refresh(context)
        NothingMusicWidget.refresh(context)
        NothingClipboardWidget.refresh(context)
        NothingCountdownWidget.refresh(context)
        NothingFidgetWidget.refresh(context)
        NothingRedDotClockWidget.refresh(context)
        NothingRedOutlineDateWidget.refresh(context)
        NothingRedAnalogWidget.refresh(context)
        NothingRedBatteryWidget.refresh(context)
        NothingRedStepsWidget.refresh(context)
        NothingRedWeatherWidget.refresh(context)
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
        AodDigitalClockWidget.refresh(context)
        AodAnalogClockWidget.refresh(context)
        AodDateClockWidget.refresh(context)
        AodMusicWidget.refresh(context)
        AodBatteryWidget.refresh(context)
        AodNotesWidget.refresh(context)
        AodMoonRingWidget.refresh(context)
        AodBlobAnalogWidget.refresh(context)
        AodBoldCondensedDateWidget.refresh(context)
        AodPlayfulHanddrawnWidget.refresh(context)
        AodSerifStackedWidget.refresh(context)
        AodChunkyNumeralsWidget.refresh(context)
        AodBinaryClockWidget.refresh(context)
        AodWordClockWidget.refresh(context)
        AodEdgeClockWidget.refresh(context)
        SunriseSunsetWidget.refresh(context)
        MoonPhaseProWidget.refresh(context)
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

    /** Thin line-clock face: outer circle, 12 tick marks, hour + minute hands.
     *  Style "3d": the face casts a soft shadow and every hand casts its own
     *  shadow, so the clock reads as raised off the wallpaper; "simple":
     *  flat, as before; "minimal": thinner hands, no second hand. */
    fun drawLineClock(
        context: Context,
        sizePx: Int,
        accent: Int,
        style: String = WidgetHubPrefs.STYLE_3D,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        val thin = sizePx * 0.012f
        val now = Calendar.getInstance()
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL

        if (is3d) {
            // Face drop shadow: soft dark disc offset down-right.
            val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(60, 0, 0, 0)
                maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
        }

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
            val x2 = (cx + length * sin(a)).toFloat()
            val y2 = (cy - length * cos(a)).toFloat()
            if (is3d) {
                // Each hand casts its own soft shadow, down-right.
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.argb(80, 0, 0, 0)
                    this.strokeWidth = width
                    this.style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                }
                val sx = sizePx * 0.008f
                val sy = sizePx * 0.010f
                canvas.drawLine(cx + sx, cy + sy, x2 + sx, y2 + sy, shadowPaint)
            }
            canvas.drawLine(
                cx, cy, x2, y2,
                paint(color, width, Paint.Style.STROKE),
            )
        }
        // Hour + minute hands (black), second hand (accent).
        val hw = if (isMinimal) thin * 1.6f else thin * 2.2f
        val mw = if (isMinimal) thin * 1.2f else thin * 1.6f
        hand((hour + minute / 60.0) * 30.0, radius * 0.52f, hw, Color.BLACK)
        hand((minute + second / 60.0) * 6.0, radius * 0.78f, mw, Color.BLACK)
        if (!isMinimal) {
            hand(second * 6.0, radius * 0.82f, thin * 0.9f, accent)
        }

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
    shadow: Boolean = false,
) {
    val now = Calendar.getInstance()
    val hour = now.get(Calendar.HOUR) % 12
    val minute = now.get(Calendar.MINUTE)
    val second = now.get(Calendar.SECOND)
    fun hand(angleDeg: Double, length: Float, width: Float, color: Int) {
        val a = Math.toRadians(angleDeg)
        val x2 = (cx + length * sin(a)).toFloat()
        val y2 = (cy - length * cos(a)).toFloat()
        if (shadow) {
            // Each hand casts its own soft shadow, down-right.
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.argb(80, 0, 0, 0)
                this.strokeWidth = width
                this.style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            val sx = radius * 0.02f
            val sy = radius * 0.025f
            canvas.drawLine(cx + sx, cy + sy, x2 + sx, y2 + sy, shadowPaint)
        }
        canvas.drawLine(
            cx, cy, x2, y2,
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

/** Draw "XII", "III", "VI", "IX" around a face at the given radius. */
private fun faceRomanNumerals(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    textSize: Float,
    color: Int,
) {
    val textPaint = numberPaint(color, textSize)
    val positions = listOf("XII" to 0.0, "III" to 90.0, "VI" to 180.0, "IX" to 270.0)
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
fun drawAnalogWhite(
    context: Context,
    sizePx: Int,
    accent: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    if (is3d) {
        val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
    }
    canvas.drawCircle(cx, cy, radius, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, radius, paint(Color.parseColor("#22000000"), thin, Paint.Style.STROKE))
    faceNumbers(canvas, cx, cy, radius * 0.72f, sizePx * 0.13f, accent)
    analogHands(
        canvas, cx, cy, radius, Color.BLACK, Color.BLACK,
        if (isMinimal) null else accent,
        if (isMinimal) thin * 1.8f else thin * 2.4f,
        if (isMinimal) thin * 1.4f else thin * 1.8f, thin,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.BLACK, 0f, Paint.Style.FILL))
    return bitmap
}

/** Dark round analogue: dark green-black face, light numbers and hands,
 *  mint second hand (Jeetu's reference image 3). */
fun drawAnalogDark(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val face = Color.parseColor("#1F2A24")
    val light = Color.parseColor("#C9D6CC")
    val mint = Color.parseColor("#8FE3B0")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    if (is3d) {
        val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
    }
    canvas.drawCircle(cx, cy, radius, paint(face, 0f, Paint.Style.FILL))
    faceNumbers(canvas, cx, cy, radius * 0.70f, sizePx * 0.16f, light)
    analogHands(
        canvas, cx, cy, radius, light, light,
        if (isMinimal) null else mint,
        if (isMinimal) thin * 2.0f else thin * 2.6f,
        if (isMinimal) thin * 1.6f else thin * 2.0f, thin * 1.1f,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(mint, 0f, Paint.Style.FILL))
    return bitmap
}

/** Scalloped-edge dark analogue: dark face, grey-lavender scalloped rim,
 *  lavender hands, pink dot at 9 o'clock (Jeetu's reference image 4). */
fun drawAnalogScallopedDark(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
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
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    val path = scallopedPath(cx, cy, radius, 12, sizePx * 0.035f)
    if (is3d) {
        // Scalloped face shadow: same path, offset down-right, blurred dark.
        canvas.save()
        canvas.translate(sizePx * 0.012f, sizePx * 0.016f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawPath(path, shadowPaint)
        canvas.restore()
    }
    canvas.drawPath(path, paint(Color.parseColor("#2A2A32"), 0f, Paint.Style.FILL))
    canvas.drawPath(path, paint(rim, thin * 1.6f, Paint.Style.STROKE))
    analogHands(
        canvas, cx, cy, radius * 0.92f, hourGrey, lavender, null,
        if (isMinimal) thin * 2.0f else thin * 2.6f,
        if (isMinimal) thin * 1.8f else thin * 2.2f, thin,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(lavender, 0f, Paint.Style.FILL))
    // Pink dot at 9 o'clock.
    canvas.drawCircle(cx - radius * 0.72f, cy, sizePx * 0.035f, paint(pink, 0f, Paint.Style.FILL))
    return bitmap
}

/** Scalloped mint-outline analogue: mint scalloped rim, pale mint fill,
 *  white hands with a mint edge, small ring dot at 6 o'clock
 *  (Jeetu's reference image 5). */
fun drawAnalogScallopedMint(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val mint = Color.parseColor("#6FAF7E")
    val paleMint = Color.parseColor("#D9EDDC")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    val path = scallopedPath(cx, cy, radius, 12, sizePx * 0.035f)
    if (is3d) {
        canvas.save()
        canvas.translate(sizePx * 0.012f, sizePx * 0.016f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawPath(path, shadowPaint)
        canvas.restore()
    }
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
        if (is3d) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(80, 0, 0, 0)
                strokeWidth = width + thin * 1.2f
                this.style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            val sx = sizePx * 0.008f
            val sy = sizePx * 0.010f
            canvas.drawLine(cx + sx, cy + sy, x2 + sx, y2 + sy, shadowPaint)
        }
        canvas.drawLine(cx, cy, x2, y2, paint(mint, width + thin * 1.2f, Paint.Style.STROKE))
        canvas.drawLine(cx, cy, x2, y2, paint(Color.WHITE, width, Paint.Style.STROKE))
    }
    hand((hour + minute / 60.0) * 30.0, radius * 0.45f, if (isMinimal) thin * 1.7f else thin * 2.2f)
    hand(minute * 6.0, radius * 0.62f, if (isMinimal) thin * 1.4f else thin * 1.8f)
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(mint, thin * 0.8f, Paint.Style.STROKE))
    // Small ring dot at 6 o'clock.
    canvas.drawCircle(cx, cy + radius * 0.72f, sizePx * 0.03f, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy + radius * 0.72f, sizePx * 0.03f, paint(mint, thin * 0.9f, Paint.Style.STROKE))
    return bitmap
}

/** Roman 3D Analog: ivory face, gold ring, dark-brown Roman numerals
 *  (XII / III / VI / IX) with gold tick marks at the other hours, dark
 *  hands with 3D shadows and a gold second hand. */
fun drawAnalogRoman3D(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val ivory = Color.parseColor("#F7F1E3")
    val brown = Color.parseColor("#3B2F1E")
    val gold = Color.parseColor("#C9A227")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    if (is3d) {
        val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
    }
    canvas.drawCircle(cx, cy, radius, paint(ivory, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, radius, paint(gold, thin * 2.0f, Paint.Style.STROKE))
    canvas.drawCircle(cx, cy, radius - thin * 3.0f, paint(Color.parseColor("#E5D9B8"), thin, Paint.Style.STROKE))
    faceRomanNumerals(canvas, cx, cy, radius * 0.68f, sizePx * 0.115f, brown)
    // Gold tick marks at the other 8 hour positions.
    for (i in 0 until 12) {
        if (i % 3 == 0) continue
        val angle = Math.toRadians((i * 30).toDouble())
        val r1 = radius - sizePx * 0.055f
        val r2 = radius - sizePx * 0.015f
        canvas.drawLine(
            (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
            (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
            paint(gold, thin * 1.4f, Paint.Style.STROKE),
        )
    }
    analogHands(
        canvas, cx, cy, radius, brown, brown,
        if (isMinimal) null else gold,
        if (isMinimal) thin * 2.0f else thin * 2.6f,
        if (isMinimal) thin * 1.6f else thin * 2.0f, thin * 1.1f,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(gold, 0f, Paint.Style.FILL))
    return bitmap
}

/** Sunset 3D Analog: warm gradient face (amber over rose over dusk
 *  violet), white tick marks and hands with 3D shadows, gold second
 *  hand. The gradient is the design — no other analog has one. */
fun drawAnalogSunset3D(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val gold = Color.parseColor("#FFD166")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    if (is3d) {
        val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
    }
    val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, cy - radius, 0f, cy + radius,
            intArrayOf(
                Color.parseColor("#FFB347"),
                Color.parseColor("#FF6B6B"),
                Color.parseColor("#7B2D8B"),
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(cx, cy, radius, facePaint)
    canvas.drawCircle(cx, cy, radius, paint(Color.argb(120, 255, 255, 255), thin * 1.2f, Paint.Style.STROKE))
    // White tick marks at all 12 hour positions.
    for (i in 0 until 12) {
        val angle = Math.toRadians((i * 30).toDouble())
        val long = i % 3 == 0
        val r1 = radius - if (long) sizePx * 0.055f else sizePx * 0.035f
        val r2 = radius - sizePx * 0.008f
        canvas.drawLine(
            (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
            (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
            paint(Color.WHITE, if (long) thin * 1.8f else thin * 1.2f, Paint.Style.STROKE),
        )
    }
    analogHands(
        canvas, cx, cy, radius, Color.WHITE, Color.WHITE,
        if (isMinimal) null else gold,
        if (isMinimal) thin * 2.0f else thin * 2.6f,
        if (isMinimal) thin * 1.6f else thin * 2.0f, thin * 1.1f,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(gold, thin * 0.8f, Paint.Style.STROKE))
    return bitmap
}

/**
 * Pixel Signature outline digital: huge stacked HH over MM drawn as
 * outlines only (stroke, no fill) in the accent colour — "or go Bolder!"
 * (Jeetu's reference image 8). RemoteViews TextViews cannot stroke text,
 * so this is drawn on a transparent bitmap.
 */
fun drawPixelOutlineDigital(
    context: Context,
    sizePx: Int,
    accent: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val now = Calendar.getInstance()
    val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
    val minute = "%02d".format(now.get(Calendar.MINUTE))
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    val textSize = when {
        isMinimal -> sizePx * 0.34f
        style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
        else -> sizePx * 0.40f
    }
    val strokeW = when {
        isMinimal -> sizePx * 0.014f
        style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.018f
        else -> sizePx * 0.022f
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        this.style = Paint.Style.STROKE
        strokeWidth = strokeW
        strokeJoin = Paint.Join.ROUND
    }
    val hourY = sizePx * 0.44f
    val minuteY = sizePx * 0.86f
    if (is3d) {
        // Extruded outline: the stroke itself carries the depth — darker
        // outline layers stacked down-right, bright outline face on top.
        drawExtrudedText(canvas, hour, sizePx / 2f, hourY, textPaint, sizePx)
        drawExtrudedText(canvas, minute, sizePx / 2f, minuteY, textPaint, sizePx)
    } else {
        if (style == WidgetHubPrefs.STYLE_SIMPLE) {
            val shadowPaint = Paint(textPaint).apply {
                color = Color.argb(80, 0, 0, 0)
                maskFilter = BlurMaskFilter(sizePx * 0.008f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawText(hour, sizePx / 2f + sizePx * 0.006f, hourY + sizePx * 0.012f, shadowPaint)
            canvas.drawText(minute, sizePx / 2f + sizePx * 0.006f, minuteY + sizePx * 0.012f, shadowPaint)
        }
        canvas.drawText(hour, sizePx / 2f, hourY, textPaint)
        canvas.drawText(minute, sizePx / 2f, minuteY, textPaint)
    }
    return bitmap
}

/**
     * BOLD compass (v1.2 redo - the old one was invisible on the home
     * screen). Two real bugs fixed:
     *  1. The old face was thin black strokes on a transparent bitmap - no
     *     fill, no contrast - so on a busy or dark wallpaper it vanished.
     *     The new face has a frosted white filled circle behind it
     *     (semi-transparent white, so the wallpaper still shows through
     *     faintly), a thick ring, big bold N/E/S/W, degree tick marks, and
     *     a thick needle with a FILLED triangle arrowhead.
     *  2. The old layout used a 0dp + layout_weight ImageView, which
     *     collapses to 0 size on some launchers - only the two TextViews
     *     below it ever showed. The new layout is ONE full-size ImageView
     *     (see drawWindCompassFull): face + speed + direction are all drawn
     *     on a single bitmap, so there is nothing to collapse or squeeze.
     * Needle points where the wind blows TO (from-direction + 180).
     */
    fun drawCompass(context: Context, sizePx: Int, windFromDeg: Float, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.42f
        val thin = sizePx * 0.012f

        // Frosted face: translucent white fill + thick dark ring.
        canvas.drawCircle(cx, cy, radius, paint(Color.parseColor("#E6FFFFFF"), 0f, Paint.Style.FILL))
        canvas.drawCircle(cx, cy, radius, paint(Color.BLACK, thin * 2.6f, Paint.Style.STROKE))
        // Inner hairline ring for depth.
        canvas.drawCircle(cx, cy, radius * 0.86f, paint(Color.parseColor("#33000000"), thin * 0.8f, Paint.Style.STROKE))

        // Degree tick marks: long at 0/90/180/270, short elsewhere.
        for (i in 0 until 36) {
            val angle = Math.toRadians((i * 10).toDouble())
            val long = i % 9 == 0
            val r1 = radius - if (long) sizePx * 0.075f else sizePx * 0.045f
            val r2 = radius - sizePx * 0.012f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                paint(Color.BLACK, if (long) thin * 1.8f else thin, Paint.Style.STROKE),
            )
        }

        // Big bold N / E / S / W, inside the ring.
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = sizePx * 0.115f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val labels = listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0)
        for ((label, deg) in labels) {
            val a = Math.toRadians(deg)
            val r = radius * 0.70f
            canvas.drawText(
                label,
                (cx + r * sin(a)).toFloat(),
                (cy - r * cos(a)).toFloat() + textPaint.textSize * 0.35f,
                textPaint,
            )
        }

        // Needle: thick accent shaft + FILLED triangle arrowhead, pointing
        // where the wind blows towards.
        val toDeg = (windFromDeg + 180f) % 360f
        val a = Math.toRadians(toDeg.toDouble())
        val tipX = (cx + radius * 0.78f * sin(a)).toFloat()
        val tipY = (cy - radius * 0.78f * cos(a)).toFloat()
        val tailX = (cx - radius * 0.38f * sin(a)).toFloat()
        val tailY = (cy + radius * 0.38f * cos(a)).toFloat()
        canvas.drawLine(tipX, tipY, tailX, tailY, paint(accent, thin * 3.4f, Paint.Style.STROKE))
        // Filled arrowhead: tip + two base corners perpendicular to the shaft.
        val headLen = sizePx * 0.11f
        val headHalf = sizePx * 0.045f
        val perp = toDeg + 90.0
        val pa = Math.toRadians(perp)
        val backX = (tipX - headLen * sin(a)).toFloat()
        val backY = (tipY + headLen * cos(a)).toFloat()
        val path = android.graphics.Path().apply {
            moveTo(tipX, tipY)
            lineTo((backX + headHalf * sin(pa)).toFloat(), (backY - headHalf * cos(pa)).toFloat())
            lineTo((backX - headHalf * sin(pa)).toFloat(), (backY + headHalf * cos(pa)).toFloat())
            close()
        }
        canvas.drawPath(path, paint(accent, 0f, Paint.Style.FILL))
        // Tail: small white dot at the back end.
        canvas.drawCircle(tailX, tailY, thin * 1.8f, paint(Color.WHITE, 0f, Paint.Style.FILL))
        canvas.drawCircle(tailX, tailY, thin * 1.8f, paint(accent, thin * 0.9f, Paint.Style.STROKE))
        // Big centre dot.
        canvas.drawCircle(cx, cy, thin * 2.6f, paint(Color.BLACK, 0f, Paint.Style.FILL))
        canvas.drawCircle(cx, cy, thin * 1.2f, paint(Color.WHITE, 0f, Paint.Style.FILL))
        return bitmap
    }

    /**
     * Whole Wind Compass widget on ONE bitmap: bold face on top, speed and
     * direction text below it - so the layout is a single full-size
     * ImageView and nothing can collapse to 0 size (the v1.1 bug). The
     * preview generator draws the same thing (tools/gen_previews.py).
     */
    fun drawWindCompassFull(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        windFromDeg: Float,
        accent: Int,
        speedText: String,
        dirText: String,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Face occupies the top ~72%, text lines below.
        val faceSize = minOf(minOf(widthPx, heightPx), (heightPx * 0.72f).toInt())
        val face = drawCompass(context, faceSize, windFromDeg, accent)
        val faceX = (widthPx - faceSize) / 2f
        canvas.drawBitmap(face, faceX, 0f, null)
        val speedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = heightPx * 0.085f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val dirPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#555555")
            textSize = heightPx * 0.058f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(speedText, widthPx / 2f, heightPx * 0.82f, speedPaint)
        canvas.drawText(dirText, widthPx / 2f, heightPx * 0.93f, dirPaint)
        return bitmap
    }

    /**
     * Pixel Signature stacked digital (v1.2): huge bold HH over MM, drawn on
     * a transparent bitmap so the wallpaper shows through — no box, no
     * block. [fillColor] is the digit fill; [outlineColor] (optional) draws
     * a stroke around each digit first (Crystal Blue = light-blue fill +
     * white outline). Same constants as tools/gen_previews.py.
     */
    /**
     * Retro 8-bit pixel clock — stacked HH over MM drawn as chunky SQUARE
     * pixels from the same 5x7 DOT_FONT grid (Pixel Widgets retro pack
     * style, research 2026-12-05). Amber phosphor on transparent, with a
     * soft offset shadow so the blocks look raised. No box, no colon.
     */
    fun drawRetroPixelClock(
        sizePx: Int,
        pixelColor: Int,
        style: String = WidgetHubPrefs.STYLE_3D,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val pitch = sizePx * 0.062f
        val dot = pitch * 0.82f
        val half = dot / 2f
        val lineW = 11f * pitch
        val startX = (sizePx - lineW) / 2f
        val topHour = sizePx * 0.06f
        val topMinute = topHour + 7f * pitch + sizePx * 0.05f
        fun drawLine(text: String, topY: Float, color: Int, dx: Float, dy: Float) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                this.style = Paint.Style.FILL
            }
            var x = startX + dx
            for (ch in text) {
                val glyph = DOT_FONT[ch] ?: DOT_FONT[' ']!!
                for (row in 0 until 7) {
                    for (col in 0 until 5) {
                        if (glyph[row][col] == '1') {
                            val cx = x + col * pitch
                            val cy = topY + row * pitch + dy
                            canvas.drawRect(cx - half, cy - half, cx + half, cy + half, paint)
                        }
                    }
                }
                x += 6f * pitch
            }
        }
        val shadow = Color.argb(70, 0, 0, 0)
        val dx = sizePx * 0.012f
        val dy = sizePx * 0.014f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        if (is3d) {
            // REAL 3D pixels: soft shadow, then 3 darker-amber extrusion
            // layers stacked down-right, then the bright amber face.
            drawLine(hour, topHour, shadow, dx * 2f, dy * 2f)
            drawLine(minute, topMinute, shadow, dx * 2f, dy * 2f)
            val ex = sizePx * 0.006f
            val ey = sizePx * 0.007f
            for (i in 3 downTo 1) {
                val layerColor = shadeColor(pixelColor, 1f - 0.16f * i)
                drawLine(hour, topHour, layerColor, ex * i, ey * i)
                drawLine(minute, topMinute, layerColor, ex * i, ey * i)
            }
        } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
            drawLine(hour, topHour, shadow, dx, dy)
            drawLine(minute, topMinute, shadow, dx, dy)
        }
        drawLine(hour, topHour, pixelColor, 0f, 0f)
        drawLine(minute, topMinute, pixelColor, 0f, 0f)
        return bitmap
    }

    /**
     * Pixel Signature stacked HH over MM digits. Style "3d" (default):
     * REAL extrusion — soft shadow, stacked darker side layers, gradient
     * top face, top highlight — so the digits read as raised blocks;
     * "simple": flat, one soft shadow, slightly smaller with more
     * whitespace; "minimal": flat, regular weight, smaller still, lots of
     * whitespace. Transparent background in every style — the wallpaper
     * always shows through.
     */
    fun drawPixelSignature(
        context: Context,
        sizePx: Int,
        fillColor: Int,
        outlineColor: Int? = null,
        style: String = com.widgethub.app.WidgetHubPrefs.STYLE_3D,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val cx = sizePx / 2f
        val textSize = when (style) {
            com.widgethub.app.WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            com.widgethub.app.WidgetHubPrefs.STYLE_MINIMAL -> sizePx * 0.34f
            else -> sizePx * 0.40f
        }
        val weight = if (style == com.widgethub.app.WidgetHubPrefs.STYLE_MINIMAL) {
            Typeface.NORMAL
        } else {
            Typeface.BOLD
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, weight)
            textAlign = Paint.Align.CENTER
        }
        val is3d = style == com.widgethub.app.WidgetHubPrefs.STYLE_3D
        if (is3d) {
            // REAL 3D (v1.3): extruded digits — soft shadow, stacked darker
            // side layers, gradient top face, top highlight. Reads from the
            // front, not just a flat shadow.
            drawExtrudedText(canvas, hour, cx, hourY, textPaint, sizePx)
            drawExtrudedText(canvas, minute, cx, minuteY, textPaint, sizePx)
        } else {
            if (style == com.widgethub.app.WidgetHubPrefs.STYLE_SIMPLE) {
                // Simple: flat digits, one soft shadow, no extrusion.
                val shadowPaint = Paint(textPaint).apply {
                    color = android.graphics.Color.argb(90, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.008f, BlurMaskFilter.Blur.NORMAL)
                }
                val dy = sizePx * 0.012f
                val dx = sizePx * 0.006f
                canvas.drawText(hour, cx + dx, hourY + dy, shadowPaint)
                canvas.drawText(minute, cx + dx, minuteY + dy, shadowPaint)
            }
            canvas.drawText(hour, cx, hourY, textPaint)
            canvas.drawText(minute, cx, minuteY, textPaint)
        }
        if (outlineColor != null && style != com.widgethub.app.WidgetHubPrefs.STYLE_MINIMAL) {
            val strokePaint = Paint(textPaint).apply {
                color = outlineColor
                this.style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.022f
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawText(hour, cx, hourY, strokePaint)
            canvas.drawText(minute, cx, minuteY, strokePaint)
        }
        return bitmap
    }

    /**
     * Lighten (factor > 1) or darken (factor < 1) a colour, keeping alpha.
     * Used for the extrusion side layers (each step a touch darker).
     */
    fun shadeColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    /**
     * REAL 3D text (v1.3 — the core fix for "flat from the front"): draws
     * [text] with depth that reads face-on — a soft blurred drop shadow,
     * [layers] stacked extrusion steps down-right (each step darker, like
     * the side of a raised block), a top face with a light-to-base
     * vertical gradient, and a crisp white highlight along the top edge.
     * [textPaint] is used as-is (fill or stroke), centred at ([cx],
     * [baselineY]). [depthPx] is the total extrusion depth.
     */
    fun drawExtrudedText(
        canvas: Canvas,
        text: String,
        cx: Float,
        baselineY: Float,
        textPaint: Paint,
        sizePx: Int,
        layers: Int = 4,
        depthPx: Float = sizePx * 0.03f,
        withShadow: Boolean = true,
        withHighlight: Boolean = true,
    ) {
        val baseColor = textPaint.color
        val textSize = textPaint.textSize
        if (withShadow) {
            val shadowPaint = Paint(textPaint).apply {
                color = Color.argb(110, 0, 0, 0)
                maskFilter = BlurMaskFilter(sizePx * 0.012f, BlurMaskFilter.Blur.NORMAL)
                shader = null
            }
            canvas.drawText(text, cx + depthPx * 1.6f, baselineY + depthPx * 1.6f, shadowPaint)
        }
        if (layers > 0) {
            val dx = depthPx / layers
            val dy = depthPx / layers
            for (i in layers downTo 1) {
                val layerPaint = Paint(textPaint).apply {
                    color = shadeColor(baseColor, 1f - 0.10f * i)
                    shader = null
                    maskFilter = null
                }
                canvas.drawText(text, cx + dx * i, baselineY + dy * i, layerPaint)
            }
        }
        val facePaint = Paint(textPaint).apply {
            shader = LinearGradient(
                0f, baselineY - textSize, 0f, baselineY,
                shadeColor(baseColor, 1.25f), baseColor,
                Shader.TileMode.CLAMP,
            )
            maskFilter = null
        }
        canvas.drawText(text, cx, baselineY, facePaint)
        if (withHighlight) {
            val hiPaint = Paint(textPaint).apply {
                color = Color.argb(40, 255, 255, 255)
                shader = null
                maskFilter = null
            }
            canvas.drawText(text, cx, baselineY - sizePx * 0.008f, hiPaint)
        }
    }

    /**
     * 3D Block Digital — chunky white digits extruded off dark slate blocks,
     * one block per row (HH over MM). The blocks themselves are bevelled:
     * light top edge, dark bottom edge, soft shadow underneath.
     */
    fun drawDigital3DBlock(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.26f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.28f
            else -> sizePx * 0.30f
        }
        val blockW = sizePx * 0.86f
        val blockH = sizePx * 0.36f
        val rows = listOf(
            hour to sizePx * 0.08f,
            minute to sizePx * 0.52f,
        )
        val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, top) in rows) {
            val block = RectF(cx - blockW / 2f, top, cx + blockW / 2f, top + blockH)
            if (!isMinimal) {
                // Block shadow + bevelled dark slate block.
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(90, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawRoundRect(
                    RectF(block.left, block.top + sizePx * 0.02f, block.right, block.bottom + sizePx * 0.02f),
                    sizePx * 0.05f, sizePx * 0.05f, shadowPaint,
                )
                val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#222831")
                }
                canvas.drawRoundRect(block, sizePx * 0.05f, sizePx * 0.05f, blockPaint)
                val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(110, 255, 255, 255)
                    this.style = Paint.Style.STROKE
                    strokeWidth = sizePx * 0.008f
                }
                canvas.drawRoundRect(
                    RectF(block.left + sizePx * 0.008f, block.top + sizePx * 0.008f,
                        block.right - sizePx * 0.008f, block.bottom - sizePx * 0.008f),
                    sizePx * 0.045f, sizePx * 0.045f, bevelPaint,
                )
                // Accent base strip under the block.
                val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetHubPrefs.DEFAULT_ACCENT
                }
                canvas.drawRoundRect(
                    RectF(block.left + sizePx * 0.06f, block.bottom - sizePx * 0.02f,
                        block.right - sizePx * 0.06f, block.bottom + sizePx * 0.01f),
                    sizePx * 0.01f, sizePx * 0.01f, stripPaint,
                )
            }
            val baseline = top + blockH * 0.72f
            if (is3d) {
                drawExtrudedText(canvas, text, cx, baseline, digitPaint, sizePx, layers = 5)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                val shadowPaint = Paint(digitPaint).apply {
                    color = Color.argb(80, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.008f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawText(text, cx + sizePx * 0.006f, baseline + sizePx * 0.01f, shadowPaint)
                canvas.drawText(text, cx, baseline, digitPaint)
            } else {
                val thinPaint = Paint(digitPaint).apply {
                    color = Color.parseColor("#222831")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, baseline, thinPaint)
            }
        }
        return bitmap
    }

    /**
     * Neon 3D Digital — hot-pink neon digits: a blurred glow halo, darker
     * magenta extrusion layers, and a bright almost-white core.
     */
    fun drawNeon3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val neon = Color.parseColor("#FF2E93")
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neon
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (!isMinimal) {
                // Glow halo: same glyphs, blurred, in neon, two passes.
                for ((radius, alpha) in listOf(sizePx * 0.03f to 70, sizePx * 0.014f to 130)) {
                    val glowPaint = Paint(corePaint).apply {
                        color = Color.argb(alpha, Color.red(neon), Color.green(neon), Color.blue(neon))
                        maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawText(text, cx, y, glowPaint)
                }
            }
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, corePaint, sizePx, layers = 4, withShadow = false)
            } else {
                canvas.drawText(text, cx, y, corePaint)
            }
            // Bright core: thin white-pink pass on top so the digits burn.
            val brightPaint = Paint(corePaint).apply {
                color = Color.argb(if (isMinimal) 0 else 150, 255, 255, 255)
            }
            if (!isMinimal) {
                canvas.drawText(text, cx, y - sizePx * 0.004f, brightPaint)
            }
        }
        return bitmap
    }

    /**
     * Glass 3D Digital — 4x2 frosted glass panel (translucent white, top
     * gloss, bright rim, soft shadow) with raised glossy dark digits
     * "10:09" on one line and the date underneath.
     */
    fun drawGlass3DDigital(widthPx: Int, heightPx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = "%02d:%02d".format(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val date = java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(now.time)
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val pad = widthPx * 0.03f
        val panel = RectF(pad, heightPx * 0.08f, widthPx - pad, heightPx * 0.92f)
        val radius = heightPx * 0.12f
        if (!isMinimal) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(90, 0, 0, 0)
                maskFilter = BlurMaskFilter(heightPx * 0.04f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawRoundRect(
                RectF(panel.left, panel.top + heightPx * 0.05f, panel.right, panel.bottom + heightPx * 0.05f),
                radius, radius, shadowPaint,
            )
        }
        val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(if (isMinimal) 30 else 110, 255, 255, 255)
        }
        canvas.drawRoundRect(panel, radius, radius, glassPaint)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 255, 255, 255)
            this.style = Paint.Style.STROKE
            strokeWidth = heightPx * 0.012f
        }
        canvas.drawRoundRect(panel, radius, radius, rimPaint)
        // Top gloss: soft white band across the top of the panel.
        canvas.save()
        canvas.clipRect(panel.left, panel.top, panel.right, panel.top + panel.height() * 0.45f)
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 255, 255, 255)
        }
        canvas.drawRoundRect(panel, radius, radius, glossPaint)
        canvas.restore()
        val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2430")
            textSize = heightPx * 0.52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val timeY = heightPx * 0.58f
        if (is3d) {
            drawExtrudedText(canvas, time, widthPx / 2f, timeY, digitPaint, heightPx, layers = 4)
        } else {
            canvas.drawText(time, widthPx / 2f, timeY, digitPaint)
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#555555")
            textSize = heightPx * 0.13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(date, widthPx / 2f, heightPx * 0.80f, datePaint)
        return bitmap
    }

    /**
     * Metal 3D Digital — brushed-metal digits: silver vertical gradient,
     * white top bevel, dark bottom edge, dark-grey extrusion behind.
     */
    fun drawMetal3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val metal = Color.parseColor("#B9BEC6")
        val metalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = metal
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                // Extrusion in dark steel, no black shadow (metal sits on light).
                val depth = sizePx * 0.028f
                for (i in 4 downTo 1) {
                    val layerPaint = Paint(metalPaint).apply {
                        color = shadeColor(Color.parseColor("#5A5F66"), 1f - 0.08f * i)
                        shader = null
                    }
                    canvas.drawText(text, cx + depth / 4 * i, y + depth / 4 * i, layerPaint)
                }
                // Brushed face: silver gradient, then bevel edges.
                val facePaint = Paint(metalPaint).apply {
                    shader = LinearGradient(
                        0f, y - textSize, 0f, y,
                        Color.parseColor("#F2F3F5"), Color.parseColor("#8F959D"),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawText(text, cx, y, facePaint)
                val topBevel = Paint(metalPaint).apply {
                    color = Color.argb(160, 255, 255, 255)
                    shader = null
                }
                canvas.drawText(text, cx, y - sizePx * 0.006f, topBevel)
                val bottomEdge = Paint(metalPaint).apply {
                    color = Color.argb(120, 40, 42, 48)
                    shader = null
                }
                canvas.drawText(text, cx, y + sizePx * 0.006f, bottomEdge)
                // Re-draw the face so the bevels read as edges, not ghosts.
                canvas.drawText(text, cx, y, facePaint)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                val facePaint = Paint(metalPaint).apply {
                    shader = LinearGradient(
                        0f, y - textSize, 0f, y,
                        Color.parseColor("#EDEEF0"), Color.parseColor("#9AA0A8"),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawText(text, cx, y, facePaint)
            } else {
                val thinPaint = Paint(metalPaint).apply {
                    color = Color.parseColor("#6E737B")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
            }
        }
        return bitmap
    }

    /**
     * Clay 3D Digital — soft pastel clay digits: puffy thick outline in a
     * lighter pastel, peach fill, darker-peach extrusion, big soft shadow.
     */
    fun drawClay3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val clay = Color.parseColor("#FFB59E")
        val clayLight = Color.parseColor("#FFD9CC")
        val clayDark = Color.parseColor("#E88A6D")
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = clay
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                // Big soft shadow under the puffy digits.
                val shadowPaint = Paint(fillPaint).apply {
                    color = Color.argb(70, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.02f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawText(text, cx + sizePx * 0.02f, y + sizePx * 0.03f, shadowPaint)
                // Puffy outline: thick lighter stroke behind the fill.
                val puffPaint = Paint(fillPaint).apply {
                    color = clayLight
                    this.style = Paint.Style.STROKE
                    strokeWidth = sizePx * 0.075f
                    strokeJoin = Paint.Join.ROUND
                }
                // Extrusion in darker clay, then the puffy face on top.
                val depth = sizePx * 0.026f
                for (i in 3 downTo 1) {
                    val layerPaint = Paint(puffPaint).apply {
                        color = clayDark
                        shader = null
                    }
                    canvas.drawText(text, cx + depth / 3 * i, y + depth / 3 * i, layerPaint)
                }
                canvas.drawText(text, cx, y, puffPaint)
                canvas.drawText(text, cx, y, fillPaint)
                // Soft top light on the clay.
                val hiPaint = Paint(fillPaint).apply {
                    color = Color.argb(60, 255, 255, 255)
                }
                canvas.drawText(text, cx, y - sizePx * 0.008f, hiPaint)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                val shadowPaint = Paint(fillPaint).apply {
                    color = Color.argb(60, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawText(text, cx + sizePx * 0.008f, y + sizePx * 0.014f, shadowPaint)
                canvas.drawText(text, cx, y, fillPaint)
            } else {
                val thinPaint = Paint(fillPaint).apply {
                    color = clayDark
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
            }
        }
        return bitmap
    }

    /**
     * Minimal 3D Digital — thin digits with one LONG soft shadow stretching
     * down-right (the whole look is the shadow). Even Minimal keeps a faint
     * long shadow — that is the design of this clock.
     */
    fun drawMinimal3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val shadowLen = when {
            isMinimal -> sizePx * 0.045f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.06f
            else -> sizePx * 0.085f
        }
        val shadowAlpha = if (isMinimal) 45 else 70
        val textSize = when {
            isMinimal -> sizePx * 0.36f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val thinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2430")
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            val shadowPaint = Paint(thinPaint).apply {
                color = Color.argb(shadowAlpha, 0, 0, 0)
                maskFilter = BlurMaskFilter(sizePx * 0.014f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawText(text, cx + shadowLen, y + shadowLen, shadowPaint)
            if (style == WidgetHubPrefs.STYLE_3D) {
                // One subtle extrusion step so the digits lift off the shadow.
                val layerPaint = Paint(thinPaint).apply {
                    color = Color.parseColor("#6E737B")
                }
                canvas.drawText(text, cx + sizePx * 0.006f, y + sizePx * 0.006f, layerPaint)
            }
            canvas.drawText(text, cx, y, thinPaint)
        }
        return bitmap
    }

    /**
     * Aurora 3D Digital — digits with a horizontal aurora gradient
     * (cyan over violet over pink) on the face, deep-violet extrusion
     * and a soft shadow. Simple keeps the gradient flat; Minimal is a
     * thin single-colour violet.
     */
    fun drawAurora3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7C5CFF")
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, basePaint, sizePx, layers = 4)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                canvas.drawText(text, cx, y, basePaint)
            } else {
                val thinPaint = Paint(basePaint).apply {
                    color = Color.parseColor("#8B7CF6")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
                continue
            }
            // Aurora face: horizontal cyan-violet-pink gradient over the
            // extruded (or flat) digits, so the top face shimmers.
            val halfW = basePaint.measureText(text) / 2f
            val auroraPaint = Paint(basePaint).apply {
                shader = LinearGradient(
                    cx - halfW, 0f, cx + halfW, 0f,
                    intArrayOf(
                        Color.parseColor("#22D3EE"),
                        Color.parseColor("#8B5CF6"),
                        Color.parseColor("#F472B6"),
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawText(text, cx, y, auroraPaint)
        }
        return bitmap
    }

    /**
     * Gold 3D Digital — gold digits: a light-to-deep gold gradient face,
     * dark-gold extrusion behind, soft shadow. Distinct from Metal (which
     * is silver). Simple keeps the gradient flat; Minimal is thin dark gold.
     */
    fun drawGold3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9970D")
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, basePaint, sizePx, layers = 4)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                canvas.drawText(text, cx, y, basePaint)
            } else {
                val thinPaint = Paint(basePaint).apply {
                    color = Color.parseColor("#8A6D1B")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
                continue
            }
            // Gold face: pale-gold top fading to deep gold at the bottom.
            val goldPaint = Paint(basePaint).apply {
                shader = LinearGradient(
                    0f, y - textSize, 0f, y,
                    Color.parseColor("#F9E08A"), Color.parseColor("#B8860B"),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawText(text, cx, y, goldPaint)
        }
        return bitmap
    }

    /**
     * Outline Neon 3D Digital — cyan neon OUTLINE digits (stroke, no
     * fill): a blurred glow halo, darker-cyan extrusion layers, and a
     * pale-cyan inner edge. Distinct from Neon (solid pink fill) and
     * from Pixel Outline (accent outline, no glow, no extrusion).
     */
    fun drawOutlineNeon3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val neon = Color.parseColor("#00E5FF")
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neon
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            this.style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.022f
            strokeJoin = Paint.Join.ROUND
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (!isMinimal) {
                // Glow halo: same outline glyphs, blurred, two passes.
                for ((radius, alpha) in listOf(sizePx * 0.03f to 70, sizePx * 0.014f to 130)) {
                    val glowPaint = Paint(outlinePaint).apply {
                        color = Color.argb(alpha, Color.red(neon), Color.green(neon), Color.blue(neon))
                        maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawText(text, cx, y, glowPaint)
                }
            }
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, outlinePaint, sizePx, layers = 4, withShadow = false)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                canvas.drawText(text, cx, y, outlinePaint)
            } else {
                val thinPaint = Paint(outlinePaint).apply {
                    color = Color.parseColor("#0891B2")
                    strokeWidth = sizePx * 0.012f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
            }
            // Bright inner edge: thin pale-cyan stroke on top.
            if (!isMinimal) {
                val brightPaint = Paint(outlinePaint).apply {
                    color = Color.argb(150, 165, 243, 252)
                    strokeWidth = sizePx * 0.008f
                }
                canvas.drawText(text, cx, y - sizePx * 0.004f, brightPaint)
            }
        }
        return bitmap
    }

    /**
     * Wood 3D Digital — warm wood-tone digits: a light-to-deep wood
     * gradient face, a darker wood edge, brown extrusion and a soft
     * shadow. Distinct from Clay (peach, puffy) and Metal (silver).
     * Simple keeps the gradient flat; Minimal is thin dark wood.
     */
    fun drawWood3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B5A2B")
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, basePaint, sizePx, layers = 4)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                canvas.drawText(text, cx, y, basePaint)
            } else {
                val thinPaint = Paint(basePaint).apply {
                    color = Color.parseColor("#6B4423")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
                continue
            }
            // Dark wood edge behind the gradient face.
            val edgePaint = Paint(basePaint).apply {
                color = Color.parseColor("#5D3A17")
                this.style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.02f
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawText(text, cx, y, edgePaint)
            val woodPaint = Paint(basePaint).apply {
                shader = LinearGradient(
                    0f, y - textSize, 0f, y,
                    Color.parseColor("#D9A066"), Color.parseColor("#7A4A21"),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawText(text, cx, y, woodPaint)
        }
        return bitmap
    }

    /**
     * Bitmap size for a Nothing widget from the launcher's real widget
     * options (minWidth/minHeight in dp) — so the black face fills the
     * widget exactly instead of letterboxing (the v1.1 Nothing Music bug:
     * a square bitmap in a wider-than-tall widget left transparent bands
     * and the buttons landed outside the black block). Falls back to the
     * given defaults when no options exist yet.
     */
    fun nothingWidgetSizePx(
        context: Context,
        appWidgetId: Int,
        defaultWdp: Int,
        defaultHdp: Int,
    ): Pair<Int, Int> {
        val manager = AppWidgetManager.getInstance(context)
        val options = manager.getAppWidgetOptions(appWidgetId)
        val density = context.resources.displayMetrics.density
        val wDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defaultWdp)
        val hDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defaultHdp)
        val wPx = (wDp * density).toInt().coerceAtLeast(200)
        val hPx = (hDp * density).toInt().coerceAtLeast(200)
        return wPx to hPx
    }

    /**
     * Thin progress ring on a transparent bitmap.
     * @param fraction 0..1 filled portion (accent arc), the rest is a faint track.
     */
    /**
     * 3D donut ring: soft drop shadow behind the ring, a glossy highlight
     * on the top-left of the progress arc, and a big centre value with a
     * small sub-label — so ring widgets (Storage, Steps, Battery) look
     * raised and premium instead of flat. Transparent background.
     * Used colour = [usedColor] arc, rest = light track.
     */
    fun drawDonut3D(
        sizePx: Int,
        fraction: Float,
        usedColor: Int,
        trackColor: Int = Color.parseColor("#22000000"),
        centerText: String,
        centerSubtext: String = "",
        accent: Int = usedColor,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = sizePx * 0.075f
        val inset = stroke * 0.9f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val shadowRect = RectF(inset, inset + sizePx * 0.012f, sizePx - inset, sizePx - inset + sizePx * 0.012f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            style = Paint.Style.STROKE
            this.strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        // Soft drop shadow (whole ring, offset down a hair).
        canvas.drawArc(shadowRect, 0f, 360f, false, shadowPaint)
        // Track.
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            this.strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)
        // Used arc from 12 o'clock.
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = usedColor
                style = Paint.Style.STROKE
                this.strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(rect, -90f, 360f * clamped, false, arcPaint)
            // Glossy highlight: thin white arc over the top of the used arc.
            val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(90, 255, 255, 255)
                style = Paint.Style.STROKE
                this.strokeWidth = stroke * 0.32f
                strokeCap = Paint.Cap.ROUND
            }
            val glossRect = RectF(
                rect.left, rect.top - stroke * 0.28f,
                rect.right, rect.bottom - stroke * 0.28f,
            )
            canvas.drawArc(glossRect, -90f, (360f * clamped).coerceAtMost(120f), false, glossPaint)
        }
        // Centre value.
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = sizePx * 0.20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#666666")
            textSize = sizePx * 0.075f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val cy = sizePx * (if (centerSubtext.isEmpty()) 0.57f else 0.52f)
        canvas.drawText(centerText, sizePx / 2f, cy, valuePaint)
        if (centerSubtext.isNotEmpty()) {
            canvas.drawText(centerSubtext, sizePx / 2f, sizePx * 0.66f, subPaint)
        }
        return bitmap
    }

    /**
     * Raised glossy circular button (e.g. music play/pause, torch):
     * solid accent disc, soft shadow underneath, white gloss arc across
     * the top — reads as a physical button, not a flat circle.
     */
    fun drawGlossyButton(sizePx: Int, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val r = sizePx * 0.44f
        // Shadow.
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 0, 0, 0)
        }
        canvas.drawCircle(cx, cy + sizePx * 0.03f, r, shadowPaint)
        // Disc.
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawCircle(cx, cy, r, discPaint)
        // Top gloss: soft white ellipse clipped to the top of the disc.
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 255, 255, 255)
        }
        canvas.save()
        canvas.clipRect(0f, 0f, sizePx.toFloat(), cy)
        canvas.drawOval(
            RectF(cx - r * 0.85f, cy - r * 1.15f, cx + r * 0.85f, cy + r * 0.25f),
            glossPaint,
        )
        canvas.restore()
        return bitmap
    }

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
        'J' to arrayOf("00001", "00001", "00001", "00001", "10001", "10001", "01110"),
        'K' to arrayOf("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
        'L' to arrayOf("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
        'M' to arrayOf("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
        'N' to arrayOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
        'O' to arrayOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
        'P' to arrayOf("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
        'Q' to arrayOf("01110", "10001", "10001", "10001", "10101", "10010", "01101"),
        'R' to arrayOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
        'S' to arrayOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
        'T' to arrayOf("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
        'U' to arrayOf("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
        'V' to arrayOf("10001", "10001", "10001", "10001", "01010", "01010", "00100"),
        'W' to arrayOf("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
        'X' to arrayOf("10001", "10001", "01010", "00100", "01010", "10001", "10001"),
        'Y' to arrayOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
        'Z' to arrayOf("11111", "00001", "00010", "00100", "01000", "10000", "11111"),
        '\'' to arrayOf("00100", "00100", "01000", "00000", "00000", "00000", "00000"),
        ',' to arrayOf("00000", "00000", "00000", "00000", "01100", "00100", "01000"),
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
        // v1.2: rounded-square face like the approved preview image (was a
        // circle). The root layout also carries the same black background,
        // so the face always fills the widget.
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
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
        // v1.2: rounded-square face like the approved preview image.
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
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
        // v1.2: rounded-square face like the approved preview image.
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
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
    // v1.2: WidgetHub NO LONGER plays music itself. The in-app local player
    // (MusicPlaybackService + MusicRepository) is deleted. Music widgets
    // only control what is ALREADY playing in another app (Spotify,
    // YT Music, ...) via MediaControlService (notification access).
    // When NOTHING is playing anywhere, tapping a music widget opens the
    // phone's default/local music app (CATEGORY_APP_MUSIC) so the song
    // plays from there — never a dead "NO SONGS" widget, never a fake
    // player. Honest limit (unchanged): widgets can only control what is
    // already playing; they cannot browse Spotify's library or start an
    // arbitrary song — that needs the Spotify Web API + Premium.

    /** True when an external app has an active media session right now. */
    fun useExternal(context: Context): Boolean =
        com.widgethub.app.MediaControlService.hasActiveSession()

    /**
     * Intent that opens the phone's default/local music app. Falls back to
     * a generic audio view intent when no app handles CATEGORY_APP_MUSIC.
     * Used as the tap action whenever nothing is playing anywhere.
     */
    fun openMusicAppIntent(context: Context): Intent {
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
        main.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        val pm = context.packageManager
        if (main.resolveActivity(pm) != null) return main
        val view = Intent(Intent.ACTION_VIEW).apply {
            type = "audio/*"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (view.resolveActivity(pm) != null) return view
        return Intent(context, com.widgethub.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(com.widgethub.app.MainActivity.EXTRA_TAB, "music")
        }
    }

    /** Activity PendingIntent that opens the local music app. */
    fun openMusicAppPendingIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context, requestCode, openMusicAppIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** One PendingIntent for a music button: session active -> a broadcast
     *  back to the widget provider, which forwards it to the active media
     *  session (see MusicWidgetActions); nothing playing -> open the
     *  phone's music app so the song plays from there. */
    fun musicButtonIntent(
        context: Context,
        extAction: String,
        requestCode: Int,
        providerClass: Class<*>,
    ): PendingIntent {
        return if (useExternal(context)) {
            broadcastPendingIntent(context, extAction, requestCode, providerClass)
        } else {
            openMusicAppPendingIntent(context, requestCode)
        }
    }

    /** Everything a music widget needs to draw, from the active session. */
    data class MusicUiState(
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val progress: Int,          // 0..100 (external sessions report no position yet)
        val positionText: String,   // app name of the playing app
        val art: Bitmap?,
        val external: Boolean,
        val hasSongs: Boolean,      // false = nothing playing anywhere
    )

    fun musicUiState(context: Context): MusicUiState {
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
        return MusicUiState(
            title = "Tap to open your music app",
            artist = "Nothing playing right now",
            isPlaying = false, progress = 0, positionText = "",
            art = null, external = false, hasSongs = false,
        )
    }

    /** Re-draw every music widget (used by MediaControlService on every
     *  session change, and after Stop so all of them show "stopped"). */
    fun refreshMusicWidgets(context: Context) {
        MusicWidget.refresh(context)
        SpotifyMusicWidget.refresh(context)
        YtMusicWidget.refresh(context)
        MinimalMusicWidget.refresh(context)
        BannerMusicWidget.refresh(context)
        VinylMusicWidget.refresh(context)
        NothingMusicWidget.refresh(context)
        AodMusicWidget.refresh(context)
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
        // Soft drop shadow so the record looks raised off the widget.
        canvas.drawCircle(
            cx + sizePx * 0.008f, cy + sizePx * 0.016f, radius,
            paint(Color.argb(70, 0, 0, 0), 0f, Paint.Style.FILL),
        )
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
        // Top gloss: light catching the vinyl (no animation — a spinning
        // record redrawn every second would cost battery; the research
        // flags per-second animation as a top complaint).
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(50, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.02f
            strokeCap = Paint.Cap.ROUND
        }
        val glossRect = RectF(cx - radius * 0.96f, cy - radius * 0.96f, cx + radius * 0.96f, cy + radius * 0.96f)
        canvas.drawArc(glossRect, 195f, 110f, false, glossPaint)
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

    // ------------------------------------------------------------------ AOD (v1.4, v1.5)
    // Always On Display style (Jeetu's reference image 1000193981_3_4rlu.jpg):
    // thin white lines and text, red only as a small accent (second hand,
    // progress fill). v1.4 filled these bitmaps BLACK first; v1.5 makes
    // them FULLY TRANSPARENT (Jeetu: black background bilkul nahi aana
    // chahiye) — only the lines/text show, the wallpaper shows through.
    // A soft dark shadow under every line/text keeps thin white readable
    // on a light wallpaper; no filled background is ever drawn. AOD
    // widgets have one fixed minimal style; the 3D/Simple/Minimal style
    // setting does not apply to them.
    fun aodWhite(): Int = Color.WHITE
    fun aodGrey(): Int = Color.parseColor("#AAAAAA")
    fun aodRed(): Int = Color.parseColor("#E53935")

    /** Blank AOD canvas: a fully TRANSPARENT bitmap (v1.5 — no black
     *  fill; a fresh ARGB_8888 bitmap is already all-transparent). */
    private fun aodCanvas(widthPx: Int, heightPx: Int): Bitmap {
        return Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    }

    /** Thin (light-weight) white text paint — the AOD look is thin, not
     *  bold. v1.5: a soft dark shadow under the text, so thin white stays
     *  readable on a light wallpaper (no filled background). */
    private fun aodTextPaint(color: Int, textSize: Float): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            setShadowLayer(
                textSize * 0.06f, textSize * 0.02f, textSize * 0.03f,
                Color.argb(170, 0, 0, 0),
            )
        }

    /** AOD line/shape paint with the same soft dark shadow as the text,
     *  so thin white rings, ticks and hands stay readable on a light
     *  wallpaper. [ref] is the face size in px (sizePx / heightPx of the
     *  bitmap being drawn). */
    private fun aodPaint(color: Int, strokeWidth: Float, style: Paint.Style, ref: Float): Paint =
        paint(color, strokeWidth, style).apply {
            setShadowLayer(ref * 0.008f, ref * 0.004f, ref * 0.005f, Color.argb(170, 0, 0, 0))
        }

    /** AOD 1. Digital Clock — 4x2. Big thin white digits "10:09" on one
     *  line, small grey-white date line underneath. Live time + date. */
    fun drawAodDigital(widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = "%02d:%02d".format(
            now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
        )
        val date = java.text.SimpleDateFormat(
            "EEEE, d MMMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val timePaint = aodTextPaint(Color.WHITE, heightPx * 0.52f)
        canvas.drawText(time, widthPx / 2f, heightPx * 0.56f, timePaint)
        val datePaint = aodTextPaint(aodGrey(), heightPx * 0.11f)
        canvas.drawText(date, widthPx / 2f, heightPx * 0.70f, datePaint)
        return bitmap
    }

    /** AOD 2. Analog Clock — 2x2. Transparent face, thin white ring,
     *  thin white 12/3/6/9 + tick marks, white hour/minute hands, RED
     *  second hand. Soft dark shadow under every line (v1.5). */
    fun drawAodAnalog(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        val thin = sizePx * 0.012f
        canvas.drawCircle(cx, cy, radius, aodPaint(Color.WHITE, thin * 1.2f, Paint.Style.STROKE, sizePx.toFloat()))
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble())
            val long = i % 3 == 0
            val r1 = radius - if (long) sizePx * 0.055f else sizePx * 0.035f
            val r2 = radius - sizePx * 0.008f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                aodPaint(Color.WHITE, if (long) thin * 1.4f else thin, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        // Thin (light-weight) 12 / 3 / 6 / 9 — not bold like the other analogs.
        val numPaint = aodTextPaint(Color.WHITE, sizePx * 0.14f)
        val positions = listOf("12" to 0.0, "3" to 90.0, "6" to 180.0, "9" to 270.0)
        for ((label, deg) in positions) {
            val a = Math.toRadians(deg)
            canvas.drawText(
                label,
                (cx + radius * 0.70f * sin(a)).toFloat(),
                (cy - radius * 0.70f * cos(a)).toFloat() + sizePx * 0.14f * 0.35f,
                numPaint,
            )
        }
        analogHands(
            canvas, cx, cy, radius, Color.WHITE, Color.WHITE, aodRed(),
            thin * 2.0f, thin * 1.5f, thin * 0.9f,
            shadow = true,
        )
        canvas.drawCircle(cx, cy, thin * 1.6f, aodPaint(Color.WHITE, 0f, Paint.Style.FILL, sizePx.toFloat()))
        return bitmap
    }

    /** AOD 3. Date Clock — 4x2. Big thin white OUTLINE digits "05:00"
     *  (stroke only, like the reference), date line underneath. */
    fun drawAodDate(widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = "%02d:%02d".format(
            now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
        )
        val date = java.text.SimpleDateFormat(
            "EEEE, d MMMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val outlinePaint = aodTextPaint(Color.WHITE, heightPx * 0.52f).apply {
            style = Paint.Style.STROKE
            strokeWidth = heightPx * 0.028f
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawText(time, widthPx / 2f, heightPx * 0.56f, outlinePaint)
        val datePaint = aodTextPaint(aodGrey(), heightPx * 0.11f)
        canvas.drawText(date, widthPx / 2f, heightPx * 0.70f, datePaint)
        return bitmap
    }

    /** AOD 4. Music progress strip — 4x1 widget's thin bar: translucent
     *  dark track, RED fill for [progress] (0..100). External sessions report
     *  no position yet, so progress stays 0 until the service reports one. */
    fun drawAodMusicProgress(widthPx: Int, heightPx: Int, progress: Int): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val cy = heightPx / 2f
        val trackH = heightPx * 0.28f
        canvas.drawRect(
            0f, cy - trackH / 2f, widthPx.toFloat(), cy + trackH / 2f,
            // Translucent dark (v1.5): the wallpaper shows faintly
            // through — a solid dark bar would read as a black block.
            aodPaint(Color.parseColor("#80000000"), 0f, Paint.Style.FILL, heightPx.toFloat()),
        )
        val fillW = widthPx * (progress.coerceIn(0, 100) / 100f)
        if (fillW > 0f) {
            canvas.drawRect(
                0f, cy - trackH / 2f, fillW, cy + trackH / 2f,
                aodPaint(aodRed(), 0f, Paint.Style.FILL, heightPx.toFloat()),
            )
        }
        return bitmap
    }

    /** AOD 5. Battery — 2x2. Thin white ring track, RED progress arc,
     *  white % in the centre, "battery" / "charging" underneath. */
    fun drawAodBattery(sizePx: Int, percent: Int, charging: Boolean): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx * 0.46f
        val radius = sizePx * 0.34f
        val thin = sizePx * 0.012f
        canvas.drawCircle(cx, cy, radius, aodPaint(Color.parseColor("#333333"), thin * 1.6f, Paint.Style.STROKE, sizePx.toFloat()))
        if (percent > 0) {
            val arc = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawArc(
                arc, -90f, 360f * (percent.coerceIn(0, 100) / 100f), false,
                aodPaint(aodRed(), thin * 1.6f, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        val pctPaint = aodTextPaint(Color.WHITE, sizePx * 0.17f)
        canvas.drawText(
            if (percent >= 0) "$percent%" else "—",
            cx, cy + sizePx * 0.17f * 0.35f, pctPaint,
        )
        val labelPaint = aodTextPaint(aodGrey(), sizePx * 0.07f)
        canvas.drawText(
            if (charging) "charging" else "battery",
            cx, sizePx * 0.88f, labelPaint,
        )
        return bitmap
    }

    /** AOD 6. Notes — 2x2. Thin white hairline rounded frame, small
     *  "NOTES" header, the first three saved notes in thin white text
     *  (wrapped, bullet "• " prefix). Same notes + empty state as the
     *  normal Notes widget; tap opens the same editor. */
    fun drawAodNotes(widthPx: Int, heightPx: Int, notes: List<String>): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val pad = widthPx * 0.07f
        val thin = widthPx * 0.006f
        val frame = RectF(pad, pad, widthPx - pad, heightPx - pad)
        canvas.drawRoundRect(
            frame, widthPx * 0.04f, widthPx * 0.04f,
            aodPaint(Color.WHITE, thin * 1.6f, Paint.Style.STROKE, widthPx.toFloat()),
        )
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = aodGrey()
            textSize = heightPx * 0.055f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        var y = pad + heightPx * 0.085f
        canvas.drawText("NOTES", pad * 1.5f, y, headerPaint)
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = heightPx * 0.062f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        val allEmpty = notes.all { it.isBlank() }
        val maxW = widthPx - pad * 3f
        y += heightPx * 0.10f
        for (i in 0 until 3) {
            val raw = notes.getOrNull(i) ?: ""
            val text = when {
                raw.isNotBlank() -> "• $raw"
                allEmpty && i == 0 -> "Tap to add notes"
                else -> "—"
            }
            // Manual wrap: breakText keeps long notes inside the frame.
            var rest = text
            var lines = 0
            while (rest.isNotEmpty() && lines < 2) {
                val count = notePaint.breakText(rest, true, maxW, null).coerceAtLeast(1)
                val line = rest.substring(0, count)
                canvas.drawText(line, pad * 1.5f, y, notePaint)
                y += heightPx * 0.085f
                rest = rest.substring(count).trimStart()
                lines++
            }
            y += heightPx * 0.02f
            if (y > heightPx - pad * 1.5f) break
        }
        return bitmap
    }

    /** AOD 7. Moon Ring — 2x2. Thin white outer ring with 12 tick marks
     *  (a date dial), the real moon in the centre (same lunar-cycle math
     *  as drawMoon, the unlit part punched out transparent so the moon
     *  reads as a crescent), phase name + illumination below. */
    fun drawAodMoonRing(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx * 0.44f
        val radius = sizePx * 0.36f
        val thin = sizePx * 0.012f
        canvas.drawCircle(cx, cy, radius, aodPaint(Color.WHITE, thin * 1.2f, Paint.Style.STROKE, sizePx.toFloat()))
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble())
            val long = i % 3 == 0
            val r1 = radius - if (long) sizePx * 0.045f else sizePx * 0.03f
            val r2 = radius - sizePx * 0.006f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                aodPaint(Color.WHITE, if (long) thin * 1.4f else thin, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        val (name, illumination, age) = moonPhaseInfo()
        val fraction = illumination / 100.0
        val synodic = 29.530588853
        val moonR = radius * 0.52f
        canvas.drawCircle(cx, cy, moonR, aodPaint(Color.parseColor("#EDE8D6"), 0f, Paint.Style.FILL, sizePx.toFloat()))
        // Dark side punched out with CLEAR (v1.5): the wallpaper shows
        // through the unlit part, so the moon reads as a crescent — no
        // black blob on the home screen.
        val t = (moonR * (2 * fraction - 1)).toFloat()
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        if (age < synodic / 2) {
            canvas.drawOval(RectF(cx - moonR, cy - moonR, cx - t, cy + moonR), shadowPaint)
        } else {
            canvas.drawOval(RectF(cx + t, cy - moonR, cx + moonR, cy + moonR), shadowPaint)
        }
        canvas.drawCircle(cx, cy, moonR, aodPaint(Color.parseColor("#CFC8B4"), thin * 0.8f, Paint.Style.STROKE, sizePx.toFloat()))
        val namePaint = aodTextPaint(Color.WHITE, sizePx * 0.075f)
        canvas.drawText(name, cx, sizePx * 0.86f, namePaint)
        val illumPaint = aodTextPaint(aodGrey(), sizePx * 0.055f)
        canvas.drawText("$illumination% lit tonight", cx, sizePx * 0.94f, illumPaint)
        return bitmap
    }

    /** AOD 8. Blob Analog — 2x2. Scalloped blob OUTLINE (wavy circle,
     *  like the reference — v1.5: no fill, the old solid navy face read
     *  as a black block), "Sat 05" white text on top, thick white hour
     *  hand + light-grey minute hand, one small grey dot at 9 o'clock. */
    fun drawAodBlobAnalog(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.42f
        val thin = sizePx * 0.012f
        val blob = scallopedPath(cx, cy, radius, 7, sizePx * 0.045f)
        // Outline only (v1.5): the old solid navy fill read as a black
        // block on the home screen.
        canvas.drawPath(blob, aodPaint(Color.WHITE, thin * 1.6f, Paint.Style.STROKE, sizePx.toFloat()))
        val now = Calendar.getInstance()
        val day = java.text.SimpleDateFormat(
            "EEE", java.util.Locale.getDefault(),
        ).format(now.time).replaceFirstChar { it.uppercaseChar() }
        val date = "%02d".format(now.get(Calendar.DAY_OF_MONTH))
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.085f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.save()
        canvas.rotate(-9f, cx, cy - radius * 0.52f)
        canvas.drawText("$day $date", cx, cy - radius * 0.52f, labelPaint)
        canvas.restore()
        // Small grey dot at 9 o'clock.
        canvas.drawCircle(
            cx - radius * 0.72f, cy, sizePx * 0.028f,
            aodPaint(Color.parseColor("#9AA3B2"), 0f, Paint.Style.FILL, sizePx.toFloat()),
        )
        analogHands(
            canvas, cx, cy, radius, Color.WHITE, Color.parseColor("#C7CDD6"), null,
            thin * 3.4f, thin * 3.4f, thin,
            shadow = true,
        )
        return bitmap
    }

    /** AOD 9. Bold Condensed Date — 2x2. Very large condensed bold digits
     *  "10 08" (hour white, minute grey-blue), "SATURDAY" below, "12/5"
     *  below that — all left-aligned, stacked. Condensed look via the
     *  system sans-serif-condensed family + a horizontal squeeze. */
    fun drawAodBoldCondensedDate(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val dayName = java.text.SimpleDateFormat(
            "EEEE", java.util.Locale.getDefault(),
        ).format(now.time).uppercase(java.util.Locale.getDefault())
        val monthDay = "%d/%d".format(
            now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH),
        )
        val x = sizePx * 0.08f
        fun condensed(color: Int, textSize: Float): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                this.textSize = textSize
                typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
                textAlign = Paint.Align.LEFT
                textScaleX = 0.72f
                setShadowLayer(textSize * 0.06f, textSize * 0.02f, textSize * 0.03f, Color.argb(170, 0, 0, 0))
            }
        val timeSize = sizePx * 0.31f
        val hourPaint = condensed(Color.WHITE, timeSize)
        val minutePaint = condensed(Color.parseColor("#9FB3C0"), timeSize)
        val hourW = hourPaint.measureText(hour)
        val gap = sizePx * 0.03f
        canvas.drawText(hour, x, sizePx * 0.34f, hourPaint)
        canvas.drawText(minute, x + hourW + gap, sizePx * 0.34f, minutePaint)
        val dayPaint = condensed(Color.WHITE, sizePx * 0.17f)
        canvas.drawText(dayName, x, sizePx * 0.52f, dayPaint)
        val datePaint = condensed(Color.WHITE, sizePx * 0.17f)
        canvas.drawText(monthDay, x, sizePx * 0.70f, datePaint)
        return bitmap
    }

    /** AOD 10. Playful Hand-Drawn — 4x2. Big cream digits "10:08" tilted
     *  -6 degrees, "DECEMBER" top right, the date "5" inside a light
     *  circle with a little hand-drawn swoosh, "TODAY IS SATURDAY" in a
     *  tilted light pill bottom left. Sketchy feel via the tilt, the
     *  double-stroke digits and the wobbly pill (same hand-drawn language
     *  as the app's 3D Sketch style). */
    fun drawAodPlayfulHanddrawn(widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = "%02d:%02d".format(
            now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
        )
        val month = java.text.SimpleDateFormat(
            "MMMM", java.util.Locale.getDefault(),
        ).format(now.time).uppercase(java.util.Locale.getDefault())
        val dayName = java.text.SimpleDateFormat(
            "EEEE", java.util.Locale.getDefault(),
        ).format(now.time).uppercase(java.util.Locale.getDefault())
        val dayNum = now.get(Calendar.DAY_OF_MONTH).toString()
        val cream = Color.parseColor("#FFF6E0")
        val pillGrey = Color.parseColor("#C9D6E0")
        // Big cream digits, tilted, double-stroked for a hand-drawn wobble.
        val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cream
            textSize = heightPx * 0.52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.save()
        canvas.rotate(-6f, widthPx * 0.46f, heightPx * 0.52f)
        canvas.drawText(time, widthPx * 0.46f + heightPx * 0.008f, heightPx * 0.58f + heightPx * 0.010f,
            Paint(digitPaint).apply { color = Color.parseColor("#D8CDB2") })
        canvas.drawText(time, widthPx * 0.46f, heightPx * 0.58f, digitPaint)
        canvas.restore()
        // "DECEMBER" top right.
        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pillGrey
            textSize = heightPx * 0.13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText(month, widthPx * 0.96f, heightPx * 0.18f, monthPaint)
        // Date circle top right + little hand-drawn swoosh arc beside it.
        val circleCx = widthPx * 0.88f
        val circleCy = heightPx * 0.44f
        val circleR = heightPx * 0.14f
        canvas.drawCircle(circleCx, circleCy, circleR, aodPaint(pillGrey, 0f, Paint.Style.FILL, heightPx.toFloat()))
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = heightPx * 0.17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(dayNum, circleCx, circleCy + heightPx * 0.17f * 0.35f, numPaint)
        val swoosh = RectF(
            circleCx - circleR * 1.7f, circleCy - circleR * 1.1f,
            circleCx - circleR * 0.7f, circleCy + circleR * 1.3f,
        )
        canvas.drawArc(swoosh, 200f, 110f, false,
            aodPaint(pillGrey, heightPx * 0.012f, Paint.Style.STROKE, heightPx.toFloat()))
        // "TODAY IS" small above the pill, pill bottom left, both tilted.
        canvas.save()
        canvas.rotate(-6f, widthPx * 0.22f, heightPx * 0.80f)
        val todayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pillGrey
            textSize = heightPx * 0.075f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText("TODAY IS", widthPx * 0.05f, heightPx * 0.70f, todayPaint)
        val pill = RectF(
            widthPx * 0.03f, heightPx * 0.74f,
            widthPx * 0.42f, heightPx * 0.92f,
        )
        canvas.drawRoundRect(pill, heightPx * 0.09f, heightPx * 0.09f,
            aodPaint(pillGrey, 0f, Paint.Style.FILL, heightPx.toFloat()))
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = heightPx * 0.10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(dayName, pill.centerX(), heightPx * 0.74f + heightPx * 0.125f, pillPaint)
        canvas.restore()
        return bitmap
    }

    /** AOD 11. Serif Stacked — 2x2. Small "Sat, 5 Dec" top left, large
     *  elegant serif digits stacked and centre-aligned — "10" light
     *  blue-grey, "08" light beige/pink. System serif, no custom font. */
    fun drawAodSerifStacked(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val date = java.text.SimpleDateFormat(
            "EEE, d MMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val datePaint = aodTextPaint(Color.WHITE, sizePx * 0.06f).apply {
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(date, sizePx * 0.08f, sizePx * 0.11f, datePaint)
        val cx = sizePx / 2f
        val serifSize = sizePx * 0.38f
        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9D6E0")
            textSize = serifSize
            typeface = Typeface.SERIF
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        val minutePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8D8D0")
            textSize = serifSize
            typeface = Typeface.SERIF
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText(hour, cx, sizePx * 0.54f, hourPaint)
        canvas.drawText(minute, cx, sizePx * 0.92f, minutePaint)
        return bitmap
    }

    /** AOD 12. Chunky Numerals Analog — 2x2. Big chunky rounded digits
     *  "12, 3, 6, 9" in light grey with a soft darker-grey offset shadow,
     *  thick white hour/minute hands, thin cream second hand, "Sat, 5 Dec"
     *  top left. */
    fun drawAodChunkyNumerals(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val date = java.text.SimpleDateFormat(
            "EEE, d MMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val datePaint = aodTextPaint(Color.WHITE, sizePx * 0.06f).apply {
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(date, sizePx * 0.08f, sizePx * 0.11f, datePaint)
        val cx = sizePx / 2f
        val cy = sizePx * 0.56f
        val ringR = sizePx * 0.28f
        val thin = sizePx * 0.012f
        // Chunky rounded numerals: darker offset "shadow" layer first,
        // then the light-grey face — reads as soft depth on any wallpaper.
        val numSize = sizePx * 0.24f
        fun numeralPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = numSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val shadowPaint = numeralPaint(Color.parseColor("#5A6470"))
        val facePaint = numeralPaint(Color.parseColor("#C9D2DC"))
        val dx = sizePx * 0.012f
        val dy = sizePx * 0.014f
        val positions = listOf("12" to 0.0, "3" to 90.0, "6" to 180.0, "9" to 270.0)
        for ((label, deg) in positions) {
            val a = Math.toRadians(deg)
            val x = (cx + ringR * sin(a)).toFloat()
            val y = (cy - ringR * cos(a)).toFloat() + numSize * 0.35f
            canvas.drawText(label, x + dx, y + dy, shadowPaint)
            canvas.drawText(label, x, y, facePaint)
        }
        // Hands: thick white hour/minute, thin cream second. Lengths are
        // relative to the numeral ring, not the full face.
        val hour = now.get(Calendar.HOUR) % 12
        val minute = now.get(Calendar.MINUTE)
        val second = now.get(Calendar.SECOND)
        fun hand(angleDeg: Double, length: Float, width: Float, color: Int) {
            val a = Math.toRadians(angleDeg)
            canvas.drawLine(
                cx, cy,
                (cx + length * sin(a)).toFloat(), (cy - length * cos(a)).toFloat(),
                aodPaint(color, width, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        hand((hour + minute / 60.0) * 30.0, ringR * 0.55f, thin * 3.0f, Color.WHITE)
        hand((minute + second / 60.0) * 6.0, ringR * 0.72f, thin * 3.0f, Color.WHITE)
        hand(second * 6.0, ringR * 0.75f, thin * 0.9f, Color.parseColor("#FFF3D6"))
        canvas.drawCircle(cx, cy, thin * 1.4f, aodPaint(Color.parseColor("#9AA3B2"), 0f, Paint.Style.FILL, sizePx.toFloat()))
        return bitmap
    }

    /** AOD 13. Binary Clock — 2x2. HH:MM as dots: 4 columns (hour tens,
     *  hour ones, minute tens, minute ones) x 4 rows (8/4/2/1). Lit dots
     *  are solid white, unlit dots are dim grey outlines. Small HRS/MIN
     *  labels underneath. Transparent, like every AOD face (v1.5). */
    fun drawAodBinaryClock(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val digits = intArrayOf(
            now.get(Calendar.HOUR_OF_DAY) / 10,
            now.get(Calendar.HOUR_OF_DAY) % 10,
            now.get(Calendar.MINUTE) / 10,
            now.get(Calendar.MINUTE) % 10,
        )
        val dotR = sizePx * 0.052f
        val colXs = floatArrayOf(0.20f, 0.40f, 0.60f, 0.80f)
        val rowYs = floatArrayOf(0.20f, 0.38f, 0.56f, 0.74f)
        val bits = intArrayOf(8, 4, 2, 1)
        for (col in 0 until 4) {
            for (row in 0 until 4) {
                val lit = (digits[col] and bits[row]) != 0
                val x = sizePx * colXs[col]
                val y = sizePx * rowYs[row]
                if (lit) {
                    canvas.drawCircle(x, y, dotR, aodPaint(Color.WHITE, 0f, Paint.Style.FILL, sizePx.toFloat()))
                } else {
                    canvas.drawCircle(
                        x, y, dotR,
                        aodPaint(Color.parseColor("#444444"), sizePx * 0.006f, Paint.Style.STROKE, sizePx.toFloat()),
                    )
                }
            }
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = aodGrey()
            textSize = sizePx * 0.05f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText("HRS", sizePx * 0.30f, sizePx * 0.92f, labelPaint)
        canvas.drawText("MIN", sizePx * 0.70f, sizePx * 0.92f, labelPaint)
        return bitmap
    }

    // Word-clock grid: rows of words; the phrase for the current time is
    // drawn white, every other word dim grey. Minutes are rounded to the
    // nearest 5 ("IT IS TEN PAST TEN", "IT IS HALF PAST TEN",
    // "IT IS QUARTER TO ELEVEN", "IT IS TEN O'CLOCK").
    private val WORD_CLOCK_GRID = listOf(
        listOf("IT", "IS"),
        listOf("FIVE", "TEN"),
        listOf("QUARTER", "TWENTY"),
        listOf("HALF", "PAST", "TO"),
        listOf("ONE", "TWO", "THREE", "FOUR"),
        listOf("FIVE", "SIX", "SEVEN", "EIGHT"),
        listOf("NINE", "TEN", "ELEVEN", "TWELVE"),
        listOf("O'CLOCK"),
    )

    /** Active (row, col) cells of the word-clock grid for the given time. */
    private fun wordClockActive(hour24: Int, minute: Int): Set<Pair<Int, Int>> {
        val active = mutableSetOf(0 to 0, 0 to 1) // IT IS
        val roundedRaw = (minute + 2) / 5 * 5 // 0..60 (60 = next hour)
        val rounded = roundedRaw % 60
        var hour12 = hour24 % 12
        if (hour12 == 0) hour12 = 12
        // "TO" times and a round-up to the next hour (e.g. 10:58 -> 11:00)
        // both use the next hour.
        if (roundedRaw >= 60 || (rounded != 0 && rounded > 30)) {
            hour12 = hour12 % 12 + 1
        }
        val hourCell = when (hour12) {
            1 -> 4 to 0
            2 -> 4 to 1
            3 -> 4 to 2
            4 -> 4 to 3
            5 -> 5 to 0
            6 -> 5 to 1
            7 -> 5 to 2
            8 -> 5 to 3
            9 -> 6 to 0
            10 -> 6 to 1
            11 -> 6 to 2
            else -> 6 to 3 // 12
        }
        when (rounded) {
            0 -> active.addAll(listOf(hourCell, 7 to 0)) // O'CLOCK
            5 -> active.addAll(listOf(1 to 0, 3 to 1, hourCell)) // FIVE PAST
            10 -> active.addAll(listOf(1 to 1, 3 to 1, hourCell)) // TEN PAST
            15 -> active.addAll(listOf(2 to 0, 3 to 1, hourCell)) // QUARTER PAST
            20 -> active.addAll(listOf(2 to 1, 3 to 1, hourCell)) // TWENTY PAST
            25 -> active.addAll(listOf(2 to 1, 1 to 0, 3 to 1, hourCell)) // TWENTY FIVE PAST
            30 -> active.addAll(listOf(3 to 0, 3 to 1, hourCell)) // HALF PAST
            35 -> active.addAll(listOf(2 to 1, 1 to 0, 3 to 2, hourCell)) // TWENTY FIVE TO
            40 -> active.addAll(listOf(2 to 1, 3 to 2, hourCell)) // TWENTY TO
            45 -> active.addAll(listOf(2 to 0, 3 to 2, hourCell)) // QUARTER TO
            50 -> active.addAll(listOf(1 to 1, 3 to 2, hourCell)) // TEN TO
            55 -> active.addAll(listOf(1 to 0, 3 to 2, hourCell)) // FIVE TO
        }
        return active
    }

    /** AOD 14. Word Clock — 4x2. "IT IS TEN PAST TEN" in a word grid on
     *  a transparent face: the words of the current time are bright white,
     *  the rest dim grey. Soft dark shadow under every word (v1.5). */
    fun drawAodWordClock(widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val active = wordClockActive(
            now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
        )
        val textSize = heightPx * 0.085f
        val rowH = heightPx / WORD_CLOCK_GRID.size.toFloat()
        val padX = widthPx * 0.06f
        // Fixed 4-column grid (each word left-aligned in its column), so
        // short rows like "IT IS" do not stretch to opposite edges.
        val colW = (widthPx - padX * 2f) / 4f
        for ((row, words) in WORD_CLOCK_GRID.withIndex()) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
                setShadowLayer(textSize * 0.06f, textSize * 0.02f, textSize * 0.03f, Color.argb(170, 0, 0, 0))
            }
            val baseline = row * rowH + rowH * 0.72f
            for ((col, word) in words.withIndex()) {
                paint.color = if (active.contains(row to col)) Color.WHITE
                    else Color.parseColor("#2E2E2E")
                canvas.drawText(word, padX + col * colW, baseline, paint)
            }
        }
        return bitmap
    }

    /** AOD 15. Edge Clock — 4x2. Big thin-line digital time, left-aligned
     *  edge to edge, small date line + battery line underneath.
     *  Transparent (v1.5). Unlike AOD Digital (centred, date only), this
     *  one is left-aligned and adds the battery state. */
    fun drawAodEdgeClock(widthPx: Int, heightPx: Int, percent: Int, charging: Boolean): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = "%02d:%02d".format(
            now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
        )
        val date = java.text.SimpleDateFormat(
            "EEEE, d MMMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val x = widthPx * 0.07f
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = heightPx * 0.52f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText(time, x, heightPx * 0.54f, timePaint)
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = aodGrey()
            textSize = heightPx * 0.10f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText(date, x, heightPx * 0.74f, datePaint)
        val batteryText = if (percent >= 0) {
            "$percent% · ${if (charging) "charging" else "battery"}"
        } else {
            "battery —"
        }
        canvas.drawText(batteryText, x, heightPx * 0.90f, datePaint)
        return bitmap
    }

    // ------------------------------------------------- sunrise / moon pro (v1.4)
    // Transparent widgets (dark ink on the wallpaper, like the other
    // non-AOD widgets) — NOT black. Sunrise/sunset are computed on-device
    // by SunriseCalculator (NOAA solar-position math, no network, no
    // location permission — stored weather lat/lon, default New Delhi).

    /** Sunrise/Sunset — 4x2, transparent. A sun arc over a horizon line,
     *  the sun dot placed along the arc by the current time, sunrise time
     *  left, sunset time right, daylight length underneath. */
    fun drawSunriseSunset(
        widthPx: Int,
        heightPx: Int,
        sunriseMs: Long,
        sunsetMs: Long,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val nowMs = System.currentTimeMillis()
        val fmt = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
        val cx = widthPx / 2f
        val horizonY = heightPx * 0.62f
        val arcR = widthPx * 0.28f
        val thin = heightPx * 0.014f
        if (sunriseMs <= 0L || sunsetMs <= 0L || sunsetMs <= sunriseMs) {
            val msgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor()
                textSize = heightPx * 0.09f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "Sun does not rise / set today", cx, heightPx * 0.5f, msgPaint,
            )
            return bitmap
        }
        // Arc: semicircle over the horizon.
        val arcRect = RectF(cx - arcR, horizonY - arcR, cx + arcR, horizonY + arcR)
        canvas.drawArc(
            arcRect, 180f, 180f, false,
            paint(inkColor(), thin, Paint.Style.STROKE),
        )
        // Horizon line.
        canvas.drawLine(
            widthPx * 0.08f, horizonY, widthPx * 0.92f, horizonY,
            paint(Color.parseColor("#888888"), thin * 0.8f, Paint.Style.STROKE),
        )
        // Sun dot along the arc by the time of day (dim grey when the sun
        // is below the horizon — before sunrise or after sunset).
        val fraction = ((nowMs - sunriseMs).toDouble() /
            (sunsetMs - sunriseMs).toDouble()).coerceIn(0.0, 1.0)
        val sunUp = nowMs in sunriseMs..sunsetMs
        val angle = Math.toRadians(180.0 + 180.0 * fraction)
        val sunX = (cx + arcR * cos(angle)).toFloat()
        val sunY = (horizonY + arcR * sin(angle)).toFloat()
        canvas.drawCircle(
            sunX, sunY, heightPx * 0.055f,
            paint(
                if (sunUp) WidgetHubPrefs.DEFAULT_ACCENT else Color.parseColor("#AAAAAA"),
                0f, Paint.Style.FILL,
            ),
        )
        // Times + labels.
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary()
            textSize = heightPx * 0.062f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor()
            textSize = heightPx * 0.115f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SUNRISE", widthPx * 0.16f, heightPx * 0.78f, labelPaint)
        canvas.drawText(fmt.format(java.util.Date(sunriseMs)), widthPx * 0.16f, heightPx * 0.92f, timePaint)
        canvas.drawText("SUNSET", widthPx * 0.84f, heightPx * 0.78f, labelPaint)
        canvas.drawText(fmt.format(java.util.Date(sunsetMs)), widthPx * 0.84f, heightPx * 0.92f, timePaint)
        val daylightMs = sunsetMs - sunriseMs
        val hours = (daylightMs / 3600000).toInt()
        val mins = ((daylightMs % 3600000) / 60000).toInt()
        canvas.drawText(
            "Daylight ${hours}h ${mins}m", cx, heightPx * 0.92f, labelPaint,
        )
        return bitmap
    }

    /** Moon Phase Pro — 4x2, transparent. Bigger and fuller than the
     *  2x2 Moon Phase widget: a large moon disc on the left (same
     *  lunar-cycle math as drawMoon) and phase name + illumination +
     *  moon age in days on the right. */
    fun drawMoonPhasePro(context: Context, widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val (name, illumination, age) = moonPhaseInfo()
        val moonSize = (heightPx * 0.92f).toInt()
        val moon = drawMoon(context, moonSize)
        canvas.drawBitmap(moon, widthPx * 0.04f, heightPx * 0.04f, null)
        val textX = widthPx * 0.48f
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor()
            textSize = heightPx * 0.10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary()
            textSize = heightPx * 0.095f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(name, textX, heightPx * 0.34f, namePaint)
        canvas.drawText("$illumination% lit tonight", textX, heightPx * 0.56f, subPaint)
        canvas.drawText(
            "Age %.1f days".format(age), textX, heightPx * 0.76f, subPaint,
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
