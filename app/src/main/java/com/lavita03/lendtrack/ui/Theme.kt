package com.lavita03.lendtrack.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Warna untuk tiap status
val StatusActive = Color(0xFF1E6FD9)   // biru  - Dipinjam
val StatusOverdue = Color(0xFFC62828)  // merah - Terlambat
val StatusReturned = Color(0xFF2E7D32) // hijau - Dikembalikan

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E5E4E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCDE8DD),
    secondary = Color(0xFF4F6359),
    background = Color(0xFFF8FAF8),
    surface = Color(0xFFF8FAF8)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9BD3BE),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF2E5E4E),
    secondary = Color(0xFFB5CCC1)
)

@Composable
fun LendTrackTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
