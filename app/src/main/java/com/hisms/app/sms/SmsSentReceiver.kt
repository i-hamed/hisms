package com.hisms.app.sms

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (resultCode != Activity.RESULT_OK) {
            Toast.makeText(context, "ارسال پیامک ناموفق بود", Toast.LENGTH_SHORT).show()
        }
    }
}
