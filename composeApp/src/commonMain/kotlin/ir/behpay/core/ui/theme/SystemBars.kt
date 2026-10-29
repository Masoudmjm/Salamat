package ir.behpay.core.ui.theme

import androidx.compose.runtime.Composable

/**
 * Platform-aware helper to configure system status bar and navigation bar contrast.
 * Ensures notifications, clock, and battery icons are always crisp and visible.
 */
@Composable
expect fun ConfigureSystemBars(darkTheme: Boolean)
