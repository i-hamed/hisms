package com.hisms.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    onBack: () -> Unit
) {
    var theme by remember { mutableStateOf(settings.themeMode) }
    var notify by remember { mutableStateOf(settings.notificationsEnabled) }
    var showText by remember { mutableStateOf(settings.showMessageText) }
    var copyButton by remember { mutableStateOf(settings.copyCodeButton) }
    var lockText by remember { mutableStateOf(settings.lockScreenText) }
    var delivery by remember { mutableStateOf(settings.deliveryReports) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 120.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                "تنظیمات",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        SectionTitle("ظاهر")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system" to "خودکار", "light" to "روشن", "dark" to "تیره").forEach { (key, label) ->
                FilterChip(
                    selected = theme == key,
                    onClick = {
                        theme = key
                        settings.themeMode = key
                        onThemeChange(key)
                    },
                    label = { Text(label) }
                )
            }
        }

        SectionTitle("اندازه‌ی متن")
        var size by remember { mutableStateOf(fontScale) }
        Text(
            "${(size * 100).toInt()}٪",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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

        SectionTitle("اعلان‌ها")
        SettingSwitch("اعلان پیام جدید", notify) {
            notify = it
            settings.notificationsEnabled = it
        }
        SettingSwitch("نمایش متن پیام در اعلان", showText) {
            showText = it
            settings.showMessageText = it
        }
        SettingSwitch("دکمه‌ی کپی کد در اعلان کدها", copyButton) {
            copyButton = it
            settings.copyCodeButton = it
        }
        SettingSwitch("نمایش متن پیام روی صفحه‌ی قفل", lockText) {
            lockText = it
            settings.lockScreenText = it
        }

        SectionTitle("ارسال")
        SettingSwitch("گزارش تحویل پیام (✓✓)", delivery) {
            delivery = it
            settings.deliveryReports = it
        }

        SectionTitle("مسدودها")
        if (blocked.isEmpty()) {
            Text(
                "شماره‌ای مسدود نشده است",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            blocked.forEach { number ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(number, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onUnblock(number) }) {
                        Text("رفع مسدودی")
                    }
                }
            }
        }

        SectionTitle("پشتیبان‌گیری")
        OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
            Text("ذخیره‌ی همه‌ی پیام‌ها در یک فایل")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onRestore, modifier = Modifier.fillMaxWidth()) {
            Text("بازیابی پیام‌ها از فایل پشتیبان")
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Spacer(Modifier.height(20.dp))
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
