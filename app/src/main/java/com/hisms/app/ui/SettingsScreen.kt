package com.hisms.app.ui

import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import com.hisms.app.data.RemoteServer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material.icons.filled.DragHandle
import android.net.Uri
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Edit
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisms.app.R
import com.hisms.app.data.AppSettings

private val appearanceColor = Color(0xFFF59E0B)
private val notifyColor = Color(0xFFEF4444)
private val messagesColor = Color(0xFF8B5CF6)
private val privacyColor = Color(0xFF6366F1)
private val backupColor = Color(0xFF10B981)
private val aboutColor = Color(0xFF0D9488)
private val copyColor = Color(0xFF0EA5E9)
private val blockColor = Color(0xFFE11D48)

private val accentNames = mapOf(
    "ocean" to "اقیانوس",
    "violet" to "بنفش",
    "lagoon" to "لاگون",
    "sunset" to "غروب",
    "rose" to "رز"
)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeChange: (String) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    onAccentChange: (String) -> Unit,
    onFontChange: (String) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    blocked: List<String>,
    onUnblock: (String) -> Unit,
    isDefault: Boolean,
    onBack: () -> Unit
) {
    // Which section is open: "main" is the list of sections.
    var page by rememberSaveable { mutableStateOf("main") }
    BackHandler(enabled = page != "main") { page = "main" }

    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 120.dp)
    ) {
        when (page) {
            "main" -> {
                Text(
                    "تنظیمات",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 12.dp)
                )
                DefaultAppHeader(isDefault)
                Spacer(Modifier.height(16.dp))
                SectionLabel("حس اسکرول (آزمایشی)")
                var scrollSpeedUi by remember { mutableStateOf(settings.scrollSpeed()) }
                var scrollFrictionUi by remember { mutableStateOf(settings.scrollFriction()) }
                SettingsCard {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("شتاب کشیدن: ${"%.2f".format(scrollSpeedUi)}")
                        Slider(
                            value = scrollSpeedUi,
                            onValueChange = {
                                scrollSpeedUi = it
                                settings.setScrollSpeed(it)
                            },
                            valueRange = 0.3f..2.5f
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("اصطکاک (بزرگ‌تر = زودتر می‌ایستد): ${"%.2f".format(scrollFrictionUi)}")
                        Slider(
                            value = scrollFrictionUi,
                            onValueChange = {
                                scrollFrictionUi = it
                                settings.setScrollFriction(it)
                            },
                            valueRange = 0.3f..3f
                        )
                    }
                }

                SettingsCard {
                    NavRow(Icons.Filled.Palette, appearanceColor, "ظاهر", "حالت، رنگ، فونت و اندازه‌ی متن") { page = "appearance" }
                    RowDivider()
                    NavRow(Icons.Filled.Notifications, notifyColor, "اعلان‌ها", "اعلان، متن پیام، کپی کد") { page = "notifications" }
                    RowDivider()
                    NavRow(Icons.AutoMirrored.Filled.Send, messagesColor, "پیام‌ها", "گزارش تحویل") { page = "messages" }
                    RowDivider()
                    NavRow(Icons.Filled.Lock, privacyColor, "حریم خصوصی", "مسدودها، صفحه‌ی قفل") { page = "privacy" }
                    RowDivider()
                    NavRow(Icons.Filled.Save, backupColor, "پشتیبان‌گیری", "ذخیره و بازیابی پیام‌ها") { page = "backup" }
                    RowDivider()
                    NavRow(Icons.Filled.Info, aboutColor, "درباره", "نسخه و اطلاعات برنامه") { page = "about" }
                }
            }

            "appearance" -> {
                PageHeader("ظاهر") { page = "main" }

                SectionLabel("حالت نمایش")
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        var theme by remember { mutableStateOf(settings.themeMode) }
                        ThemeTile("روشن", "light", theme == "light") {
                            theme = "light"
                            settings.themeMode = "light"
                            onThemeChange("light")
                        }
                        ThemeTile("تیره", "dark", theme == "dark") {
                            theme = "dark"
                            settings.themeMode = "dark"
                            onThemeChange("dark")
                        }
                        ThemeTile("AMOLED", "amoled", theme == "amoled") {
                            theme = "amoled"
                            settings.themeMode = "amoled"
                            onThemeChange("amoled")
                        }
                        ThemeTile("خودکار", "system", theme == "system") {
                            theme = "system"
                            settings.themeMode = "system"
                            onThemeChange("system")
                        }
                    }
                }

                SectionLabel("رنگ تأکید")
                SettingsCard {
                    var accent by remember { mutableStateOf(settings.accentKey) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        accentOptions.forEach { (key, pair) ->
                            AccentDot(accentNames[key] ?: key, pair.first, pair.second, accent == key) {
                                accent = key
                                settings.accentKey = key
                                onAccentChange(key)
                            }
                        }
                    }
                }

                SectionLabel("فونت")
                SettingsCard {
                    var font by remember { mutableStateOf(settings.fontKey) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf(
                            "default" to "پیش‌فرض",
                            "condensed" to "فشرده",
                            "medium" to "متوسط",
                            "vazirmatn" to "وزیرمتن"
                        ).forEach { (key, label) ->
                            FontTile(label, key, systemFontFamily(key), font == key) {
                                font = key
                                settings.fontKey = key
                                onFontChange(key)
                            }
                        }
                    }
                }

                SectionLabel("دسته‌بندی‌ها")
                SettingsCard {
                    SwitchRow(Icons.Filled.FilterList, Color(0xFF3B82F6), "نوار دسته‌بندی بالای پیام‌ها", settings.showCategoryChips) {
                        settings.showCategoryChips = it
                    }
                    SwitchRow(Icons.Filled.Notifications, Color(0xFFEF5350), "تعداد خوانده‌نشده روی گفتگوها", settings.showUnreadBadge) {
                        settings.setShowUnreadBadge(it)
                    }
                }

                SectionLabel("دسته‌ها: ترتیب و نمایش")
                var chipOrderState by remember {
                    mutableStateOf((settings.chipOrder() + InboxFilter.entries.map { it.name }).distinct())
                }
                var chipEnabled by remember {
                    mutableStateOf(InboxFilter.entries.associate { it.name to settings.chipEnabled(it.name) })
                }
                val rowPx = with(LocalDensity.current) { 60.dp.toPx() }
                var dragName by remember { mutableStateOf<String?>(null) }
                var dragY by remember { mutableStateOf(0f) }
                SettingsCard {
                    chipOrderState
                        .filter { it != InboxFilter.ALL.name && it != InboxFilter.ARCHIVED.name }
                        .forEach { name ->
                            val label = InboxFilter.valueOf(name).label
                            val enabled = chipEnabled[name] ?: true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { translationY = if (dragName == name) dragY else 0f }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.DragHandle,
                                    contentDescription = "جابه‌جایی",
                                    modifier = Modifier.pointerInput(name) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                dragName = name
                                                dragY = 0f
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragY += amount.y
                                                val current = chipOrderState.indexOf(name)
                                                if (dragY > rowPx && current < chipOrderState.lastIndex) {
                                                    val list = chipOrderState.toMutableList()
                                                    java.util.Collections.swap(list, current, current + 1)
                                                    chipOrderState = list
                                                    settings.setChipOrder(list)
                                                    dragY -= rowPx
                                                } else if (dragY < -rowPx && current > 0) {
                                                    val list = chipOrderState.toMutableList()
                                                    java.util.Collections.swap(list, current, current - 1)
                                                    chipOrderState = list
                                                    settings.setChipOrder(list)
                                                    dragY += rowPx
                                                }
                                            },
                                            onDragEnd = {
                                                dragName = null
                                                dragY = 0f
                                            },
                                            onDragCancel = {
                                                dragName = null
                                                dragY = 0f
                                            }
                                        )
                                    }
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    if (enabled) "فعال" else "غیرفعال",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (enabled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .border(
                                            1.dp,
                                            if (enabled) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            val newValue = !enabled
                                            chipEnabled = chipEnabled + (name to newValue)
                                            settings.setChipEnabled(name, newValue)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                }

                SectionLabel("رنگ سیم‌ها")
                val simPalette = listOf(0xFF3B82F6, 0xFFF97316, 0xFF22C55E, 0xFFA855F7, 0xFFEC4899, 0xFF14B8A6)
                var simColors by remember { mutableStateOf(listOf(settings.simColor(0), settings.simColor(1))) }
                SettingsCard {
                    listOf(0, 1).forEach { idx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("سیم ${idx + 1}", modifier = Modifier.weight(1f))
                            simPalette.forEach { c ->
                                val value = c.toInt()
                                Box(
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(value))
                                        .border(
                                            if (simColors[idx] == value) 3.dp else 0.dp,
                                            MaterialTheme.colorScheme.onSurface,
                                            CircleShape
                                        )
                                        .clickable {
                                            settings.setSimColor(idx, value)
                                            simColors = listOf(
                                                if (idx == 0) value else simColors[0],
                                                if (idx == 1) value else simColors[1]
                                            )
                                        }
                                )
                            }
                        }
                    }
                }

                val remoteContext = LocalContext.current
                SectionLabel("کنترل از کامپیوتر (شبکه‌ی Wi‑Fi)")
                SettingsCard {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("فعال باشد", modifier = Modifier.weight(1f))
                            Switch(
                                checked = RemoteServer.running,
                                onCheckedChange = { on ->
                                    runCatching { if (on) RemoteServer.start(remoteContext) else RemoteServer.stop() }
                                }
                            )
                        }
                        if (RemoteServer.running) {
                            Spacer(Modifier.height(10.dp))
                            Text("نشانی: http://${RemoteServer.localIp() ?: "نامشخص"}:${RemoteServer.PORT}")
                            Text("کد جفت‌سازی: ${RemoteServer.pairingCode}")
                            val connected = RemoteServer.connectedIp
                            if (connected != null) {
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("متصل: $connected", modifier = Modifier.weight(1f))
                                    TextButton(onClick = { RemoteServer.disconnect() }) { Text("قطع اتصال") }
                                }
                            }
                        }
                    }
                }

                SectionLabel("نام سیم‌ها")
                var simNames by remember { mutableStateOf(listOf(settings.simName(0), settings.simName(1))) }
                SettingsCard {
                    listOf(0, 1).forEach { idx ->
                        OutlinedTextField(
                            value = simNames[idx],
                            onValueChange = { v ->
                                simNames = simNames.toMutableList().also { it[idx] = v }
                                settings.setSimName(idx, v)
                            },
                            label = { Text("نام سیم ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }

                SectionLabel("جملات آماده")
                var phrasesList by remember { mutableStateOf(settings.phrases()) }
                var newPhrase by remember { mutableStateOf("") }
                SettingsCard {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        phrasesList.forEachIndexed { index, phrase ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(start = 14.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(phrase, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                IconButton(onClick = {
                                    phrasesList = phrasesList.toMutableList().also { it.removeAt(index) }
                                    settings.setPhrases(phrasesList)
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "حذف")
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newPhrase,
                                onValueChange = { newPhrase = it },
                                singleLine = true,
                                label = { Text("جمله‌ی جدید") },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                val text = newPhrase.trim()
                                if (text.isNotEmpty()) {
                                    phrasesList = phrasesList + text
                                    settings.setPhrases(phrasesList)
                                    newPhrase = ""
                                }
                            }) {
                                Icon(Icons.Filled.Add, contentDescription = "افزودن")
                            }
                        }
                    }
                }

                SectionLabel("دست‌ها")
                var leftHand by remember { mutableStateOf(settings.leftHanded()) }
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("حالت چپ‌دست", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "دکمه‌ی پیام جدید و نوار انتخاب به سمت چپ می‌روند",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = leftHand,
                            onCheckedChange = {
                                leftHand = it
                                settings.setLeftHanded(it)
                            }
                        )
                    }
                }

                SectionLabel("کشیدن روی گفتگو")
                var swipeOn by remember { mutableStateOf(settings.swipeEnabled()) }
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("بایگانی و حذف با کشیدن", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "گفتگو را بکش تا بایگانی یا حذف شود",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = swipeOn,
                            onCheckedChange = {
                                swipeOn = it
                                settings.setSwipeEnabled(it)
                            }
                        )
                    }
                }

                SectionLabel("کاغذدیواری گفتگو")
                var wallpaper by remember { mutableStateOf(settings.wallpaper()) }
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf(
                            0 to Color(0xFF1C1F26),
                            1 to Color(0xFF6D28D9),
                            2 to Color(0xFF064E3B),
                            3 to Color(0xFF1E293B),
                            4 to Color(0xFF57534E)
                        ).forEach { (key, color) ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        if (wallpaper == key) 3.dp else 1.dp,
                                        MaterialTheme.colorScheme.primary,
                                        CircleShape
                                    )
                                    .clickable {
                                        wallpaper = key
                                        settings.setWallpaper(key)
                                    }
                            )
                        }
                    }
                }

                SectionLabel("اندازه‌ی متن: ${(fontScale * 100).toInt()}٪")
                SettingsCard {
                    var size by remember { mutableStateOf(fontScale) }
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Slider(
                            value = size,
                            onValueChange = {
                                size = it
                                onFontScaleChange(it)
                            },
                            onValueChangeFinished = { settings.fontScale = size },
                            valueRange = 0.8f..1.5f,
                            steps = 6
                        )
                    }
                }
            }

            "notifications" -> {
                PageHeader("اعلان‌ها") { page = "main" }
                SettingsCard {
                    SwitchRow(Icons.Filled.Notifications, notifyColor, "اعلان پیام جدید", settings.notificationsEnabled) {
                        settings.notificationsEnabled = it
                    }
                    RowDivider()
                    SwitchRow(Icons.Filled.Done, messagesColor, "نمایش متن پیام در اعلان", settings.showMessageText) {
                        settings.showMessageText = it
                    }
                    RowDivider()
                    SwitchRow(Icons.Filled.ContentCopy, copyColor, "دکمه‌ی کپی کد در اعلان کدها", settings.copyCodeButton) {
                        settings.copyCodeButton = it
                    }
                }
            }

            "messages" -> {
                PageHeader("پیام‌ها") { page = "main" }
                SettingsCard {
                    SwitchRow(Icons.Filled.Done, messagesColor, "گزارش تحویل پیام", settings.deliveryReports) {
                        settings.deliveryReports = it
                    }
                }
            }

            "privacy" -> {
                PageHeader("حریم خصوصی") { page = "main" }
                SectionLabel("صفحه‌ی قفل")
                SettingsCard {
                    SwitchRow(Icons.Filled.Lock, privacyColor, "نمایش متن پیام روی صفحه‌ی قفل", settings.lockScreenText) {
                        settings.lockScreenText = it
                    }
                }
                SectionLabel("مسدودها")
                SettingsCard {
                    if (blocked.isEmpty()) {
                        Text(
                            "شماره‌ای مسدود نشده است",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        blocked.forEachIndexed { index, number ->
                            if (index > 0) RowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconCircle(Icons.Filled.Block, blockColor)
                                Spacer(Modifier.width(12.dp))
                                Text(number, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onUnblock(number) }) { Text("رفع") }
                            }
                        }
                    }
                }
            }

            "backup" -> {
                PageHeader("پشتیبان‌گیری") { page = "main" }
                SettingsCard {
                    NavRow(Icons.Filled.Save, backupColor, "ذخیره‌ی همه‌ی پیام‌ها", "در یک فایل JSON", onBackup)
                    RowDivider()
                    NavRow(Icons.Filled.Restore, backupColor, "بازیابی از فایل", "پیام‌های تکراری اضافه نمی‌شوند", onRestore)
                }
            }

            "about" -> {
                PageHeader("درباره") { page = "main" }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.mipmap.ic_launcher),
                        contentDescription = null,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(24.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Hisms", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "نسخه ${appVersionName()}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "بدون ارتباط با اینترنت، بدون تبلیغ و بدون حساب کاربری. پیام‌های شما روی همین گوشی می‌مانند، و کنترل از کامپیوتر فقط در شبکه‌ی Wi‑Fi خانه کار می‌کند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(Modifier.height(24.dp))
                    val context = LocalContext.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/i-hamed/hisms/issues"))
                                )
                            }
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("گزارش مشکل و پیشنهاد", modifier = Modifier.weight(1f))
                        Icon(Icons.Filled.Info, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun PageHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun DefaultAppHeader(isDefault: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(brandGradient())
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher),
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
        )
        Spacer(Modifier.width(16.dp))
        Column {
            Text("Hisms", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (isDefault) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isDefault) "پیامک پیش‌فرض گوشی است" else "هنوز پیامک پیش‌فرض نیست",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 8.dp, top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column {
            content()
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 68.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    )
}

