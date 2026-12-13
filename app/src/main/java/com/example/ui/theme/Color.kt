package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Premium Kawaii Palette
val CottonPink = Color(0xFFF8DDE8)
val SoftLavender = Color(0xFFE8DFFC)
val ButterCream = Color(0xFFFFF1CC)
val MintGreen = Color(0xFFDDF1E4)
val BabyBlue = Color(0xFFDDEBFA)
val WarmCocoa = Color(0xFF796477)

// Deep & Accent companions for crisp contrast & accessibility
val BerryRose = Color(0xFFD96B98)
val PlumCocoa = Color(0xFF3E2D3D)
val MutedCocoa = Color(0xFF796477)
val BlushOutline = Color(0xFFECDCE4)
val DeepLavenderAccent = Color(0xFF7E66C9)
val MintAccent = Color(0xFF4F9D76)
val SkyAccent = Color(0xFF5C9AE0)
val ButterAmber = Color(0xFFD99A4E)

// Backward-compatible named aliases used across existing modules
val NanaPeach = Color(0xFFF39C8B)
val NanaCream = ButterCream
val NanaSoftPink = CottonPink
val NanaSageGreen = MintGreen
val NanaLavender = SoftLavender
val NanaBabyBlue = BabyBlue
val NanaInk = PlumCocoa
val NanaMutedInk = WarmCocoa
val NanaOutline = BlushOutline

val AccentSwatches = listOf(
    "#D96B98" to "Cotton Berry",
    "#8A6FE3" to "Soft Lavender",
    "#5C9AE0" to "Baby Blue",
    "#4F9D76" to "Mint Fresh",
    "#E58B73" to "Peach Sorbet",
    "#796477" to "Warm Cocoa",
    "#C88A55" to "Butter Caramel",
    "#B69EFF" to "Midnight Glow"
)

fun parseHexColorOrNull(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        null
    }
}
