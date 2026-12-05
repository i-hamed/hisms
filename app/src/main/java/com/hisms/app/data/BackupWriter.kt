package com.hisms.app.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

object BackupWriter {

    fun write(context: Context, uri: Uri, messages: List<SmsMessage>): Int {
        val array = JSONArray()
        messages.forEach { m ->
            array.put(
                JSONObject()
                    .put("address", m.address)
                    .put("body", m.body)
                    .put("date", m.timestamp)
                    .put("incoming", m.isIncoming)
            )
        }
        val root = JSONObject()
            .put("app", "Hisms")
            .put("version", 1)
            .put("messages", array)

        val stream = context.contentResolver.openOutputStream(uri) ?: return 0
        stream.use { it.write(root.toString().toByteArray(Charsets.UTF_8)) }
        return messages.size
    }
}
