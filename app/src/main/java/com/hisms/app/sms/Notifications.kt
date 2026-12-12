package com.hisms.app.sms

import androidx.core.app.RemoteInput
import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hisms.app.MainActivity
import com.hisms.app.data.AppSettings

object Notifications {

    private const val CHANNEL_ID = "incoming_sms_v2"

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "پیام‌های جدید",
            NotificationManager.IMPORTANCE_HIGH
        )
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun showIncoming(
        context: Context,
        title: String,
        body: String,
        code: String?,
        settings: AppSettings,
        address: String = "",
        subId: Int = -1
    ) {
        com.hisms.app.data.RemoteServer.notifyChanged()
        if (!settings.notificationsEnabled) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            address.hashCode(),
            Intent(context, MainActivity::class.java).putExtra("open_address", address),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        // A code is always shown in the notification so it can be copied from any app.
        val text = when {
            code != null -> "کد: $code" + if (settings.showMessageText) "\n$body" else ""
            settings.showMessageText -> body
            else -> "پیام جدید"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(open)
            .setVisibility(
                if (settings.lockScreenText) NotificationCompat.VISIBILITY_PUBLIC
                else NotificationCompat.VISIBILITY_PRIVATE
            )

        if (code != null) {
            val copyIntent = Intent(context, CopyCodeReceiver::class.java)
                .putExtra(CopyCodeReceiver.EXTRA_CODE, code)
            val copyPending = PendingIntent.getBroadcast(
                context,
                code.hashCode(),
                copyIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            builder.addAction(android.R.drawable.ic_menu_edit, "کپی کد", copyPending)
        }

        val notifId = if (address.isNotEmpty()) address.hashCode() else title.hashCode()
        // Reply box: only for numbers, because a named sender cannot receive a reply.
        if (address.isNotEmpty() && address.none { it.isLetter() }) {
            val remoteInput = RemoteInput.Builder(ReplyReceiver.KEY_REPLY).setLabel("پاسخ").build()
            val replyIntent = Intent(context, ReplyReceiver::class.java)
                .putExtra(ReplyReceiver.EXTRA_ADDRESS, address)
                .putExtra(ReplyReceiver.EXTRA_SUB, subId)
                .putExtra(ReplyReceiver.EXTRA_NOTIF_ID, notifId)
            val replyPending = PendingIntent.getBroadcast(
                context,
                address.hashCode(),
                replyIntent,
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val replyAction = NotificationCompat.Action.Builder(
                android.R.drawable.ic_menu_send,
                "پاسخ",
                replyPending
            )
                .addRemoteInput(remoteInput)
                .setAllowGeneratedReplies(false)
                .build()
            builder.addAction(replyAction)
        }

        NotificationManagerCompat.from(context).notify(notifId, builder.build())
    }
}
