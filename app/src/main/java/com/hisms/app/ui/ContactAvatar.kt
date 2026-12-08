package com.hisms.app.ui

import android.provider.ContactsContract
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hisms.app.data.MessageCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows the contact photo when there is one, otherwise the coloured initial. */
@Composable
fun ContactAvatar(name: String, photoUri: String?, sizeDp: Int = 44) {
    val context = LocalContext.current
    val photo by produceState<ImageBitmap?>(initialValue = null, photoUri) {
        value = if (photoUri == null) null else withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(photoUri)
                val highRes = try {
                    ContactsContract.Contacts.openContactPhotoInputStream(context.contentResolver, uri, true)
                } catch (e: Exception) {
                    null
                }
                (highRes ?: context.contentResolver.openInputStream(uri))
                    ?.use { BitmapFactory.decodeStream(it) }
                    ?.asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    val bitmap = photo
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
        )
    } else {
        Avatar(name, categoryColor(MessageCategory.PERSONAL), sizeDp = sizeDp)
    }
}

/** The blue box with a big code and a copy icon, as in the codes tab. */
@Composable
fun CodeChip(code: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(brandGradient())
            .clickable(onClick = onCopy)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            code,
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp
        )
        Spacer(Modifier.width(10.dp))
        Icon(Icons.Filled.ContentCopy, contentDescription = "کپی کد", tint = Color.White)
    }
}
