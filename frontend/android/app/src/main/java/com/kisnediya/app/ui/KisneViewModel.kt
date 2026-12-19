package com.kisnediya.app.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kisnediya.app.data.CopyRenderer
import com.kisnediya.app.data.CopyRepository
import com.kisnediya.app.data.FieldBoxes
import com.kisnediya.app.data.LogIntegrity
import com.kisnediya.app.data.SecureCopyRepository
import com.kisnediya.app.data.Mark
import com.kisnediya.app.domain.Codes
import com.kisnediya.app.domain.CopyRecord
import com.kisnediya.app.domain.IdField
import com.kisnediya.app.domain.Matcher
import com.kisnediya.app.domain.PurposeRules
import com.kisnediya.app.domain.TraceResult
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

/** A copy being made. The scan lives only here, in memory, and is recycled when the draft ends. */
data class Draft(
    val scan: Bitmap,
    val boxes: FieldBoxes,
    val recipient: String = "",
    val purpose: String? = null,
    val date: LocalDate = LocalDate.now(),
    val hidden: Set<IdField> = emptySet(),
    val code: String? = null,
    val docType: String = "Student ID",
)

data class Settings(
    val blockScreenshots: Boolean = true,
    val lockAfterSeconds: Int = 0,          // 0 = lock as soon as the app is left
    val fingerprintForCopies: Boolean = true,
)

class KisneViewModel(app: Application) : AndroidViewModel(app) {
    private val repo: CopyRepository = SecureCopyRepository(app)
    private val prefs = app.getSharedPreferences("kisnediya", Context.MODE_PRIVATE)

    val copies: StateFlow<List<CopyRecord>> = repo.copies
    val integrity: StateFlow<LogIntegrity> = repo.integrity

    var unlocked by mutableStateOf(false)
        private set
    var authInProgress by mutableStateOf(false)
    var promiseSeen by mutableStateOf(prefs.getBoolean("promiseSeen", false))
        private set
    var settings by mutableStateOf(Settings())
        private set
    var draft by mutableStateOf<Draft?>(null)
        private set
    var lastMade by mutableStateOf<Pair<CopyRecord, Bitmap>?>(null)
        private set
    var lastResult by mutableStateOf<TraceResult?>(null)
        private set

    fun unlock() { unlocked = true }
    fun lock() { unlocked = false; discardDraft(); clearLastMade() }
    fun acceptPromise() { promiseSeen = true; prefs.edit().putBoolean("promiseSeen", true).apply() }
    fun updateSettings(s: Settings) { settings = s }

    // ---------- making a copy ----------
    fun startDraft(scan: Bitmap, boxes: FieldBoxes) { discardDraft(); draft = Draft(scan, boxes) }
    fun setRecipient(v: String) { draft = draft?.copy(recipient = v) }
    fun setDate(d: LocalDate) { draft = draft?.copy(date = d) }
    fun setDocType(t: String) { draft = draft?.copy(docType = t) }
    fun setPurpose(p: String) {
        draft = draft?.copy(purpose = p, hidden = PurposeRules.hideFor[p].orEmpty())
    }
    fun setHidden(field: IdField, hide: Boolean) {
        draft = draft?.let { d -> d.copy(hidden = if (hide) d.hidden + field else d.hidden - field) }
    }
    fun prepareReview() {
        draft = draft?.copy(code = Codes.newCode(copies.value.map { it.code }))
    }

    fun preview(withMark: Boolean): Bitmap? = draft?.let { d ->
        val mark = if (withMark && d.code != null) Mark(d.code, d.recipient.trim(), d.purpose.orEmpty(), d.date) else null
        CopyRenderer.render(d.scan, d.boxes, d.hidden, mark)
    }

    fun commit() {
        val d = draft ?: return
        val code = d.code ?: return
        val record = CopyRecord(code, d.recipient.trim(), d.purpose.orEmpty(), d.date, d.hidden, d.docType)
        val image = CopyRenderer.render(d.scan, d.boxes, d.hidden, Mark(code, record.recipient, record.purpose, d.date))
        viewModelScope.launch { repo.add(record) }
        lastMade = record to image
        discardDraft()          // the original scan is gone from here on
    }

    fun discardDraft() {
        draft?.scan?.recycle()
        draft = null
    }

    fun clearLastMade() { lastMade?.second?.recycle(); lastMade = null }

    // ---------- tracing ----------
    /** Typed reading, "?" for unreadable places. Returns false if it is not six places. */
    fun traceTyped(text: String): Boolean {
        val reading = Codes.cleanReading(text) ?: return false
        lastResult = Matcher.match(reading, copies.value)
        return true
    }

    /** Several readings of the SAME mark (for example text marks), combined place by place. */
    fun traceReadings(readings: List<String>) {
        lastResult = Matcher.match(Matcher.vote(readings), copies.value)
    }

    /** A QR mark reads completely or not at all, so a camera result is matched directly. */
    fun traceCode(code: String) {
        lastResult = Matcher.match(code, copies.value)
    }

    // ---------- deleting ----------
    fun delete(code: String) = viewModelScope.launch { repo.delete(code) }
    fun deleteAll() = viewModelScope.launch { repo.deleteAll() }

    // ---------- tamper check (demo) ----------
    fun recheckLog() = viewModelScope.launch { (repo as? SecureCopyRepository)?.recheck() }
    fun simulateTampering() = viewModelScope.launch { (repo as? SecureCopyRepository)?.simulateTampering() }

    override fun onCleared() { discardDraft(); clearLastMade() }
}
