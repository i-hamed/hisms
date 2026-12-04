package com.hisms.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.hisms.app.data.MessageCategory

val Blue = Color(0xFF1E6BFF)
val CyanSoft = Color(0xFF5CC8FF)
val Pink = Color(0xFFE95C8C)
val Mint = Color(0xFF2DBF8F)
val Purple = Color(0xFF8B5CF6)

val BrandGradient = Brush.linearGradient(listOf(Blue, CyanSoft))

fun categoryColor(category: MessageCategory): Color = when (category) {
    MessageCategory.PERSONAL -> Mint
    MessageCategory.BANK -> Blue
    MessageCategory.OFFERS -> Pink
    MessageCategory.OTP -> Purple
    MessageCategory.OTHER -> Color(0xFF8A94A6)
}

@Composable
fun HismsTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) {
        darkColorScheme(
            primary = CyanSoft,
            onPrimary = Color(0xFF002B6B),
            background = Color(0xFF0E1420),
            surface = Color(0xFF151C2B),
            surfaceVariant = Color(0xFF1F2A3D),
            onSurface = Color(0xFFEAF0FA),
            onSurfaceVariant = Color(0xFFA6B1C5)
        )
    } else {
        lightColorScheme(
            primary = Blue,
            onPrimary = Color.White,
            background = Color(0xFFF6F9FF),
            surface = Color.White,
            surfaceVariant = Color(0xFFE9F0FB),
            onSurface = Color(0xFF101828),
            onSurfaceVariant = Color(0xFF5B6678)
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
