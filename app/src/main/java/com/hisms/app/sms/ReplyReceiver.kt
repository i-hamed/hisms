package com.hisms.app.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.hisms.app.data.SmsRepository

/** Receives the text typed in a notification's reply box and sends it. */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val address = intent.getStringExtra(EXTRA_ADDRESS) ?: return
        val subId = intent.getIntExtra(EXTRA_SUB, -1)
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
        val text = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(KEY_REPLY)
            ?.toString()
            ?.trim()
            .orEmpty()
        if (text.isEmpty()) return

        val pending = goAsync()
        Thread {
            try {
                val error = SmsRepository(context).sendSms(address, text, subId)
                NotificationManagerCompat.from(context).cancel(notifId)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, error ?: "ارسال شد", Toast.LENGTH_SHORT).show()
                }
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        const val KEY_REPLY = "reply_text"
        const val EXTRA_ADDRESS = "address"
        const val EXTRA_SUB = "sub"
        const val EXTRA_NOTIF_ID = "notif_id"
    }
}
