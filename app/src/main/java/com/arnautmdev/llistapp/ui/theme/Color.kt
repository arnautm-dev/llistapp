package com.arnautmdev.llistapp.ui.theme

import androidx.compose.ui.graphics.Color

// Light Cream Theme Palette
val CreamBackground = Color(0xFFF7F4EE)
val CreamSurface = Color(0xFFFFFFFF)
val CreamSurfaceVariant = Color(0xFFEFECE6)
val TerracottaPrimary = Color(0xFF7F3B1A)
val TealSecondary = Color(0xFF2D6A4F)
val DarkText = Color(0xFF2C2622)
val DarkMutedText = Color(0xFF645D56)
val BorderOutline = Color(0xFFD8D2C7)

// Dark Theme Palette
val DarkBackground = Color(0xFF181614)
val DarkSurface = Color(0xFF24211E)
val DarkSurfaceVariant = Color(0xFF2E2A27)
val TerracottaPrimaryDark = Color(0xFFE89D78)
val TealSecondaryDark = Color(0xFF74C69D)
val LightText = Color(0xFFEFECE6)
val LightMutedText = Color(0xFFB3AC9F)
val BorderOutlineDark = Color(0xFF45403B)

// Selectable List Identifier Colors (PDF Matching)
val ListColorTeal = Color(0xFF2E8B70)
val ListColorOrange = Color(0xFFE07A5F)
val ListColorBlue = Color(0xFF4A90E2)
val ListColorPurple = Color(0xFF8D5B4C)
val ListColorGreen = Color(0xFF588157)
val ListColorCoral = Color(0xFFF25F4C)
val ListColorAmber = Color(0xFFF4A261)
val ListColorSlate = Color(0xFF457B9D)

val ListPalette = listOf(
    "teal" to ListColorTeal,
    "orange" to ListColorOrange,
    "blue" to ListColorBlue,
    "purple" to ListColorPurple,
    "green" to ListColorGreen,
    "coral" to ListColorCoral,
    "amber" to ListColorAmber,
    "slate" to ListColorSlate
)

fun parseHexColor(colorHex: String, defaultColor: Color = ListColorTeal): Color {
    return try {
        if (colorHex.startsWith("#")) {
            Color(android.graphics.Color.parseColor(colorHex))
        } else {
            ListPalette.find { it.first.equals(colorHex, ignoreCase = true) }?.second ?: defaultColor
        }
    } catch (_: Exception) {
        defaultColor
    }
}
