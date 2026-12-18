package com.kisnediya.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kisnediya.app.domain.Sensitivity
import com.kisnediya.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Screen(
    title: String,
    onBack: (() -> Unit)? = null,
    onLock: (() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = Bg,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (onLock != null) IconButton(onClick = onLock) {
                        Icon(Icons.Filled.Lock, contentDescription = "Lock app")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg),
            )
        },
        bottomBar = {
            Column {
                if (footer != null) Column(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp), content = footer,
                )
                bottomBar()
            }
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

/** Shown on main screens so people can see, at a glance, where their data is. */
@Composable
fun StatusChips() {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("On this phone", "Works offline", "Encrypted").forEach {
            Row(
                Modifier.background(Card, RoundedCornerShape(20.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).background(Ok, CircleShape))
                Spacer(Modifier.width(5.dp))
                Text(it, fontSize = 12.sp, color = Muted)
            }
        }
    }
}

@Composable
fun InfoCard(title: String, body: String, container: Color = Card) {
    Column(
        Modifier.fillMaxWidth().background(container, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        Text(body, color = Muted, fontSize = 14.sp)
    }
}

@Composable
fun WarningCard(text: String) {
    Text(
        text, color = DangerInk, fontSize = 14.sp,
        modifier = Modifier.fillMaxWidth().background(DangerBg, RoundedCornerShape(14.dp)).padding(12.dp),
    )
}

@Composable
fun SensitivityTag(s: Sensitivity) {
    val (bg, fg) = when (s) {
        Sensitivity.EXTREME -> Color(0xFF4A1018) to Color(0xFFFF8F9C)
        Sensitivity.HIGH -> Color(0xFF4A3410) to Color(0xFFFFCF86)
        Sensitivity.NORMAL -> Color(0xFF23292E) to Muted
    }
    Text(
        s.label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.background(bg, RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

@Composable
fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().background(Card, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                tag?.invoke()
            }
            Text(body, color = Muted, fontSize = 13.sp)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun ClickRow(title: String, body: String, icon: ImageVector? = null, trailing: String? = null, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Card, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { Icon(icon, null); Spacer(Modifier.width(12.dp)) }
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(body, color = Muted, fontSize = 13.sp)
            }
            if (trailing != null) Text(trailing, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
    }
}

@Composable
fun CheckLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Check, null, tint = Ok, modifier = Modifier.size(18.dp))
        Text(text, fontSize = 14.sp)
    }
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, color: Color = Red, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color),
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) { Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick, shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
    ) { Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
}

/** Every destructive or risky step goes through this. Safe choice is the filled button. */
@Composable
fun ConfirmDialog(title: String, text: String, risky: String, safe: String, onRisky: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { Button(onClick = onDismiss) { Text(safe) } },
        dismissButton = { TextButton(onClick = onRisky) { Text(risky) } },
    )
}
