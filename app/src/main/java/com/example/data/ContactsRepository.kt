package com.example.data

import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DeviceContact(
    val id: Long,
    val name: String,
    val number: String,
    val email: String = "",
    val photoUri: String? = null,
    val isFavorite: Boolean = false,
)

/**
 * Full Android ContactsContract repository supporting read, add, edit, delete,
 * favorite toggle, photo URIs, and vCard (.vcf) export/import.
 */
object ContactsRepository {
    suspend fun loadContacts(context: Context): List<DeviceContact> = withContext(Dispatchers.IO) {
        val list = mutableListOf<DeviceContact>()
        try {
            val cr = context.contentResolver
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                ContactsContract.CommonDataKinds.Phone.STARRED,
            )
            cr.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val starIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                val seen = HashSet<String>()
                while (cursor.moveToNext() && list.size < 400) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                    val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                    if (name.isEmpty() || num.isEmpty()) continue
                    val key = "$id:${num.filter(Char::isDigit)}"
                    if (!seen.add(key)) continue
                    val photo = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                    val fav = if (starIdx >= 0) cursor.getInt(starIdx) == 1 else false
                    list.add(DeviceContact(id = id, name = name, number = num, photoUri = photo, isFavorite = fav))
                }
            }
        } catch (_: Exception) {
            // Permission not granted or provider unavailable
        }
        list
    }

    suspend fun insertContact(context: Context, name: String, number: String, email: String = ""): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val ops = arrayListOf<ContentProviderOperation>()
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                        .build(),
                )
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, name.trim())
                        .build(),
                )
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, number.trim())
                        .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                        .build(),
                )
                if (email.isNotBlank()) {
                    ops.add(
                        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                            .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, email.trim())
                            .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_HOME)
                            .build(),
                    )
                }
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                true
            }.getOrDefault(false)
        }

    suspend fun updateContact(context: Context, contactId: Long, newName: String, newNumber: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val ops = arrayListOf<ContentProviderOperation>()
                ops.add(
                    ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data.CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                            arrayOf(contactId.toString(), ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE),
                        )
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, newName.trim())
                        .build(),
                )
                ops.add(
                    ContentProviderOperation.newUpdate(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data.CONTACT_ID}=? AND ${ContactsContract.Data.MIMETYPE}=?",
                            arrayOf(contactId.toString(), ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE),
                        )
                        .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, newNumber.trim())
                        .build(),
                )
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                true
            }.getOrDefault(false)
        }

    suspend fun setFavorite(context: Context, contactId: Long, favorite: Boolean): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val values = android.content.ContentValues().apply {
                    put(ContactsContract.Contacts.STARRED, if (favorite) 1 else 0)
                }
                val uri = ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId)
                context.contentResolver.update(uri, values, null, null) > 0
            }.getOrDefault(false)
        }

    suspend fun deleteContact(context: Context, contactId: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contactId.toString())
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)
    }

    fun exportVCard(contacts: List<DeviceContact>): String {
        val sb = StringBuilder()
        contacts.forEach { c ->
            sb.appendLine("BEGIN:VCARD")
            sb.appendLine("VERSION:3.0")
            sb.appendLine("FN:${c.name.replace("\n", " ")}")
            sb.appendLine("TEL;TYPE=CELL:${c.number}")
            if (c.email.isNotBlank()) sb.appendLine("EMAIL:${c.email}")
            sb.appendLine("END:VCARD")
        }
        return sb.toString()
    }

    suspend fun importVCard(context: Context, vcfText: String): Int = withContext(Dispatchers.IO) {
        var imported = 0
        var fn = ""
        var tel = ""
        var email = ""
        vcfText.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.equals("BEGIN:VCARD", ignoreCase = true) -> {
                    fn = ""; tel = ""; email = ""
                }
                line.startsWith("FN:", ignoreCase = true) -> fn = line.substringAfter(":").trim()
                line.startsWith("TEL", ignoreCase = true) && line.contains(":") -> {
                    if (tel.isBlank()) tel = line.substringAfter(":").trim()
                }
                line.startsWith("EMAIL", ignoreCase = true) && line.contains(":") -> {
                    if (email.isBlank()) email = line.substringAfter(":").trim()
                }
                line.equals("END:VCARD", ignoreCase = true) -> {
                    if (fn.isNotBlank() && tel.isNotBlank()) {
                        if (insertContact(context, fn, tel, email)) imported++
                    }
                }
            }
        }
        imported
    }
}
