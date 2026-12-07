package com.hisms.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.hisms.app.R
import com.hisms.app.data.AppSettings

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onThemeChange: (String) -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    blocked: List<String>,
    onUnblock: (String) -> Unit,
    isDefault: Boolean,
    onBack: () -> Unit
) {
    var theme by remember { mutableStateOf(settings.themeMode) }
    var notify by remember { mutableStateOf(settings.notificationsEnabled) }
    var showText by remember { mutableStateOf(settings.showMessageText) }
    var copyButton by remember { mutableStateOf(settings.copyCodeButton) }
    var lockText by remember { mutableStateOf(settings.lockScreenText) }
    var delivery by remember { mutableStateOf(settings.deliveryReports) }
    var size by remember { mutableStateOf(fontScale) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 120.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                "تنظیمات",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(8.dp))
        DefaultAppHeader(isDefault)

        SectionLabel("ظاهر")
        SettingsCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("حالت نمایش", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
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
                    ThemeTile("خودکار", "system", theme == "system") {
                        theme = "system"
                        settings.themeMode = "system"
                        onThemeChange("system")
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "اندازه‌ی متن: ${(size * 100).toInt()}٪",
                    style = MaterialTheme.typography.titleSmall
                )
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

        SectionLabel("اعلان‌ها")
        SettingsCard {
            SwitchRow(Icons.Filled.Notifications, "اعلان پیام جدید", notify) {
                notify = it
                settings.notificationsEnabled = it
            }
            RowDivider()
            SwitchRow(Icons.Filled.Done, "نمایش متن پیام در اعلان", showText) {
                showText = it
                settings.showMessageText = it
            }
            RowDivider()
            SwitchRow(Icons.Filled.ContentCopy, "دکمه‌ی کپی کد در اعلان کدها", copyButton) {
                copyButton = it
                settings.copyCodeButton = it
            }
            RowDivider()
            SwitchRow(Icons.Filled.Lock, "نمایش متن روی صفحه‌ی قفل", lockText) {
                lockText = it
                settings.lockScreenText = it
            }
        }

        SectionLabel("ارسال")
        SettingsCard {
            SwitchRow(Icons.Filled.Done, "گزارش تحویل پیام (✓✓)", delivery) {
                delivery = it
                settings.deliveryReports = it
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
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconCircle(Icons.Filled.Block)
                        Spacer(Modifier.width(12.dp))
                        Text(number, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onUnblock(number) }) {
                            Text("رفع")
                        }
                    }
                }
            }
        }

        SectionLabel("پشتیبان‌گیری")
        SettingsCard {
            ActionRow(Icons.Filled.Save, "ذخیره‌ی همه‌ی پیام‌ها", "در یک فایل JSON", onBackup)
            RowDivider()
            ActionRow(Icons.Filled.Restore, "بازیابی از فایل", "پیام‌های تکراری اضافه نمی‌شوند", onRestore)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "Hisms نسخه‌ی ۰.۱",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 8.dp, top = 22.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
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
        modifier = Modifier.padding(start = 64.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    )
}

@Composable
private fun IconCircle(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SwitchRow(icon: ImageVector, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(icon)
        Spacer(Modifier.width(12.dp))
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconCircle(icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title)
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

/** A mini preview of the theme, selectable. */
@Composable
private fun ThemeTile(label: String, key: String, selected: Boolean, onClick: () -> Unit) {
    val outline = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(92.dp)
                .height(64.dp)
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

@Composable
private fun DefaultAppHeader(isDefault: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(BrandGradient)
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
