package com.hisms.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
<<<<<<< HEAD
import androidx.compose.foundation.clickable
=======
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisms.app.data.Categorizer
import com.hisms.app.data.Conversation
import com.hisms.app.data.MessageCategory
import com.hisms.app.data.SmsMessage
import com.hisms.app.data.contactName
import com.hisms.app.data.phoneKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

<<<<<<< HEAD
/** Returns the text with every occurrence of the query in bold blue. */
private fun highlight(text: String, query: String): AnnotatedString = buildAnnotatedString {
    var start = 0
    while (true) {
        val idx = text.indexOf(query, start, ignoreCase = true)
        if (idx < 0 || query.isEmpty()) {
            append(text.substring(start))
            break
        }
        append(text.substring(start, idx))
        pushStyle(SpanStyle(color = Blue, fontWeight = FontWeight.Bold))
        append(text.substring(idx, idx + query.length))
        pop()
        start = idx + query.length
    }
}

=======
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InboxScreen(
    title: String,
    messages: List<SmsMessage>,
    conversations: List<Conversation>,
    contacts: Map<String, String>,
    archivedIds: Set<Long>,
    pinnedIds: Set<Long>,
    selected: Set<Long>,
    initialFilter: InboxFilter = InboxFilter.ALL,
    onSelectedChange: (Set<Long>) -> Unit,
    onOpenThread: (Long) -> Unit,
    onOpenArchive: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable(initialFilter) { mutableStateOf(initialFilter) }
<<<<<<< HEAD
    val timeFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }
=======
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7

    val named = remember(conversations, contacts) {
        conversations.map { it.copy(displayName = contactName(contacts, it.address)) }
    }
<<<<<<< HEAD
=======

    val matchingThreads: Set<Long>? = remember(messages, query) {
        if (query.isBlank()) null
        else messages
            .filter { it.body.contains(query, ignoreCase = true) || it.address.contains(query, ignoreCase = true) }
            .map { it.threadId }
            .toSet()
    }
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7

    val otps = remember(messages, archivedIds) {
        messages
            .filter { it.threadId !in archivedIds }
            .mapNotNull { m ->
                if (m.category == MessageCategory.OTP) Categorizer.extractOtp(m.body)?.let { m to it }
                else null
            }
            .take(100)
    }

<<<<<<< HEAD
    // Message-level search: every matching message is its own result.
    val results = remember(messages, query) {
        if (query.isBlank()) emptyList()
        else messages
            .filter { it.body.contains(query, ignoreCase = true) }
            .sortedByDescending { it.timestamp }
            .take(300)
    }

=======
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
    val visible = named
        .filter { conv ->
            val isArchived = conv.threadId in archivedIds
            val matchesArchive = if (filter == InboxFilter.ARCHIVED) isArchived else !isArchived
<<<<<<< HEAD
=======
            val matchesQuery = matchingThreads == null || conv.threadId in matchingThreads
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
            val matchesFilter = when (filter) {
                InboxFilter.ALL, InboxFilter.OTP, InboxFilter.ARCHIVED -> true
                InboxFilter.UNREAD -> conv.unreadCount > 0
                InboxFilter.PERSONAL -> conv.category == MessageCategory.PERSONAL
                InboxFilter.BANK -> conv.category == MessageCategory.BANK
                InboxFilter.OFFERS -> conv.category == MessageCategory.OFFERS
                InboxFilter.OTHER -> conv.category == MessageCategory.OTHER
            }
<<<<<<< HEAD
            matchesArchive && matchesFilter
        }
        .sortedByDescending { it.threadId in pinnedIds }

    val visibleIds = visible.map { it.threadId }.toSet()

=======
            matchesArchive && matchesQuery && matchesFilter
        }
        .sortedByDescending { it.threadId in pinnedIds }

>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
    Column(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
        if (selected.isEmpty()) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onSelectedChange(emptySet()) }) {
                    Icon(Icons.Filled.Close, contentDescription = "لغو انتخاب")
                }
                Text(
                    selected.size.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.weight(1f))
<<<<<<< HEAD
                IconButton(onClick = {
                    // Selects everything visible, or clears the selection if everything is already selected.
                    val allSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selected }
                    onSelectedChange(if (allSelected) emptySet() else visibleIds)
                }) {
=======
                IconButton(onClick = { onSelectedChange(visible.map { it.threadId }.toSet()) }) {
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                    Icon(Icons.Filled.SelectAll, contentDescription = "انتخاب همه")
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                placeholder = { Text("جستجو در همه‌ی پیام‌ها") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
            )
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onOpenArchive) {
                Icon(Icons.Filled.Archive, contentDescription = "بایگانی")
<<<<<<< HEAD
=======
            }
        }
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
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
            }
        }
        Spacer(Modifier.height(10.dp))

        if (query.isNotBlank()) {
            Text(
                "${results.size} نتیجه",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            if (results.isEmpty()) {
                EmptyState("چیزی پیدا نشد")
            } else {
<<<<<<< HEAD
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(results, key = { it.id }) { msg ->
                        val name = contactName(contacts, msg.address)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenThread(msg.threadId) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Avatar(name, categoryColor(MessageCategory.PERSONAL), sizeDp = 40)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        name,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        timeFormat.format(Date(msg.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    highlight(msg.body, query),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
=======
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
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                    }
                }
            }
        } else if (visible.isEmpty()) {
            EmptyState("پیامی برای نمایش نیست")
        } else {
<<<<<<< HEAD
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

            if (filter == InboxFilter.OTP) {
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
            } else if (visible.isEmpty()) {
                EmptyState("پیامی برای نمایش نیست")
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(visible, key = { it.threadId }) { conv ->
                        val isSelected = conv.threadId in selected
                        ConversationRow(
                            conversation = conv,
                            pinned = conv.threadId in pinnedIds,
                            selected = isSelected,
                            onClick = {
                                if (selected.isNotEmpty()) {
                                    onSelectedChange(if (isSelected) selected - conv.threadId else selected + conv.threadId)
                                } else {
                                    onOpenThread(conv.threadId)
                                }
                            },
                            onLongClick = {
                                onSelectedChange(if (isSelected) selected - conv.threadId else selected + conv.threadId)
                            }
                        )
                    }
=======
            LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                items(visible, key = { it.threadId }) { conv ->
                    val isSelected = conv.threadId in selected
                    ConversationRow(
                        conversation = conv,
                        pinned = conv.threadId in pinnedIds,
                        selected = isSelected,
                        onClick = {
                            if (selected.isNotEmpty()) {
                                onSelectedChange(if (isSelected) selected - conv.threadId else selected + conv.threadId)
                            } else {
                                onOpenThread(conv.threadId)
                            }
                        },
                        onLongClick = {
                            onSelectedChange(if (isSelected) selected - conv.threadId else selected + conv.threadId)
                        }
                    )
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                }
            }
        }
    }
}
