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
        val format = intent.getStringExtra("format")
        val status = android.telephony.SmsMessage.createFromPdu(pdu, format)?.status ?: return

        val values = ContentValues().apply {
            put(Telephony.Sms.STATUS, status)
        }
        context.contentResolver.update(
            ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, id),
            values, null, null
        )
    }
}
