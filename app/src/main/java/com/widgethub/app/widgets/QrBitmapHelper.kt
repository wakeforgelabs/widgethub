package com.widgethub.app.widgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrBitmapHelper {

    fun generateQrCardBitmap(
        payload: String,
        title: String,
        subtitle: String = "",
        sizePx: Int = 512,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Rounded white card so GPay / camera scanners always read the QR cleanly.
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val r = sizePx * 0.08f
        canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), r, r, cardPaint)

        val qrSize = (sizePx * 0.68f).toInt()
        val qrTop = sizePx * 0.07f
        val qrLeft = (sizePx - qrSize) / 2f

        try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1,
            )
            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, qrSize, qrSize, hints)
            val qrBitmap = Bitmap.createBitmap(qrSize, qrSize, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(qrSize * qrSize)
            for (y in 0 until qrSize) {
                val offset = y * qrSize
                for (x in 0 until qrSize) {
                    pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            qrBitmap.setPixels(pixels, 0, qrSize, 0, 0, qrSize, qrSize)
            canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)
        } catch (_: Exception) {
            // Leave blank white stage on invalid payload.
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111827")
            textSize = sizePx * 0.068f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText(title.take(22), sizePx * 0.5f, sizePx * 0.855f, titlePaint)

        if (subtitle.isNotBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7280")
                textSize = sizePx * 0.048f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(subtitle.take(28), sizePx * 0.5f, sizePx * 0.93f, subPaint)
        }
        return bitmap
    }
}
