package com.example.myapplicationto

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.myapplicationto.ui.theme.*

internal fun Modifier.midnight() = background(
    Brush.linearGradient(listOf(Color(0xFF103E7A), ChatBlueDark, Color(0xFF061831)))
).drawBehind {
    val anchor = Offset(size.width * 1.08f, size.height * .14f)
    repeat(5) { i ->
        drawCircle(Color.White.copy(alpha = .055f), (76 + i * 26).dp.toPx(), anchor,
            style = Stroke(1.dp.toPx()))
    }
    drawCircle(Color(0xFF50DAEA).copy(alpha = .055f), 158.dp.toPx(), Offset(0f, size.height))
}

@Composable
internal fun Avatar(name: String, diameter: Int = 46, photo: String = "") {
    val initials = name.trim().split(Regex("\\s+")).take(2).joinToString("") { it.take(1) }
    Box(Modifier.size(diameter.dp).clip(CircleShape)
        .background(Brush.linearGradient(listOf(Color(0xFF3484E6), ChatBlue, Color(0xFF123879)))),
        contentAlignment = Alignment.Center) {
        Text(initials.uppercase().ifEmpty { "?" }, color = Color.White,
            fontWeight = FontWeight.Bold, fontSize = (diameter * .36f).sp, maxLines = 1)
        if (photo.isNotBlank()) Photo(photo, Modifier.fillMaxSize(), crop = true)
    }
}

@Composable
internal fun SectionIntro(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCEE2FF))
    }
}

@Composable
internal fun CallsScreen(store: ChatStore, prefs: ChatPreferences) {
    val context = LocalContext.current
    DisposableEffect(store) {
        val watcher = store.watchChats()
        onDispose { watcher.cancel() }
    }
    fun dial(number: String = "") {
        try {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
        } catch (_: android.content.ActivityNotFoundException) {
            context.notice("No phone app available")
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionIntro("Quick dial", "Call a chat contact using your phone app.") }
        item {
            FilledTonalButton(onClick = { dial() }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Icon(Icons.Default.Dialpad, null)
                Spacer(Modifier.width(10.dp))
                Text("Open dial pad")
            }
        }
        if (store.chats.isEmpty()) item { Text("Tap + in Chats to start a conversation.", color = Color.White) }
        items(store.chats, key = { it.id }) { chat ->
            val name = prefs["name:" + chat.id].ifBlank { chat.name }
            Card(onClick = { dial(chat.name) }) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(name)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (name != chat.name) Text(chat.name, color = ChatMutedText)
                    }
                    Icon(Icons.Default.Phone, "Dial $name", tint = ChatBlue)
                }
            }
        }
    }
}
