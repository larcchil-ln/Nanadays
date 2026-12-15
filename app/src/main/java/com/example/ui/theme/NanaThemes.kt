package com.example.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ThemeMotif {
    BLOSSOM_STAR,
    MINIMAL_ARCH,
    STATIONERY,
    PASTEL_AURORA,
    MIDNIGHT_MOON
}

enum class ThemeDesignStyle {
    KAWAII_DREAM,
    SOFT_MINIMALIST,
    COZY_JOURNAL,
    PASTEL_GLASS,
    MIDNIGHT_FOCUS
}

@Immutable
data class NanaThemeTemplate(
    val id: String,
    val name: String,
    val subtitleEn: String,
    val subtitleId: String,
    val isDarkByDefault: Boolean,
    val motif: ThemeMotif,
    val designStyle: ThemeDesignStyle,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val primary: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val tertiary: Color,
    val onBackground: Color,
    val onSurfaceMuted: Color,
    val outline: Color,
    val badgeEmoji: String,
    val cardCornerDp: Dp = 24.dp,
    val cardBorderWidth: Dp = 1.2.dp,
    val cardElevation: Dp = 2.dp,
    val buttonRadiusDp: Dp = 50.dp,
    val showWashiByDefault: Boolean = false,
    val showDotGridByDefault: Boolean = false,
    val useGlassSurface: Boolean = false,
    val useEditorialSerifEverywhere: Boolean = false,
    val tagPeach: Color = NanaPeach,
    val tagPink: Color = CottonPink,
    val tagSage: Color = MintGreen,
    val tagLavender: Color = SoftLavender,
    val tagBlue: Color = BabyBlue,
    val tagCream: Color = ButterCream
) {
    fun cardShape(): CornerBasedShape = when (designStyle) {
        ThemeDesignStyle.KAWAII_DREAM -> RoundedCornerShape(cardCornerDp)
        ThemeDesignStyle.SOFT_MINIMALIST -> RoundedCornerShape(14.dp)
        ThemeDesignStyle.COZY_JOURNAL -> RoundedCornerShape(16.dp)
        ThemeDesignStyle.PASTEL_GLASS -> RoundedCornerShape(20.dp)
        ThemeDesignStyle.MIDNIGHT_FOCUS -> RoundedCornerShape(16.dp)
    }

    fun buttonShape(): CornerBasedShape = when (designStyle) {
        ThemeDesignStyle.KAWAII_DREAM -> RoundedCornerShape(50)
        ThemeDesignStyle.SOFT_MINIMALIST -> RoundedCornerShape(12.dp)
        ThemeDesignStyle.COZY_JOURNAL -> RoundedCornerShape(12.dp)
        ThemeDesignStyle.MIDNIGHT_FOCUS -> RoundedCornerShape(12.dp)
        else -> RoundedCornerShape(12.dp)
    }
}

