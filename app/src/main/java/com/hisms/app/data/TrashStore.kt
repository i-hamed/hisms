package com.hisms.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Deleted messages wait here for 30 days, so they can be restored. */
class TrashStore(context: Context) {

    data class Item(
        val id: Long,
        val threadId: Long,
        val address: String,
        val body: String,
        val timestamp: Long,
        val isIncoming: Boolean,
        val deletedAt: Long
    )

    private val file = File(context.filesDir, "trash.json")

    fun load(): List<Item> = try {
        val array = JSONArray(file.readText(Charsets.UTF_8))
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            Item(
                o.getLong("id"),
                o.getLong("thread"),
                o.getString("address"),
                o.getString("body"),
                o.getLong("date"),
                o.getBoolean("incoming"),
                o.getLong("deleted")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun save(items: List<Item>) {
        val array = JSONArray()
        items.forEach { i ->
            array.put(
                JSONObject()
                    .put("id", i.id)
                    .put("thread", i.threadId)
                    .put("address", i.address)
                    .put("body", i.body)
                    .put("date", i.timestamp)
                    .put("incoming", i.isIncoming)
                    .put("deleted", i.deletedAt)
            )
        }
        file.writeText(array.toString(), Charsets.UTF_8)
    }

    fun add(messages: List<SmsMessage>) {
        val now = System.currentTimeMillis()
        val all = load().associateBy { it.id }.toMutableMap()
        messages.forEach { m ->
            all[m.id] = Item(m.id, m.threadId, m.address, m.body, m.timestamp, m.isIncoming, now)
        }
        save(all.values.toList())
    }

    fun remove(ids: Set<Long>) = save(load().filter { it.id !in ids })

    fun clear() = save(emptyList())

    /** Items deleted more than 30 days ago are removed for good. */
    fun purgeOld() {
        val limit = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        save(load().filter { it.deletedAt >= limit })
    }
}
