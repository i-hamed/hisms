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

/** One saved contact: its name, all of its numbers, and its photo (if it has one). */
data class ContactEntry(val name: String, val numbers: List<String>, val photoUri: String?)

class ContactsResolver(private val context: Context) {

    /** All contacts, sorted by name. Caller must hold READ_CONTACTS. */
    fun loadList(): List<ContactEntry> {
        val byContact = LinkedHashMap<Long, Triple<String, MutableList<String>, String?>>()
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
                ),
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    val name = cursor.getString(1) ?: continue
                    val number = cursor.getString(2) ?: continue
                    val photo = cursor.getString(3)
                    val entry = byContact.getOrPut(id) { Triple(name, mutableListOf(), photo) }
                    if (phoneKey(number).isNotEmpty() && entry.second.none { phoneKey(it) == phoneKey(number) }) {
                        entry.second.add(number)
                    }
                }
            }
        } catch (e: SecurityException) {
            return emptyList()
        }
        return byContact.values
            .filter { it.second.isNotEmpty() }
            .map { ContactEntry(it.first, it.second, it.third) }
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

/** The address of the saved contact for this number, or null if there is none. */
fun contactLookupUri(context: Context, address: String): Uri? {
    return try {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
        context.contentResolver.query(
            uri,
            arrayOf(ContactsContract.PhoneLookup._ID, ContactsContract.PhoneLookup.LOOKUP_KEY),
            null,
            null,
            null
        )?.use { c ->
            if (c.moveToFirst()) ContactsContract.Contacts.getLookupUri(c.getLong(0), c.getString(1)) else null
        }
    } catch (e: SecurityException) {
        null
    }
}

/**
 * True when WhatsApp has synced a profile for this contact on this phone.
 * WhatsApp stores that as a row in the contacts data, so this works offline.
 */
fun hasWhatsAppProfile(context: Context, address: String): Boolean {
    return try {
        val lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(address))
        val contactId = context.contentResolver.query(
            lookup,
            arrayOf(ContactsContract.PhoneLookup._ID),
            null,
            null,
            null
        )?.use { c -> if (c.moveToFirst()) c.getLong(0) else null } ?: return false

        context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            arrayOf(ContactsContract.Data._ID),
            "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(contactId.toString(), "vnd.android.cursor.item/vnd.com.whatsapp.profile"),
            null
        )?.use { it.moveToFirst() } == true
    } catch (e: SecurityException) {
        false
    }
}