val NanaThemeTemplates = listOf(
    NanaThemeTemplate(
        id = "kawaii_dream",
        name = "Paper & Ink",
        subtitleEn = "Warm paper, forest ink & quiet typographic clarity",
        subtitleId = "Kertas hangat, tinta hijau tenang & tipografi yang rapi",
        isDarkByDefault = false,
        motif = ThemeMotif.MINIMAL_ARCH,
        designStyle = ThemeDesignStyle.KAWAII_DREAM,
        background = Color(0xFFFAF6EF),
        surface = Color(0xFFFFFDF8),
        surfaceVariant = Color(0xFFF3ECDF),
        primary = Color(0xFF2F4B3F),
        primaryContainer = Color(0xFFE6EBE1),
        secondary = Color(0xFFB5765A),
        tertiary = Color(0xFFA98B5F),
        onBackground = Color(0xFF1F2622),
        onSurfaceMuted = Color(0xFF73695C),
        outline = Color(0xFFE4D9C6),
        badgeEmoji = "🖋️",
        cardCornerDp = 28.dp,
        cardBorderWidth = 1.dp,
        cardElevation = 2.dp,
        buttonRadiusDp = 50.dp,
        tagPeach = Color(0xFFEBC0A4),
        tagPink = Color(0xFFDFC9D8),
        tagSage = Color(0xFFBFD3BC),
        tagLavender = Color(0xFFD3C9DD),
        tagBlue = Color(0xFFC3D3DE),
        tagCream = Color(0xFFF1E1C4)
    ),
    NanaThemeTemplate(
        id = "soft_minimalist",
        name = "Soft Minimalist",
        subtitleEn = "Airy whitespace, clean architecture & calm readability",
        subtitleId = "Ruang lega bersih, garis tegas & fokus produktivitas elegan",
        isDarkByDefault = false,
        motif = ThemeMotif.MINIMAL_ARCH,
        designStyle = ThemeDesignStyle.SOFT_MINIMALIST,
        background = Color(0xFFFAF9F7),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF2F0EC),
        primary = Color(0xFF5D6D62),
        primaryContainer = Color(0xFFE5ECE7),
        secondary = Color(0xFFDAD5CE),
        tertiary = BabyBlue,
        onBackground = Color(0xFF232524),
        onSurfaceMuted = Color(0xFF6D706D),
        outline = Color(0xFFE5E2DC),
        badgeEmoji = "🌿",
        cardCornerDp = 14.dp,
        cardBorderWidth = 1.dp,
        cardElevation = 0.dp,
        buttonRadiusDp = 12.dp,
        tagPeach = Color(0xFFEBC8B9),
        tagPink = Color(0xFFEDD6DF),
        tagSage = Color(0xFFCDE2D4),
        tagLavender = Color(0xFFDDD8EC),
        tagBlue = Color(0xFFCFE0F0),
        tagCream = Color(0xFFF5EBD2)
    ),
    NanaThemeTemplate(
        id = "cozy_journal",
        name = "Cozy Journal",
        subtitleEn = "Warm scrapbook paper, washi tape, cocoa ink & stickers",
        subtitleId = "Kertas diary hangat, selotip washi, tinta cokelat & stiker lucu",
        isDarkByDefault = false,
        motif = ThemeMotif.STATIONERY,
        designStyle = ThemeDesignStyle.COZY_JOURNAL,
        background = Color(0xFFFDF7EC),
        surface = Color(0xFFFFFCF6),
        surfaceVariant = Color(0xFFF7ECD9),
        primary = Color(0xFFB56E5C),
        primaryContainer = ButterCream,
        secondary = MintGreen,
        tertiary = CottonPink,
        onBackground = Color(0xFF423034),
        onSurfaceMuted = WarmCocoa,
        outline = Color(0xFFEADBC5),
        badgeEmoji = "📔",
        cardCornerDp = 20.dp,
        cardBorderWidth = 1.3.dp,
        cardElevation = 2.dp,
        buttonRadiusDp = 16.dp,
        showWashiByDefault = true,
        showDotGridByDefault = true,
        useEditorialSerifEverywhere = true,
        tagPeach = Color(0xFFF4B99B),
        tagPink = Color(0xFFF4CEDD),
        tagSage = Color(0xFFC8E2CF),
        tagLavender = Color(0xFFE2D6F5),
        tagBlue = Color(0xFFCFE3F6),
        tagCream = ButterCream
    ),
    NanaThemeTemplate(
        id = "pastel_glass",
        name = "Pastel Glass",
        subtitleEn = "Translucent frosted layers, soft aurora & luminous depth",
        subtitleId = "Lapisan kaca pastel transparan, aurora lembut & efek kedalaman halus",
        isDarkByDefault = false,
        motif = ThemeMotif.PASTEL_AURORA,
        designStyle = ThemeDesignStyle.PASTEL_GLASS,
        background = Color(0xFFF2F5FE),
        surface = Color(0xCCFFFFFF),
        surfaceVariant = Color(0xB8EAE6FC),
        primary = DeepLavenderAccent,
        primaryContainer = SoftLavender,
        secondary = BabyBlue,
        tertiary = CottonPink,
        onBackground = Color(0xFF28243E),
        onSurfaceMuted = Color(0xFF696485),
        outline = Color(0xFFFFFFFF),
        badgeEmoji = "🫧",
        cardCornerDp = 26.dp,
        cardBorderWidth = 1.5.dp,
        cardElevation = 0.dp,
        buttonRadiusDp = 50.dp,
        useGlassSurface = true,
        tagPeach = Color(0xFFF9C5C0),
        tagPink = CottonPink,
        tagSage = MintGreen,
        tagLavender = SoftLavender,
        tagBlue = BabyBlue,
        tagCream = ButterCream
    ),
    NanaThemeTemplate(
        id = "midnight_focus",
        name = "Midnight Focus",
        subtitleEn = "Eye-friendly deep night canvas with lavender & starry blue",
        subtitleId = "Tema gelap nyaman di mata dengan aksen lavender & biru malam",
        isDarkByDefault = true,
        motif = ThemeMotif.MIDNIGHT_MOON,
        designStyle = ThemeDesignStyle.MIDNIGHT_FOCUS,
        background = Color(0xFF12101D),
        surface = Color(0xFF1D1A2E),
        surfaceVariant = Color(0xFF292440),
        primary = Color(0xFFC0AEFF),
        primaryContainer = Color(0xFF392F5A),
        secondary = Color(0xFF8DBBFF),
        tertiary = Color(0xFFF2A4C7),
        onBackground = Color(0xFFF5F1FA),
        onSurfaceMuted = Color(0xFFB3AAC9),
        outline = Color(0xFF3B3558),
        badgeEmoji = "🌙",
        cardCornerDp = 18.dp,
        cardBorderWidth = 1.2.dp,
        cardElevation = 4.dp,
        buttonRadiusDp = 14.dp,
        tagPeach = Color(0xFFEA9C8E),
        tagPink = Color(0xFFE89BBE),
        tagSage = Color(0xFF88C9A6),
        tagLavender = Color(0xFFB29DF2),
        tagBlue = Color(0xFF82B3F2),
        tagCream = Color(0xFFE6C88A)
    )
)

fun findThemeTemplate(id: String): NanaThemeTemplate {
    val mapped = when (id) {
        "kawaii_pastel", "soft_floral", "pink_princess", "sky_dream" -> "kawaii_dream"
        "minimalist_beige" -> "soft_minimalist"
        "study_girl", "cottagecore" -> "cozy_journal"
        "midnight_cute" -> "midnight_focus"
        else -> id
    }
    return NanaThemeTemplates.find { it.id == mapped } ?: NanaThemeTemplates.first()
}

val LocalNanaPalette = staticCompositionLocalOf { NanaThemeTemplates.first() }
