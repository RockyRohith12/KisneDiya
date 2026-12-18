package com.kisnediya.app.domain

import com.kisnediya.app.domain.Codes.LENGTH
import com.kisnediya.app.domain.Codes.UNREADABLE

enum class TraceStatus { IDENTIFIED, POSSIBLE, UNKNOWN }

data class TraceResult(
    val status: TraceStatus,
    val copy: CopyRecord?,
    val matched: Int,
    val reading: String,
)

/** Same rules as core/matcher.py. It never guesses. */
object Matcher {
    const val CONFIRM = 4    // characters that must match before we name a recipient
    const val POSSIBLE = 3
    const val MARGIN = 2     // how far ahead of the second-best copy the winner must be

    /** Combine several readings of the same code, one place at a time. */
    fun vote(readings: List<String>): String = (0 until LENGTH).map { place ->
        val counts = readings.map { it[place] }.filter { it != UNREADABLE }
            .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
        if (counts.isEmpty() || (counts.size >= 2 && counts[0].value == counts[1].value)) UNREADABLE
        else counts[0].key
    }.joinToString("")

    fun match(reading: String, log: List<CopyRecord>): TraceResult {
        val scored = log.map { c -> reading.zip(c.code).count { (a, b) -> a == b } to c }
            .sortedByDescending { it.first }
        if (scored.isEmpty()) return TraceResult(TraceStatus.UNKNOWN, null, 0, reading)
        val (best, copy) = scored[0]
        val second = scored.getOrNull(1)?.first ?: 0
        return when {
            best - second >= MARGIN && best >= CONFIRM -> TraceResult(TraceStatus.IDENTIFIED, copy, best, reading)
            best > second && best >= POSSIBLE -> TraceResult(TraceStatus.POSSIBLE, copy, best, reading)
            else -> TraceResult(TraceStatus.UNKNOWN, null, best, reading)
        }
    }
}
