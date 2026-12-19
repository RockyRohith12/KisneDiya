package com.kisnediya.app.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.kisnediya.app.domain.IdField
import com.kisnediya.app.domain.pretty
import java.time.LocalDate

/** Where each field sits on the scan, as fractions of width/height (0..1). A field can appear more than once. */
typealias FieldBoxes = Map<IdField, List<RectF>>

data class Mark(val code: String, val recipient: String, val purpose: String, val date: LocalDate)

/**
 * Draws hidden fields as SOLID black boxes (never blur: blur can be undone) and tiles the
 * copy code across the whole card, like core/marks.py. The result is a brand-new bitmap,
 * so the exported PNG carries no camera or location metadata.
 *
 * Three QR marks with the same code are added on top (QrMarks), like marks.py.
 */
object CopyRenderer {
    /** extra = boxes the user drew by hand; they are always hidden. */
    fun render(scan: Bitmap, boxes: FieldBoxes, hidden: Set<IdField>, mark: Mark?, extra: List<RectF> = emptyList()): Bitmap {
        val out = scan.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()

        val black = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
        val covered = hidden.flatMap { boxes[it].orEmpty() } + extra
        covered.forEach { r -> canvas.drawRect(r.left * w, r.top * h, r.right * w, r.bottom * h, black) }
        if (mark == null) return out

        val codeSize = w * 0.031f            // about 4 mm on a 130 mm card
        val smallSize = codeSize * 0.5f
        val codeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 150, 20, 30); textSize = codeSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val codeStroke = Paint(codeFill).apply {
            color = Color.argb(190, 255, 255, 255); style = Paint.Style.STROKE; strokeWidth = codeSize * 0.12f
        }
        val smallFill = Paint(codeFill).apply { textSize = smallSize; typeface = Typeface.DEFAULT_BOLD }
        val smallStroke = Paint(smallFill).apply {
            color = Color.argb(190, 255, 255, 255); style = Paint.Style.STROKE; strokeWidth = smallSize * 0.15f
        }

        val codeText = "►" + mark.code
        val small = "${mark.recipient} · ${mark.purpose} · ${mark.date.pretty()}".uppercase()
        val stepX = maxOf(codeFill.measureText(codeText), smallFill.measureText(small)) + w * 0.03f
        val stepY = codeSize * 2.6f
        var y = h * 0.19f
        var row = 0
        while (y < h - h * 0.06f) {
            var x = -stepX + (row % 2) * stepX / 2 + w * 0.015f
            while (x < w) {
                canvas.drawText(codeText, x, y + codeSize, codeStroke)
                canvas.drawText(codeText, x, y + codeSize, codeFill)
                val sy = y + codeSize * 1.15f + smallSize
                canvas.drawText(small, x, sy, smallStroke)
                canvas.drawText(small, x, sy, smallFill)
                x += stepX
            }
            y += stepY; row++
        }
        QrMarks.draw(canvas, out.width, out.height, mark.code)
        return out
    }
}
