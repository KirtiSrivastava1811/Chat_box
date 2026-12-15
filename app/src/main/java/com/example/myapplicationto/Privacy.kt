package com.example.myapplicationto

import android.app.*
import android.content.*
import android.hardware.biometrics.BiometricPrompt
import android.os.*
import android.provider.CalendarContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import java.util.Calendar

internal fun Context.notice(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

@Composable
internal fun LockSetting(prefs: ChatPreferences) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Lock chats when app closes", Modifier.weight(1f))
        Switch(prefs.active("lock"), { enabled ->
            if (!enabled || context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true)
                prefs.toggle("lock")
            else context.notice("Set a phone screen lock first.")
        })
    }
}

@Composable
internal fun Locked(prefs: ChatPreferences): Boolean {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val enabled = prefs.active("lock")
    var unlocked by remember(prefs, enabled) { mutableStateOf(!enabled) }
    val signal = remember { CancellationSignal() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        unlocked = it.resultCode == Activity.RESULT_OK
    }
    DisposableEffect(activity, enabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && enabled) unlocked = false
        }
        activity?.lifecycle?.addObserver(observer)
        if (enabled) activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            activity?.lifecycle?.removeObserver(observer)
            if (enabled) activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
    DisposableEffect(Unit) { onDispose { signal.cancel() } }
    if (unlocked) return false
    Surface(Modifier.fillMaxSize()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Chat box is locked", style = MaterialTheme.typography.headlineSmall)
            if (Build.VERSION.SDK_INT >= 28) {
                Button(onClick = {
                    BiometricPrompt.Builder(context).setTitle("Unlock Chat box")
                        .setNegativeButton("Cancel", context.mainExecutor) { _, _ -> }.build()
                        .authenticate(signal, context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                unlocked = true
                            }
                            override fun onAuthenticationError(code: Int, message: CharSequence) {
                                context.notice(message.toString())
                            }
                        })
                }) { Text("Use biometrics") }
            }
            TextButton(onClick = {
                val prompt = context.getSystemService(KeyguardManager::class.java)
                    ?.createConfirmDeviceCredentialIntent("Unlock Chat box", "Confirm phone screen lock")
                if (prompt != null) launcher.launch(prompt) else context.notice("Set a screen lock in phone settings.")
            }) { Text("Use phone screen lock") }
        }
    }
    return true
}

internal fun pickDate(context: Context, birthday: Boolean = false, picked: (Long) -> Unit) {
    val date = Calendar.getInstance()
    DatePickerDialog(context, { _, year, month, day ->
        date.set(year, month, day, 9, 0, 0)
        date.set(Calendar.MILLISECOND, 0)
        if (birthday) {
            if (date.timeInMillis < System.currentTimeMillis()) date.add(Calendar.YEAR, 1)
            picked(date.timeInMillis)
        } else TimePickerDialog(context, { _, hour, minute ->
            date.set(Calendar.HOUR_OF_DAY, hour)
            date.set(Calendar.MINUTE, minute)
            picked(date.timeInMillis)
        }, 9, 0, false).show()
    }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH)).apply {
        if (!birthday) datePicker.minDate = System.currentTimeMillis()
        else datePicker.minDate = System.currentTimeMillis() - 86400000L
    }.show()
}

@Composable
internal fun Birthday(name: String) {
    val context = LocalContext.current
    TextButton(onClick = {
        pickDate(context, true) { time ->
            val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, "$name’s birthday")
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, time)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, time + 3600000L)
                .putExtra(CalendarContract.Events.RRULE, "FREQ=YEARLY")
            try {
                context.startActivity(intent)
                context.notice("Choose a reminder and save in Calendar.")
            } catch (_: ActivityNotFoundException) { context.notice("Install a calendar app to save reminders.") }
        }
    }) { Text("🎂 Birthday") }
}
