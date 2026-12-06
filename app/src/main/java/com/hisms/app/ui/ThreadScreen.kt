package com.hisms.app.ui

import android.content.ClipData
import android.content.ClipboardManager
<<<<<<< HEAD
import androidx.activity.compose.BackHandler
import com.hisms.app.data.Categorizer
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
=======
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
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
<<<<<<< HEAD
import androidx.compose.material.icons.filled.Check
=======
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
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
import kotlinx.coroutines.launch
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
    messages: List<SmsMessage>,
    pinnedMessageIds: Set<Long>,
    canManage: Boolean,
    isArchived: Boolean,
    isBlocked: Boolean,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onToggleArchive: () -> Unit,
    onToggleBlock: () -> Unit,
    onSend: (String) -> Unit,
    onTogglePinMessages: (Set<Long>) -> Unit,
    onDeleteMessages: (Set<Long>) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    // Pinch with two fingers over the messages to change text size.
    var textScale by rememberSaveable { mutableFloatStateOf(1f) }
    var selection by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
<<<<<<< HEAD
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    // Back leaves selection mode first, instead of closing the app.
    BackHandler(enabled = selection.isNotEmpty()) { selection = emptySet() }
=======
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7

    val ordered = remember(messages) { messages.sortedByDescending { it.timestamp } }
    val pinned = remember(messages, pinnedMessageIds) {
        messages.filter { it.id in pinnedMessageIds }.maxByOrNull { it.timestamp }
    }
<<<<<<< HEAD
    val counterSlot: @Composable () -> Unit = { Text(smsCounter(draft)) }
    val selecting = selection.isNotEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        if (!selecting) {
=======

    val counterSlot: @Composable () -> Unit = { Text(smsCounter(draft)) }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selection.isEmpty()) {
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                }
                Avatar(title, categoryColor(MessageCategory.PERSONAL), sizeDp = 36)
                Spacer(Modifier.width(10.dp))
                Text(
                    title,
                    fontWeight = FontWeight.SemiBold,
<<<<<<< HEAD
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenProfile)
=======
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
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
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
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
<<<<<<< HEAD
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
=======
        }

        pinned?.let { p ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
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

        pinned?.let { p ->
            Card(
                onClick = {
                    val index = ordered.indexOfFirst { it.id == p.id }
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

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val zoom = event.calculateZoom()
                            if (zoom != 1f) {
                                textScale = (textScale * zoom).coerceIn(0.8f, 2.2f)
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            reverseLayout = true,
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(ordered, key = { it.id }) { msg ->
                val isSelected = msg.id in selection
<<<<<<< HEAD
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
=======
                Box(
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent
                        )
                        .combinedClickable(
                            onClick = {
<<<<<<< HEAD
                                if (selecting) {
=======
                                if (selection.isNotEmpty()) {
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                                    selection = if (isSelected) selection - msg.id else selection + msg.id
                                }
                            },
                            onLongClick = {
                                selection = if (isSelected) selection - msg.id else selection + msg.id
                            }
                        )
<<<<<<< HEAD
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
                            MessageBubble(msg, textScale)
                            if (otpCode != null) {
                                TextButton(onClick = {
                                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("code", otpCode))
                                    android.widget.Toast.makeText(context, "کد کپی شد", android.widget.Toast.LENGTH_SHORT).show()
                                }) {
                                    Text("کپی کد")
                                }
                            }
                        }
                    }
                    if (isPinnedMsg && msg.isIncoming) pinMark()
=======
                ) {
                    MessageBubble(msg, textScale)
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                }
            }
        }

<<<<<<< HEAD
        if (!selecting) {
=======
        if (selection.isEmpty()) {
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    placeholder = { Text("پیام…") },
                    supportingText = if (draft.isEmpty()) null else counterSlot,
                    maxLines = 4
                )
                IconButton(onClick = {
                    val text = draft.trim()
                    if (text.isNotEmpty()) {
                        onSend(text)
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
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
<<<<<<< HEAD
                    .padding(horizontal = 56.dp, vertical = 10.dp),
=======
                    .padding(horizontal = 20.dp, vertical = 12.dp),
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                shape = RoundedCornerShape(36.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 12.dp
            ) {
                Row(
<<<<<<< HEAD
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
=======
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                ) {
                    IconButton(onClick = {
                        onTogglePinMessages(selection)
                        selection = emptySet()
                    }) {
                        Icon(Icons.Filled.PushPin, contentDescription = "سنجاق کردن")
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
<<<<<<< HEAD
                        Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
=======
                        Icon(Icons.Filled.Delete, contentDescription = "حذف")
>>>>>>> 444cc215ec4f20dfb14b36ccb685ae23461a6cd7
                    }
                }
            }
        }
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
