package com.hisms.app.sms

import android.app.Service
import android.content.Intent
import android.os.IBinder

// Android requires a default SMS app to provide this service.
// Quick replies from incoming calls are not implemented yet, so it stops right away.
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
