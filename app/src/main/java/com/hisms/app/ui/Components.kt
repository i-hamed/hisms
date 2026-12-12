package com.hisms.app.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Archive
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FloatingActionButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hisms.app.data.Conversation
import com.hisms.app.data.MessageCategory
import com.hisms.app.data.SmsMessage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatTime(timestamp: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))

private fun toPersianDigits(text: String): String =
    text.map { c -> if (c in '0'..'9') '۰' + (c - '0') else c }.joinToString("")

/** Gregorian to Jalali (Persian solar) date. Returns (year, month, day). Verified against known dates. */
fun gregorianToJalali(gy0: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    var gy = gy0
    var jy: Int
    if (gy > 1600) {
        jy = 979
        gy -= 1600
    } else {
        jy = 0
        gy -= 621
    }
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 - 80 + gd + gdm[gm - 1]
    jy += 33 * (days / 12053)
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
        jm = 1 + days / 31
        jd = 1 + days % 31
    } else {
        jm = 7 + (days - 186) / 30
        jd = 1 + (days - 186) % 30
    }
    return Triple(jy, jm, jd)
}

private val persianMonths = listOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

// Calendar.DAY_OF_WEEK: 1 = Sunday ... 7 = Saturday
private val persianWeekdays = listOf("یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه")

/** Time for today, "دیروز" for yesterday, weekday name within a week, then Persian date. */
fun formatDateSmart(timestamp: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = timestamp }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return formatTime(timestamp)

    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val wasYesterday = yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    if (wasYesterday) return "دیروز"

    val daysAgo = (now.timeInMillis - timestamp) / 86_400_000L
    if (daysAgo in 0..6) return persianWeekdays[then.get(Calendar.DAY_OF_WEEK) - 1]

    val (jy, jm, jd) = gregorianToJalali(
        then.get(Calendar.YEAR),
        then.get(Calendar.MONTH) + 1,
        then.get(Calendar.DAY_OF_MONTH)
    )
    return "\u200F" + toPersianDigits("$jd ${persianMonths[jm - 1]} $jy")
}

/** True when the text is only emoji or symbols (no letters, digits or spaces). */
fun isEmojiOnly(text: String): Boolean {
    val t = text.trim()
    if (t.isEmpty() || t.codePointCount(0, t.length) > 6) return false
    // Emoji and symbols sit above U+2000; Persian/Latin letters and digits sit below it.
    return t.codePoints().allMatch { cp -> cp >= 0x2000 }
}

@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (scheme.background.red * 0.299f + scheme.background.green * 0.587f + scheme.background.blue * 0.114f > 0.5f) {
                    Brush.verticalGradient(listOf(Color(0xFFEAF2FF), Color(0xFFF4EEFF), Color(0xFFFFF1EC)))
                } else {
                    Brush.verticalGradient(listOf(scheme.background, scheme.surfaceVariant))
                }
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        content()
    }
}

