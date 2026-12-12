package com.hisms.app.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.activity.compose.BackHandler
import com.hisms.app.data.AppSettings
import com.hisms.app.data.RemoteServer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Switch
import androidx.compose.material.icons.filled.Computer
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.animation.AnimatedContent
import kotlin.math.abs
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.AnimationState
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Archive
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.DropdownMenuItem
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
import com.hisms.app.data.phoneKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun filterColor(filter: InboxFilter): Color = when (filter) {
    InboxFilter.ALL -> Color(0xFF1E6BFF)
    InboxFilter.UNREAD -> Color(0xFFEF4444)
    InboxFilter.OTP -> Color(0xFF8B5CF6)
    InboxFilter.PERSONAL -> Color(0xFF10B981)
    InboxFilter.BANK -> Color(0xFF3B82F6)
    InboxFilter.OFFERS -> Color(0xFFEC4899)
    InboxFilter.OTHER -> Color(0xFF64748B)
    InboxFilter.STARRED -> Color(0xFFFACC15)
    InboxFilter.ARCHIVED -> Color(0xFFF59E0B)
}

enum class InboxFilter(val label: String) {
    ALL("همه"),
    UNREAD("خوانده‌نشده"),
    OTP("کدها"),
    PERSONAL("شخصی"),
    BANK("بانکی"),
    OFFERS("پیشنهادات"),
    OTHER("سایر"),
    STARRED("ستاره‌دار"),
    ARCHIVED("بایگانی")
}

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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun InboxScreen(
    title: String,
    messages: List<SmsMessage>,
    conversations: List<Conversation>,
    contacts: Map<String, String>,
    photos: Map<String, String> = emptyMap(),
    listState: LazyListState = rememberLazyListState(),
    showChips: Boolean = true,
    archivedIds: Set<Long>,
    pinnedIds: Set<Long>,
    starredThreadIds: Set<Long> = emptySet(),
    selected: Set<Long>,
    initialFilter: InboxFilter = InboxFilter.ALL,
    chipOn: (String) -> Boolean = { true },
    chipOrder: List<String> = emptyList(),
    onChipOrderChange: (List<String>) -> Unit = {},
    badgeOn: Boolean = true,
    scrollSpeed: Float = 1f,
    drafts: Map<Long, String> = emptyMap(),
    leftHanded: Boolean = false,
    swipeOn: Boolean = true,
    onArchiveThread: (Long) -> Unit = {},
    onDeleteThread: (Long) -> Unit = {},
    mutedKeys: Set<String> = emptySet(),
    scrollFriction: Float = 1f,
    onSelectedChange: (Set<Long>) -> Unit,
    onOpenThread: (Long) -> Unit,
    onOpenMessage: (Long, Long, String) -> Unit = { threadId, _, _ -> onOpenThread(threadId) },
    onOpenArchive: () -> Unit,
    onOpenBlocked: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenSettings: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable(initialFilter) { mutableStateOf(initialFilter) }
    var chipOrderState by remember {
        mutableStateOf((chipOrder + InboxFilter.entries.map { it.name }).distinct())
    }
    val timeFormat = remember { SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()) }

    val named = remember(conversations, contacts) {
        conversations.map { it.copy(displayName = contactName(contacts, it.address)) }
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

    // Message-level search: every matching message is its own result.
    val results = remember(messages, query) {
        if (query.isBlank()) emptyList()
        else messages
            .filter { it.body.contains(query, ignoreCase = true) }
            .sortedByDescending { it.timestamp }
            .take(300)
    }

    val unreadTotal = named.count { it.unreadCount > 0 }
    val visible = named
        .filter { conv ->
            val isArchived = conv.threadId in archivedIds
            val matchesArchive = if (filter == InboxFilter.ARCHIVED) isArchived else !isArchived
            val matchesFilter = when (filter) {
                InboxFilter.ALL, InboxFilter.OTP, InboxFilter.ARCHIVED -> true
                InboxFilter.UNREAD -> conv.unreadCount > 0
                InboxFilter.PERSONAL -> conv.category == MessageCategory.PERSONAL || contacts.containsKey(phoneKey(conv.address))
                InboxFilter.BANK -> conv.category == MessageCategory.BANK
                InboxFilter.OFFERS -> conv.category == MessageCategory.OFFERS
                InboxFilter.OTHER -> conv.category == MessageCategory.OTHER
                InboxFilter.STARRED -> conv.threadId in starredThreadIds
            }
            matchesArchive && matchesFilter
        }
        .sortedByDescending { it.threadId in pinnedIds }

    val visibleIds = visible.map { it.threadId }.toSet()

    // Collapsed once the list has scrolled a bit: the title hides and the search field becomes an icon.
    val collapsed by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 }
    }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = query.isNotBlank() || searchOpen) {
        query = ""
        searchOpen = false
    }
    var menuOpen by remember { mutableStateOf(false) }
    var showRemote by remember { mutableStateOf(false) }
    LaunchedEffect(collapsed) {
        if (collapsed && query.isBlank()) searchOpen = false
    }
    val showField = !collapsed || searchOpen || query.isNotBlank()

    Column(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
        if (selected.isEmpty()) {
            AnimatedVisibility(visible = false) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 0.dp)
                )
            }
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
                IconButton(onClick = {
                    // Selects everything visible, or clears the selection if everything is already selected.
                    val allSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selected }
                    onSelectedChange(if (allSelected) emptySet() else visibleIds)
                }) {
                    Icon(Icons.Filled.SelectAll, contentDescription = "انتخاب همه")
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (collapsed) 12.dp else 16.dp, vertical = if (collapsed) 6.dp else 0.dp)
                .then(
                    if (collapsed) Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                    else Modifier
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (collapsed) {
                Text(
                    filter.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
            if (showField) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    placeholder = { Text("جستجو در همه‌ی پیام‌ها") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) }
                )
            }
            }
            if (!showField) {
                IconButton(onClick = { searchOpen = true }) {
                    Icon(Icons.Filled.Search, contentDescription = "جستجو")
                }
            }
            Spacer(Modifier.width(4.dp))
            Box {
                IconButton(onClick = { menuOpen = !menuOpen }) {
                    AnimatedContent(targetState = menuOpen, label = "menuIcon") { open ->
                        Icon(
                            if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.MoreVert,
                            contentDescription = "بیشتر"
                        )
                    }
                }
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
                LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                    items(results, key = { it.id }) { msg ->
                        val name = contactName(contacts, msg.address)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenMessage(msg.threadId, msg.id, query) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Avatar(name, avatarColorFor(name), sizeDp = 40)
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
                                        formatDateSmart(msg.timestamp),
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
                    }
                }
            }
        } else {
            if (showRemote) {
                RemoteControlDialog(onDismiss = { showRemote = false })
            }
            AnimatedVisibility(visible = menuOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MenuAction("بایگانی", Icons.Filled.Archive) { menuOpen = false; onOpenArchive() }
                    MenuAction("سطل زباله", Icons.Filled.Delete) { menuOpen = false; onOpenTrash() }
                    MenuAction("کامپیوتر", Icons.Filled.Computer) { menuOpen = false; showRemote = true }
                    MenuAction("تنظیمات", Icons.Filled.Settings) { menuOpen = false; onOpenSettings() }
                }
            }
            if (showChips && filter != InboxFilter.ARCHIVED && !collapsed) {
                var editingChips by remember { mutableStateOf(false) }
                val visibleFilters = chipOrderState
                    .map { InboxFilter.valueOf(it) }
                    .filter { it != InboxFilter.ARCHIVED && (it == InboxFilter.ALL || chipOn(it.name)) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 8.dp)
                    ) {
                        items(visibleFilters) { f ->
                            FilterChip(
                                selected = f == filter,
                                onClick = { filter = f },
                                shape = RoundedCornerShape(50),
                                label = { Text(if (f == InboxFilter.UNREAD && unreadTotal > 0) "${f.label} ($unreadTotal)" else f.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = filterColor(f).copy(alpha = 0.12f),
                                    labelColor = filterColor(f),
                                    selectedContainerColor = filterColor(f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
                if (editingChips) {
                    ChipOrderDialog(
                        order = chipOrderState,
                        onChange = {
                            chipOrderState = it
                            onChipOrderChange(it)
                        },
                        onDismiss = { editingChips = false }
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
                // Pinned chats float at the top like stories, in every category.
                val pinnedConvs = named.filter { it.threadId in pinnedIds }
                if (pinnedConvs.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        items(pinnedConvs, key = { it.threadId }) { conv ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(64.dp)
                                    .combinedClickable(
                                        onClick = {
                                            if (selected.isNotEmpty()) {
                                                onSelectedChange(if (conv.threadId in selected) selected - conv.threadId else selected + conv.threadId)
                                            } else {
                                                onOpenThread(conv.threadId)
                                            }
                                        },
                                        onLongClick = {
                                            onSelectedChange(if (conv.threadId in selected) selected - conv.threadId else selected + conv.threadId)
                                        }
                                    )
                            ) {
                                Box {
                                    ContactAvatar(conv.displayName, photos[phoneKey(conv.address)], sizeDp = 52)
                                    if (conv.unreadCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    conv.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                LazyColumn(
                    state = listState,
                    flingBehavior = tunedFling(scrollSpeed, scrollFriction),
                    contentPadding = PaddingValues(bottom = 120.dp)
                ) {
                    items(visible.filter { it.threadId !in pinnedIds }, key = { it.threadId }) { conv ->
                        val isSelected = conv.threadId in selected
                        SwipeableRow(
                            leftHanded = leftHanded,
                            enabled = swipeOn && selected.isEmpty(),
                            onArchive = { onArchiveThread(conv.threadId) },
                            onDelete = { onDeleteThread(conv.threadId) }
                        ) {
                            ConversationRow(
                                conversation = conv,
                                pinned = conv.threadId in pinnedIds,
                                selected = isSelected,
                                showBadge = badgeOn,
                                draft = drafts[conv.threadId],
                                muted = phoneKey(conv.address) in mutedKeys,
                                photoUri = photos[phoneKey(conv.address)],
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
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChipOrderDialog(order: List<String>, onChange: (List<String>) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("تمام") } },
        title = { Text("ترتیب دسته‌ها") },
        text = {
            Column {
                order.forEachIndexed { i, name ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(InboxFilter.valueOf(name).label, modifier = Modifier.weight(1f))
                        IconButton(
                            enabled = i > 0,
                            onClick = { onChange(order.toMutableList().also { java.util.Collections.swap(it, i, i - 1) }) }
                        ) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "بالا")
                        }
                        IconButton(
                            enabled = i < order.lastIndex,
                            onClick = { onChange(order.toMutableList().also { java.util.Collections.swap(it, i, i + 1) }) }
                        ) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "پایین")
                        }
                    }
                }
            }
        }
    )
}

/** Fades the top edge of the list, so messages disappear softly as they scroll up. */
private fun Modifier.fadingTopEdge(height: Dp = 28.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Black),
                startY = 0f,
                endY = height.toPx()
            ),
            blendMode = BlendMode.DstIn
        )
    }

@Composable
private fun MenuAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

/**
 * A fling behavior with two tunable values:
 * speed multiplies the starting velocity, friction makes the list stop sooner (bigger) or later (smaller).
 */
@Composable
fun tunedFling(speed: Float, friction: Float): FlingBehavior {
    val decay = remember(friction) { exponentialDecay<Float>(frictionMultiplier = friction) }
    return remember(speed, decay) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                var lastValue = 0f
                AnimationState(initialValue = 0f, initialVelocity = initialVelocity * speed)
                    .animateDecay(decay) {
                        val delta = value - lastValue
                        lastValue = value
                        val consumed = scrollBy(delta)
                        if (abs(delta - consumed) > 0.5f) cancelAnimation()
                    }
                return 0f
            }
        }
    }
}

/** Turns the computer control on or off, and shows the address, code and connected computer. */
@Composable
private fun RemoteControlDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var noConfirm by remember { mutableStateOf(AppSettings(context).remoteNoConfirm()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("کنترل از کامپیوتر") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("فعال باشد", modifier = Modifier.weight(1f))
                    Switch(
                        checked = RemoteServer.running,
                        onCheckedChange = { on ->
                            runCatching { if (on) RemoteServer.start(context) else RemoteServer.stop() }
                        }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ارسال بدون تأیید", modifier = Modifier.weight(1f))
                    Switch(checked = noConfirm, onCheckedChange = { on ->
                        noConfirm = on
                        AppSettings(context).setRemoteNoConfirm(on)
                    })
                }
                if (RemoteServer.running) {
                    Spacer(Modifier.height(8.dp))
                    Text("نشانی: http://${RemoteServer.localIp() ?: "نامشخص"}:${RemoteServer.PORT}")
                    Text("کد جفت‌سازی: ${RemoteServer.pairingCode}")
                    val connectedIp = RemoteServer.connectedIp
                    if (connectedIp != null) Text("متصل: $connectedIp")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}
