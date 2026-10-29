package ir.behpay.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = SurfaceLight,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = CoralSecondary,
    onSecondary = SurfaceLight,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = OnCoralContainer,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color(0xFF00373A),
    primaryContainer = Color(0xFF004F54),
    onPrimaryContainer = Color(0xFF9CF1F7),
    secondary = CoralSecondaryLight,
    onSecondary = Color(0xFF561F0F),
    secondaryContainer = Color(0xFF722B16),
    onSecondaryContainer = Color(0xFFFFDBCF),
    background = Color(0xFF111827),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF1F2937),
    onSurface = Color(0xFFF9FAFB),
    surfaceVariant = Color(0xFF374151),
    onSurfaceVariant = Color(0xFFD1D5DB),
    outline = Color(0xFF9CA3AF),
    outlineVariant = Color(0xFF4B5563)
)

/**
 * Standard colors for OutlinedTextField across Behpay screens and dialogs.
 * Ensures crisp border visibility, proper contrast, and clear editable affordance.
 */
@Composable
fun behpayTextFieldColors(
    containerColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Transparent,
    focusedContainerColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Transparent,
    unfocusedBorderColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.outline,
    focusedBorderColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedLabelColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
): androidx.compose.material3.TextFieldColors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedBorderColor = focusedBorderColor,
    unfocusedBorderColor = unfocusedBorderColor,
    focusedContainerColor = focusedContainerColor,
    unfocusedContainerColor = containerColor,
    focusedLabelColor = focusedLabelColor,
    unfocusedLabelColor = unfocusedLabelColor,
    cursorColor = MaterialTheme.colorScheme.primary
)

/**
 * Main application theme with dynamic dark mode and RTL / LTR layout direction support.
 */
@Composable
fun BehpayTheme(
    isRtl: Boolean = true,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemInDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val layoutDirection = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    ConfigureSystemBars(darkTheme = isDark)

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = behpayTypography(),
            content = content
        )
    }
}
