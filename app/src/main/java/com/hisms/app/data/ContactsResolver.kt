package com.hisms.app.data

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

/** Keeps only the last 10 digits so "+98 912..." and "0912..." match. */
fun phoneKey(number: String): String = number.filter { it.isDigit() }.takeLast(10)

fun contactName(contacts: Map<String, String>, address: String): String {
    val key = phoneKey(address)
    return if (key.isEmpty()) address else contacts[key] ?: address
}

class ContactsResolver(private val context: Context) {

    /** Loads all phone numbers with their names. Caller must hold READ_CONTACTS. */
    fun loadNames(): Map<String, String> {
        val result = HashMap<String, String>()
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                ),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val key = phoneKey(cursor.getString(0) ?: continue)
                    val name = cursor.getString(1) ?: continue
                    if (key.isNotEmpty()) result.putIfAbsent(key, name)
                }
            }
        } catch (e: SecurityException) {
            return emptyMap()
        }
        return result
    }

    /** Looks up one number. Returns null when there is no contact or no permission. */
    fun nameFor(address: String): String? {
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(address)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (e: SecurityException) {
            null
        }
    }
}
