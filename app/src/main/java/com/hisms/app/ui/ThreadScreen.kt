package com.hisms.app.ui

import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.filled.KeyboardArrowUp
import android.net.Uri
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Schedule
import android.content.Intent
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import com.hisms.app.data.AppSettings
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import java.util.Locale
import androidx.compose.material.icons.filled.LocationOn
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.widget.Toast
import android.location.LocationManager
import android.location.Location
import android.content.pm.PackageManager
import android.annotation.SuppressLint
import android.Manifest
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.telephony.SubscriptionManager
import android.content.Context
import androidx.compose.ui.draw.shadow
import java.util.Calendar
import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.BackHandler
import com.hisms.app.data.Categorizer
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisms.app.data.MessageCategory
import com.hisms.app.data.SmsMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import kotlin.math.ceil

/** Approximate SMS count: 160 chars per SMS (70 with non-Latin text), 153/67 per part when split. */
fun smsCounter(text: String): String {
    if (text.isEmpty()) return ""
    val unicode = text.any { it.code > 127 }
    val single = if (unicode) 70 else 160
    val multi = if (unicode) 67 else 153
    val segments = if (text.length <= single) 1 else ceil(text.length.toDouble() / multi).toInt()
    return "${text.length} کاراکتر · $segments پیامک"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ThreadScreen(
    title: String,
    photoUri: String?,
    scrollToId: Long? = null,
    highlight: String = "",
    initialDraft: String = "",
    draftKey: String = "",
    canReply: Boolean = true,
    address: String = "",
    onOpenContacts: () -> Unit = {},
    onScrolled: () -> Unit = {},
    messages: List<SmsMessage>,
    pinnedMessageIds: Set<Long>,
    textScale: Float,
    onTextScaleChange: (Float) -> Unit,
    canManage: Boolean,
    isArchived: Boolean,
    isBlocked: Boolean,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleBlock: () -> Unit,
    onSend: (String, Int) -> Unit,
    onTogglePinMessages: (Set<Long>) -> Unit,
    onDeleteMessages: (Set<Long>) -> Unit
) {
    val draftContext = LocalContext.current
    var draft by remember(draftKey) { mutableStateOf(AppSettings(draftContext).draft(draftKey)) }
    LaunchedEffect(initialDraft) {
        if (initialDraft.isNotEmpty() && draft.isEmpty()) draft = initialDraft
    }
    LaunchedEffect(draft, draftKey) { AppSettings(draftContext).setDraft(draftKey, draft) }
    var selection by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var flashId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(flashId) {
        if (flashId != null) {
            delay(2000)
            flashId = null
        }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var inputFocused by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val currentScale by rememberUpdatedState(textScale)
    // Back leaves selection mode first, instead of closing the app.
    BackHandler(enabled = selection.isNotEmpty()) { selection = emptySet() }

    val ordered = remember(messages) { messages.sortedByDescending { it.timestamp } }
    // Messages with a day label placed after the oldest message of each day (list is reversed).
    val rows = remember(ordered) {
        val out = mutableListOf<Any>()
        ordered.forEachIndexed { i, m ->
            out.add(m)
            val next = ordered.getOrNull(i + 1)
            if (next == null || dayKey(next.timestamp) != dayKey(m.timestamp)) {
                out.add(DayMark(dayKey(m.timestamp), dayLabel(m.timestamp)))
            }
        }
        out
    }
    // "Follow the bottom": true while the user is at the newest message.
    // It turns false only when the user scrolls up, and true again when they come back down.
    var followBottom by remember { mutableStateOf(true) }
    var newCount by remember { mutableStateOf(0) }
    val atBottomNow by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 24 }
    }
    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) {
            followBottom = atBottomNow
            if (atBottomNow) newCount = 0
        }
    }
    var showDownBubble by remember { mutableStateOf(false) }
    val newestId = ordered.firstOrNull()?.id
    LaunchedEffect(newestId) {
        if (newestId == null) return@LaunchedEffect
        if (followBottom) {
            listState.scrollToItem(0)
        } else {
            newCount++
        }
    }
    LaunchedEffect(inputFocused) {
        if (inputFocused && followBottom) listState.scrollToItem(0)
    }

    LaunchedEffect(scrollToId) {
        val id = scrollToId ?: return@LaunchedEffect
        val index = rows.indexOfFirst { it is SmsMessage && it.id == id }
        if (index >= 0) {
            listState.animateScrollToItem(index)
            flashId = id
        }
        onScrolled()
    }
    val pinned = remember(messages, pinnedMessageIds) {
        messages.filter { it.id in pinnedMessageIds }.maxByOrNull { it.timestamp }
    }
    val counterSlot: @Composable () -> Unit = { Text(smsCounter(draft)) }
    val selecting = selection.isNotEmpty()
    val sims = remember { activeSims(context) }
    var simSub by rememberSaveable { mutableStateOf(-1) }
    val chosenSim = if (simSub in sims) simSub else (sims.firstOrNull() ?: -1)
    var showEmoji by remember { mutableStateOf(false) }
    var showPlus by remember { mutableStateOf(false) }
    var expandAndFocus by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val appSettings = remember { AppSettings(context) }
    var recent by remember { mutableStateOf(appSettings.recentEmojis()) }
    var infoMsg by remember { mutableStateOf<SmsMessage?>(null) }
    var actionMsg by remember { mutableStateOf<SmsMessage?>(null) }
    var starred by remember { mutableStateOf(appSettings.starredMessageIds()) }
    val focusManager = LocalFocusManager.current

    Column(modifier = Modifier.fillMaxSize().background(wallpaperBrush(appSettings.wallpaper(), MaterialTheme.colorScheme.background.luminance() < 0.5f))) {
        if (!selecting) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                    }
                    ContactAvatar(title, photoUri, sizeDp = 36)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        title,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenProfile)
                    )
                    if (canManage) {
                        IconButton(onClick = onToggleArchive) {
                            Icon(
                                if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                contentDescription = if (isArchived) "خروج از بایگانی" else "بایگانی"
                            )
                        }
                        IconButton(onClick = onToggleBlock) {
                            Icon(
                                Icons.Filled.Block,
                                contentDescription = if (isBlocked) "رفع مسدودی" else "مسدود کردن",
                                tint = if (isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selection = emptySet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "لغو انتخاب")
                }
                Text(
                    selection.size.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        pinned?.let { p ->
            Card(
                onClick = {
                    flashId = p.id
                    val index = rows.indexOfFirst { it is SmsMessage && it.id == p.id }
                    if (index >= 0) scope.launch { listState.animateScrollToItem(index) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        p.body,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onTogglePinMessages(setOf(p.id)) }) {
                        Icon(Icons.Filled.Close, contentDescription = "برداشتن سنجاق")
                    }
                }
            }
        }

        // Search matches inside this conversation, newest first, with a bar to move between them.
        val matchIds = remember(ordered, highlight) {
            if (highlight.isBlank()) emptyList()
            else ordered.filter { it.body.contains(highlight, ignoreCase = true) }.map { it.id }
        }
        var matchPos by remember(matchIds) {
            mutableStateOf(matchIds.indexOf(scrollToId).coerceAtLeast(0))
        }
        fun jumpToMatch(position: Int) {
            val id = matchIds.getOrNull(position) ?: return
            scope.launch {
                val index = rows.indexOfFirst { it is SmsMessage && it.id == id }
                if (index >= 0) listState.animateScrollToItem(index)
                flashId = id
            }
        }
        if (matchIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${matchPos + 1} از ${matchIds.size}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (matchPos < matchIds.lastIndex) {
                        matchPos++
                        jumpToMatch(matchPos)
                    }
                }) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "قدیمی‌تر")
                }
                IconButton(onClick = {
                    if (matchPos > 0) {
                        matchPos--
                        jumpToMatch(matchPos)
                    }
                }) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "جدیدتر")
                }
            }
        }
        LazyColumn(
            state = listState,
            flingBehavior = tunedFling(appSettings.scrollSpeed(), appSettings.scrollFriction()),
            modifier = Modifier
                .weight(1f)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val zoom = event.calculateZoom()
                            if (zoom != 1f) {
                                onTextScaleChange((currentScale * zoom).coerceIn(0.8f, 2.2f))
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            reverseLayout = true,
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(rows, key = { if (it is SmsMessage) it.id else (it as DayMark).key }) { row ->
                if (row is DayMark) {
                    DayChip(row.label)
                    return@items
                }
                val msg = row as SmsMessage
                val isSelected = msg.id in selection
                val isPinnedMsg = msg.id in pinnedMessageIds
                val otpCode = if (msg.category == MessageCategory.OTP) Categorizer.extractOtp(msg.body) else null

                // Pin mark sits beside the bubble, on the side away from the text
                val pinMark: @Composable () -> Unit = {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = "سنجاق‌شده",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(top = 6.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else if (msg.id == flashId) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else Color.Transparent
                        )
                        .combinedClickable(
                            onClick = {
                                if (selecting) {
                                    selection = if (isSelected) selection - msg.id else selection + msg.id
                                } else {
                                    actionMsg = msg
                                }
                            },
                            onLongClick = {
                                selection = if (isSelected) selection - msg.id else selection + msg.id
                            }
                        )
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selecting) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isSelected) Modifier.background(MaterialTheme.colorScheme.primary)
                                    else Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    if (isPinnedMsg && !msg.isIncoming) pinMark()
                    Box(modifier = Modifier.weight(1f)) {
                        Column {
                            MessageBubble(msg, textScale, starred = msg.id in starred, highlight = highlight)
                            if (otpCode != null) {
                                CodeChip(code = otpCode, onCopy = {
                                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("code", otpCode))
                                    android.widget.Toast.makeText(context, "کد کپی شد", android.widget.Toast.LENGTH_SHORT).show()
})
                            }
                        }
                    }
                    if (isPinnedMsg && msg.isIncoming) pinMark()
                }
            }
        }

        if (!selecting) {
            val hasPhonePermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_PHONE_STATE
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPhonePermission && sims.isEmpty()) {
                Text(
                    "سیم‌کارتی در این گوشی پیدا نشد؛ پیامک ارسال نمی‌شود",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }
            val expanded = canReply && (draft.isNotEmpty() || inputFocused || showPlus || showEmoji || expandAndFocus)
            LaunchedEffect(expanded) { if (followBottom) listState.scrollToItem(0) }
            LaunchedEffect(expandAndFocus) {
                if (expandAndFocus) {
                    kotlinx.coroutines.delay(60)
                    focusRequester.requestFocus()
                    expandAndFocus = false
                }
            }
            if (!followBottom && !inputFocused) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 16.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    SmallFloatingActionButton(onClick = {
                        newCount = 0
                        followBottom = true
                        scope.launch { listState.animateScrollToItem(0) }
                    }) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "پیام‌های جدید")
                    }
                }
            }
            if (expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .shadow(4.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    minLines = 1,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = (16f * textScale).sp),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        disabledBorderColor = Color.Transparent,
                        errorBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged {
                            inputFocused = it.isFocused
                            if (it.isFocused) {
                                showEmoji = false
                                showPlus = false
                            }
                        },
                    shape = RoundedCornerShape(24.dp),
                    placeholder = { Text("پیام…") },
                    supportingText = if (draft.isEmpty()) null else counterSlot
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                IconButton(onClick = {
                    if (showPlus) {
                        showPlus = false
                    } else {
                        showEmoji = false
                        focusManager.clearFocus()
                        showPlus = true
                    }
                }) {
                    Icon(Icons.Filled.Add, contentDescription = "بیشتر")
                }
                IconButton(onClick = {
                    if (showEmoji) {
                        showEmoji = false
                        focusRequester.requestFocus()
                    } else {
                        focusManager.clearFocus()
                        showEmoji = true
                    }
                }) {
                    if (showEmoji) {
                        Icon(Icons.Filled.Keyboard, contentDescription = "کیبورد")
                    } else {
                        Text("🙂", fontSize = 22.sp)
                    }
                }
                if (sims.size > 1) {
                    val index = sims.indexOf(chosenSim).coerceAtLeast(0)
                    val simColor = Color(appSettings.simColor(index))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .border(1.dp, simColor, RoundedCornerShape(50))
                            .clickable { simSub = sims[(index + 1) % sims.size] }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        SimIcon(simColor)
                        Spacer(Modifier.width(6.dp))
                        Text(appSettings.simName(index), style = MaterialTheme.typography.labelSmall, color = simColor)
                    }
                }
                if (inputFocused || showEmoji) {
                    IconButton(onClick = {
                        focusManager.clearFocus()
                        showEmoji = false
                    }) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "بستن کیبورد")
                    }
                }
                    Spacer(Modifier.weight(1f))
                IconButton(onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        onSend(text, chosenSim)
                            followBottom = true
                            scope.launch { listState.scrollToItem(0) }
                        draft = ""
                    }
                }) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "ارسال",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(enabled = canReply, modifier = Modifier.size(40.dp), onClick = {
                        showEmoji = false
                        focusManager.clearFocus()
                        showPlus = true
                    }) {
                        Icon(Icons.Filled.Add, contentDescription = "بیشتر")
                    }
                    IconButton(enabled = canReply, modifier = Modifier.size(40.dp), onClick = {
                        focusManager.clearFocus()
                        showEmoji = true
                    }) {
                        Text("🙂", fontSize = 22.sp)
                    }
                    Text(
                        if (canReply) "پیام..." else "این فرستنده شماره ندارد؛ پاسخ داده نمی‌شود",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(enabled = canReply) { expandAndFocus = true }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
            }
            if (showPlus) {
                PlusPanel(
                    address = address,
                    phrases = appSettings.phrases(),
                    onInsert = { text ->
                        draft = if (draft.isBlank()) text else "$draft $text"
                        showPlus = false
                    },
                    onOpenContacts = {
                        showPlus = false
                        onOpenContacts()
                    }
                )
            }
            if (showEmoji) {
                EmojiPanel(recent = recent, onPick = { e -> draft += e; appSettings.addRecentEmoji(e); recent = appSettings.recentEmojis() })
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 56.dp, vertical = 10.dp),
                shape = RoundedCornerShape(36.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        onTogglePinMessages(selection)
                        selection = emptySet()
                    }) {
                        val allPinned = selection.all { it in pinnedMessageIds }
                        if (allPinned) {
                            UnpinIcon()
                        } else {
                            Icon(Icons.Filled.PushPin, contentDescription = "سنجاق کردن")
                        }
                    }
                    IconButton(onClick = {
                        val text = messages
                            .filter { it.id in selection }
                            .sortedBy { it.timestamp }
                            .joinToString("\n") { it.body }
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard?.setPrimaryClip(ClipData.newPlainText("text", text))
                        selection = emptySet()
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "کپی")
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    actionMsg?.let { m ->
        MessageActionSheet(
            msg = m,
            starred = m.id in starred,
            onDismiss = { actionMsg = null },
            onSelect = {
                selection = setOf(m.id)
                actionMsg = null
            },
            onForward = {
                shareText(context, m.body)
                actionMsg = null
            },
            onToggleStar = { on ->
                appSettings.setStarred(m.threadId, m.id, on)
                starred = appSettings.starredMessageIds()
                actionMsg = null
            },
            onDetails = {
                infoMsg = m
                actionMsg = null
            },
            onCopy = {
                copyText(context, m.body)
                actionMsg = null
            },
            onShare = {
                shareText(context, m.body)
                actionMsg = null
            },
            onDelete = {
                selection = setOf(m.id)
                actionMsg = null
                confirmDelete = true
            }
        )
    }

    infoMsg?.let { m ->
        MessageInfoDialog(
            msg = m,
            starred = m.id in starred,
            onToggleStar = { on ->
                appSettings.setStarred(m.threadId, m.id, on)
                starred = appSettings.starredMessageIds()
            },
            onDismiss = { infoMsg = null }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف پیام‌ها؟") },
            text = { Text("${selection.size} پیام از گوشی پاک می‌شوند و برگشتی ندارد.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteMessages(selection)
                    selection = emptySet()
                    confirmDelete = false
                }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("انصراف") }
            }
        )
    }
}


