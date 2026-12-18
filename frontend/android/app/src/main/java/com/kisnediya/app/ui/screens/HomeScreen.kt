package com.kisnediya.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kisnediya.app.domain.CopyRecord
import com.kisnediya.app.ui.components.ClickRow
import com.kisnediya.app.ui.components.InfoCard
import com.kisnediya.app.ui.components.Screen
import com.kisnediya.app.ui.components.StatusChips
import com.kisnediya.app.ui.theme.Card
import com.kisnediya.app.ui.theme.Muted
import com.kisnediya.app.ui.theme.Red

@Composable
fun HomeScreen(
    copies: List<CopyRecord>,
    bottomBar: @Composable () -> Unit,
    onLock: () -> Unit,
    onProtect: () -> Unit,
    onTrace: () -> Unit,
    onPromise: () -> Unit,
) {
    Screen(title = "KisneDiya", onLock = onLock, bottomBar = bottomBar) {
        StatusChips()
        BigAction(Icons.Filled.Add, "Protect a copy", "Scan an ID, hide what isn't needed, mark it for one person.", Red, Color(0xFFFFD9DE), onProtect)
        BigAction(Icons.Filled.Search, "Trace a found copy", "Find out who a copy was given to.", Card, Muted, onTrace)
        InfoCard(
            "${copies.size} protected ${if (copies.size == 1) "copy" else "copies"}",
            copies.takeLast(2).reversed().joinToString("\n") { "${it.recipient} · ${it.code}" }.ifEmpty { "None yet." },
        )
        ClickRow("What we promise", "How your data is handled", Icons.Filled.CheckCircle, onClick = onPromise)
    }
}

@Composable
private fun BigAction(icon: ImageVector, title: String, body: String, bg: Color, sub: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, color = bg, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text(body, color = sub, fontSize = 13.sp)
            }
        }
    }
}
