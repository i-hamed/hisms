package com.hisms.app.data

import android.app.PendingIntent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.hisms.app.sms.DeliveryReceiver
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
            Telephony.Sms.READ,
            Telephony.Sms.STATUS,
            Telephony.Sms.SUBSCRIPTION_ID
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
                val type = cursor.getInt(5)
                result += SmsMessage(
                    id = cursor.getLong(0),
                    threadId = cursor.getLong(1),
                    address = address,
                    body = body,
                    timestamp = cursor.getLong(4),
                    isIncoming = type == Telephony.Sms.MESSAGE_TYPE_INBOX,
                    isRead = cursor.getInt(6) == 1,
                    category = Categorizer.categorize(body, address),
                    status = cursor.getInt(7),
                    failed = type == Telephony.Sms.MESSAGE_TYPE_FAILED,
                    subId = cursor.getInt(8)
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
        RemoteServer.notifyChanged()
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

    fun deleteMessages(ids: Set<Long>) {
        ids.forEach { id ->
            context.contentResolver.delete(
                Telephony.Sms.CONTENT_URI,
                "${Telephony.Sms._ID} = ?",
                arrayOf(id.toString())
            )
        }
    }

    fun restoreMessages(items: List<TrashStore.Item>) {
        items.forEach { item ->
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, item.address)
                put(Telephony.Sms.BODY, item.body)
                put(Telephony.Sms.DATE, item.timestamp)
                put(Telephony.Sms.READ, 1)
                put(
                    Telephony.Sms.TYPE,
                    if (item.isIncoming) Telephony.Sms.MESSAGE_TYPE_INBOX else Telephony.Sms.MESSAGE_TYPE_SENT
                )
            }
            val uri = if (item.isIncoming) Telephony.Sms.Inbox.CONTENT_URI else Telephony.Sms.Sent.CONTENT_URI
            context.contentResolver.insert(uri, values)
        }
    }

    fun deleteThread(threadId: Long) {
        context.contentResolver.delete(
            Telephony.Sms.CONTENT_URI,
            "${Telephony.Sms.THREAD_ID} = ?",
            arrayOf(threadId.toString())
        )
    }

    /**
     * Sends a text. subId is the SIM to use (-1 for the default SIM).
     * Returns null on success, or a short error message instead of crashing.
     */
    fun sendSms(address: String, body: String, subId: Int = -1): String? {
        return try {
            val now = System.currentTimeMillis()
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, address)
                put(Telephony.Sms.BODY, body)
                put(Telephony.Sms.DATE, now)
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
                if (subId >= 0) put(Telephony.Sms.SUBSCRIPTION_ID, subId)
            }
            // Store first so the message appears in the thread immediately.
            val uri: Uri = context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
                ?: return "could not save the message"
            val id = ContentUris.parseId(uri)

            // Always use the default SIM (simple and reliable).
            val manager = if (subId >= 0) {
                try {
                    SmsManager.getSmsManagerForSubscriptionId(subId)
                } catch (e: SecurityException) {
                    smsManager()
                }
            } else {
                smsManager()
            }
            val parts = manager.divideMessage(body)
            val wantReport = AppSettings(context).deliveryReports

            val sentIntent = Intent(context, SmsSentReceiver::class.java)
                .putExtra(SmsSentReceiver.EXTRA_ID, id)
                .putExtra(SmsSentReceiver.EXTRA_SUB, subId)
            val sentPending = PendingIntent.getBroadcast(
                context, id.toInt(), sentIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            var deliverPending: PendingIntent? = null
            if (wantReport) {
                val deliverIntent = Intent(context, DeliveryReceiver::class.java)
                    .putExtra(SmsSentReceiver.EXTRA_ID, id)
                // MUTABLE is required: the system adds the "pdu" extra to this intent.
                deliverPending = PendingIntent.getBroadcast(
                    context, id.toInt() + 1, deliverIntent,
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }

            if (parts.size == 1) {
                manager.sendTextMessage(address, null, body, sentPending, deliverPending)
            } else {
                val sentList = ArrayList<PendingIntent>(parts.size)
                repeat(parts.size) { sentList.add(sentPending) }
                var deliveryList: ArrayList<PendingIntent>? = null
                if (deliverPending != null) {
                    deliveryList = ArrayList<PendingIntent>(parts.size).also { list ->
                        repeat(parts.size) { list.add(deliverPending) }
                    }
                }
                manager.sendMultipartTextMessage(address, null, parts, sentList, deliveryList)
            }
            null
        } catch (e: Throwable) {
            "${e.javaClass.simpleName}: ${e.message ?: "no details"}"
        }
    }

    @Suppress("DEPRECATION")
    private fun smsManager(): SmsManager =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            SmsManager.getDefault()
        }
}
