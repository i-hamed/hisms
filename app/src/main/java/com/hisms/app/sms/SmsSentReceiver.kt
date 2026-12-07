package com.hisms.app.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.widget.Toast

class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        val sub = intent.getIntExtra(EXTRA_SUB, -1)
        if (resultCode == Activity.RESULT_OK) {
            Toast.makeText(context, "ارسال شد (شناسه‌ی سیم: $sub)", Toast.LENGTH_SHORT).show()
            return
        }
        if (id >= 0) {
            val values = ContentValues().apply {
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_FAILED)
            }
            context.contentResolver.update(
                ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, id),
                values, null, null
            )
        }
        Toast.makeText(context, "ارسال پیامک ناموفق بود", Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val EXTRA_ID = "message_id"
        const val EXTRA_SUB = "sub_id"
    }
}
