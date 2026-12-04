package com.hisms.app

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.hisms.app.data.SmsMessage
import com.hisms.app.data.SmsRepository
import com.hisms.app.sms.DefaultSmsHelper
import com.hisms.app.sms.Notifications
import com.hisms.app.ui.AppBackground
import com.hisms.app.ui.Blue
import com.hisms.app.ui.HismsTheme
import com.hisms.app.ui.InboxScreen
import com.hisms.app.ui.ThreadScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifications.ensureChannel(this)
        setContent {
            HismsTheme {
                AppRoot()
            }
        }
    }
}

private fun requiredPermissions(): Array<String> {
    val list = mutableListOf(
        Manifest.permission.READ_SMS,
        Manifest.permission.SEND_SMS,
        Manifest.permission.RECEIVE_SMS
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        list.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    return list.toTypedArray()
}

private fun hasAllPermissions(context: Context): Boolean =
    requiredPermissions().all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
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
    val scope = rememberCoroutineScope()
    val repo = remember { SmsRepository(context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var permissionsGranted by remember { mutableStateOf(hasAllPermissions(context)) }
    var isDefaultApp by remember { mutableStateOf(DefaultSmsHelper.isDefault(context)) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var messages by remember { mutableStateOf<List<SmsMessage>>(emptyList()) }
    var openThreadId by rememberSaveable { mutableStateOf<Long?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionsGranted = hasAllPermissions(context)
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
        permissionsGranted = hasAllPermissions(context)
        refreshTick++
    }

    val defaultAppLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultApp = DefaultSmsHelper.isDefault(context)
    }

    LaunchedEffect(permissionsGranted, refreshTick) {
        if (permissionsGranted) {
            messages = withContext(Dispatchers.IO) { repo.readAllMessages() }
        }
    }

    val conversations = remember(messages) { repo.buildConversations(messages) }

    BackHandler(enabled = openThreadId != null) {
        openThreadId = null
    }

    AppBackground {
        if (!permissionsGranted) {
            SetupScreen(onGrant = { permissionLauncher.launch(requiredPermissions()) })
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!isDefaultApp) {
                    DefaultAppBanner(onSetDefault = {
                        defaultAppLauncher.launch(DefaultSmsHelper.requestIntent(context))
                    })
                }

                AnimatedContent(
                    targetState = openThreadId,
                    modifier = Modifier.weight(1f),
                    label = "screen"
                ) { threadId ->
                    if (threadId == null) {
                        InboxScreen(
                            messages = messages,
                            conversations = conversations,
                            onOpenThread = { id ->
                                openThreadId = id
                                scope.launch {
                                    withContext(Dispatchers.IO) { repo.markThreadRead(id) }
                                    refreshTick++
                                }
                            },
                            onCopyCode = { code -> copyToClipboard(context, code) },
                            onShareCode = { code -> shareText(context, code) }
                        )
                    } else {
                        val thread = messages.filter { it.threadId == threadId }
                        val address = thread.firstOrNull()?.address
                        ThreadScreen(
                            title = address ?: "گفتگو",
                            messages = thread,
                            onBack = { openThreadId = null },
                            onSend = { text ->
                                if (address != null) {
                                    scope.launch {
                                        withContext(Dispatchers.IO) { repo.sendSms(address, text) }
                                        refreshTick++
                                    }
                                }
                            }
                        )
                    }
                }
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
            "برای خواندن، دریافت و ارسال پیامک، Hisms به چند دسترسی نیاز دارد.",
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onGrant) {
            Text("دادن دسترسی")
        }
    }
}

@Composable
private fun DefaultAppBanner(onSetDefault: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Blue.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "برای دریافت همیشگی پیام‌ها، Hisms را پیامک پیش‌فرض کنید.",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onSetDefault) {
                Text("تنظیم")
            }
        }
    }
}
