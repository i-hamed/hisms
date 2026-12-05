package com.hisms.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisms.app.data.Categorizer
import com.hisms.app.data.Conversation
import com.hisms.app.data.MessageCategory
import com.hisms.app.data.SmsMessage
import com.hisms.app.data.contactName

enum class InboxFilter(val label: String) {
    ALL("همه"),
    UNREAD("خوانده‌نشده"),
    OTP("کدها"),
    PERSONAL("شخصی"),
    BANK("بانکی"),
    OFFERS("پیشنهادات"),
    OTHER("سایر"),
    ARCHIVED("بایگانی")
}

@Composable
fun InboxScreen(
    messages: List<SmsMessage>,
    conversations: List<Conversation>,
    contacts: Map<String, String>,
    archivedIds: Set<Long>,
    pinnedIds: Set<Long>,
    initialFilter: InboxFilter = InboxFilter.ALL,
    onOpenThread: (Long) -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit,
    onTogglePin: (Long) -> Unit,
    onToggleArchive: (Long) -> Unit,
    onDeleteThread: (Long) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable(initialFilter) { mutableStateOf(initialFilter) }
    var menuFor by remember { mutableStateOf<Conversation?>(null) }
    var confirmDelete by remember { mutableStateOf<Conversation?>(null) }

    val named = remember(conversations, contacts) {
        conversations.map { it.copy(displayName = contactName(contacts, it.address)) }
    }

    val matchingThreads: Set<Long>? = remember(messages, query) {
        if (query.isBlank()) null
        else messages
            .filter { it.body.contains(query, ignoreCase = true) || it.address.contains(query, ignoreCase = true) }
            .map { it.threadId }
            .toSet()
    }

    val otps = remember(messages, archivedIds) {
        messages
            .filter { it.threadId !in archivedIds }
            .mapNotNull { m ->
                if (m.category == MessageCategory.OTP) Categorizer.extractOtp(m.body)?.let { m to it }
                else null
            }
            .take(100)
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
        Text(
            "Hisms",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            placeholder = { Text("جستجو در همه‌ی پیام‌ها") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
        )
        Spacer(Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp)
        ) {
            items(InboxFilter.entries) { f ->
                FilterChip(
                    selected = f == filter,
                    onClick = { filter = f },
                    label = { Text(f.label) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        if (filter == InboxFilter.OTP && query.isBlank()) {
            if (otps.isEmpty()) {
                EmptyState("کدی پیدا نشد")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 120.dp)
                ) {
                    items(otps, key = { it.first.id }) { (msg, code) ->
                        OtpCard(
                            title = contactName(contacts, msg.address),
                            code = code,
                            body = msg.body,
                            timestamp = msg.timestamp,
                            isNew = msg.isIncoming && !msg.isRead,
                            onCopy = { onCopyCode(code) },
                            onShare = { onShareCode(code) }
                        )
                    }
                }
            }
        } else {
            val visible = named
                .filter { conv ->
                    val isArchived = conv.threadId in archivedIds
                    val matchesArchive = if (filter == InboxFilter.ARCHIVED) isArchived else !isArchived
                    val matchesQuery = matchingThreads == null || conv.threadId in matchingThreads
                    val matchesFilter = when (filter) {
                        InboxFilter.ALL, InboxFilter.OTP, InboxFilter.ARCHIVED -> true
                        InboxFilter.UNREAD -> conv.unreadCount > 0
                        InboxFilter.PERSONAL -> conv.category == MessageCategory.PERSONAL
                        InboxFilter.BANK -> conv.category == MessageCategory.BANK
                        InboxFilter.OFFERS -> conv.category == MessageCategory.OFFERS
                        InboxFilter.OTHER -> conv.category == MessageCategory.OTHER
                    }
                    matchesArchive && matchesQuery && matchesFilter
                }
                .sortedByDescending { it.threadId in pinnedIds }

            if (visible.isEmpty()) {
                EmptyState("پیامی برای نمایش نیست")
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(visible, key = { it.threadId }) { conv ->
                        ConversationRow(
                            conversation = conv,
                            pinned = conv.threadId in pinnedIds,
                            onClick = { onOpenThread(conv.threadId) },
                            onLongClick = { menuFor = conv }
                        )
                    }
                }
            }
        }
    }

    menuFor?.let { conv ->
        AlertDialog(
            onDismissRequest = { menuFor = null },
            title = {
                Text(conv.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            text = {
                Column {
                    TextButton(
                        onClick = { onTogglePin(conv.threadId); menuFor = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (conv.threadId in pinnedIds) "برداشتن سنجاق" else "سنجاق کردن")
                    }
                    TextButton(
                        onClick = { onToggleArchive(conv.threadId); menuFor = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (conv.threadId in archivedIds) "خروج از بایگانی" else "بایگانی")
                    }
                    TextButton(
                        onClick = { confirmDelete = conv; menuFor = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("حذف گفتگو", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { menuFor = null }) { Text("بستن") }
            }
        )
    }

    confirmDelete?.let { conv ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("حذف گفتگو؟") },
            text = { Text("همه‌ی پیام‌های این گفتگو از گوشی پاک می‌شوند و برگشتی ندارد.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteThread(conv.threadId)
                    confirmDelete = null
                }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text("انصراف") }
            }
        )
    }
}
