package com.hisms.app.ui

import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisms.app.data.ContactEntry

@Composable
fun ContactsScreen(
    contacts: List<ContactEntry>,
    granted: Boolean,
    onOpen: (ContactEntry, String) -> Unit,
    quickTargets: List<ContactEntry> = emptyList()
) {
    // Alphabetical groups, each with its letter as a heading.
    val groups = contacts
        .sortedBy { it.name.lowercase() }
        .groupBy { it.name.firstOrNull()?.uppercaseChar()?.toString() ?: "#" }

    Column(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
        Text(
            "مخاطبین",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))
        var typed by remember { mutableStateOf("") }
        OutlinedTextField(
            value = typed,
            onValueChange = { typed = it },
            singleLine = true,
            label = { Text("شماره‌ی جدید") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            trailingIcon = {
                IconButton(onClick = {
                    val number = typed.trim()
                    if (number.count { it.isDigit() } >= 5) onOpen(ContactEntry(number, listOf(number), null), number)
                }) {
                    Icon(Icons.Filled.Send, contentDescription = "گفتگو")
                }
            }
        )
        Spacer(Modifier.height(8.dp))
        if (quickTargets.isNotEmpty()) {
            Text(
                "پین‌شده‌ها",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                items(quickTargets) { c ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(64.dp)
                            .clickable { onOpen(c, c.numbers.first()) }
                    ) {
                        ContactAvatar(c.name, c.photoUri, sizeDp = 52)
                        Spacer(Modifier.height(4.dp))
                        Text(c.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        when {
            !granted -> EmptyState("برای دیدن مخاطبین، دسترسی به مخاطبین را بدهید")
            contacts.isEmpty() -> EmptyState("مخاطبی پیدا نشد")
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
                groups.forEach { (letter, list) ->
                    item(key = "header-$letter") {
                        Text(
                            letter,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                        )
                    }
                    items(list, key = { it.name + it.numbers.first() }) { c ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(c, c.numbers.first()) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ContactAvatar(c.name, c.photoUri, sizeDp = 44)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    c.numbers.forEach { number ->
                                        Text(
                                            ltrText(number),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                                .clickable { onOpen(c, number) }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
