package com.hisms.app.data

import android.content.Context

class AppSettings(context: Context) {

    private val prefs = context.getSharedPreferences("hisms_settings", Context.MODE_PRIVATE)

    /** "system", "light" or "dark" */
    var themeMode: String
        get() = prefs.getString("theme", "system") ?: "system"
        set(value) { prefs.edit().putString("theme", value).apply() }

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean("notify", true)
        set(value) { prefs.edit().putBoolean("notify", value).apply() }

    var showMessageText: Boolean
        get() = prefs.getBoolean("show_text", true)
        set(value) { prefs.edit().putBoolean("show_text", value).apply() }

    var copyCodeButton: Boolean
        get() = prefs.getBoolean("copy_button", true)
        set(value) { prefs.edit().putBoolean("copy_button", value).apply() }

    /** When off, notifications hide their content on the lock screen. */
    var lockScreenText: Boolean
        get() = prefs.getBoolean("lock_text", false)
        set(value) { prefs.edit().putBoolean("lock_text", value).apply() }

    var deliveryReports: Boolean
        get() = prefs.getBoolean("delivery", true)
        set(value) { prefs.edit().putBoolean("delivery", value).apply() }

    /** Manual text size multiplier, 0.8 to 1.5. */
    var fontScale: Float
        get() = prefs.getFloat("font_scale", 1f)
        set(value) { prefs.edit().putFloat("font_scale", value).apply() }

    /** Accent colour name: ocean, violet, lagoon, sunset or rose. */
    var accentKey: String
        get() = prefs.getString("accent", "ocean") ?: "ocean"
        set(value) { prefs.edit().putString("accent", value).apply() }

    /** Whether the unread count is shown on conversations. */
    val showUnreadBadge: Boolean get() = prefs.getBoolean("unread_badge", true)

    fun setShowUnreadBadge(on: Boolean) {
        prefs.edit().putBoolean("unread_badge", on).apply()
    }

    /** Recently used emojis, newest first (max 10). */
    fun recentEmojis(): List<String> =
        prefs.getString("recent_emojis", "").orEmpty().split("|").filter { it.isNotBlank() }

    fun addRecentEmoji(emoji: String) {
        val list = (listOf(emoji) + recentEmojis()).distinct().take(10)
        prefs.edit().putString("recent_emojis", list.joinToString("|")).apply()
    }

    /** Starred messages as (threadId, messageId) pairs. */
    fun starredEntries(): List<Pair<Long, Long>> =
        prefs.getString("starred", "").orEmpty().split("|")
            .filter { it.contains(":") }
            .map { entry -> entry.substringBefore(":").toLong() to entry.substringAfter(":").toLong() }

    fun starredThreadIds(): Set<Long> = starredEntries().map { it.first }.toSet()

    fun starredMessageIds(): Set<Long> = starredEntries().map { it.second }.toSet()

    fun setStarred(threadId: Long, messageId: Long, on: Boolean) {
        val list = starredEntries().toMutableList()
        val entry = threadId to messageId
        if (on) {
            if (entry !in list) list.add(entry)
        } else {
            list.remove(entry)
        }
        prefs.edit()
            .putString("starred", list.joinToString("|") { "${it.first}:${it.second}" })
            .apply()
    }

    /** Chat background: 0 = plain, 1..4 = gradients. */
    fun wallpaper(): Int = prefs.getInt("wallpaper", 0)

    fun setWallpaper(value: Int) {
        prefs.edit().putInt("wallpaper", value).apply()
    }

    /** Scroll tuning (experimental): speed multiplier and friction for the chat list. */
    fun scrollSpeed(): Float = prefs.getFloat("scroll_speed", 1f)

    fun setScrollSpeed(value: Float) {
        prefs.edit().putFloat("scroll_speed", value).apply()
    }

    fun scrollFriction(): Float = prefs.getFloat("scroll_friction", 1f)

    fun setScrollFriction(value: Float) {
        prefs.edit().putFloat("scroll_friction", value).apply()
    }

    /** Unsent text of a conversation, kept when leaving the chat. */
    fun draft(key: String): String = prefs.getString("draft_$key", "").orEmpty()

    fun setDraft(key: String, text: String) {
        val edit = prefs.edit()
        if (text.isEmpty()) edit.remove("draft_$key") else edit.putString("draft_$key", text)
        edit.apply()
    }

    /** Color of SIM 1 (index 0) and SIM 2 (index 1) in the chat. */
    fun simColor(index: Int): Int =
        prefs.getInt("sim_color_$index", if (index == 0) 0xFF3B82F6.toInt() else 0xFFF97316.toInt())

    fun setSimColor(index: Int, color: Int) {
        prefs.edit().putInt("sim_color_$index", color).apply()
    }

    /** Name of SIM 1 (index 0) and SIM 2 (index 1). */
    fun simName(index: Int): String = prefs.getString("sim_name_$index", "سیم ${index + 1}") ?: "سیم ${index + 1}"

