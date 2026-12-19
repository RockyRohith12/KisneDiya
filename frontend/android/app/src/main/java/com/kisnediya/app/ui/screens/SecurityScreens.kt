package com.kisnediya.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kisnediya.app.data.LogIntegrity
import com.kisnediya.app.ui.Settings as AppSettings
import com.kisnediya.app.ui.components.*
import com.kisnediya.app.ui.theme.Muted
import com.kisnediya.app.ui.theme.Ok
import com.kisnediya.app.ui.theme.Red

/** Criterion 2, made visible: every protection with its status and why it matters. */
@Composable
fun SecurityScreen(
    settings: AppSettings,
    integrity: LogIntegrity,
    bottomBar: @Composable () -> Unit,
    onLock: () -> Unit,
    onRecheck: () -> Unit,
    onSettings: () -> Unit,
) {
    val when_ = when (settings.lockAfterSeconds) { 0 -> "as soon as you leave"; else -> "after ${settings.lockAfterSeconds} seconds away" }
    val rows = listOf(
        Triple("Fingerprint or PIN lock", true, "Opens only for you. Locks again $when_."),
        Triple("Screenshots blocked", settings.blockScreenshots, "Screenshots, screen recording and the recent-apps preview show a blank screen."),
        Triple("Tamper-evident log", integrity.ok, integrity.message),
        Triple("Encrypted log", true, "AES-256 database. The key lives in the phone's secure hardware (Android Keystore) and can't be copied out."),
        Triple("No internet permission", true, "The app cannot send anything anywhere, even if it wanted to."),
        Triple("Originals never stored", true, "The scan is erased from memory after each copy. Nothing goes to your gallery."),
        Triple("No cloud backup", true, "Records are left out of Google backup, so they stay on this phone."),
    )
    Screen(title = "Security", onLock = onLock, bottomBar = bottomBar) {
        rows.forEach { (t, on, why) ->
            ListItem(
                headlineContent = { Text(t) },
                supportingContent = { Text(why, color = Muted, fontSize = 13.sp) },
                trailingContent = {
                    val label = when { t == "Tamper-evident log" && !on -> "Alert"; on -> "On"; else -> "Off" }
                    Text(label, color = if (on) Ok else Red)
                },
                colors = ListItemDefaults.colors(containerColor = com.kisnediya.app.ui.theme.Card),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        SecondaryButton("Check the log again", onRecheck)
        ClickRow("Settings", "Lock timing, screenshots, delete everything", Icons.Filled.Settings, onClick = onSettings)
    }
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onPromise: () -> Unit,
    onWipe: () -> Unit,
    onSimulateTamper: () -> Unit,
) {
    var confirmTamper by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }
    Screen(title = "Settings", onBack = onBack) {
        SwitchRow("Block screenshots", "Recommended. Stops other apps seeing your IDs.", settings.blockScreenshots,
            { onChange(settings.copy(blockScreenshots = it)) })
        SwitchRow("Fingerprint to open My copies", "Extra check before showing records.", settings.fingerprintForCopies,
            { onChange(settings.copy(fingerprintForCopies = it)) })
        Text("Lock the app", color = Muted, fontSize = 13.sp)
        listOf(0 to "As soon as I leave it", 30 to "After 30 seconds", 60 to "After 1 minute").forEach { (s, label) ->
            Row {
                RadioButton(selected = settings.lockAfterSeconds == s, onClick = { onChange(settings.copy(lockAfterSeconds = s)) })
                Text(label, modifier = Modifier.padding(top = 12.dp))
            }
        }
        SecondaryButton("Read our promise again", onPromise)
        SecondaryButton("Demo: simulate a tampered record") { confirmTamper = true }
        PrimaryButton("Delete everything", color = com.kisnediya.app.ui.theme.DangerBg) { confirmWipe = true }
    }
    if (confirmTamper) ConfirmDialog(
        title = "Simulate tampering?",
        text = "For demos. This changes who your newest copy was given to, the way an attacker would, without updating its seal. The Security screen should then raise an alert. Use \"Delete everything\" afterwards to start a clean log.",
        risky = "Change a record", safe = "Cancel",
        onRisky = { confirmTamper = false; onSimulateTamper() },
        onDismiss = { confirmTamper = false },
    )
    if (confirmWipe) ConfirmDialog(
        title = "Delete everything?",
        text = "All records and the encryption key are destroyed. This can't be undone, and no copy you've shared can be traced afterwards.",
        risky = "Delete everything", safe = "Cancel",
        onRisky = { confirmWipe = false; onWipe() },
        onDismiss = { confirmWipe = false },
    )
}
