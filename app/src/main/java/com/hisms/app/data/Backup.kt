package com.hisms.app.data

import android.content.ContentValues
import android.content.Context
import android.provider.Telephony
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream

fun backupKey(address: String, timestamp: Long): String = "$address|$timestamp"

object BackupFile {

    /** Writes all messages as JSON. Returns how many were written. */
    fun export(messages: List<SmsMessage>, out: OutputStream): Int {
        val array = JSONArray()
        messages.forEach { m ->
            array.put(
                JSONObject()
                    .put("address", m.address)
                    .put("body", m.body)
                    .put("date", m.timestamp)
                    .put("incoming", m.isIncoming)
            )
        }
        val root = JSONObject()
            .put("app", "Hisms")
            .put("version", 1)
            .put("messages", array)
        out.bufferedWriter(Charsets.UTF_8).use { it.write(root.toString()) }
        return messages.size
    }

    /**
     * Restores messages from JSON, skipping ones that already exist.
     * Returns the number added, or -1 if the file is not a valid backup.
     */
    fun import(context: Context, input: InputStream, existing: Set<String>): Int {
        val array: JSONArray = try {
            val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            JSONObject(text).getJSONArray("messages")
        } catch (e: Exception) {
            return -1
        }

        var added = 0
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val address = o.getString("address")
            val date = o.getLong("date")
            if (backupKey(address, date) in existing) continue

            val incoming = o.getBoolean("incoming")
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, address)
                put(Telephony.Sms.BODY, o.getString("body"))
                put(Telephony.Sms.DATE, date)
                put(Telephony.Sms.READ, 1)
                put(
                    Telephony.Sms.TYPE,
                    if (incoming) Telephony.Sms.MESSAGE_TYPE_INBOX else Telephony.Sms.MESSAGE_TYPE_SENT
                )
            }
            val uri = if (incoming) Telephony.Sms.Inbox.CONTENT_URI else Telephony.Sms.Sent.CONTENT_URI
            context.contentResolver.insert(uri, values)
            added++
        }
        return added
    }
}