    fun setSimName(index: Int, name: String) {
        prefs.edit().putString("sim_name_$index", name.ifBlank { "سیم ${index + 1}" }).apply()
    }

    /** Ready-made replies, one per line in settings. */
    fun phrases(): List<String> =
        prefs.getString("phrases", null)?.split("\n")?.filter { it.isNotBlank() }
            ?: listOf("ممنون", "باشه", "الان می‌آیم", "بعداً پیام می‌دم")

    fun setPhrases(list: List<String>) {
        prefs.edit().putString("phrases", list.joinToString("\n")).apply()
    }

    /** When on, messages from the computer are sent without asking on the phone. */
    fun remoteNoConfirm(): Boolean = prefs.getBoolean("remote_no_confirm", false)

    fun setRemoteNoConfirm(on: Boolean) {
        prefs.edit().putBoolean("remote_no_confirm", on).apply()
    }

    /** Left-handed mode: the main buttons move to the left side, near the thumb. */
    fun leftHanded(): Boolean = prefs.getBoolean("left_handed", false)

    fun setLeftHanded(on: Boolean) {
        prefs.edit().putBoolean("left_handed", on).apply()
    }

    /** Swiping a conversation to archive or delete. */
    fun swipeEnabled(): Boolean = prefs.getBoolean("swipe_enabled", true)

    fun setSwipeEnabled(on: Boolean) {
        prefs.edit().putBoolean("swipe_enabled", on).apply()
    }

    /** Saved order of the category chips (names). */
    fun chipOrder(): List<String> =
        prefs.getString("chip_order", "").orEmpty().split(",").filter { it.isNotBlank() }

    fun setChipOrder(order: List<String>) {
        prefs.edit().putString("chip_order", order.joinToString(",")).apply()
    }

    /** Whether a category chip is shown (ALL is always shown). */
    fun chipEnabled(name: String): Boolean = prefs.getBoolean("chip_$name", true)

    fun setChipEnabled(name: String, on: Boolean) {
        prefs.edit().putBoolean("chip_$name", on).apply()
    }

    /** Whether the category chips show above the conversation list. */
    var showCategoryChips: Boolean
        get() = prefs.getBoolean("show_chips", true)
        set(value) { prefs.edit().putBoolean("show_chips", value).apply() }

    /** Font name: default, condensed, light or medium. */
    var fontKey: String
        get() = prefs.getString("font", "default") ?: "default"
        set(value) { prefs.edit().putString("font", value).apply() }

    fun mutedKeys(): Set<String> =
        prefs.getStringSet("muted", emptySet()).orEmpty().toSet()

    fun isMuted(address: String): Boolean = phoneKey(address) in mutedKeys()

    fun setMuted(address: String, muted: Boolean) {
        val key = phoneKey(address)
        if (key.isEmpty()) return
        val set = prefs.getStringSet("muted", emptySet()).orEmpty().toMutableSet()
        if (muted) set.add(key) else set.remove(key)
        prefs.edit().putStringSet("muted", set).apply()
    }

    fun archivedThreads(): Set<Long> =
        prefs.getStringSet("archived", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun setArchived(threadId: Long, archived: Boolean) {
        val set = prefs.getStringSet("archived", emptySet()).orEmpty().toMutableSet()
        if (archived) set.add(threadId.toString()) else set.remove(threadId.toString())
        prefs.edit().putStringSet("archived", set).apply()
    }

    fun pinnedThreads(): Set<Long> =
        prefs.getStringSet("pinned", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun setPinned(threadId: Long, pinned: Boolean) {
        val set = prefs.getStringSet("pinned", emptySet()).orEmpty().toMutableSet()
        if (pinned) set.add(threadId.toString()) else set.remove(threadId.toString())
        prefs.edit().putStringSet("pinned", set).apply()
    }

    fun pinnedMessages(): Set<Long> =
        prefs.getStringSet("pinned_msgs", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()

    fun setPinnedMessage(messageId: Long, pinned: Boolean) {
        val set = prefs.getStringSet("pinned_msgs", emptySet()).orEmpty().toMutableSet()
        if (pinned) set.add(messageId.toString()) else set.remove(messageId.toString())
        prefs.edit().putStringSet("pinned_msgs", set).apply()
    }

    fun blockedKeys(): Set<String> =
        prefs.getStringSet("blocked", emptySet()).orEmpty().toSet()

    fun isBlocked(address: String): Boolean = phoneKey(address) in blockedKeys()

    fun setBlocked(address: String, blocked: Boolean) {
        val key = phoneKey(address)
        if (key.isEmpty()) return
        val set = prefs.getStringSet("blocked", emptySet()).orEmpty().toMutableSet()
        if (blocked) set.add(key) else set.remove(key)
        prefs.edit().putStringSet("blocked", set).apply()
    }
}
