package com.hisms.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (parts.isEmpty()) return

        val address = parts[0].originatingAddress ?: return
        val body = parts.joinToString("") { it.messageBody ?: "" }
        val time = parts[0].timestampMillis

        // As the default SMS app we must store the message ourselves.
        Telephony.Sms.Inbox.addMessage(context.contentResolver, address, body, null, time, false)
        Notifications.showIncoming(context, address, body)
    }
}
