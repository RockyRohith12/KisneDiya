package com.kisnediya.app.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.unit.sp
import com.kisnediya.app.domain.CopyRecord
import com.kisnediya.app.domain.pretty
import com.kisnediya.app.ui.components.*
import com.kisnediya.app.ui.theme.Muted

@Composable
fun CopiesScreen(copies: List<CopyRecord>, bottomBar: @Composable () -> Unit, onLock: () -> Unit, onOpen: (String) -> Unit) {
    Screen(title = "My copies", onLock = onLock, bottomBar = bottomBar) {
        if (copies.isEmpty()) InfoCard("No copies", "Protected copies you make will be listed here.")
        copies.reversed().forEach { c ->
            ClickRow(c.recipient, "${c.docType} · ${c.purpose} · ${c.date.pretty()}", trailing = c.code) { onOpen(c.code) }
        }
    }
}

@Composable
fun CopyDetailScreen(copy: CopyRecord?, onBack: () -> Unit, onDelete: (String) -> Unit) {
    if (copy == null) { LaunchedEffect(Unit) { onBack() }; return }
    var confirm by remember { mutableStateOf(false) }
    Screen(
        title = copy.recipient,
        onBack = onBack,
        footer = { SecondaryButton("Delete this record") { confirm = true } },
    ) {
        InfoCard("Code ${copy.code}", "${copy.docType} · ${copy.purpose} · ${copy.date.pretty()}")
        InfoCard("Hidden on this copy", copy.hidden.joinToString(", ") { it.label }.ifEmpty { "Nothing" })
        Text("Your real ID is never stored, so the copy itself can't be shown again. Only this record is kept.", color = Muted, fontSize = 13.sp)
    }
    if (confirm) ConfirmDialog(
        title = "Delete this record?",
        text = "You won't be able to trace this copy any more. The copy you already gave away is not affected.",
        risky = "Delete", safe = "Keep it",
        onRisky = { confirm = false; onDelete(copy.code) },
        onDismiss = { confirm = false },
    )
}
