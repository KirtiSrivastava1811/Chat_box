package com.example.myapplicationto

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.example.myapplicationto.ui.theme.*
import kotlinx.coroutines.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest

internal class ChatPreferences(context: Context, uid: String) {
    private val prefs = context.getSharedPreferences("chat_$uid", Context.MODE_PRIVATE)
    private val values = mutableStateMapOf<String, String>().apply {
        prefs.all.forEach { (key, value) -> if (value is String) put(key, value) }
    }
    operator fun get(key: String) = values[key].orEmpty()
    operator fun set(key: String, value: String) {
        values[key] = value
        prefs.edit().putString(key, value).apply()
    }
    fun active(key: String) = get(key) == "yes"
    fun toggle(key: String) { set(key, if (active(key)) "" else "yes") }
}

@Composable
internal fun AccountPanel(page: String, user: FirebaseUser, prefs: ChatPreferences,
                          close: () -> Unit, logout: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            try {
                prefs["portrait"] = withContext(Dispatchers.IO) {
                    android.util.Base64.encodeToString(readFile(context, uri, true), android.util.Base64.NO_WRAP)
                }
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { context.notice("Choose a smaller image, up to 12 MB.") }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Sign out of ChatBox?") },
        text = { Text("You’ll need to verify your phone number to sign in again.") },
        confirmButton = { TextButton(onClick = { confirm = false; logout() }) { Text("Sign out") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
    var name by rememberSaveable(user.uid) { mutableStateOf(user.displayName.orEmpty()) }
    var bio by rememberSaveable(user.uid) { mutableStateOf(prefs["bio"]) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    BackHandler { if (!saving) close() }
    Surface(Modifier.fillMaxSize(), color = ChatBlueSurface) {
        Column(Modifier.safeDrawingPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = close, enabled = !saving) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                Text(page, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (page == "Personal notes") {
                    SettingsGroup("My notebook", Icons.Default.EditNote) {
                        Text("Saved automatically on this device", color = ChatMutedText)
                        OutlinedTextField(prefs["notes"], { prefs["notes"] = it.take(12000) },
                            Modifier.fillMaxWidth(), minLines = 12, placeholder = { Text("Write a note…") },
                            supportingText = { Text("${prefs["notes"].length} / 12000") })
                    }
                } else {
                    Surface(shape = MaterialTheme.shapes.large, color = ChatBlueDark) {
                        Column(Modifier.fillMaxWidth().midnight().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Box(Modifier.border(2.dp, Color.White, CircleShape).padding(5.dp)) {
                                    Avatar(name.ifBlank { "Me" }, 88, prefs["portrait"])
                                }
                                FilledTonalIconButton(onClick = {
                                    try { picker.launch("image/*") }
                                    catch (_: android.content.ActivityNotFoundException) { context.notice("No image picker available") }
                                }) { Icon(Icons.Default.PhotoCamera, "Choose profile photo for this device") }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(name.ifBlank { "Your profile" }, color = Color.White, style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(user.phoneNumber.orEmpty(), color = ChatBlueLight)
                            if (prefs["portrait"].isNotEmpty()) TextButton(onClick = { prefs["portrait"] = "" }) {
                                Text("Remove local photo", color = Color.White)
                            }
                        }
                    }
                    SettingsGroup("Profile details", Icons.Default.Person) {
                        OutlinedTextField(name, { name = it.take(48) }, Modifier.fillMaxWidth(),
                            enabled = !saving, singleLine = true, label = { Text("Display name") })
                        OutlinedTextField(bio, { bio = it.take(140) }, Modifier.fillMaxWidth(), enabled = !saving,
                            label = { Text("About me") }, minLines = 2,
                            supportingText = { Text("${bio.length} / 140") })
                        Text("Your name syncs with Firebase. Your photo and bio stay on this device.",
                            color = ChatMutedText, style = MaterialTheme.typography.bodySmall)
                        if (error) Text("Couldn’t save. Check your connection and try again.", color = MaterialTheme.colorScheme.error)
                        Button(modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = !saving && name.isNotBlank(),
                            onClick = {
                                saving = true
                                error = false
                                val about = bio.trim()
                                user.updateProfile(UserProfileChangeRequest.Builder()
                                    .setDisplayName(name.trim()).build()).addOnCompleteListener { task ->
                                    saving = false
                                    error = !task.isSuccessful
                                    if (task.isSuccessful) {
                                        prefs["bio"] = about
                                        context.notice("Profile saved")
                                        close()
                                    }
                                }
                            }) {
                            if (saving) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            else Text("Save profile")
                        }
                    }
                    SettingsGroup("Notifications", Icons.Default.Notifications) {
                        MessageAlertSetting(user.uid)
                    }
                    SettingsGroup("Privacy", Icons.Default.Lock) {
                        LockSetting(prefs)
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Hide message previews", Modifier.weight(1f))
                            Switch(prefs.active("hide"), { prefs.toggle("hide") })
                        }
                    }
                    SettingsGroup("Chat wallpaper", Icons.Default.Wallpaper) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("Navy" to listOf(ChatBlueDark, Color(0xFF103963)),
                                "Ocean" to listOf(ChatBlueDark, Color(0xFF007C92)),
                                "Ice" to listOf(Color(0xFFDCEFFF), Color(0xFFBAD3EE))).forEach { (style, colors) ->
                                val selected = prefs["wall"].ifEmpty { "Navy" } == style
                                Column(Modifier.weight(1f).clickable { prefs["wall"] = style },
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.fillMaxWidth().height(70.dp)
                                        .background(Brush.verticalGradient(colors), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center) {
                                        if (selected) Icon(Icons.Default.CheckCircle, "Selected",
                                            tint = if (style == "Ice") ChatBlue else Color.White)
                                    }
                                    Text(style, Modifier.padding(top = 6.dp), color = if (selected) ChatBlue else ChatText)
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { confirm = true }, enabled = !saving, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        Icon(Icons.Default.Logout, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign out", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, icon: ImageVector, content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = Color.White) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = ChatBlue, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}
