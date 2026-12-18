package com.kisnediya.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kisnediya.app.ui.components.InfoCard
import com.kisnediya.app.ui.components.PrimaryButton
import com.kisnediya.app.ui.components.Screen
import com.kisnediya.app.ui.theme.Bg
import com.kisnediya.app.ui.theme.Muted
import com.kisnediya.app.ui.theme.Red

/** Criterion 2: nothing is visible until the owner proves it is them. */
@Composable
fun LockScreen(error: String?, onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }      // ask straight away when the app opens
    Surface(color = Bg, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("KisneDiya", fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("Locked. Your sharing records open only for you.", color = Muted, textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))
            OutlinedIconButton(
                onClick = onUnlock, modifier = Modifier.size(96.dp), shape = CircleShape,
                border = BorderStroke(2.dp, Red),
            ) { Icon(Icons.Filled.Lock, contentDescription = "Unlock", modifier = Modifier.size(44.dp)) }
            Spacer(Modifier.height(12.dp))
            Text("Fingerprint, face or phone PIN", color = Muted, fontSize = 13.sp)
            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Text(error, color = Red, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Shown when the phone has no screen lock: we refuse to hold ID records on an unlocked phone. */
@Composable
fun NoDeviceLockScreen() {
    Surface(color = Bg, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Set a screen lock first", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(
                "KisneDiya keeps records of who has your ID, so it only works on a phone with a PIN, " +
                    "pattern, fingerprint or face unlock. Add one in Android Settings > Security, then open the app again.",
                color = Muted,
            )
        }
    }
}

/** Criterion 1: plain-language promise, before first use and any time from Settings. */
val PROMISES = listOf(
    "Your ID never leaves this phone" to "The app has no internet permission at all. You can check this yourself in Android Settings > Apps > KisneDiya > Permissions.",
    "We don't keep your ID" to "The scan is held in memory only while you make a copy, then thrown away. It is never saved to your gallery.",
    "Only a code is remembered" to "For each copy we store a 6-letter code, who you gave it to, why and when. Never your ID number.",
    "We never accuse anyone" to "A trace tells you who a copy was given to, not who leaked it. If a code is too damaged, we say so instead of guessing.",
    "You're in control" to "Choose what to hide on every copy. Delete any record, or everything, at any time. No account, no sign-up.",
)

@Composable
fun PromiseScreen(onBack: (() -> Unit)? = null, onAccept: () -> Unit) {
    Screen(
        title = "Before you start",
        onBack = onBack,
        footer = { PrimaryButton(if (onBack == null) "I understand" else "Back", onClick = onAccept) },
    ) {
        Text("KisneDiya handles your identity documents, so here is exactly what it does and doesn't do.")
        PROMISES.forEach { (t, b) -> InfoCard(t, b) }
        Text(
            "KisneDiya is an independent privacy tool. It is not linked to UIDAI or any government body.",
            color = Muted, fontSize = 13.sp,
        )
    }
}
