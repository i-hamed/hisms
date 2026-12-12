package com.hisms.app.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import android.graphics.Typeface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import com.hisms.app.data.MessageCategory

val Blue = Color(0xFF1E6BFF)
val CyanSoft = Color(0xFF5CC8FF)
val Pink = Color(0xFFE95C8C)
val Mint = Color(0xFF2DBF8F)
val Purple = Color(0xFF8B5CF6)

/** Accent colours the user can choose: key -> (main colour, light colour). */
val accentOptions: List<Pair<String, Pair<Color, Color>>> = listOf(
    "ocean" to (Color(0xFF1E6BFF) to Color(0xFF5CC8FF)),
    "violet" to (Color(0xFF6D4AFF) to Color(0xFFA78BFA)),
    "lagoon" to (Color(0xFF0E9F8E) to Color(0xFF2DD4BF)),
    "sunset" to (Color(0xFFF97316) to Color(0xFFFBBF24)),
    "rose" to (Color(0xFFE11D74) to Color(0xFFF472B6))
)

fun accentPair(key: String): Pair<Color, Color> =
    accentOptions.firstOrNull { it.first == key }?.second ?: accentOptions[0].second

private val LocalAccent = staticCompositionLocalOf { accentPair("ocean") }

/** The gradient used on bubbles, selected tabs and buttons. It follows the chosen accent colour. */
@Composable
fun brandGradient(): Brush {
    val pair = LocalAccent.current
    return Brush.linearGradient(listOf(pair.first, pair.second))
}

fun categoryColor(category: MessageCategory): Color = when (category) {
    MessageCategory.PERSONAL -> Mint
    MessageCategory.BANK -> Blue
    MessageCategory.OFFERS -> Pink
    MessageCategory.OTP -> Purple
    MessageCategory.OTHER -> Color(0xFF8A94A6)
}

/**
 * Font choices. These are the phone's own font families, so Persian letters keep their shapes.
 * "default" is the phone's standard font.
 */
fun systemFontFamily(key: String): FontFamily = when (key) {
    "condensed" -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
    "light" -> FontFamily(Typeface.create("sans-serif-light", Typeface.NORMAL))
    "medium" -> FontFamily(Typeface.create("sans-serif-medium", Typeface.NORMAL))
    "vazirmatn" -> FontFamily(
        Font(com.hisms.app.R.font.vazirmatn_regular, FontWeight.Normal),
        Font(com.hisms.app.R.font.vazirmatn_bold, FontWeight.Bold)
    )
    else -> FontFamily.Default
}

private fun typographyFor(fontKey: String): Typography {
    val family = systemFontFamily(fontKey)
    if (family == FontFamily.Default) return Typography()
    val b = Typography()
    return Typography(
        displayLarge = b.displayLarge.copy(fontFamily = family),
        displayMedium = b.displayMedium.copy(fontFamily = family),
        displaySmall = b.displaySmall.copy(fontFamily = family),
        headlineLarge = b.headlineLarge.copy(fontFamily = family),
        headlineMedium = b.headlineMedium.copy(fontFamily = family),
        headlineSmall = b.headlineSmall.copy(fontFamily = family),
        titleLarge = b.titleLarge.copy(fontFamily = family),
        titleMedium = b.titleMedium.copy(fontFamily = family),
        titleSmall = b.titleSmall.copy(fontFamily = family),
        bodyLarge = b.bodyLarge.copy(fontFamily = family),
        bodyMedium = b.bodyMedium.copy(fontFamily = family),
        bodySmall = b.bodySmall.copy(fontFamily = family),
        labelLarge = b.labelLarge.copy(fontFamily = family),
        labelMedium = b.labelMedium.copy(fontFamily = family),
        labelSmall = b.labelSmall.copy(fontFamily = family)
    )
}

/**
 * mode: "system", "light" or "dark".
 * fontScale: the user's manual text size. accentKey and fontKey: the chosen accent and font.
 */
@Composable
fun HismsTheme(
    mode: String,
    fontScale: Float = 1f,
    accentKey: String = "ocean",
    fontKey: String = "default",
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        "dark", "amoled" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val amoled = mode == "amoled"
    val pair = accentPair(accentKey)
    val scheme = if (dark) {
        darkColorScheme(
            primary = pair.second,
            onPrimary = Color(0xFF002B6B),
            background = if (amoled) Color.Black else Color(0xFF0E1420),
            surface = if (amoled) Color(0xFF0B0B0B) else Color(0xFF1B2538),
            surfaceVariant = if (amoled) Color(0xFF1A1A1A) else Color(0xFF2A3650),
            onSurface = Color(0xFFEAF0FA),
            onSurfaceVariant = Color(0xFFA6B1C5),
            onBackground = Color(0xFFEAF0FA)
        )
    } else {
        lightColorScheme(
            primary = pair.first,
            onPrimary = Color.White,
            background = Color(0xFFF6F9FF),
            surface = Color.White,
            surfaceVariant = Color(0xFFE9F0FB),
            onSurface = Color(0xFF101828),
            onSurfaceVariant = Color(0xFF5B6678),
            onBackground = Color(0xFF101828)
        )
    }

    val base = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(base.density, base.fontScale * fontScale),
        LocalAccent provides pair
    ) {
        MaterialTheme(colorScheme = scheme, typography = typographyFor(fontKey)) {
            // The whole app reads right-to-left. English text keeps its own direction (see directionOf).
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
            // Sets the default text colour for everything, so text is never black on a dark background.
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = scheme.background,
                contentColor = scheme.onBackground
            ) {
                content()
            }
            }
        }
    }
}
