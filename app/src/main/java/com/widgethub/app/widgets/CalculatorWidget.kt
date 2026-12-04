package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import androidx.core.content.edit
import kotlin.math.roundToLong

/**
 * Tools 3. Calculator — 3×3. A real working calculator ON the widget:
 * digits, + − × ÷, =, C and backspace. State lives in prefs, so the
 * display survives a reboot. Evaluates left-to-right, one pending
 * operation at a time (like a pocket calculator).
 */
class CalculatorWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_KEY) {
            val key = intent.getStringExtra(EXTRA_KEY) ?: ""
            if (key.isNotEmpty()) {
                press(context, key)
                refresh(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_KEY = "com.widgethub.app.tools.CALC_KEY"
        const val EXTRA_KEY = "key"

        private fun prefs(context: Context) = WidgetHubPrefs.prefs(context)

        private fun format(value: Double): String {
            if (value.isNaN() || value.isInfinite()) return "Error"
            val rounded = (value * 1e10).roundToLong() / 1e10
            val text = if (rounded == rounded.toLong().toDouble()) {
                rounded.toLong().toString()
            } else {
                rounded.toString()
            }
            return text.take(12)
        }

        private fun applyOp(acc: Double, op: String, value: Double): Double = when (op) {
            "+" -> acc + value
            "−" -> acc - value
            "×" -> acc * value
            "÷" -> if (value == 0.0) Double.NaN else acc / value
            else -> value
        }

        /** One key press against the stored state. */
        fun press(context: Context, key: String) {
            val p = prefs(context)
            var display = p.getString(WidgetHubPrefs.KEY_CALC_DISPLAY, "0") ?: "0"
            var acc = p.getFloat(WidgetHubPrefs.KEY_CALC_ACC, 0f).toDouble()
            var op = p.getString(WidgetHubPrefs.KEY_CALC_OP, "") ?: ""
            var fresh = p.getBoolean(WidgetHubPrefs.KEY_CALC_FRESH, true)
            when (key) {
                "C" -> {
                    display = "0"; acc = 0.0; op = ""; fresh = true
                }
                "⌫" -> {
                    display = if (display.length > 1) display.dropLast(1) else "0"
                    fresh = false
                }
                "=", "+", "−", "×", "÷" -> {
                    val value = display.toDoubleOrNull() ?: 0.0
                    if (op.isNotEmpty() && !fresh) {
                        acc = applyOp(acc, op, value)
                        display = format(acc)
                    } else {
                        acc = value
                    }
                    op = if (key == "=") "" else key
                    if (key == "=") display = format(acc)
                    fresh = true
                }
                "." -> {
                    if (fresh) { display = "0."; fresh = false }
                    else if (!display.contains(".")) display += "."
                }
                else -> { // digit or "00"
                    if (fresh) { display = key; fresh = false }
                    else if (display.length < 12) display += key
                    if (display == "00") display = "0"
                }
            }
            p.edit {
                putString(WidgetHubPrefs.KEY_CALC_DISPLAY, display)
                putFloat(WidgetHubPrefs.KEY_CALC_ACC, acc.toFloat())
                putString(WidgetHubPrefs.KEY_CALC_OP, op)
                putBoolean(WidgetHubPrefs.KEY_CALC_FRESH, fresh)
            }
        }

        fun refresh(context: Context) {
            val display = WidgetHubPrefs.prefs(context)
                .getString(WidgetHubPrefs.KEY_CALC_DISPLAY, "0") ?: "0"
            val views = RemoteViews(context.packageName, R.layout.widget_calculator)
            views.setTextViewText(R.id.calc_display, display)
            views.setTextColor(R.id.calc_display, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.calc_display, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 24f),
            )
            val keys = mapOf(
                R.id.calc_c to "C", R.id.calc_div to "÷", R.id.calc_mul to "×",
                R.id.calc_sub to "−", R.id.calc_7 to "7", R.id.calc_8 to "8",
                R.id.calc_9 to "9", R.id.calc_add to "+", R.id.calc_4 to "4",
                R.id.calc_5 to "5", R.id.calc_6 to "6", R.id.calc_eq to "=",
                R.id.calc_1 to "1", R.id.calc_2 to "2", R.id.calc_3 to "3",
                R.id.calc_dot to ".", R.id.calc_0 to "0", R.id.calc_00 to "00",
                R.id.calc_back to "⌫", R.id.calc_eq2 to "=",
            )
            var code = 410
            for ((viewId, key) in keys) {
                views.setOnClickPendingIntent(
                    viewId,
                    WidgetUtils.broadcastPendingIntent(
                        context, ACTION_KEY, code++, CalculatorWidget::class.java,
                    ) { putExtra(EXTRA_KEY, key) },
                )
            }
            WidgetUtils.updateAll(context, CalculatorWidget::class.java, views)
        }
    }
}
