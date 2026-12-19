package com.kisnediya.app.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.kisnediya.app.domain.IdField

/**
 * The made-up student card from core/sample_id.py, for demos and testing.
 * Never use a real ID while developing.
 */
object SampleCard {
    private const val W_MM = 130f
    private const val H_MM = 82f

    private val mmBoxes = mapOf(
        IdField.PHOTO to RectF(6f, 20f, 36f, 58f),
        IdField.NAME to RectF(41f, 21f, 92f, 31f),
        IdField.DETAILS to RectF(41f, 34f, 92f, 44f),
        IdField.NUMBER to RectF(41f, 47f, 92f, 57f),
        IdField.ID_QR to RectF(97f, 22f, 123f, 48f),
    )

    /** Field positions as fractions; stands in for real field detection on the sample card. */
    val boxes: FieldBoxes = mmBoxes.mapValues { (_, r) ->
        listOf(RectF(r.left / W_MM, r.top / H_MM, r.right / W_MM, r.bottom / H_MM))
    }

    fun draw(pxPerMm: Float = 8f): Bitmap {
        fun mm(v: Float) = v * pxPerMm
        val bmp = Bitmap.createBitmap(mm(W_MM).toInt(), mm(H_MM).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.drawColor(Color.parseColor("#EEF3F8"))
        p.color = Color.parseColor("#274B73"); c.drawRect(0f, 0f, mm(W_MM), mm(14f), p)
        p.color = Color.WHITE; p.textSize = mm(4.6f); p.typeface = Typeface.DEFAULT_BOLD
        c.drawText("DEMO COLLEGE  ·  SAMPLE STUDENT CARD", mm(6f), mm(9f), p)

        val photo = mmBoxes.getValue(IdField.PHOTO)
        p.color = Color.parseColor("#CFD9E4"); c.drawRect(mm(photo.left), mm(photo.top), mm(photo.right), mm(photo.bottom), p)
        p.color = Color.parseColor("#7D90A5")
        c.drawCircle(mm(21f), mm(33.5f), mm(7f), p)
        c.drawArc(mm(8f), mm(44f), mm(34f), mm(72f), 180f, 180f, true, p)

        listOf(Triple(21f, "Name", "Asha Example"), Triple(34f, "Course", "B.Tech, Year 3"),
            Triple(47f, "ID number", "DEMO-1234-5678")).forEach { (y, label, value) ->
            p.color = Color.parseColor("#4C5B6B"); p.textSize = mm(3f); p.typeface = Typeface.DEFAULT
            c.drawText(label, mm(41f), mm(y + 2.5f), p)
            p.color = Color.parseColor("#15202B"); p.textSize = mm(4.6f); p.typeface = Typeface.DEFAULT_BOLD
            c.drawText(value, mm(41f), mm(y + 8f), p)
        }
        val qr = mmBoxes.getValue(IdField.ID_QR)
        p.color = Color.WHITE; c.drawRect(mm(qr.left), mm(qr.top), mm(qr.right), mm(qr.bottom), p)
        p.color = Color.BLACK
        for (r in 0 until 9) for (k in 0 until 9) if ((r * 7 + k * 3) % 5 < 2)   // stand-in pattern
            c.drawRect(mm(qr.left + 2 + k * 2.4f), mm(qr.top + 2 + r * 2.4f), mm(qr.left + 4.4f + k * 2.4f), mm(qr.top + 4.4f + r * 2.4f), p)
        p.color = Color.parseColor("#4C5B6B"); p.textSize = mm(3f); p.typeface = Typeface.DEFAULT
        c.drawText("Not a real ID. Made for testing KisneDiya.", mm(6f), mm(78f), p)
        return bmp
    }
}