@Composable
fun Avatar(text: String, color: Color, sizeDp: Int = 44) {
    val letter = text.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#"
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.6f)))),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationRow(
    conversation: Conversation,
    pinned: Boolean,
    selected: Boolean = false,
    photoUri: String? = null,
    showBadge: Boolean = true,
    draft: String? = null,
    muted: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val rtlRow = true
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides
            if (rtlRow) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
        val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .drawBehind {
                    // Thin separator between conversations, starting after the picture
                    drawLine(
                        color = lineColor,
                        start = Offset(72.dp.toPx(), size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 0.5.dp.toPx()
                    )
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) SelectMark() else ContactAvatar(conversation.displayName, photoUri)
            Spacer(Modifier.width(12.dp))
            val rtlName = conversation.displayName.trim().firstOrNull()?.let { !(it in 'A'..'Z' || it in 'a'..'z') } ?: true
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (rtlName) Alignment.Start else Alignment.End
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (conversation.displayName.firstOrNull()?.let { it == '+' || it.isDigit() } == true) ltrText(conversation.displayName) else conversation.displayName,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (muted) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.NotificationsOff,
                            contentDescription = "بی‌صدا",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!draft.isNullOrEmpty()) {
                    Text(
                        "پیش‌نویس: $draft",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else DirectionalText(
                    stripEmoji(conversation.lastMessage),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (pinned) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = "سنجاق‌شده",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    formatDateSmart(conversation.lastTimestamp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (showBadge && conversation.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(CircleShape)
                            .background(brandGradient())
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            conversation.unreadCount.toString(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OtpCard(
    title: String,
    code: String,
    body: String,
    timestamp: Long,
    isNew: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = if (isNew) BorderStroke(1.5.dp, Blue) else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(title, categoryColor(MessageCategory.OTP), sizeDp = 32)
                Spacer(Modifier.width(8.dp))
                Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (isNew) {
                    Text(
                        "جدید",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(brandGradient())
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    formatTime(timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(brandGradient())
                        .clickable(onClick = onCopy)
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            code,
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 4.sp
                        )
                        Spacer(Modifier.width(10.dp))
                        Icon(Icons.Filled.ContentCopy, contentDescription = "کپی", tint = Color.White)
                    }
                }
                Spacer(Modifier.width(8.dp))
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری")
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MessageBubble(message: SmsMessage, scale: Float = 1f, starred: Boolean = false, highlight: String = "") {
    val context = LocalContext.current
    val outgoing = !message.isIncoming
    val textColor = if (outgoing) Color.White else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp),
        horizontalArrangement = if (outgoing) Arrangement.Start else Arrangement.End
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(RoundedCornerShape(18.dp))
                .then(
                    if (outgoing) Modifier.background(brandGradient())
                    else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides directionOf(message.body)) {
                Text(
                    highlightText(linkifiedBody(message.body, context, if (outgoing) Color.White else Blue), highlight),
                    color = textColor,
                    fontSize = if (isEmojiOnly(message.body)) (40f * scale).sp else (16f * scale).sp,
                    lineHeight = if (isEmojiOnly(message.body)) (48f * scale).sp else (24f * scale).sp
                )
            }
            if (outgoing) {
                Text(
                    when {
                        message.failed -> "ارسال نشد"
                        message.status == 0 -> "تحویل داده شد"
                        else -> "ارسال شد"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        message.failed -> Color(0xFFFFB4AB)
                        message.status == 0 -> Color(0xFFBBF7D0)
                        else -> textColor.copy(alpha = 0.7f)
                    },
                    fontWeight = if (message.status == 0 || message.failed) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.align(Alignment.End)
                )
            }
            Text(
                (if (starred) "★ " else "") + formatTime(message.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
fun EmptyState(text: String) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun SelectMark(sizeDp: Int = 44) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
    }
}


/** Floating round button for a new message: opens the contact list. */
@Composable
fun NewMessageBubble(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = Color.White,
        shape = CircleShape
    ) {
        Icon(Icons.Filled.Edit, contentDescription = "پیام جدید")
    }
}

private val avatarPalette = listOf(
    Color(0xFF26A69A), Color(0xFF5C6BC0), Color(0xFFEF5350), Color(0xFFAB47BC),
    Color(0xFFFFA726), Color(0xFF42A5F5), Color(0xFF66BB6A), Color(0xFFEC407A)
)

/** A stable color for each name, so every conversation has its own avatar color. */
fun avatarColorFor(name: String): Color =
    avatarPalette[kotlin.math.abs(name.hashCode()) % avatarPalette.size]

/** A pin with a diagonal line through it, for "unpin". */
@Composable
fun UnpinIcon(contentDescription: String = "پین نکردن") {
    val tint = LocalContentColor.current
    Box(modifier = Modifier.size(24.dp)) {
        Icon(
            Icons.Filled.PushPin,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize()
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = tint,
                start = Offset(size.width * 0.1f, size.height * 0.1f),
                end = Offset(size.width * 0.9f, size.height * 0.9f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

/** Keeps a number or code left-to-right, even inside right-to-left text. */
fun ltrText(text: String): String = "\u2066$text\u2069"

/** A small SIM-card picture, drawn in the SIM's color. */
@Composable
fun SimIcon(color: Color, size: Dp = 16.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(color = color, cornerRadius = CornerRadius(w * 0.18f))
        drawRect(
            color = Color.White.copy(alpha = 0.9f),
            topLeft = Offset(w * 0.3f, h * 0.22f),
            size = Size(w * 0.4f, h * 0.5f)
        )
    }
}

/** Marks every occurrence of the searched text, ignoring case. */
fun highlightText(text: AnnotatedString, query: String): AnnotatedString {
    if (query.isBlank()) return text
    return buildAnnotatedString {
        append(text)
        var start = text.text.indexOf(query, ignoreCase = true)
        while (start >= 0) {
            addStyle(SpanStyle(background = Color(0x88FFD54F), color = Color.Black), start, start + query.length)
            start = text.text.indexOf(query, start + query.length, ignoreCase = true)
        }
    }
}

/** Removes emoji and pictographs, so previews show plain text. */
fun stripEmoji(text: String): String = buildString {
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        val isEmoji = cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp == 0x200D || cp == 0xFE0F || cp in 0x2300..0x23FF
        if (!isEmoji) appendCodePoint(cp)
        i += Character.charCount(cp)
    }
}.trimEnd()

/**
 * Wraps a conversation row. Swiping it reveals an action:
 * one side archives, the other side deletes. Left-handed mode swaps the sides.
 */
@Composable
fun SwipeableRow(
    leftHanded: Boolean,
    enabled: Boolean = true,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        content()
        return
    }
    var offsetX by remember { mutableStateOf(0f) }
    val threshold = with(LocalDensity.current) { 110.dp.toPx() }
    val archiveColor = MaterialTheme.colorScheme.primary
    val deleteColor = MaterialTheme.colorScheme.error
    Box(modifier = Modifier.fillMaxWidth()) {
        // What is revealed behind the row while it moves.
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (leftHanded) Icons.Filled.Delete else Icons.Filled.Archive,
                contentDescription = null,
                tint = if (leftHanded) deleteColor else archiveColor
            )
            Icon(
                if (leftHanded) Icons.Filled.Archive else Icons.Filled.Delete,
                contentDescription = null,
                tint = if (leftHanded) archiveColor else deleteColor
            )
        }
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = offsetX }
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(leftHanded) {
                    detectHorizontalDragGestures(
                        onDragStart = { },
                        onDragEnd = {
                            when {
                                offsetX > threshold -> if (leftHanded) onArchive() else onDelete()
                                offsetX < -threshold -> if (leftHanded) onDelete() else onArchive()
                            }
                            offsetX = 0f
                        },
                        onDragCancel = { offsetX = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            offsetX += dragAmount
                        }
                    )
                }
        ) {
            content()
        }
    }
}
