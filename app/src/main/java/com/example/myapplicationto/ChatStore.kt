package com.example.myapplicationto

import android.telephony.PhoneNumberUtils
import androidx.compose.runtime.*
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal data class ChatPreview(val id: String, val name: String, val lastMessage: String, val time: String,
    val updatedAt: String = "")
internal data class MessagePreview(val text: String, val fromMe: Boolean, val id: String,
    val reactions: Map<String, String>, val edited: Boolean, val media: String = "", val kind: String = "",
    val sentAt: String = "")

private fun displayTime(utc: String, inbox: Boolean = false): String {
    if (utc.length < 19) return ""
    val parser = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
    parser.timeZone = java.util.TimeZone.getTimeZone("UTC")
    val date = runCatching { parser.parse(utc.take(19)) }.getOrNull() ?: return ""
    val pattern = if (inbox && !android.text.format.DateUtils.isToday(date.time)) "d MMM" else "HH:mm"
    return java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()).format(date)
}

private fun str(value: String) = JSONObject().put("stringValue", value)
private fun strings(values: List<String>) = JSONObject().put("arrayValue",
    JSONObject().put("values", JSONArray(values.map(::str))))

internal data class ContactIssue(val name: String, val number: String, val detail: String,
    val retry: Boolean = false, val invite: Boolean = false)

internal fun directoryUid(response: String): String? {
    val row = JSONArray(response).getJSONObject(0)
    if (row.has("missing")) return null
    return row.getJSONObject("found").getJSONObject("fields").getJSONObject("uid")
        .getString("stringValue").also { require(it.isNotBlank()) }
}

private fun failureHint(e: Exception): String = when (e.message) {
    "Firestore 401" -> "Sign out and sign in again to verify your session."
    "Firestore 403" -> "Access denied. Check your verified sign-in and the chatbox database rules."
    "Firestore 404" -> "The chatbox database was not found. Check the Firebase project."
    "Firestore 429" -> "Too many requests. Wait a minute and try again."
    "Firestore 400" -> "Firestore rejected the request. Check the database configuration."
    else -> when (e) {
        is java.net.SocketTimeoutException -> "The connection timed out. Try again."
        is java.net.UnknownHostException, is java.net.ConnectException -> "Check your internet connection and retry."
        is org.json.JSONException -> "The server returned incomplete data."
        else -> if (e.message?.startsWith("Firestore ") == true) "Server error (${e.message}). Try again."
            else "Check your network and try again."
    }
}

internal class ChatStore(private val user: FirebaseUser, private val scope: CoroutineScope) {
    val uid = user.uid
    private val phone = requireNotNull(user.phoneNumber)
    private val project = FirebaseApp.getInstance().options.projectId
    private val root = "projects/$project/databases/chatbox/documents"
    var chats by mutableStateOf(emptyList<ChatPreview>())
        private set
    var messages by mutableStateOf(emptyList<MessagePreview>())
        private set
    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set

