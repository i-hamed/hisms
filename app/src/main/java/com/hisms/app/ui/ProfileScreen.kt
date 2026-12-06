package com.hisms.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hisms.app.data.MessageCategory

@Composable
fun ProfileScreen(
    name: String,
    number: String,
    hasContact: Boolean,
    showWhatsApp: Boolean,
    onWhatsApp: () -> Unit,
    isBlocked: Boolean,
    onBack: () -> Unit,
    onCall: () -> Unit,
    onViewOrAddContact: () -> Unit,
    onToggleBlock: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
        }

        Spacer(Modifier.height(24.dp))
        Avatar(name, categoryColor(MessageCategory.PERSONAL), sizeDp = 96)
        Spacer(Modifier.height(16.dp))
        Text(
            name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            number,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(28.dp))
        FilledTonalButton(onClick = onCall, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Call, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("تماس")
        }
        if (showWhatsApp) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onWhatsApp, modifier = Modifier.fillMaxWidth()) {
                Text("واتس‌اپ")
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onViewOrAddContact, modifier = Modifier.fillMaxWidth()) {
            Icon(
                if (hasContact) Icons.Filled.Person else Icons.Filled.PersonAdd,
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text(if (hasContact) "مشاهده‌ی مخاطب" else "افزودن به مخاطبین")
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onToggleBlock, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Block, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isBlocked) "رفع مسدودی" else "مسدود کردن")
        }
    }
}
