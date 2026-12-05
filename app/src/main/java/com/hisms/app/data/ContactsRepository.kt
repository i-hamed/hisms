package com.hisms.app.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.BlockedNumberContract
import android.provider.ContactsContract
import androidx.core.content.ContextCompat

data class ContactItem(val name: String, val number: String)

data class BlockedEntry(val id: Long, val number: String)

object ContactKeys {
    // Compare the last 10 digits so +98912..., 0912... and 912... match the same person.
    fun key(number: String): String {
        val digits = number.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }
}

class ContactsRepository(private val context: Context) {

    fun readContacts(): List<ContactItem> {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return emptyList()

        val nameCol = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        val numberCol = ContactsContract.CommonDataKinds.Phone.NUMBER
        val result = mutableListOf<ContactItem>()

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(nameCol, numberCol),
            null,
            null,
            "$nameCol COLLATE NOCASE ASC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0) ?: continue
                val number = cursor.getString(1) ?: continue
                result += ContactItem(name, number)
            }
        }
        return result.distinctBy { ContactKeys.key(it.number) }
    }

    fun blockedNumbers(): List<BlockedEntry> {
        val result = mutableListOf<BlockedEntry>()
        context.contentResolver.query(
            BlockedNumberContract.BlockedNumbers.CONTENT_URI,
            arrayOf(
                BlockedNumberContract.BlockedNumbers.COLUMN_ID,
                BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER
            ),
            null,
            null,
            null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                result += BlockedEntry(cursor.getLong(0), cursor.getString(1) ?: "")
            }
        }
        return result
    }

    fun block(number: String) {
        val values = ContentValues().apply {
            put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number)
        }
        context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, values)
    }

    fun unblock(id: Long) {
        context.contentResolver.delete(
            BlockedNumberContract.BlockedNumbers.CONTENT_URI,
            "${BlockedNumberContract.BlockedNumbers.COLUMN_ID} = ?",
            arrayOf(id.toString())
        )
    }
}
