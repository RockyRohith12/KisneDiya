package com.kisnediya.app.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class Sensitivity(val label: String) {
    EXTREME("Extremely sensitive"),
    HIGH("Sensitive"),
    NORMAL("Normal"),
}

/** Fields the user can hide. EXTREME ones are hidden by default and need a second confirmation to show. */
enum class IdField(val label: String, val sensitivity: Sensitivity, val why: String) {
    PHOTO("Photo", Sensitivity.HIGH, "Your face can be matched to other records."),
    NAME("Name", Sensitivity.NORMAL, "Usually needed so they know who you are."),
    DETAILS("Course / details", Sensitivity.NORMAL, "Rarely needed."),
    DOB("Date of birth", Sensitivity.HIGH, "With your name, it is often enough to pass identity checks."),
    NUMBER("ID number", Sensitivity.EXTREME, "Enough on its own to misuse your identity."),
    ID_QR("The ID's own QR", Sensitivity.EXTREME, "Holds your full details, and on Aadhaar your photo too."),
}

/**
 * What the encrypted log stores for each copy. Note what is NOT here:
 * no ID number, no image, no name of the ID holder.
 */
data class CopyRecord(
    val code: String,
    val recipient: String,
    val purpose: String,
    val date: LocalDate,
    val hidden: Set<IdField>,
    val docType: String = "ID",
)

/**
 * The kind of document is stored in the encrypted log and shown when tracing.
 * It is deliberately NOT part of the printed code: a prefix such as "ADA" would
 * make codes longer and tell a finder which copies are Aadhaar. See docs/SECURITY.md.
 */
object DocTypes {
    val all = listOf("Aadhaar", "PAN card", "Driving licence", "Passport", "Voter ID", "Student ID", "Bank passbook", "Other")
}

/** Fixed, predictable rules. A local model may map free text to one of these keys; it never decides alone. */
object PurposeRules {
    val hideFor: Map<String, Set<IdField>> = linkedMapOf(
        "Hotel check-in" to setOf(IdField.NUMBER, IdField.ID_QR, IdField.DOB),
        "Rent / PG" to setOf(IdField.NUMBER, IdField.ID_QR, IdField.DOB),
        "Job application" to setOf(IdField.NUMBER, IdField.ID_QR, IdField.DETAILS),
        "SIM card" to setOf(IdField.ID_QR),
        "College event" to setOf(IdField.NUMBER, IdField.ID_QR, IdField.DOB),
        "Other" to setOf(IdField.NUMBER, IdField.ID_QR, IdField.DOB),
    )
    val notes: Map<String, String> = mapOf(
        "SIM card" to "Mobile shops usually verify the ID number itself, so the rules leave it visible. You can still hide it.",
        "Other" to "No rule for this purpose, so only the most sensitive parts are hidden.",
    )
}

private val pretty = DateTimeFormatter.ofPattern("d MMM yyyy")
fun LocalDate.pretty(): String = format(pretty)
