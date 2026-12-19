package com.kisnediya.app.data

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.kisnediya.app.domain.Codes

/**
 * The three QR marks on every copy. Same content ("KD:" + code) and same places as
 * core/marks.py, so copies made by the app can also be traced by the Python kit.
 * The places are chosen so that any straight half of the card keeps one whole mark.
 */
object QrMarks {
    const val PREFIX = "KD:"
    private const val CARD_W_MM = 130f
    private const val CARD_H_MM = 82f
    private const val SIZE_MM = 15f
    private val placesMm = listOf(21.5f to 43f, 78f to 17f, 112f to 64f)

    fun draw(canvas: Canvas, width: Int, height: Int, code: String) {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,   // survives up to ~30% damage
            EncodeHintType.MARGIN to 4,
        )
        val matrix = QRCodeWriter().encode(PREFIX + code, BarcodeFormat.QR_CODE, 0, 0, hints)
        // Whole pixels per module, so the squares have no seams between them.
        val cell = maxOf(1, (width * SIZE_MM / CARD_W_MM / matrix.width).toInt())
        val size = cell * matrix.width
        val white = Paint().apply { color = Color.WHITE }
        val black = Paint().apply { color = Color.BLACK }
        for ((xMm, yMm) in placesMm) {
            val left = (width * xMm / CARD_W_MM).toInt().coerceIn(0, maxOf(0, width - size))
            val top = (height * yMm / CARD_H_MM).toInt().coerceIn(0, maxOf(0, height - size))
            canvas.drawRect(left.toFloat(), top.toFloat(), (left + size).toFloat(), (top + size).toFloat(), white)
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
                if (matrix.get(x, y)) {
                    val l = (left + x * cell).toFloat()
                    val t = (top + y * cell).toFloat()
                    canvas.drawRect(l, t, l + cell, t + cell, black)
                }
            }
        }
    }

    /** "KD:K7X4MP" -> "K7X4MP". Anything else, including a person's own QR, gives null. */
    fun parse(text: String?): String? {
        if (text == null || !text.startsWith(PREFIX)) return null
        return Codes.cleanReading(text)?.takeIf { Codes.UNREADABLE !in it }
    }
}