    private suspend fun request(path: String, body: JSONObject? = null): String = withContext(Dispatchers.IO) {
        val token = requireNotNull(Tasks.await(user.getIdToken(false)).token)
        val connection = URL("https://firestore.googleapis.com/v1/$root$path").openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            val code = connection.responseCode
            if (code == 404 && body == null) return@withContext "{}"
            if (code !in 200..299) throw IOException("Firestore $code")
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun write(path: String, fields: JSONObject, timestamp: String? = null): JSONObject {
        val change = JSONObject().put("update", JSONObject().put("name", "$root/$path").put("fields", fields))
        if (timestamp != null) change.put("updateTransforms", JSONArray().put(
            JSONObject().put("fieldPath", timestamp).put("setToServerValue", "REQUEST_TIME")))
        return change
    }

    private suspend fun commit(vararg changes: JSONObject) {
        request(":commit", JSONObject().put("writes", JSONArray(changes.toList())))
    }

    private suspend fun query(parent: String, collection: String, filter: JSONObject): List<JSONObject> {
        filter.put("from", JSONArray().put(JSONObject().put("collectionId", collection)))
        val rows = JSONArray(request("$parent:runQuery", JSONObject().put("structuredQuery", filter)))
        return (0 until rows.length()).mapNotNull { rows.getJSONObject(it).optJSONObject("document") }
    }

    private fun launchRequest(reason: String, failed: () -> Unit = {}, action: suspend () -> Unit) =
        scope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                failed()
                error = "$reason ${failureHint(e)}"
            }
        }

    private val profileLock = kotlinx.coroutines.sync.Mutex()
    private var registered = false

    fun register() = launchRequest("Profile sync failed.") { ensureProfile() }

    private suspend fun ensureProfile() = profileLock.withLock {
        if (registered) return@withLock
        commit(write("users/$uid", JSONObject().put("phone", str(phone)), "lastActive"),
            write("directory/$phone", JSONObject().put("uid", str(uid))))
        registered = true
    }

    // Only read visible conversations. Never download attachment bytes for the inbox.
    suspend fun latestLine(id: String): String {
        val projection = JSONArray()
        for (key in listOf("sender", "text", "kind", "createdAt")) {
            projection.put(JSONObject().put("fieldPath", key))
        }
        val order = JSONObject().put("field", JSONObject().put("fieldPath", "createdAt"))
            .put("direction", "DESCENDING")
        val filter = JSONObject().put("select", JSONObject().put("fields", projection))
            .put("orderBy", JSONArray().put(order)).put("limit", 1)
        val fields = query("/chats/$id", "messages", filter).firstOrNull()
            ?.getJSONObject("fields") ?: return "Start a conversation"
        val prefix = if (fields.optJSONObject("sender")?.optString("stringValue") == uid) "You: " else ""
        val body = fields.optJSONObject("text")?.optString("stringValue").orEmpty()
        val label = when (fields.optJSONObject("kind")?.optString("stringValue")) {
            "photo" -> "Photo"
            "voice" -> "Voice message"
            "document" -> "Document · $body"
            else -> if (body.startsWith(GridGame.prefix)) "Tic Tac Toe" else body
        }
        return prefix + label.take(140).replace('\n', ' ')
    }

    suspend fun inbox(): List<ChatPreview> {
        val condition = JSONObject().put("field", JSONObject().put("fieldPath", "members"))
            .put("op", "ARRAY_CONTAINS").put("value", str(uid))
        return query("", "chats", JSONObject().put("where", JSONObject().put("fieldFilter", condition)))
            .sortedByDescending { it.getJSONObject("fields").optJSONObject("updatedAt")?.optString("timestampValue") }
            .mapNotNull { doc ->
                val fields = doc.getJSONObject("fields")
                val numbers = fields.getJSONObject("phones").getJSONObject("arrayValue").getJSONArray("values")
                val peer = (0..1).map { numbers.getJSONObject(it).getString("stringValue") }.firstOrNull { it != phone }
                    ?: return@mapNotNull null
                ChatPreview(doc.getString("name").substringAfterLast('/'), peer, "Open conversation",
                    displayTime(fields.optJSONObject("updatedAt")?.optString("timestampValue").orEmpty(), inbox = true),
                    fields.optJSONObject("updatedAt")?.optString("timestampValue").orEmpty())
            }
    }

    suspend fun newestSender(id: String): Pair<String, String>? {
        val field = JSONObject().put("fieldPath", "createdAt")
        val order = JSONObject().put("field", field).put("direction", "DESCENDING")
        val fields = JSONArray().put(field).put(JSONObject().put("fieldPath", "sender"))
        val row = query("/chats/$id", "messages", JSONObject()
            .put("select", JSONObject().put("fields", fields))
            .put("orderBy", JSONArray().put(order)).put("limit", 1)).firstOrNull()
            ?.getJSONObject("fields") ?: return null
        return row.getJSONObject("sender").getString("stringValue") to
            row.getJSONObject("createdAt").getString("timestampValue")
    }

    fun watchChats(onRefresh: suspend (List<ChatPreview>) -> Unit = {}) = launchRequest("Could not load chats.") {
        while (currentCoroutineContext().isActive) {
            chats = inbox()
            onRefresh(chats)
            delay(30000)
        }
    }

    var issue by mutableStateOf<ContactIssue?>(null)
    private var pending: Job? = null

    fun cancelConnect() {
        pending?.cancel()
        pending = null
        busy = false
        issue = null
    }

    fun connect(name: String, raw: String, open: (ChatPreview) -> Unit) {
        if (busy) return
        val number = PhoneNumberUtils.formatNumberToE164(raw, "IN")
        if (number == null || number == phone) {
            issue = ContactIssue(name, raw, if (number == null) "Save a valid number with its country code."
                else "This is your number. Use Personal notes to save messages for yourself.")
            return
        }
        chats.firstOrNull { it.name == number }?.let { open(it); return }
        busy = true
        pending = scope.launch {
            var stage = "Could not sync your profile."
            try {
                ensureProfile()
                stage = "Could not check this contact."
                val lookup = JSONObject().put("documents", JSONArray().put("$root/directory/$number"))
                val peer = directoryUid(request(":batchGet", lookup))
                if (peer == null) {
                    issue = ContactIssue(name, number,
                        "No ChatBox account found for this number. Ask them to sign in with it, then tap their name again. SMS charges may apply.",
                        invite = true)
                    return@launch
                }
                if (peer == uid) {
                    issue = ContactIssue(name, number, "This number is linked to your own account.")
                    return@launch
                }
                stage = "Could not create the conversation."
                val members = listOf(uid, peer).sorted()
                val phones = if (members.first() == uid) listOf(phone, number) else listOf(number, phone)
                val id = members.joinToString("_")
                commit(write("chats/$id", JSONObject().put("members", strings(members))
                    .put("phones", strings(phones)), "updatedAt"))
                open(ChatPreview(id, name, "", ""))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                issue = ContactIssue(name, number, "$stage ${failureHint(e)}", retry = true)
            } finally {
                if (isActive) busy = false
            }
        }
    }

    private var currentRoom: String? = null
    private var refresh: Job? = null
    fun clearMessages() {
        currentRoom = null
        refresh?.cancel()
        messages = emptyList()
    }

    fun watchMessages(id: String) {
        currentRoom = id
        refresh?.cancel()
        refresh = launchRequest("Could not load messages.") {
            val order = JSONObject().put("field", JSONObject().put("fieldPath", "createdAt"))
                .put("direction", "DESCENDING")
            while (currentCoroutineContext().isActive) {
                val docs = query("/chats/$id", "messages",
                    JSONObject().put("orderBy", JSONArray().put(order)).put("limit", 100))
                messages = docs.asReversed().map { doc ->
                    val fields = doc.getJSONObject("fields")
                    MessagePreview(fields.getJSONObject("text").getString("stringValue"),
                        fields.getJSONObject("sender").getString("stringValue") == uid,
                        doc.getString("name").substringAfterLast('/'),
                        fields.optJSONObject("reactions")?.optJSONObject("mapValue")
                            ?.optJSONObject("fields")?.let { map ->
                                map.keys().asSequence().associateWith { map.getJSONObject(it).getString("stringValue") }
                            }.orEmpty(), fields.has("editedAt"),
                        fields.optJSONObject("media")?.optString("bytesValue").orEmpty(),
                        fields.optJSONObject("kind")?.optString("stringValue").orEmpty(),
                        displayTime(fields.optJSONObject("createdAt")?.optString("timestampValue").orEmpty()))
                }
                delay(10000)
            }
        }
    }

    fun send(id: String, body: String, kind: String = "", media: String = "", failed: () -> Unit) {
        launchRequest("Send failed.", failed) {
            deliver(id, body, java.util.UUID.randomUUID().toString(), kind, media)
            if (currentRoom == id) watchMessages(id)
        }
    }

    suspend fun deliver(id: String, body: String, mid: String, kind: String = "", media: String = "") {
            val fields = JSONObject().put("sender", str(uid)).put("text", str(body))
            if (media.isNotEmpty()) fields.put("kind", str(kind)).put("media", JSONObject().put("bytesValue", media))
            val change = write("chats/$id", JSONObject(), "updatedAt")
                .put("updateMask", JSONObject().put("fieldPaths", JSONArray().put("updatedAt")))
                .put("currentDocument", JSONObject().put("exists", true))
            commit(change, write("chats/$id/messages/$mid", fields, "createdAt")
                .put("currentDocument", JSONObject().put("exists", false)))
    }

    fun edit(id: String, message: MessagePreview, text: String, failed: () -> Unit) {
        if (!message.fromMe || text.isBlank()) return
        launchRequest("Edit failed.", failed) {
            commit(write("chats/$id/messages/${message.id}", JSONObject().put("text", str(text)), "editedAt")
                .put("updateMask", JSONObject().put("fieldPaths", JSONArray().put("text")))
                .put("currentDocument", JSONObject().put("exists", true)))
            if (currentRoom == id) watchMessages(id)
        }
    }

    fun react(id: String, message: MessagePreview, emoji: String) {
        launchRequest("Reaction failed.") {
            val map = JSONObject()
            if (message.reactions[uid] != emoji) map.put(uid, str(emoji))
            val fields = JSONObject().put("reactions", JSONObject().put("mapValue", JSONObject().put("fields", map)))
            commit(write("chats/$id/messages/${message.id}", fields)
                .put("updateMask", JSONObject().put("fieldPaths", JSONArray().put("reactions.`$uid`")))
                .put("currentDocument", JSONObject().put("exists", true)))
            if (currentRoom == id) watchMessages(id)
        }
    }

    fun delete(id: String, message: MessagePreview, failed: () -> Unit) {
        if (!message.fromMe) return
        launchRequest("Delete failed.", failed) {
            commit(JSONObject().put("delete", "$root/chats/$id/messages/" + message.id))
            if (currentRoom == id) watchMessages(id)
        }
    }

    suspend fun status(id: String, author: String): String {
        val doc = try { JSONObject(request("/chats/$id/status/$author")) }
        catch (e: IOException) {
            if (e.message == "Firestore 403") return ""
            throw e
        }
        return doc.optJSONObject("fields")?.optJSONObject("text")?.optString("stringValue").orEmpty()
    }

    suspend fun postStatus(id: String, text: String) {
        val path = "chats/$id/status/$uid"
        if (text.isEmpty()) commit(JSONObject().put("delete", "$root/$path"))
        else commit(write(path, JSONObject().put("text", str(text)), "createdAt"))
    }
}
