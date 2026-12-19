package com.kisnediya.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kisnediya.app.domain.TraceResult
import com.kisnediya.app.domain.TraceStatus
import com.kisnediya.app.domain.pretty
import com.kisnediya.app.ui.components.*
import com.kisnediya.app.ui.theme.*

@Composable
fun TraceScreen(
    bottomBar: @Composable () -> Unit,
    onLock: () -> Unit,
    onScanPhoto: (() -> Unit)?,          // BACKEND: camera -> reader -> vm.traceReadings(...)
    onTyped: (String) -> Boolean,
    onResult: () -> Unit,
) {
    var typed by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Screen(
        title = "Trace a found copy", onLock = onLock, bottomBar = bottomBar,
        footer = {
            PrimaryButton("Trace", enabled = typed.isNotBlank()) {
                if (onTyped(typed)) {
                    error = null
                    onResult()
                } else {
                    error = "Need exactly 6 places. Use ? for unreadable ones."
                }
            }
        },
    ) {
        InfoCard("Scan the copy", "Point the camera at any QR mark on the found copy. If every QR mark is damaged, type the printed code instead.")
        if (onScanPhoto != null) SecondaryButton("Scan with camera", onScanPhoto)
        OutlinedTextField(
            value = typed, onValueChange = { typed = it.take(9) },
            label = { Text("Or type what you can read, ? for unreadable") },
            placeholder = { Text("e.g. K7?4M?") },
            singleLine = true, isError = error != null,
            supportingText = { error?.let { Text(it) } },
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, letterSpacing = 2.sp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Criterion 1: honest, three-state result. It never accuses and never guesses. */
@Composable
fun TraceResultScreen(result: TraceResult?, onBack: () -> Unit) {
    if (result == null) { LaunchedEffect(Unit) { onBack() }; return }
    val r: TraceResult = result
    Screen(title = "Trace result", onBack = onBack, footer = { SecondaryButton("Trace another", onBack) }) {
        val (bg, label, headline, note) = when (r.status) {
            TraceStatus.IDENTIFIED -> Quad(OkBg, "Identified", "Given to ${r.copy!!.recipient}",
                "${r.matched} of 6 characters match, well ahead of every other copy.")
            TraceStatus.POSSIBLE -> Quad(MaybeBg, "Possible match, not confirmed", "Maybe ${r.copy!!.recipient}",
                "Only ${r.matched} of 6 characters match. Scan another mark on the same copy to confirm.")
            TraceStatus.UNKNOWN -> Quad(Card, "Cannot identify", "We won't guess",
                "Too little of the code is readable, or it wasn't made on this phone. Try another mark or a clearer photo.")
        }
        Column(
            Modifier.fillMaxWidth().background(bg, RoundedCornerShape(18.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, color = Muted, fontSize = 13.sp)
            Text(headline, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            r.copy?.takeIf { r.status == TraceStatus.IDENTIFIED }?.let { Text("${it.docType} copy · ${it.purpose} · ${it.date.pretty()}") }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                r.reading.forEachIndexed { i, ch ->
                    val hit = r.copy != null && r.copy.code.getOrNull(i) == ch
                    Box(
                        Modifier.size(36.dp, 42.dp).background(if (hit) Color(0xFF1F5A3A) else Color(0xFF2A2F34), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center,
                    ) { Text(ch.toString(), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (ch == '?') Muted else Ink) }
                }
            }
            Text(note, color = Muted, fontSize = 13.sp)
        }
        if (r.status != TraceStatus.UNKNOWN) InfoCard(
            "What this means",
            "This copy was issued to them. It does not prove they leaked it: it may have been lost, stolen or passed on by someone else.",
        )
    }
}

private data class Quad(val a: Color, val b: String, val c: String, val d: String)
