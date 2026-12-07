package com.hisms.app.sms

import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/** Receives the carrier's delivery report and stores it on the sent message. */
class DeliveryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(SmsSentReceiver.EXTRA_ID, -1L)
        if (id < 0) return
        val pdu = intent.getByteArrayExtra("pdu") ?: return

        // Some phones send no format, or the other one; try the common ones before giving up.
        val formats = listOfNotNull(intent.getStringExtra("format"), "3gpp", "3gpp2").distinct()
        var status: Int? = null
        for (format in formats) {
            status = try {
                android.telephony.SmsMessage.createFromPdu(pdu, format)?.status
            } catch (e: Exception) {
                null
            }
            if (status != null) break
        }
        if (status == null) return

        val values = ContentValues().apply {
            put(Telephony.Sms.STATUS, status)
        }
        context.contentResolver.update(
            ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, id),
            values, null, null
        )
        android.widget.Toast.makeText(context, "گزارش تحویل رسید (وضعیت $status)", android.widget.Toast.LENGTH_SHORT).show()
    }
}
