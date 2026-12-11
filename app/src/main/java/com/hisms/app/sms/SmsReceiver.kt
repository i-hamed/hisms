package com.hisms.app.sms

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.hisms.app.data.AppSettings
import com.hisms.app.data.Categorizer
import com.hisms.app.data.ContactsResolver
import com.hisms.app.data.MessageCategory

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return

        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (parts.isEmpty()) return

        val address = parts[0].originatingAddress ?: return
        val body = parts.joinToString("") { it.messageBody ?: "" }
        val time = parts[0].timestampMillis

        val settings = AppSettings(context)
        // Blocked senders are dropped: not stored and no notification.
        if (settings.isBlocked(address)) return

        // As the default SMS app we must store the message ourselves.
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, time)
            put(Telephony.Sms.READ, 0)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
        }
        context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)

        val isOtp = Categorizer.categorize(body, address) == MessageCategory.OTP
        val code = if (isOtp) Categorizer.extractOtp(body) else null
        val title = ContactsResolver(context).nameFor(address) ?: address

        if (!settings.isMuted(address)) {
            Notifications.showIncoming(
                context, title, body, code, settings,
                address = address,
                subId = intent.getIntExtra("subscription", -1)
            )
        }
    }
}
