package com.hisms.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class AppPrefs(context: Context) {

    private val sp: SharedPreferences =
        context.getSharedPreferences("hisms_prefs", Context.MODE_PRIVATE)

    var theme by mutableStateOf(sp.getString(KEY_THEME, "system") ?: "system")
        private set
    var accent by mutableStateOf(sp.getString(KEY_ACCENT, "ocean") ?: "ocean")
        private set
    var textSize by mutableStateOf(sp.getString(KEY_TEXT_SIZE, "normal") ?: "normal")
        private set
    var enterSends by mutableStateOf(sp.getBoolean(KEY_ENTER_SENDS, false))
        private set
    var charCounter by mutableStateOf(sp.getBoolean(KEY_CHAR_COUNTER, true))
        private set
    var notifyText by mutableStateOf(sp.getBoolean(KEY_NOTIFY_TEXT, true))
        private set
    var notifyCopyCode by mutableStateOf(sp.getBoolean(KEY_NOTIFY_COPY, true))
        private set
    var hideOnLockScreen by mutableStateOf(sp.getBoolean(KEY_HIDE_LOCK, true))
        private set

    fun setTheme(value: String) { theme = value; save(KEY_THEME, value) }
    fun setAccent(value: String) { accent = value; save(KEY_ACCENT, value) }
    fun setTextSize(value: String) { textSize = value; save(KEY_TEXT_SIZE, value) }
    fun setEnterSends(value: Boolean) { enterSends = value; save(KEY_ENTER_SENDS, value) }
    fun setCharCounter(value: Boolean) { charCounter = value; save(KEY_CHAR_COUNTER, value) }
    fun setNotifyText(value: Boolean) { notifyText = value; save(KEY_NOTIFY_TEXT, value) }
    fun setNotifyCopyCode(value: Boolean) { notifyCopyCode = value; save(KEY_NOTIFY_COPY, value) }
    fun setHideOnLockScreen(value: Boolean) { hideOnLockScreen = value; save(KEY_HIDE_LOCK, value) }

    private fun save(key: String, value: Any) {
        val editor = sp.edit()
        when (value) {
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
        }
        editor.apply()
    }

    companion object {
        private const val KEY_THEME = "theme"
        private const val KEY_ACCENT = "accent"
        private const val KEY_TEXT_SIZE = "text_size"
        private const val KEY_ENTER_SENDS = "enter_sends"
        private const val KEY_CHAR_COUNTER = "char_counter"
        private const val KEY_NOTIFY_TEXT = "notify_text"
        private const val KEY_NOTIFY_COPY = "notify_copy"
        private const val KEY_HIDE_LOCK = "hide_lock"
    }
}