private data class DayMark(val key: String, val label: String)

private fun dayKey(timestamp: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = timestamp }
    return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
}

private fun dayLabel(timestamp: Long): String {
    val now = Calendar.getInstance()
    val c = Calendar.getInstance().apply { timeInMillis = timestamp }
    val today = now.get(Calendar.YEAR) == c.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)
    return if (today) "امروز" else formatDateSmart(timestamp)
}

@Composable
private fun DayChip(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .background(
                    MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Subscription ids of the active SIMs (empty when the permission is missing). */
private fun activeSims(context: Context): List<Int> = try {
    context.getSystemService(SubscriptionManager::class.java)
        ?.activeSubscriptionInfoList
        ?.map { it.subscriptionId }
        .orEmpty()
} catch (e: SecurityException) {
    emptyList()
}

private val emojiSet = listOf(
    "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "🙂", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘",
    "😋", "😛", "😜", "🤪", "😎", "🤓", "🧐", "🤔", "🤫", "🤭", "😐", "😑", "😏", "😒", "🙄", "😬",
    "😌", "😔", "😴", "😷", "🤒", "🤕", "🤢", "🤧", "🥵", "🥶", "😵", "🤯", "🥳", "😭", "😢", "😥",
    "😰", "😱", "😤", "😡", "😠", "🤬", "👍", "👎", "👏", "🙏", "🤝", "💪", "👌", "✌️", "🤞", "👀",
    "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "💔", "💯", "🔥", "✨", "🎉", "🎁", "🌹", "🌸", "🌟",
    "☀️", "🌙", "⭐", "☕", "🍕", "🍔", "🍟", "🍰", "🍎", "🌱", "🐶", "🐱", "🐻", "🦋", "🌈", "⚽",
    "🎵", "📷", "📍", "✅", "❌", "⚠️", "💬", "📞"
)

@Composable
private fun EmojiPanel(recent: List<String>, onPick: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Column {
            if (recent.isNotEmpty()) {
                Text("اخیر", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth()) {
                    recent.take(10).forEach { e ->
                        Text(
                            e,
                            fontSize = 26.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onPick(e) }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            emojiSet.chunked(8).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { e ->
                        Text(
                            e,
                            fontSize = 32.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onPick(e) }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun wallpaperBrush(key: Int, dark: Boolean): Brush = if (dark) when (key) {
    1 -> Brush.verticalGradient(listOf(Color(0xFF1E3A8A), Color(0xFF6D28D9)))
    2 -> Brush.verticalGradient(listOf(Color(0xFF064E3B), Color(0xFF1E3A8A)))
    3 -> Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B)))
    4 -> Brush.verticalGradient(listOf(Color(0xFF3F3A34), Color(0xFF57534E)))
    else -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
} else when (key) {
    1 -> Brush.verticalGradient(listOf(Color(0xFFF0F6FF), Color(0xFFF5F3FF)))
    2 -> Brush.verticalGradient(listOf(Color(0xFFF0FDF8), Color(0xFFF0F7FF)))
    3 -> Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFEEF2F7)))
    4 -> Brush.verticalGradient(listOf(Color(0xFFFFFBF2), Color(0xFFFFF4E0)))
    else -> Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
}

@Composable
private fun MessageInfoDialog(
    msg: SmsMessage,
    starred: Boolean,
    onToggleStar: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val direction = if (msg.isIncoming) "دریافتی" else "ارسال‌شده"
    val statusText = when {
        msg.failed -> "ارسال نشد"
        msg.isIncoming -> "-"
        msg.status == 0 -> "تحویل داده شد"
        else -> "ارسال شد"
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("جزئیات پیام") },
        text = {
            Column {
                InfoLine("زمان", "${formatDateSmart(msg.timestamp)} - ${formatTime(msg.timestamp)}")
                InfoLine("نوع", direction)
                InfoLine("شماره", ltrText(msg.address))
                if (msg.subId >= 0) InfoLine("شناسه‌ی سیم", msg.subId.toString())
                InfoLine("وضعیت", statusText)
            }
        },
        confirmButton = {
            TextButton(onClick = { onToggleStar(!starred) }) {
                Text(if (starred) "حذف ستاره" else "ستاره‌دار کردن")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun copyText(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        ?.setPrimaryClip(ClipData.newPlainText("message", text))
    Toast.makeText(context, "کپی شد", Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageActionSheet(
    msg: SmsMessage,
    starred: Boolean,
    onDismiss: () -> Unit,
    onSelect: () -> Unit,
    onForward: () -> Unit,
    onToggleStar: (Boolean) -> Unit,
    onDetails: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                SheetItem("انتخاب متن", onSelect)
                SheetItem("ارسال به...", onForward)
                SheetItem(if (starred) "حذف ستاره" else "ستاره‌دار کردن") { onToggleStar(!starred) }
                SheetItem("مشاهده‌ی جزئیات", onDetails)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SheetAction(Icons.Filled.ContentCopy, "کپی متن", onCopy)
                    SheetAction(Icons.Filled.Share, "اشتراک", onShare)
                    SheetAction(Icons.Filled.Delete, "حذف", onDelete)
                }
            }
        }
    }
}

@Composable
private fun SheetItem(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp)
    )
}

@Composable
private fun SheetAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(12.dp)
    ) {
        Icon(icon, contentDescription = label)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun PlusPanel(
    address: String,
    phrases: List<String>,
    onInsert: (String) -> Unit,
    onOpenContacts: () -> Unit
) {
    val context = LocalContext.current
    var showPhrases by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            PlusAction(Icons.Filled.Person, "مخاطبین", enabled = true, onClick = onOpenContacts)
            PlusAction(Icons.Filled.Share, "واتس‌اپ", enabled = address.any { it.isDigit() }) {
                openWhatsApp(context, address)
            }
            PlusAction(Icons.Filled.Reply, "جملات آماده", enabled = phrases.isNotEmpty()) {
                showPhrases = !showPhrases
            }
            PlusAction(Icons.Filled.Schedule, "زمان‌بندی", enabled = false, onClick = {})
        }
        if (showPhrases) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(phrases) { phrase ->
                    Text(
                        phrase,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .clickable { onInsert(phrase) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/** Opens the chat with this number in WhatsApp (wa.me needs the international form). */
private fun openWhatsApp(context: Context, address: String) {
    var digits = address.filter { it.isDigit() }
    if (digits.startsWith("0")) digits = "98" + digits.drop(1)
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")))
}

@Composable
private fun PlusAction(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(76.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (enabled) label else "$label (به‌زودی)",
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline
        )
    }
}
