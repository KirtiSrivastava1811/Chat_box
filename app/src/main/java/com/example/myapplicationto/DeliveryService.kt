package com.example.myapplicationto

import android.app.job.*
import android.content.*
import android.os.PersistableBundle
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.*
import java.util.UUID

internal fun schedule(context: Context, uid: String, room: String, text: String, time: Long): Boolean {
    val scheduler = context.getSystemService(JobScheduler::class.java) ?: return false
    if (time <= System.currentTimeMillis() || text.isBlank() || text.length > 4000) return false
    val key = UUID.randomUUID()
    val id = key.hashCode() and Int.MAX_VALUE
    if (scheduler.getPendingJob(id) != null) return false
    val data = PersistableBundle().apply {
        putString("uid", uid)
        putString("room", room)
        putString("text", text)
        putString("mid", key.toString())
        putLong("when", time)
    }
    return try {
        scheduler.schedule(JobInfo.Builder(id, ComponentName(context, DeliveryService::class.java))
            .setPersisted(true).setExtras(data)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setMinimumLatency((time - System.currentTimeMillis()).coerceAtLeast(0))
            .build()) == JobScheduler.RESULT_SUCCESS
    } catch (_: IllegalStateException) { false }
}

class DeliveryService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val running = mutableMapOf<Int, Job>()
    override fun onStartJob(params: JobParameters): Boolean {
        val data = params.extras
        val user = FirebaseAuth.getInstance().currentUser ?: return false
        if (user.uid != data.getString("uid")) return false
        val text = data.getString("text") ?: return false
        val room = data.getString("room") ?: return false
        val mid = data.getString("mid") ?: return false
        running[params.jobId] = scope.launch {
            val retry = try {
                ChatStore(user, this).deliver(room, text, mid)
                false
            } catch (e: CancellationException) { throw e }
              catch (e: Exception) {
                e.message !in listOf("Firestore 403", "Firestore 409", "Firestore 400") &&
                    System.currentTimeMillis() - data.getLong("when") < 86400000L
            }
            running.remove(params.jobId)
            jobFinished(params, retry)
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean {
        running.remove(params.jobId)?.cancel()
        return true
    }
    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
