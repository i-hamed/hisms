package com.hisms.app.data

enum class MessageCategory(val label: String) {
    PERSONAL("شخصی"),
    BANK("تراکنش بانکی"),
    OFFERS("پیشنهادات"),
    OTP("کد یک‌بار مصرف"),
    OTHER("سایر")
}

data class SmsMessage(
    val id: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean,
    val isRead: Boolean,
    val category: MessageCategory,
    /** 0 = delivered, -1 = unknown or no report */
    val status: Int = -1,
    val failed: Boolean = false,
    /** SIM (subscription) id the message was sent or received on, or -1 if unknown. */
    val subId: Int = -1
)

data class Conversation(
    val threadId: Long,
    val address: String,
    val displayName: String,
    val lastMessage: String,
    val lastTimestamp: Long,
    val unreadCount: Int,
    val category: MessageCategory
)
