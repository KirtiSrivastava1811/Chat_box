package com.example.myapplicationto

import android.app.*
import android.app.job.*
import android.content.*
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal object MessageAlerts {
    const val channel = "incoming_messages"
    private const val jobId = -8017
    private val lock = Mutex()
    fun prefs(c: Context, uid: String) = c.getSharedPreferences("alerts_$uid", Context.MODE_PRIVATE)
    private fun now() = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS", java.util.Locale.US)
        .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())

    fun allowed(c: Context): Boolean {
        val manager = c.getSystemService(NotificationManager::class.java) ?: return false
        return manager.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 26 ||
            manager.getNotificationChannel(channel)?.importance != NotificationManager.IMPORTANCE_NONE)
    }

    fun enable(c: Context, uid: String): Boolean {
        if (Build.VERSION.SDK_INT >= 26) {
            c.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(channel, "Chat messages", NotificationManager.IMPORTANCE_HIGH))
        }
        if (!allowed(c)) return false
        val job = JobInfo.Builder(jobId, ComponentName(c, MessageAlertJob::class.java))
            .setPersisted(true).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(15 * 60_000L).build()
        val result = runCatching { c.getSystemService(JobScheduler::class.java)?.schedule(job) }.getOrNull()
        if (result != JobScheduler.RESULT_SUCCESS) return false
        prefs(c, uid).edit().putString("since", now()).apply()
        return true
    }

    fun disable(c: Context, uid: String) {
        prefs(c, uid).edit().clear().apply()
        c.getSystemService(JobScheduler::class.java)?.cancel(jobId)
        c.getSystemService(NotificationManager::class.java)?.cancelAll()
    }

    fun read(c: Context, uid: String, room: String) {
        val data = prefs(c, uid)
        if (data.contains("since")) data.edit().putString("read:$room", now()).apply()
        c.getSystemService(NotificationManager::class.java)?.cancel(room, 1)
    }

    suspend fun check(c: Context, store: ChatStore, rooms: List<ChatPreview>) = lock.withLock {
        val data = prefs(c, store.uid)
        val since = data.getString("since", null) ?: return@withLock
        if (!allowed(c)) return@withLock
        for (room in rooms) {
            val id = room.id
            if (room.updatedAt.removeSuffix("Z") <= since || data.getString(id, null) == room.updatedAt) continue
            try {
                val latest = store.newestSender(id)
                if (data.getString("since", null) != since ||
                    FirebaseAuth.getInstance().currentUser?.uid != store.uid) return@withLock
                val read = data.getString("read:$id", null) ?: since
                if (latest != null && latest.first != store.uid &&
                    latest.second.removeSuffix("Z") > read && data.getString("last:$id", null) != latest.second) {
                    val tap = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                    val notification = NotificationCompat.Builder(c, channel)
                        .setSmallIcon(android.R.drawable.stat_notify_chat)
                        .setContentTitle("ChatBox").setContentText("New message · Tap to open ChatBox")
                        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                        .setContentIntent(tap).setAutoCancel(true).build()
                    c.getSystemService(NotificationManager::class.java)?.notify(id, 1, notification)
                    data.edit().putString("last:$id", latest.second).apply()
                }
                data.edit().putString(id, room.updatedAt).apply()
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { /* Retry this room on the next refresh. */ }
        }
    }
}

class MessageAlertJob : JobService() {
    private var task: Job? = null
    override fun onStartJob(params: JobParameters): Boolean {
        val user = FirebaseAuth.getInstance().currentUser ?: return false
        if (!MessageAlerts.prefs(this, user.uid).contains("since") || !MessageAlerts.allowed(this)) return false
        task = CoroutineScope(Dispatchers.Main).launch {
            try {
                val store = ChatStore(user, this)
                MessageAlerts.check(applicationContext, store, store.inbox())
            } catch (e: CancellationException) { throw e }
              catch (_: Exception) { /* Periodic job will retry. */ }
            finally { if (isActive) jobFinished(params, false) }
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean {
        task?.cancel()
        return true
    }
    override fun onDestroy() { task?.cancel(); super.onDestroy() }
}

@Composable
internal fun MessageAlertSetting(uid: String) {
    val c = LocalContext.current
    val data = remember(uid) { MessageAlerts.prefs(c, uid) }
    var enabled by remember(uid) { mutableStateOf(data.contains("since")) }
    var blocked by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    fun enable() {
        enabled = MessageAlerts.enable(c, uid)
        blocked = !MessageAlerts.allowed(c)
        error = !enabled && !blocked
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) enable() else blocked = true
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text("Message notifications")
            Text("Check for new chats periodically, even in the background. Message text stays private.",
                style = MaterialTheme.typography.bodySmall)
        }
        Switch(enabled, onCheckedChange = { on ->
            if (!on) {
                MessageAlerts.disable(c, uid)
                enabled = false
                blocked = false
            } else if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else enable()
        })
    }
    if (blocked || (enabled && !MessageAlerts.allowed(c))) {
        TextButton(onClick = {
            c.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", c.packageName, null)))
        }) { Text("Allow notifications in Android settings") }
    }
    if (error) Text("Could not schedule alerts. Please retry.")
}
