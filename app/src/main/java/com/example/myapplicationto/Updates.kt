package com.example.myapplicationto

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

@Composable
internal fun UpdatesScreen(store: ChatStore, prefs: ChatPreferences) {
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<ChatPreview?>(null) }
    DisposableEffect(store) {
        val job = store.watchChats()
        onDispose { job.cancel() }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("24-hour updates", style = MaterialTheme.typography.headlineSmall)
            Text("Pick a conversation. Only you and this contact can see its updates.")
        }
        if (store.chats.isEmpty()) item { Text("Open a conversation in Connect first.") }
        items(store.chats, key = { it.id }) { chat ->
            Card(Modifier.fillMaxWidth()) {
                TextButton(onClick = { selected = if (selected == chat) null else chat }) {
                    Text(prefs["name:" + chat.id].ifBlank { chat.name })
                }
                if (selected?.id == chat.id) {
                    var draft by remember { mutableStateOf("") }
                    var mine by remember { mutableStateOf("") }
                    var theirs by remember { mutableStateOf("") }
                    var version by remember { mutableIntStateOf(0) }
                    var saving by remember { mutableStateOf(false) }
                    LaunchedEffect(version) {
                        val peer = chat.id.split("_").first { it != store.uid }
                        while (isActive) {
                            try {
                                mine = store.status(chat.id, store.uid)
                                theirs = store.status(chat.id, peer)
                            } catch (e: CancellationException) { throw e }
                              catch (_: Exception) {
                                mine = ""
                                theirs = ""
                                store.error = "Could not refresh status."
                                break
                            }
                            delay(30000)
                        }
                    }
                    fun post(value: String) {
                        saving = true
                        scope.launch {
                            try {
                                store.postStatus(chat.id, value)
                                mine = value
                                draft = ""
                                version++
                            } catch (e: CancellationException) { throw e }
                              catch (_: Exception) { store.error = "Could not update status." }
                            finally { saving = false }
                        }
                    }
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(theirs.ifBlank { "No active update" }, style = MaterialTheme.typography.titleLarge)
                        if (mine.isNotEmpty()) Text("You · $mine")
                        OutlinedTextField(draft, { draft = it.take(500) }, label = { Text("Your update") })
                        Row {
                            Button(enabled = draft.isNotBlank() && !saving, onClick = { post(draft.trim()) }) { Text("Share") }
                            if (mine.isNotEmpty()) TextButton(enabled = !saving, onClick = { post("") }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
}