/** A round icon on a soft tint of its own colour, like the Allo list. */
@Composable
private fun IconCircle(icon: ImageVector, color: Color) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun NavRow(
    icon: ImageVector,
    color: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(icon, color)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    color: Color,
    label: String,
    initial: Boolean,
    onChange: (Boolean) -> Unit
) {
    var checked by remember { mutableStateOf(initial) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(icon, color)
        Spacer(Modifier.width(14.dp))
        Text(label, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = {
                checked = it
                onChange(it)
            }
        )
    }
}

/** A selectable colour circle for the accent colour. */
@Composable
private fun AccentDot(
    label: String,
    main: Color,
    light: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(main, light)))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) main else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A font choice showing a sample in that font. */
@Composable
private fun FontTile(
    label: String,
    key: String,
    family: FontFamily,
    selected: Boolean,
    onClick: () -> Unit
) {
    val outline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(60.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else outline,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Aa",
                fontFamily = family,
                style = MaterialTheme.typography.headlineMedium
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** A mini preview of the theme, selectable. */
@Composable
private fun ThemeTile(label: String, key: String, selected: Boolean, onClick: () -> Unit) {
    val outline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(74.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else outline,
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(onClick = onClick)
        ) {
            when (key) {
                "system" -> Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color.White))
                    Box(modifier = Modifier.weight(1f).fillMaxHeight().background(Color(0xFF1C1F26)))
                }
                "dark" -> Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1C1F26)))
                "amoled" -> Box(modifier = Modifier.fillMaxSize().background(Color.Black))
                else -> Box(modifier = Modifier.fillMaxSize().background(Color.White))
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF9AA3B5))
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF9AA3B5))
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** The app version name from the package, e.g. "0.1.17". */
@Composable
private fun appVersionName(): String {
    val context = LocalContext.current
    return try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    } catch (e: Exception) {
        ""
    }
}
