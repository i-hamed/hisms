package com.hisms.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.hisms.app.sms.SmsSentReceiver

class SmsRepository(private val context: Context) {

    fun readAllMessages(): List<SmsMessage> {
        val result = mutableListOf<SmsMessage>()
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ
        )

        context.contentResolver.query(
            Telephony.Sms.CONTENT_URI,
            projection,
            null,
            null,
            "${Telephony.Sms.DATE} DESC"
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val body = cursor.getString(3) ?: ""
                val address = cursor.getString(2) ?: ""
                result += SmsMessage(
                    id = cursor.getLong(0),
                    threadId = cursor.getLong(1),
                    address = address,
                    body = body,
                    timestamp = cursor.getLong(4),
                    isIncoming = cursor.getInt(5) == Telephony.Sms.MESSAGE_TYPE_INBOX,
                    isRead = cursor.getInt(6) == 1,
                    category = Categorizer.categorize(body, address)
                )
            }
        }
        return result
    }

    fun buildConversations(messages: List<SmsMessage>): List<Conversation> {
        return messages
            .groupBy { it.threadId }
            .map { (threadId, msgs) ->
                val latest = msgs.maxBy { it.timestamp }
                Conversation(
                    threadId = threadId,
                    address = latest.address,
                    displayName = latest.address,
                    lastMessage = latest.body,
                    lastTimestamp = latest.timestamp,
                    unreadCount = msgs.count { it.isIncoming && !it.isRead },
                    category = latest.category
                )
            }
            .sortedByDescending { it.lastTimestamp }
    }

    fun markThreadRead(threadId: Long) {
        val values = ContentValues().apply {
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
        }
        context.contentResolver.update(
            Telephony.Sms.CONTENT_URI,
            values,
            "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0",
            arrayOf(threadId.toString())
        )
    }

    fun sendSms(address: String, body: String) {
        val now = System.currentTimeMillis()
        // Store the message first so it shows up immediately in the thread.
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, now)
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
        }
        context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)

        val manager = smsManager()
        val parts = manager.divideMessage(body)
        val sentIntent = Intent(context, SmsSentReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, now.toInt(), sentIntent, PendingIntent.FLAG_IMMUTABLE
        )
        val pendingList = ArrayList<PendingIntent>(parts.size)
        repeat(parts.size) { pendingList.add(pending) }
        manager.sendMultipartTextMessage(address, null, parts, pendingList, null)
    }

    @Suppress("DEPRECATION")
    private fun smsManager(): SmsManager =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            SmsManager.getDefault()
        }
}
