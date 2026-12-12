package com.hisms.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ButtonDefaults
import com.hisms.app.data.RemoteServer
import com.hisms.app.ui.UnpinIcon
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.PredictiveBackHandler
import com.hisms.app.ui.NewMessageBubble
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.hisms.app.data.AppSettings
import com.hisms.app.data.BackupFile
import com.hisms.app.data.Conversation
import com.hisms.app.data.ContactEntry
import com.hisms.app.data.ContactsResolver
import com.hisms.app.data.SmsMessage
import com.hisms.app.data.SmsRepository
import com.hisms.app.data.TrashStore
import com.hisms.app.ui.BlockedScreen
import com.hisms.app.ui.TrashScreen
import com.hisms.app.data.backupKey
import com.hisms.app.data.contactLookupUri
import com.hisms.app.data.contactName
import com.hisms.app.data.hasWhatsAppProfile
import com.hisms.app.data.phoneKey
import com.hisms.app.sms.DefaultSmsHelper
import com.hisms.app.sms.Notifications
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.hisms.app.ui.AppBackground
import com.hisms.app.ui.brandGradient
import com.hisms.app.ui.Blue
import com.hisms.app.ui.ContactsScreen
import com.hisms.app.ui.HismsTheme
import com.hisms.app.ui.InboxFilter
import com.hisms.app.ui.InboxScreen
import com.hisms.app.ui.ProfileScreen
import com.hisms.app.ui.SettingsScreen
import com.hisms.app.ui.ThreadScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A conversation the user asked to open, e.g. from a notification. */
object OpenRequest {
    var address by mutableStateOf<String?>(null)
}

/** Text that another app shared with Hisms, waiting for a conversation to be chosen. */
object ShareInbox {
    var text by mutableStateOf<String?>(null)
}

class MainActivity : ComponentActivity() {
    private fun readShare(intent: Intent?) {
        intent?.getStringExtra("open_address")?.let { OpenRequest.address = it }
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) ShareInbox.text = shared
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readShare(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readShare(intent)
        enableEdgeToEdge()
        Notifications.ensureChannel(this)
        setContent {
            AppRoot()
        }
    }
}

private sealed interface Route {
    data object Inbox : Route
    data object Archived : Route
    data object Contacts : Route
    data object Settings : Route
    data object Blocked : Route
    data object Trash : Route
    data class Thread(val id: Long) : Route
    data class Compose(val address: String) : Route
    data class Profile(val address: String, val threadId: Long?) : Route
}

private fun smsPermissions(): Array<String> = arrayOf(
    Manifest.permission.READ_SMS,
    Manifest.permission.SEND_SMS,
    Manifest.permission.RECEIVE_SMS
)

