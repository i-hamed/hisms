package com.hisms.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hisms.app.data.Categorizer
import com.hisms.app.data.Conversation
import com.hisms.app.data.MessageCategory
import com.hisms.app.data.SmsMessage

enum class InboxFilter(val label: String) {
    ALL("همه"),
    UNREAD("خوانده‌نشده"),
    OTP("کدها"),
    PERSONAL("شخصی"),
    BANK("بانکی"),
    OFFERS("پیشنهادات"),
    OTHER("سایر")
}

@Composable
fun InboxScreen(
    messages: List<SmsMessage>,
    conversations: List<Conversation>,
    onOpenThread: (Long) -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(InboxFilter.ALL) }

    val matchingThreads: Set<Long>? = remember(messages, query) {
        if (query.isBlank()) null
        else messages
            .filter { it.body.contains(query, ignoreCase = true) || it.address.contains(query, ignoreCase = true) }
            .map { it.threadId }
            .toSet()
    }

    val otps = remember(messages) {
        messages
            .mapNotNull { m ->
                if (m.category == MessageCategory.OTP) Categorizer.extractOtp(m.body)?.let { m to it }
                else null
            }
            .take(100)
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
        Text(
            "Hisms",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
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
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
                ) {
                    items(otps, key = { it.first.id }) { (msg, code) ->
                        OtpCard(
                            title = msg.address,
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
            val visible = conversations.filter { conv ->
                val matchesQuery = matchingThreads == null || conv.threadId in matchingThreads
                val matchesFilter = when (filter) {
                    InboxFilter.ALL, InboxFilter.OTP -> true
                    InboxFilter.UNREAD -> conv.unreadCount > 0
                    InboxFilter.PERSONAL -> conv.category == MessageCategory.PERSONAL
                    InboxFilter.BANK -> conv.category == MessageCategory.BANK
                    InboxFilter.OFFERS -> conv.category == MessageCategory.OFFERS
                    InboxFilter.OTHER -> conv.category == MessageCategory.OTHER
                }
                matchesQuery && matchesFilter
            }

            if (visible.isEmpty()) {
                EmptyState("پیامی برای نمایش نیست")
            } else {
                LazyColumn {
                    items(visible, key = { it.threadId }) { conv ->
                        ConversationRow(conv) { onOpenThread(conv.threadId) }
                    }
                }
            }
        }
    }
}
