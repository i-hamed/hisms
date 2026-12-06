package com.hisms.app.data

object Categorizer {

    private val otpKeywords = listOf(
        "رمز یکبار", "رمز یک بار", "otp", "verification", "verify",
        "code", "passcode", "one-time", "one time", "کد تایید", "کد ورود"
    )

    private val bankKeywords = listOf(
        "بانک", "حساب", "واریز", "برداشت", "مانده", "کارت", "پرداخت",
        "bank", "debited", "credited", "a/c", "avl bal", "balance", "upi",
        "txn", "transaction", "نقدی", "انتقال"
    )

    private val offerKeywords = listOf(
        "تخفیف", "کمپین", "جایزه", "هدیه", "ویژه", "فروش", "%",
        "offer", "discount", "sale", "off", "gift", "win", "reward", "limited"
    )

    fun categorize(body: String, address: String): MessageCategory {
        val text = body.lowercase()
        val isOtp = otpKeywords.any { text.contains(it.lowercase()) } &&
                Regex("\\d{4,8}").containsMatchIn(body)
        if (isOtp) return MessageCategory.OTP

        if (bankKeywords.any { text.contains(it.lowercase()) }) return MessageCategory.BANK
        if (offerKeywords.any { text.contains(it.lowercase()) }) return MessageCategory.OFFERS

        // Alphanumeric sender IDs (e.g. "NOVABK") are usually businesses, not people
        val isAlphaSender = address.any { it.isLetter() }
        if (isAlphaSender) return MessageCategory.OTHER

        return MessageCategory.PERSONAL
    }

    fun extractOtp(body: String): String? {
        // Digits next to / : . belong to dates, times or amounts, so they are skipped.
        return Regex("""(?<![\d/:.,])\d{4,8}(?![\d/:.,])""").find(body)?.value
    }
}
