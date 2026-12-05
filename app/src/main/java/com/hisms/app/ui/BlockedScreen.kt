package com.hisms.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisms.app.data.MessageCategory

@Composable
fun BlockedScreen(blocked: List<String>, onUnblock: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            "مسدودها",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        if (blocked.isEmpty()) {
            EmptyState("شماره‌ای مسدود نشده است")
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                items(blocked, key = { it }) { number ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(number, categoryColor(MessageCategory.OTHER), sizeDp = 40)
                        Spacer(Modifier.height(0.dp))
                        Text(
                            number,
                            modifier = Modifier.weight(1f).padding(start = 12.dp)
                        )
                        TextButton(onClick = { onUnblock(number) }) {
                            Text("رفع مسدودی")
                        }
                    }
                }
            }
        }
    }
}