private fun allPermissions(): Array<String> {
    val list = mutableListOf(*smsPermissions(), Manifest.permission.READ_CONTACTS, Manifest.permission.READ_PHONE_STATE)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        list.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    return list.toTypedArray()
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun isInstalled(context: Context, packageName: String): Boolean =
    try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

/** Opens the WhatsApp chat for this number, using the international format (wa.me). */
private fun openWhatsApp(context: Context, address: String) {
    val digits = address.filter { it.isDigit() }
    val international = if (digits.startsWith("0")) "98" + digits.drop(1) else digits
    context.startActivity(
        Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$international"))
            .setPackage("com.whatsapp")
    )
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard?.setPrimaryClip(ClipData.newPlainText("code", text))
    Toast.makeText(context, "کپی شد", Toast.LENGTH_SHORT).show()
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری کد"))
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val settings = remember { AppSettings(context) }
    var themeMode by remember { mutableStateOf(settings.themeMode) }
    var fontScale by remember { mutableStateOf(settings.fontScale) }
    var accent by remember { mutableStateOf(settings.accentKey) }
    var font by remember { mutableStateOf(settings.fontKey) }
    val dark = when (themeMode) {
        "dark", "amoled" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    // Makes the clock, battery and signal icons readable in both themes.
    DisposableEffect(dark) {
        val activity = context as? ComponentActivity
        val style = if (dark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
    }

    HismsTheme(
        mode = themeMode,
        fontScale = fontScale,
        accentKey = accent,
        fontKey = font
    ) {
        AppContent(
            settings = settings,
            onThemeChange = { themeMode = it },
            onFontScaleChange = { fontScale = it },
            onAccentChange = { accent = it },
            onFontChange = { font = it }
        )
    }
}

@Composable
private fun AppContent(
    settings: AppSettings,
    onThemeChange: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onAccentChange: (String) -> Unit,
    onFontChange: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { SmsRepository(context) }
    val contactsResolver = remember { ContactsResolver(context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var permissionsGranted by remember { mutableStateOf(smsPermissions().all { hasPermission(context, it) }) }
    var contactsGranted by remember { mutableStateOf(hasPermission(context, Manifest.permission.READ_CONTACTS)) }
    var isDefaultApp by remember { mutableStateOf(DefaultSmsHelper.isDefault(context)) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var messages by remember { mutableStateOf<List<SmsMessage>>(emptyList()) }
    var contacts by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var contactList by remember { mutableStateOf<List<ContactEntry>>(emptyList()) }
    var contactPhotos by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var route by remember { mutableStateOf<Route>(Route.Inbox) }
    var pendingScrollId by remember { mutableStateOf<Long?>(null) }
    var pendingQuery by remember { mutableStateOf("") }
    var pendingDraft by remember { mutableStateOf("") }
    // A shared text goes to the contact list first, so the user picks the recipient.
    LaunchedEffect(ShareInbox.text) {
        if (ShareInbox.text != null) route = Route.Contacts
    }
    val remoteContext = LocalContext.current
    val pendingRequest = RemoteServer.pendingSend
    if (pendingRequest != null) {
        val request = pendingRequest
        AlertDialog(
            onDismissRequest = {},
            title = { Text("ارسال از کامپیوتر") },
            text = { Text("به ${request.address}:\n${request.text}") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val error = withContext(Dispatchers.IO) {
                            SmsRepository(remoteContext).sendSms(request.address, request.text)
                        }
                        request.result = error ?: "ارسال شد"
                        request.latch.countDown()
                    }
                }) { Text("ارسال") }
            },
            dismissButton = {
                TextButton(onClick = {
                    request.result = "رد شد"
                    request.latch.countDown()
                }) { Text("رد") }
            }
        )
    }
    var archivedIds by remember { mutableStateOf(settings.archivedThreads()) }
    var pinnedIds by remember { mutableStateOf(settings.pinnedThreads()) }
    var pinnedMsgIds by remember { mutableStateOf(settings.pinnedMessages()) }
    var blockedKeys by remember { mutableStateOf(settings.blockedKeys()) }
    var mutedKeys by remember { mutableStateOf(settings.mutedKeys()) }
    var selectedConvs by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmDeleteIds by remember { mutableStateOf<Set<Long>?>(null) }
    var bannerDismissed by rememberSaveable { mutableStateOf(false) }
    var threadZoom by rememberSaveable { mutableFloatStateOf(1f) }
    val trash = remember { TrashStore(context) }
    var trashItems by remember { mutableStateOf(trash.load()) }
    val restoreFromTrash: (Set<Long>) -> Unit = { ids ->
        val items = trashItems.filter { it.id in ids }
        trash.remove(ids)
        trashItems = trash.load()
        scope.launch {
            withContext(Dispatchers.IO) { repo.restoreMessages(items) }
            refreshTick++
        }
    }
    LaunchedEffect(Unit) {
        trash.purgeOld()
        trashItems = trash.load()
    }
    // New messages appear in the list straight away, without leaving and re-entering the app.
    DisposableEffect(permissionsGranted) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refreshTick++
            }
        }
        if (permissionsGranted) {
            context.contentResolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
        }
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    val inboxListState = rememberLazyListState()

    LaunchedEffect(route) {
        selectedConvs = emptySet()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionsGranted = smsPermissions().all { hasPermission(context, it) }
                contactsGranted = hasPermission(context, Manifest.permission.READ_CONTACTS)
                isDefaultApp = DefaultSmsHelper.isDefault(context)
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionsGranted = smsPermissions().all { hasPermission(context, it) }
        contactsGranted = hasPermission(context, Manifest.permission.READ_CONTACTS)
        refreshTick++
    }

    val defaultAppLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        scope.launch {
            // The system can take a moment to update the default app after the dialog closes.
            repeat(8) {
                isDefaultApp = DefaultSmsHelper.isDefault(context)
                if (isDefaultApp) return@launch
                delay(400)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val snapshot = messages
            scope.launch {
                val count = withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { BackupFile.export(snapshot, it) } ?: 0
                }
                Toast.makeText(context, "$count پیام ذخیره شد", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val existing = messages.map { backupKey(it.address, it.timestamp) }.toHashSet()
            scope.launch {
                val count = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use {
                        BackupFile.import(context, it, existing)
                    } ?: -1
                }
                val text = if (count < 0) "فایل پشتیبان معتبر نیست" else "$count پیام بازیابی شد"
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                refreshTick++
            }
        }
    }

    LaunchedEffect(permissionsGranted, refreshTick) {
        if (permissionsGranted) {
            messages = withContext(Dispatchers.IO) { repo.readAllMessages() }
        }
    }

    LaunchedEffect(contactsGranted) {
        if (contactsGranted) {
            val list = withContext(Dispatchers.IO) { contactsResolver.loadList() }
            contactList = list
            contacts = list.flatMap { c -> c.numbers.map { phoneKey(it) to c.name } }.toMap()
            contactPhotos = list.flatMap { c ->
                c.numbers.mapNotNull { n -> c.photoUri?.let { phoneKey(n) to it } }
            }.toMap()
        } else {
            contactList = emptyList()
            contacts = emptyMap()
            contactPhotos = emptyMap()
        }
    }

    val conversations: List<Conversation> = remember(messages, blockedKeys) {
        repo.buildConversations(messages).filter { phoneKey(it.address) !in blockedKeys }
    }

    var backProgress by remember { mutableStateOf(0f) }
    PredictiveBackHandler(enabled = route != Route.Inbox) { progress ->
        try {
            progress.collect { event -> backProgress = event.progress }
            route = Route.Inbox
        } catch (e: kotlinx.coroutines.CancellationException) {
            // The gesture was cancelled: the screen simply returns to its place.
        } finally {
            backProgress = 0f
        }
    }
    // Back leaves selection mode first, instead of closing the app.
    BackHandler(enabled = selectedConvs.isNotEmpty()) {
        selectedConvs = emptySet()
    }

    AppBackground {
        if (!permissionsGranted) {
            SetupScreen(onGrant = { permissionLauncher.launch(allPermissions()) })
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isDefaultApp && !bannerDismissed) {
                    DefaultAppBanner(
                        onSetDefault = { defaultAppLauncher.launch(DefaultSmsHelper.requestIntent(context)) },
                        onDismiss = { bannerDismissed = true }
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
    // The request waits until the conversations are loaded, then opens that chat.
    LaunchedEffect(OpenRequest.address, conversations.size) {
        val target = OpenRequest.address ?: return@LaunchedEffect
        val conv = conversations.firstOrNull { phoneKey(it.address) == phoneKey(target) } ?: return@LaunchedEffect
        OpenRequest.address = null
        route = Route.Thread(conv.threadId)
        scope.launch {
            withContext(Dispatchers.IO) { repo.markThreadRead(conv.threadId) }
            refreshTick++
        }
    }
                    LaunchedEffect(route) {
                        val open = route as? Route.Thread ?: return@LaunchedEffect
                        val conv = conversations.firstOrNull { it.threadId == open.id } ?: return@LaunchedEffect
                        androidx.core.app.NotificationManagerCompat.from(remoteContext).cancel(conv.address.hashCode())
                    }
                    AnimatedContent(
                        targetState = route,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            val p = backProgress
                            val scale = 1f - 0.1f * p
                            scaleX = scale
                            scaleY = scale
                            translationX = -24.dp.toPx() * p
                            clip = p > 0f
                            shape = RoundedCornerShape((28f * p).dp)
                        },
                        label = "screen"
                    ) { current ->
                        when (current) {
                            Route.Inbox, Route.Archived -> InboxScreen(
                                title = if (current == Route.Archived) "بایگانی" else "پیام‌ها",
                                messages = messages,
                                conversations = conversations,
                                contacts = contacts,
                                photos = contactPhotos,
                                listState = inboxListState,
                                archivedIds = archivedIds,
                                pinnedIds = pinnedIds,
                                selected = selectedConvs,
                                initialFilter = if (current == Route.Archived) InboxFilter.ARCHIVED else InboxFilter.ALL,
                                chipOn = { settings.chipEnabled(it) },
                                chipOrder = settings.chipOrder(),
                                onChipOrderChange = { settings.setChipOrder(it) },
                                leftHanded = settings.leftHanded(),
                                onArchiveThread = { id ->
                                    settings.setArchived(id, id !in archivedIds)
                                    archivedIds = settings.archivedThreads()
                                },
                                onDeleteThread = { id -> confirmDeleteIds = setOf(id) },
                                badgeOn = settings.showUnreadBadge,
                                starredThreadIds = settings.starredThreadIds(),
                                mutedKeys = settings.mutedKeys(),
                                drafts = conversations.mapNotNull { c ->
                                    settings.draft(c.threadId.toString()).takeIf { it.isNotEmpty() }?.let { c.threadId to it }
                                }.toMap(),
                                scrollSpeed = settings.scrollSpeed(),
                                scrollFriction = settings.scrollFriction(),
                                onSelectedChange = { selectedConvs = it },
                                onOpenMessage = { threadId, messageId, query ->
                                    pendingScrollId = messageId
                                    pendingQuery = query
                                    route = Route.Thread(threadId)
                                    scope.launch {
                                        withContext(Dispatchers.IO) { repo.markThreadRead(threadId) }
                                        refreshTick++
                                    }
                                },
                                onOpenThread = { id ->
                                    pendingDraft = ""
                                    pendingQuery = ""
                                    route = Route.Thread(id)
                                    scope.launch {
                                        withContext(Dispatchers.IO) { repo.markThreadRead(id) }
                                        refreshTick++
                                    }
                                },
                                onOpenArchive = {
                                    route = if (current == Route.Archived) Route.Inbox else Route.Archived
                                },
                                onOpenBlocked = { route = Route.Blocked },
                                onOpenTrash = { route = Route.Trash },
                                onOpenSettings = { route = Route.Settings },
                                onCopyCode = { code -> copyToClipboard(context, code) },
                                onShareCode = { code -> shareText(context, code) }
                            )

                            Route.Contacts -> ContactsScreen(
                                contacts = contactList,
                                quickTargets = if (ShareInbox.text == null) emptyList()
                                else conversations.filter { it.threadId in pinnedIds }
                                    .map { ContactEntry(it.displayName, listOf(it.address), null) },
                                granted = contactsGranted,
                                onOpen = { entry, number ->
                                    pendingDraft = ShareInbox.text.orEmpty()
                                    ShareInbox.text = null
                                    val conv = conversations.firstOrNull { phoneKey(it.address) == phoneKey(number) }
                                    route = if (conv != null) Route.Thread(conv.threadId) else Route.Compose(number)
                                }
                            )

                            Route.Blocked -> BlockedScreen(
                                blocked = blockedKeys.sorted(),
                                onUnblock = { number ->
                                    settings.setBlocked(number, false)
                                    blockedKeys = settings.blockedKeys()
                                },
                                onBack = { route = Route.Inbox }
                            )

                            Route.Trash -> TrashScreen(
                                items = trashItems,
                                contacts = contacts,
                                onRestore = restoreFromTrash,
                                onDeleteForever = { ids ->
                                    trash.remove(ids)
                                    trashItems = trash.load()
                                },
                                onEmpty = {
                                    trash.clear()
                                    trashItems = trash.load()
                                },
                                onBack = { route = Route.Inbox }
                            )

                            Route.Settings -> SettingsScreen(
                                settings = settings,
                                onThemeChange = onThemeChange,
                                fontScale = settings.fontScale,
                                onFontScaleChange = onFontScaleChange,
                                onAccentChange = onAccentChange,
                                onFontChange = onFontChange,
                                onBackup = { exportLauncher.launch("hisms-backup.json") },
                                onRestore = { importLauncher.launch(arrayOf("*/*")) },
                                blocked = blockedKeys.sorted(),
                                onUnblock = { number ->
                                    settings.setBlocked(number, false)
                                    blockedKeys = settings.blockedKeys()
                                },
                                isDefault = isDefaultApp,
                                onBack = { route = Route.Inbox }
                            )

                            is Route.Profile -> {
                                val name = contactName(contacts, current.address)
                                val blockedNow = phoneKey(current.address) in blockedKeys
                                val tid = current.threadId
                                ProfileScreen(
                                    name = name,
                                    number = current.address,
                                    photoUri = contactPhotos[phoneKey(current.address)],
                                    hasContact = contactLookupUri(context, current.address) != null,
                                    showWhatsApp = isInstalled(context, "com.whatsapp") && hasWhatsAppProfile(context, current.address),
                                    onWhatsApp = { openWhatsApp(context, current.address) },
                                    isBlocked = blockedNow,
                                    threadId = tid,
                                    pinned = tid != null && tid in pinnedIds,
                                    archived = tid != null && tid in archivedIds,
                                    muted = phoneKey(current.address) in mutedKeys,
                                    onBack = {
                                        route = if (tid != null) Route.Thread(tid) else Route.Inbox
                                    },
                                    onCall = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", current.address, null)))
                                    },
                                    onMessage = {
                                        route = if (tid != null) Route.Thread(tid) else Route.Compose(current.address)
                                    },
                                    onViewOrAddContact = {
                                        val uri = contactLookupUri(context, current.address)
                                        if (uri != null) {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                        } else {
                                            context.startActivity(
                                                Intent(ContactsContract.Intents.Insert.ACTION)
                                                    .putExtra(ContactsContract.Intents.Insert.PHONE, current.address)
                                            )
                                        }
                                    },
                                    onToggleBlock = {
                                        settings.setBlocked(current.address, !blockedNow)
                                        blockedKeys = settings.blockedKeys()
                                        Toast.makeText(
                                            context,
                                            if (blockedNow) "رفع مسدودی شد" else "مسدود شد",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onTogglePin = {
                                        if (tid != null) {
                                            settings.setPinned(tid, tid !in pinnedIds)
                                            pinnedIds = settings.pinnedThreads()
                                        }
                                    },
                                    onToggleArchive = {
                                        if (tid != null) {
                                            settings.setArchived(tid, tid !in archivedIds)
                                            archivedIds = settings.archivedThreads()
                                        }
                                    },
                                    onToggleMute = {
                                        settings.setMuted(current.address, phoneKey(current.address) !in mutedKeys)
                                        mutedKeys = settings.mutedKeys()
                                    },
                                    onCopyNumber = {
                                        copyToClipboard(context, current.address)
                                    },
                                    onDeleteConversation = {
                                        if (tid != null) {
                                            trash.add(messages.filter { it.threadId == tid })
                                            trashItems = trash.load()
                                            scope.launch {
                                                withContext(Dispatchers.IO) { repo.deleteThread(tid) }
                                                route = Route.Inbox
                                                refreshTick++
                                            }
                                        }
                                    }
                                )
                            }

                            is Route.Thread, is Route.Compose -> {
                                val threadId = (current as? Route.Thread)?.id
                                val address = when (current) {
                                    is Route.Thread -> messages.firstOrNull { it.threadId == current.id }?.address
                                    is Route.Compose -> current.address
                                    else -> null
                                }
                                val thread = messages.filter {
                                    if (threadId != null) it.threadId == threadId
                                    else address != null && phoneKey(it.address) == phoneKey(address)
                                }
                                val isBlocked = address != null && phoneKey(address) in blockedKeys

                                ThreadScreen(
                                    title = address?.let { contactName(contacts, it) } ?: "گفتگو",
                                    photoUri = address?.let { a -> contactList.firstOrNull { e -> e.numbers.any { phoneKey(it) == phoneKey(a) } }?.photoUri },
                                    messages = thread,
                                    pinnedMessageIds = pinnedMsgIds,
                                    textScale = threadZoom,
                                    onTextScaleChange = { threadZoom = it },
                                    canManage = threadId != null,
                                    isArchived = threadId != null && threadId in archivedIds,
                                    isBlocked = isBlocked,
                                    onBack = { route = Route.Inbox },
                                    onOpenProfile = {
                                        if (address != null) route = Route.Profile(address, threadId)
                                    },
                                    onToggleArchive = {
                                        if (threadId != null) {
                                            settings.setArchived(threadId, threadId !in archivedIds)
                                            archivedIds = settings.archivedThreads()
                                            route = Route.Inbox
                                        }
                                    },
                                    onToggleBlock = {
                                        if (address != null) {
                                            settings.setBlocked(address, !isBlocked)
                                            blockedKeys = settings.blockedKeys()
                                            Toast.makeText(
                                                context,
                                                if (isBlocked) "رفع مسدودی شد" else "مسدود شد",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    scrollToId = pendingScrollId,
                                    highlight = pendingQuery,
                                    initialDraft = pendingDraft,
                                    draftKey = threadId?.toString() ?: address.orEmpty(),
                                    address = address.orEmpty(),
                                    canReply = address?.any { it.isLetter() }?.not() ?: true,
                                    onOpenContacts = { route = Route.Contacts },
                                    onScrolled = { pendingScrollId = null },
                                    onSend = { text, sub ->
                                        if (address != null) {
                                            scope.launch {
                                                val error = withContext(Dispatchers.IO) {
                                                repo.sendSms(address, text, if (sub >= 0) sub else thread.lastOrNull { it.subId >= 0 }?.subId ?: -1)
                                            }
                                            if (error != null) {
                                                Toast.makeText(context, "ارسال نشد: $error", Toast.LENGTH_LONG).show()
                                            }
                                                refreshTick++
                                            }
                                        }
                                    },
                                    onTogglePinMessages = { ids ->
                                        ids.forEach { id ->
                                            if (id in pinnedMsgIds) {
                                                settings.setPinnedMessage(id, false)
                                                Toast.makeText(context, "پین برداشته شد", Toast.LENGTH_SHORT).show()
                                            } else {
                                                // Only one pinned message per conversation: the new one replaces the old.
                                                messages.map { it.id }
                                                    .filter { it in pinnedMsgIds }
                                                    .forEach { settings.setPinnedMessage(it, false) }
                                                settings.setPinnedMessage(id, true)
                                            }
                                        }
                                        pinnedMsgIds = settings.pinnedMessages()
                                    },
                                    onDeleteMessages = { ids ->
                                        trash.add(messages.filter { it.id in ids })
                                        trashItems = trash.load()
                                        scope.launch {
                                            withContext(Dispatchers.IO) { repo.deleteMessages(ids) }
                                            refreshTick++
                                        }
                                    }
                                )
                            }
                        }
                    }

                    val inList = route == Route.Inbox || route == Route.Archived
                    if (inList && selectedConvs.isNotEmpty()) {
                        SelectionBar(
                            modifier = Modifier.align(if (settings.leftHanded()) Alignment.BottomStart else Alignment.BottomCenter),
                            pinned = selectedConvs.isNotEmpty() && selectedConvs.all { it in pinnedIds },
                            onPin = {
                                val allPinned = selectedConvs.all { it in pinnedIds }
                                selectedConvs.forEach { settings.setPinned(it, !allPinned) }
                                pinnedIds = settings.pinnedThreads()
                                selectedConvs = emptySet()
                            },
                            onArchive = {
                                val allArchived = selectedConvs.all { it in archivedIds }
                                selectedConvs.forEach { settings.setArchived(it, !allArchived) }
                                archivedIds = settings.archivedThreads()
                                selectedConvs = emptySet()
                            },
                            onBlock = {
                                conversations
                                    .filter { it.threadId in selectedConvs }
                                    .forEach { settings.setBlocked(it.address, true) }
                                blockedKeys = settings.blockedKeys()
                                Toast.makeText(context, "مسدود شد", Toast.LENGTH_SHORT).show()
                                selectedConvs = emptySet()
                            },
                            onDelete = { confirmDeleteIds = selectedConvs }
                        )
                    } else if (route == Route.Inbox) {
                        NewMessageBubble(
                            onClick = { route = Route.Contacts },
                            modifier = Modifier
                                .align(if (settings.leftHanded()) Alignment.BottomStart else Alignment.BottomEnd)
                                .padding(
                                    start = if (settings.leftHanded()) 20.dp else 0.dp,
                                    end = if (settings.leftHanded()) 0.dp else 20.dp,
                                    bottom = 28.dp
                                )
                        )
                    }
                }
            }
        }
    }

    confirmDeleteIds?.let { ids ->
        AlertDialog(
            onDismissRequest = { confirmDeleteIds = null },
            title = { Text("حذف گفتگوها؟") },
            text = { Text("همه‌ی پیام‌های ${ids.size} گفتگو از گوشی پاک می‌شوند و برگشتی ندارد.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteIds = null
                        selectedConvs = emptySet()
                        trash.add(messages.filter { it.threadId in ids })
                        trashItems = trash.load()
                        scope.launch {
                            withContext(Dispatchers.IO) { ids.forEach { repo.deleteThread(it) } }
                            ids.forEach {
                                settings.setPinned(it, false)
                                settings.setArchived(it, false)
                            }
                            pinnedIds = settings.pinnedThreads()
                            archivedIds = settings.archivedThreads()
                            refreshTick++
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
                ) {
                    Text("حذف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmDeleteIds = null },
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
                ) {
                    Text("انصراف", style = MaterialTheme.typography.titleMedium)
                }
            }
        )
    }
}

@Composable
private fun FloatingNav(selected: Int, onSelect: (Route) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .wrapContentWidth()
            .padding(bottom = 10.dp),
        shape = RoundedCornerShape(40.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillTab(selected == 0, Icons.Filled.Email, "پیام‌ها") { onSelect(Route.Inbox) }
            PillTab(selected == 1, Icons.Filled.Contacts, "مخاطبین") { onSelect(Route.Contacts) }
        }
    }
}

/** A tab. The active one is a gradient capsule with its name, the others are icons only. */
@Composable
private fun PillTab(active: Boolean, icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(28.dp))
            .then(if (active) Modifier.background(brandGradient()) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = if (active) 18.dp else 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (active) {
            Spacer(Modifier.width(8.dp))
            Text(label, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Replaces the floating bar while conversations are selected. */
@Composable
private fun SelectionBar(
    modifier: Modifier = Modifier,
    pinned: Boolean = false,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPin) {
                if (pinned) {
                    UnpinIcon()
                } else {
                    Icon(Icons.Filled.PushPin, contentDescription = "سنجاق کردن")
                }
            }
            IconButton(onClick = onArchive) { Icon(Icons.Filled.Archive, contentDescription = "بایگانی") }
            IconButton(onClick = onBlock) { Icon(Icons.Filled.Block, contentDescription = "مسدود کردن") }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun SetupScreen(onGrant: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Hisms",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = Blue
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "برای خواندن، دریافت و ارسال پیامک، Hisms به چند دسترسی نیاز دارد. دسترسی به مخاطبین هم برای نمایش نام‌ها است.",
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onGrant) {
            Text("دادن دسترسی")
        }
    }
}

@Composable
private fun DefaultAppBanner(onSetDefault: () -> Unit, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "برای دریافت همیشگی پیام‌ها، \u2068Hisms\u2069 را پیامک پیش‌فرض کنید.",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onSetDefault) {
                Text("تنظیم")
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "بستن")
            }
        }
    }
}
