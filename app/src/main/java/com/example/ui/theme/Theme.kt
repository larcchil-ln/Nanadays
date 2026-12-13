package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

@Composable
fun NanaDayTheme(
    themeId: String = "kawaii_dream",
    customAccentHex: String? = null,
    darkModeSetting: String = "THEME_DEFAULT",
    content: @Composable () -> Unit
) {
    val baseTemplate = findThemeTemplate(themeId)
    val useDark = when (darkModeSetting) {
        "DARK" -> true
        "LIGHT" -> false
        else -> baseTemplate.isDarkByDefault
    }

    val customAccent = parseHexColorOrNull(customAccentHex)

    val resolvedTemplate = if (useDark == baseTemplate.isDarkByDefault) {
        if (customAccent != null) {
            baseTemplate.copy(
                primary = customAccent,
                primaryContainer = customAccent.copy(alpha = if (useDark) 0.28f else 0.22f)
            )
        } else baseTemplate
    } else if (useDark) {
        val accent = customAccent ?: baseTemplate.primary
        baseTemplate.copy(
            background = Color(0xFF141220),
            surface = Color(0xFF1F1B2E),
            surfaceVariant = Color(0xFF2B2540),
            primary = accent,
            primaryContainer = accent.copy(alpha = 0.28f),
            onBackground = Color(0xFFF6F0FA),
            onSurfaceMuted = Color(0xFFB8AFC9),
            outline = Color(0xFF3A3252),
            useGlassSurface = baseTemplate.designStyle == ThemeDesignStyle.PASTEL_GLASS
        )
    } else {
        val accent = customAccent ?: Color(0xFF7B63C8)
        baseTemplate.copy(
            background = Color(0xFFF8F6FC),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF0EBFA),
            primary = accent,
            primaryContainer = accent.copy(alpha = 0.20f),
            onBackground = Color(0xFF2B2338),
            onSurfaceMuted = WarmCocoa,
            outline = Color(0xFFE4DCF2)
        )
    }

    val dynamicShapes = Shapes(
        extraSmall = RoundedCornerShape(if (resolvedTemplate.designStyle == ThemeDesignStyle.SOFT_MINIMALIST) 6.dp else 10.dp),
        small = RoundedCornerShape(if (resolvedTemplate.designStyle == ThemeDesignStyle.SOFT_MINIMALIST) 10.dp else 14.dp),
        medium = resolvedTemplate.cardShape(),
        large = RoundedCornerShape(resolvedTemplate.cardCornerDp + 4.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )

    val dynamicTypography = when (resolvedTemplate.designStyle) {
        ThemeDesignStyle.SOFT_MINIMALIST -> NanaTypography.copy(
            headlineMedium = NanaTypography.headlineMedium.copy(fontFamily = PlusJakartaFontFamily),
            headlineSmall = NanaTypography.headlineSmall.copy(fontFamily = PlusJakartaFontFamily),
            titleLarge = NanaTypography.titleLarge.copy(fontFamily = PlusJakartaFontFamily)
        )
        ThemeDesignStyle.COZY_JOURNAL -> NanaTypography.copy(
            titleMedium = NanaTypography.titleMedium.copy(fontFamily = FrauncesFontFamily)
        )
        else -> NanaTypography
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = resolvedTemplate.primary,
            onPrimary = Color(0xFF1B1524),
            primaryContainer = resolvedTemplate.primaryContainer,
            onPrimaryContainer = resolvedTemplate.onBackground,
            secondary = resolvedTemplate.secondary,
            onSecondary = Color(0xFF191622),
            secondaryContainer = resolvedTemplate.surfaceVariant,
            onSecondaryContainer = resolvedTemplate.onBackground,
            tertiary = resolvedTemplate.tertiary,
            background = resolvedTemplate.background,
            onBackground = resolvedTemplate.onBackground,
            surface = resolvedTemplate.surface,
            onSurface = resolvedTemplate.onBackground,
            surfaceVariant = resolvedTemplate.surfaceVariant,
            onSurfaceVariant = resolvedTemplate.onSurfaceMuted,
            outline = resolvedTemplate.outline,
            outlineVariant = resolvedTemplate.outline.copy(alpha = 0.65f)
        )
    } else {
        lightColorScheme(
            primary = resolvedTemplate.primary,
            onPrimary = Color.White,
            primaryContainer = resolvedTemplate.primaryContainer,
            onPrimaryContainer = resolvedTemplate.onBackground,
            secondary = resolvedTemplate.secondary,
            onSecondary = resolvedTemplate.onBackground,
            secondaryContainer = resolvedTemplate.surfaceVariant,
            onSecondaryContainer = resolvedTemplate.onBackground,
            tertiary = resolvedTemplate.tertiary,
            background = resolvedTemplate.background,
            onBackground = resolvedTemplate.onBackground,
            surface = resolvedTemplate.surface,
            onSurface = resolvedTemplate.onBackground,
            surfaceVariant = resolvedTemplate.surfaceVariant,
            onSurfaceVariant = resolvedTemplate.onSurfaceMuted,
            outline = resolvedTemplate.outline,
            outlineVariant = resolvedTemplate.outline.copy(alpha = 0.65f)
        )
    }

    CompositionLocalProvider(LocalNanaPalette provides resolvedTemplate) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = dynamicTypography,
            shapes = dynamicShapes,
            content = content
        )
    }
}
