package com.kisnediya.app.data

import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.RectF
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.kisnediya.app.domain.IdField
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Finds sensitive parts of ANY ID photo, fully on the phone (bundled ML Kit models):
 *  - ID numbers and dates of birth: on-device text recognition + Indian ID number patterns
 *  - The ID's own QR or barcode: on-device barcode detection
 *  - The photo of the holder: on-device face detection
 * It only suggests. The user reviews every box and can draw more.
 */
object FieldDetector {
    // Aadhaar (1234 5678 9012) and VID (16 digits), written with or without spaces.
    private val aadhaar = Regex("""\b\d{4}\s?\d{4}\s?\d{4}(\s?\d{4})?\b""")
    private val longDigits = Regex("""\d{8,}""")                         // account, phone, other numbers
    private val pan = Regex("""^[A-Z]{5}\d{4}[A-Z]$""")
    private val date = Regex("""\b\d{2}[/.\-]\d{2}[/.\-]\d{4}\b""")

    suspend fun detect(scan: Bitmap): FieldBoxes {
        val w = scan.width.toFloat()
        val h = scan.height.toFloat()
        val image = InputImage.fromBitmap(scan, 0)
        val found = mutableMapOf<IdField, MutableList<RectF>>()

        fun add(field: IdField, r: Rect?, grow: Float = 0.25f, growDown: Float = grow) {
            if (r == null) return
            val px = r.height() * grow
            val box = RectF(
                ((r.left - px) / w).coerceIn(0f, 1f), ((r.top - px) / h).coerceIn(0f, 1f),
                ((r.right + px) / w).coerceIn(0f, 1f), ((r.bottom + r.height() * growDown) / h).coerceIn(0f, 1f),
            )
            found.getOrPut(field) { mutableListOf() }.add(box)
        }

        // 1. Text: ID numbers and dates of birth.
        runCatching {
            val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            val text = reader.process(image).await()
            reader.close()
            for (block in text.textBlocks) for (line in block.lines) {
                val t = line.text
                when {
                    aadhaar.containsMatchIn(t) -> add(IdField.NUMBER, line.boundingBox)
                    date.containsMatchIn(t) -> add(IdField.DOB, line.boundingBox)
                    else -> for (word in line.elements) {
                        val s = word.text.replace(Regex("[^A-Za-z0-9]"), "").uppercase()
                        val digits = s.count { it.isDigit() }
                        val isNumber = pan.matches(s) || longDigits.containsMatchIn(s) ||
                            (s.length >= 8 && digits >= 4)          // licence, voter ID, passport, IFSC...
                        if (isNumber) add(IdField.NUMBER, word.boundingBox)
                    }
                }
            }
        }
        // 2. The document's own QR codes and barcodes.
        runCatching {
            val scanner = BarcodeScanning.getClient()
            scanner.process(image).await().forEach { add(IdField.ID_QR, it.boundingBox, grow = 0.08f) }
            scanner.close()
        }
        // 3. The holder's photo: the face, grown to cover hair and shoulders.
        runCatching {
            val faces = FaceDetection.getClient(
                FaceDetectorOptions.Builder()
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
                    .setMinFaceSize(0.05f)
                    .build(),
            )
            faces.process(image).await().forEach { add(IdField.PHOTO, it.boundingBox, grow = 0.45f, growDown = 0.8f) }
            faces.close()
        }
        return found
    }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
    }
}
