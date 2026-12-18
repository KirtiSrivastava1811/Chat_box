package com.example.myapplicationto

import android.content.Context
import android.graphics.BitmapFactory
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.telephony.PhoneNumberUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

internal data class ContactPreview(
    val name: String, val phone: String, val key: String,
    val thumbnail: String? = null, val starred: Boolean = false
)

internal fun mergeContacts(rows: List<ContactPreview>): List<ContactPreview> {
    val unique = linkedMapOf<String, ContactPreview>()
    for (row in rows) {
        val old = unique[row.key]
        unique[row.key] = when {
            old == null -> row
            old.name == old.phone && row.name != row.phone -> row.copy(starred = old.starred || row.starred)
            else -> old.copy(starred = old.starred || row.starred, thumbnail = old.thumbnail ?: row.thumbnail)
        }
    }
    return unique.values.toList()
}

internal fun ContactPreview.matches(term: String): Boolean {
    val q = term.trim()
    if (name.contains(q, ignoreCase = true)) return true
    val digits = q.filter(Char::isDigit)
    if (digits.isEmpty() || q.any(Char::isLetter)) return false
    if (phone.filter(Char::isDigit).contains(digits) || key.filter(Char::isDigit).contains(digits)) return true
    val keypad = "22233344455566677778889999"
    return name.lowercase().filter { it in 'a'..'z' }.map { keypad[it - 'a'] }
        .joinToString("").startsWith(digits)
}

internal suspend fun readPhoneBook(context: Context): List<ContactPreview> = withContext(Dispatchers.IO) {
    val projection = arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER, Phone.NORMALIZED_NUMBER,
        Phone.PHOTO_THUMBNAIL_URI, Phone.STARRED)
    val rows = mutableListOf<ContactPreview>()
    val cursor = context.contentResolver.query(Phone.CONTENT_URI, projection, null, null,
        Phone.DISPLAY_NAME + " COLLATE LOCALIZED ASC") ?: error("Contacts unavailable")
    cursor.use {
        while (it.moveToNext()) {
            ensureActive()
            val number = it.getString(1).orEmpty().trim()
            if (number.isBlank()) continue
            val key = it.getString(2)?.takeIf { value -> value.startsWith("+") }
                ?: PhoneNumberUtils.formatNumberToE164(number, "IN")
                ?: PhoneNumberUtils.normalizeNumber(number).ifBlank { number }
            rows += ContactPreview(it.getString(0).orEmpty().trim().ifBlank { number },
                number, key, it.getString(3), it.getInt(4) != 0)
        }
    }
    mergeContacts(rows)
}

@Composable
internal fun ContactPhoto(contact: ContactPreview, revision: Int) {
    val context = LocalContext.current
    val photo by produceState<ImageBitmap?>(null, contact.thumbnail, revision) {
        value = null
        val uri = contact.thumbnail?.let(android.net.Uri::parse) ?: return@produceState
        if (uri.authority != android.provider.ContactsContract.AUTHORITY || uri.scheme != "content") return@produceState
        value = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            } catch (_: java.io.IOException) { null }
              catch (_: SecurityException) { null }
        }
    }
    Box(Modifier.size(50.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center) {
        val bitmap = photo
        if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(contact.name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary)
    }
}
