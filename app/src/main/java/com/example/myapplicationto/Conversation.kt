package com.example.myapplicationto

import androidx.compose.foundation.layout.height

import androidx.compose.material.icons.filled.Check

import androidx.compose.material.icons.automirrored.filled.Send

import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myapplicationto.ui.theme.ChatBlue
import com.example.myapplicationto.ui.theme.ChatBlueDark

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.PushPin
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.compose.material.icons.filled.Mic

@Composable
internal fun ChatList(
    prefs: ChatPreferences,
    archived: Boolean,
    chats: List<ChatPreview>,
    onConnect: () -> Unit,
    filter: String,
    preview: suspend (String) -> String,
    searchQuery: String = "",
    onChatClick: (ChatPreview) -> Unit = {}
) {
    val previews = remember { androidx.compose.runtime.mutableStateMapOf<String, Pair<String, String>>() }
    val visible = chats.filter { chat ->
        val include = when (filter) {
            "Pinned" -> prefs.active("pin:" + chat.id)
            "Drafts" -> prefs["draft:" + chat.id].isNotBlank()
            else -> true
        }
        val term = searchQuery.trim()
        include && (term.isBlank() || chat.name.contains(term, true) ||
            prefs["phone:" + chat.id].contains(term) ||
            (!prefs.active("hide") && previews[chat.id]?.second?.contains(term, true) == true))
    }
    val dense = LocalConfiguration.current.screenWidthDp < 360 || LocalDensity.current.fontScale > 1.2f
    if (visible.isEmpty()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(82.dp).clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.Chat, null, tint = ChatBlue, modifier = Modifier.size(39.dp))
            }
            Spacer(Modifier.height(18.dp))
            Text(when {
                searchQuery.isNotBlank() -> "No matching chats"
                archived -> "No archived chats"
                filter == "Pinned" -> "No pinned chats"
                filter == "Drafts" -> "No drafts"
                else -> "Start a conversation"
            }, color = ChatBlueDark, style = MaterialTheme.typography.titleLarge)
            if (!archived && filter == "All" && searchQuery.isBlank()) {
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.FilledTonalButton(onClick = onConnect) { Text("Browse contacts") }
            }
            Spacer(Modifier.height(80.dp))
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 140.dp)) {
        items(visible, key = { it.id }) { chat ->
            val hidden = prefs.active("hide")
            LaunchedEffect(chat.id, chat.updatedAt, hidden) {
                if (!hidden && previews[chat.id]?.first != chat.updatedAt) {
                    try {
                        previews[chat.id] = chat.updatedAt to preview(chat.id)
                    } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                      catch (_: Exception) { previews.remove(chat.id) }
                }
            }
            val summary = if (hidden) "Private chat" else previews[chat.id]?.second ?: chat.lastMessage
            val draft = prefs["draft:" + chat.id]
            val hasDraft = draft.isNotBlank() && !prefs.active("hide")
            Row(Modifier.fillMaxWidth().clickable { onChatClick(chat) }
                .padding(horizontal = if (dense) 12.dp else 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Avatar(chat.name, if (dense) 44 else 52)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(chat.name, Modifier.weight(1f), color = ChatBlueDark,
                            style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(6.dp))
                        Text(chat.time, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (hasDraft) "Draft · $draft" else summary, Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (hasDraft) ChatBlue else MaterialTheme.colorScheme.onSurfaceVariant)
                        if (prefs.active("pin:" + chat.id)) Icon(Icons.Default.PushPin, "Pinned",
                            Modifier.size(16.dp), tint = ChatBlue)
                    }
                }
            }
            androidx.compose.material3.HorizontalDivider(Modifier.padding(start = if (dense) 68.dp else 82.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun ChatScreen(
    prefs: ChatPreferences,
    store: ChatStore,
    chat: ChatPreview,
    onBack: () -> Unit
) {
    val config = LocalConfiguration.current
    val narrow = config.screenWidthDp < 360 || LocalDensity.current.fontScale > 1.2f
    val bubbleWidth = (config.screenWidthDp.dp * (if (narrow) .86f else .79f)).coerceAtMost(480.dp)
    var messageText by androidx.compose.runtime.saveable.rememberSaveable(chat.id) { mutableStateOf(prefs["draft:" + chat.id]) }
    var editing by remember { mutableStateOf<MessagePreview?>(null) }
    var quote by remember { mutableStateOf<MessagePreview?>(null) }
    var forward by remember { mutableStateOf<MessagePreview?>(null) }
    var search by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {
            messageText = (messageText + " " + it).trim().take(4000)
        }
    }
    DisposableEffect(chat.id) {
        onDispose { if (editing == null) prefs["draft:" + chat.id] = messageText }
    }
    forward?.let { original ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { forward = null },
            title = { Text("Forward to") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    val others = store.chats.filter { it.id != chat.id }
                    if (others.isEmpty()) Text("Start another conversation in Connect first.")
                    others.forEach { target ->
                        TextButton(onClick = {
                            store.send(target.id, original.text, original.kind, original.media) {}
                            forward = null
                        }) { Text(prefs["name:" + target.id].ifEmpty { target.name }) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { forward = null }) { Text("Cancel") } }
        )
    }
    var chatMenuExpanded by remember { mutableStateOf(false) }
    var messageMenuIndex by remember { mutableStateOf<String?>(null) }
    var deletedMessageIds by remember { mutableStateOf(setOf<String>()) }
    androidx.activity.compose.BackHandler { if (search != null) search = null else onBack() }
    DisposableEffect(store, chat.id) {
        store.watchMessages(chat.id)
        onDispose { store.clearMessages() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(chat.name, if (narrow) 32 else 40)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = chat.name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                            )
                            if (!narrow && config.screenHeightDp >= 480) Text(
                                text = "Private chat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val number = store.chats.firstOrNull { it.id == chat.id }?.name
                            ?: prefs["phone:" + chat.id]
                        if (number.isBlank()) store.error = "Reopen the conversation from the inbox to dial."
                        else try {
                            context.startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.fromParts("tel", number, null)))
                        } catch (_: android.content.ActivityNotFoundException) {
                            store.error = "No dialer available."
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "Voice call"
                        )
                    }

                    Box {
                        IconButton(onClick = { chatMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Chat options"
                            )
                        }
                        DropdownMenu(
                            expanded = chatMenuExpanded,
                            onDismissRequest = { chatMenuExpanded = false }
                        ) {
                            DropdownMenuItem(text = { Text("Invite to Tic Tac Toe") }, onClick = {
                                chatMenuExpanded = false
                                store.send(chat.id, GridGame.prefix + GridGame.empty.chunked(3).joinToString("\n")) {}
                            })
                            DropdownMenuItem(text = { Text("Search messages") }, onClick = {
                                search = ""
                                chatMenuExpanded = false
                            })
                            listOf("pin" to "Pin", "archive" to "Archive").forEach { (key, title) ->
                                val flag = key + ":" + chat.id
                                DropdownMenuItem(text = { Text(if (prefs.active(flag)) "Un" + key else title) },
                                    onClick = {
                                        prefs.toggle(flag)
                                        chatMenuExpanded = false
                                        if (key == "archive") onBack()
                                    })
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White).navigationBarsPadding().imePadding()
            ) {
                search?.let {
                    OutlinedTextField(it, { search = it }, Modifier.fillMaxWidth(),
                        label = { Text("Search loaded messages") },
                        trailingIcon = { TextButton(onClick = { search = null }) { Text("Close") } })
                }
                if (editing != null || quote != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (editing != null) "Editing message" else "↪ " + quote?.text.orEmpty().take(60),
                            Modifier.weight(1f).padding(10.dp), color = ChatBlueDark)
                        TextButton(onClick = {
                            if (editing != null) messageText = prefs["draft:" + chat.id]
                            editing = null
                            quote = null
                        }) { Text("Cancel") }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (narrow) 4.dp else 10.dp,
                            vertical = if (config.screenHeightDp < 480) 2.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaMenu(store, chat.id, prefs) {
                        val draft = messageText.trim()
                        if (draft.isBlank() || editing != null || quote != null) {
                            context.notice("Type a new text message first.")
                        } else pickDate(context) { time ->
                            if (schedule(context, store.uid, chat.id, draft, time)) {
                                if (messageText.trim() == draft) messageText = ""
                                context.notice("Scheduled. Delivery depends on network and Android background limits.")
                            } else context.notice("Choose a future time or try again.")
                        }
                    }
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it.take(4000) },
                        placeholder = { Text("Message") },
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent),
                        maxLines = if (config.screenHeightDp < 480) 1 else 4,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (messageText.isBlank() && editing == null) {
                        androidx.compose.material3.FilledIconButton(
                            modifier = Modifier.size(48.dp),
                            onClick = {
                                try {
                                    speech.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
                                } catch (_: android.content.ActivityNotFoundException) {
                                    store.error = "Speech recognition isn't installed on this device."
                                }
                            }) { Icon(Icons.Default.Mic, "Dictate message") }
                    } else androidx.compose.material3.FilledIconButton(
                        modifier = Modifier.size(48.dp),
                        onClick = {
                            if (messageText.isNotBlank()) {
                                val edit = editing
                                val original = messageText.trim()
                                val body = quote?.let { "> " + it.text.take(120) + "\n" + original } ?: original
                                if (body.length > 4000) {
                                    store.error = "Shorten your reply to fit 4000 characters."
                                } else if (edit != null) {
                                    store.edit(chat.id, edit, original) {
                                        if (editing == null && messageText.isBlank()) {
                                            editing = edit
                                            messageText = original
                                        }
                                    }
                                    editing = null
                                    messageText = prefs["draft:" + chat.id]
                                } else {
                                    messageText = ""
                                    quote = null
                                    store.send(chat.id, body) {
                                        if (messageText.isEmpty()) messageText = body
                                    }
                                }
                            }
                        },
                        enabled = messageText.isNotBlank()
                    ) {
                        Icon(if (editing == null) Icons.AutoMirrored.Filled.Send else Icons.Default.Check, if (editing == null) "Send" else "Save")
                    }
                }
            }
        }
    ) { innerPadding ->
        val list = androidx.compose.foundation.lazy.rememberLazyListState()
        val scrollScope = rememberCoroutineScope()
        val newest = store.messages.lastOrNull()
        val results = remember(store.messages, search) {
            store.messages.asReversed().filter { it.text.contains(search.orEmpty(), true) }
        }
        LaunchedEffect(newest?.id, search) {
            if (results.isNotEmpty() && (search != null || newest?.fromMe == true || list.firstVisibleItemIndex <= 1))
                list.scrollToItem(0)
        }
        Box(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
        val wall = prefs["wall:" + chat.id]
        if (wall.isNotEmpty()) Photo(wall, Modifier.fillMaxSize(), crop = true)
        LazyColumn(
            state = list,
            reverseLayout = true,
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(if (wall.isNotEmpty()) listOf(Color.Transparent, Color.Transparent) else when (prefs["wall"]) {
                    "Ocean" -> listOf(ChatBlueDark, Color(0xFF007C92))
                    "Ice" -> listOf(Color(0xFFDCEFFF), Color(0xFFBAD3EE))
                    else -> listOf(ChatBlueDark, Color(0xFF103963))
                })),
            contentPadding = PaddingValues(horizontal = if (narrow) 9.dp else 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom)
        ) {
            items(results, key = { it.id }) { message ->
                val deleting = message.id in deletedMessageIds
                val smoke by androidx.compose.animation.core.animateFloatAsState(
                    if (deleting) 1f else 0f, tween(450), label = "Disperse")
                AnimatedVisibility(
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        val t = smoke
                        if (t > 0f && t < 1f) {
                            repeat(28) { index ->
                                val x = size.width - 28.dp.toPx() - (index * 23 % 95).dp.toPx() +
                                    kotlin.math.sin(index * 2f) * t * 40.dp.toPx()
                                val y = size.height / 2 - t * (25 + index * 17 % 60).dp.toPx()
                                drawCircle(Color(0xFFB9DDFC).copy(alpha = (1f - t) * 0.55f),
                                    radius = (3f + t * (index % 12)).dp.toPx(), center = Offset(x, y))
                            }
                        }
                    },
                    visible = !deleting,
                    exit = fadeOut(tween(450)) +
                        shrinkVertically(tween(450)) +
                        scaleOut(tween(450))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (message.fromMe) {
                            Arrangement.End
                        } else {
                            Arrangement.Start
                        }
                    ) {
                        Box {
                            Card(
                                modifier = Modifier.widthIn(max = bubbleWidth).pointerInput(message.id, editing) {
                                    var distance = 0f
                                    detectHorizontalDragGestures(onDragStart = { distance = 0f },
                                        onDragEnd = {
                                            if (distance > 54.dp.toPx() && editing == null) quote = message
                                        }) { _, amount -> distance += amount }
                                }.combinedClickable(
                                    onClick = { },
                                    onLongClick = {
                                        messageMenuIndex = message.id
                                    }
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (message.fromMe) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                ),
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (message.fromMe) 18.dp else 4.dp,
                                    bottomEnd = if (message.fromMe) 4.dp else 18.dp
                                )
                            ) {
                                val board = GridGame.parse(message.text)
                                if (message.media.isNotEmpty()) Attachment(message)
                                else if (board != null && message.id == store.messages.lastOrNull { it.text.startsWith(GridGame.prefix) }?.id) {
                                    TurnBoard(board, message.fromMe) { move -> store.send(chat.id, move) {} }
                                } else Text(
                                    text = message.text,
                                    modifier = Modifier.padding(start = 13.dp, end = 13.dp, top = 9.dp, bottom = 3.dp),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                val stamp = listOfNotNull(
                                    message.reactions.values.joinToString(" ").takeIf { it.isNotEmpty() },
                                    if (message.edited) "edited" else null,
                                    message.sentAt.takeIf { it.isNotBlank() }
                                ).joinToString("  ")
                                if (stamp.isNotEmpty()) Text(stamp, style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.align(Alignment.End).padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                                    color = if (message.fromMe) Color.White.copy(alpha = .86f) else MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            DropdownMenu(
                                expanded = messageMenuIndex == message.id,
                                onDismissRequest = { messageMenuIndex = null }
                            ) {
                                Row {
                                    listOf("👍", "❤️", "😂", "🎉").forEach { emoji ->
                                        IconButton(onClick = {
                                            store.react(chat.id, message, emoji)
                                            messageMenuIndex = null
                                        }) { Text(emoji) }
                                    }
                                }
                                DropdownMenuItem(text = { Text("Reply") }, enabled = editing == null, onClick = {
                                    quote = message
                                    messageMenuIndex = null
                                })
                                DropdownMenuItem(text = { Text("Forward") }, onClick = {
                                    forward = message
                                    messageMenuIndex = null
                                })
                                if (message.fromMe && message.media.isEmpty()) DropdownMenuItem(text = { Text("Edit") }, onClick = {
                                    if (editing == null) prefs["draft:" + chat.id] = messageText
                                    editing = message
                                    quote = null
                                    messageText = message.text
                                    messageMenuIndex = null
                                })
                                if (message.fromMe) DropdownMenuItem(
                                    text = { Text("Delete for both") },
                                    onClick = {
                                        deletedMessageIds =
                                            deletedMessageIds + message.id
                                        store.delete(chat.id, message) {
                                            deletedMessageIds = deletedMessageIds - message.id
                                        }
                                        messageMenuIndex = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        if (results.isEmpty() && search != null) {
            Text("No matching messages", Modifier.align(Alignment.Center)
                .background(ChatBlueDark, RoundedCornerShape(18.dp)).padding(12.dp), color = Color.White)
        }
        if (list.firstVisibleItemIndex > 1 && results.isNotEmpty()) {
            androidx.compose.material3.SmallFloatingActionButton(
                onClick = { scrollScope.launch { list.animateScrollToItem(0) } },
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                containerColor = Color.White, contentColor = ChatBlue
            ) { Icon(Icons.Default.KeyboardArrowDown, "Jump to latest") }
        }
        }
    }
}
