package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.ObsidianBaseTheme
import com.example.model.ObsidianThemeConfig

@Immutable
data class ObsidianPageTokens(
    val isDark: Boolean,
    val config: ObsidianThemeConfig,
    val pageBackground: Color,
    val vaultBackground: Color,
    val blockSurface: Color,
    val elevatedSurface: Color,
    val pillMenuSurface: Color,
    val borderColor: Color,
    val gridLineColor: Color,
    val accentColor: Color,
    val accentSoftBg: Color,
    val onAccentColor: Color,
    val inkPrimary: Color,
    val inkSecondary: Color
)

val LocalObsidianTheme = staticCompositionLocalOf {
    ObsidianPageTokens(
        isDark = true,
        config = ObsidianThemeConfig(),
        pageBackground = ObsidianDarkPageBg,
        vaultBackground = ObsidianDarkVaultBg,
        blockSurface = ObsidianDarkBlockSurface,
        elevatedSurface = ObsidianDarkElevatedSurface,
        pillMenuSurface = ObsidianDarkPillSurface,
        borderColor = ObsidianDarkBorder,
        gridLineColor = ObsidianDarkBorder.copy(alpha = 0.35f),
        accentColor = Color(0xFF5CA8AF),
        accentSoftBg = Color(0xFF21383D),
        onAccentColor = Color(0xFF131E22),
        inkPrimary = ObsidianDarkTextPrimary,
        inkSecondary = ObsidianDarkTextSecondary
    )
}

@Composable
fun MedGlassTheme(
    darkTheme: Boolean = true,
    obsidianConfig: ObsidianThemeConfig = ObsidianThemeConfig(),
    content: @Composable () -> Unit
) {
    val effectiveBaseTheme = when (obsidianConfig.baseTheme) {
        ObsidianBaseTheme.SOURCE_TEMPLATE -> ObsidianBaseTheme.SOURCE_TEMPLATE
        ObsidianBaseTheme.SEPIA -> ObsidianBaseTheme.SEPIA
        ObsidianBaseTheme.DARK, ObsidianBaseTheme.LIGHT -> {
            if (darkTheme) ObsidianBaseTheme.DARK else ObsidianBaseTheme.LIGHT
        }
    }

    val isDarkPalette = effectiveBaseTheme.isDarkPalette
    val preset = obsidianConfig.accentPreset
    val accent = if (isDarkPalette) Color(preset.darkAccentHex) else Color(preset.lightAccentHex)
    val accentSoft = if (isDarkPalette) Color(preset.darkSoftBgHex) else Color(preset.lightSoftBgHex)
    val onAccent = if (isDarkPalette) {
        Color(0xFF141D22)
    } else {
        Color(0xFFF8F6F0)
    }

    val colorScheme = when (effectiveBaseTheme) {
        ObsidianBaseTheme.SOURCE_TEMPLATE -> {
            darkColorScheme(
                primary = accent,
                onPrimary = onAccent,
                secondary = SourceTemplateTextSecondary,
                onSecondary = SourceTemplatePageBg,
                tertiary = accent,
                background = SourceTemplatePageBg,
                onBackground = SourceTemplateTextPrimary,
                surface = SourceTemplateBlockSurface,
                onSurface = SourceTemplateTextPrimary,
                surfaceVariant = SourceTemplateElevatedSurface,
                onSurfaceVariant = SourceTemplateTextSecondary,
                outline = if (obsidianConfig.highContrastBorders) SourceTemplateBorderStrong else SourceTemplateBorder
            )
        }
        ObsidianBaseTheme.DARK -> {
            darkColorScheme(
                primary = accent,
                onPrimary = onAccent,
                secondary = ObsidianDarkTextSecondary,
                onSecondary = ObsidianDarkPageBg,
                tertiary = accent,
                background = ObsidianDarkPageBg,
                onBackground = ObsidianDarkTextPrimary,
                surface = ObsidianDarkBlockSurface,
                onSurface = ObsidianDarkTextPrimary,
                surfaceVariant = ObsidianDarkElevatedSurface,
                onSurfaceVariant = ObsidianDarkTextSecondary,
                outline = if (obsidianConfig.highContrastBorders) ObsidianDarkBorderStrong else ObsidianDarkBorder
            )
        }
        ObsidianBaseTheme.LIGHT -> {
            lightColorScheme(
                primary = accent,
                onPrimary = onAccent,
                secondary = ObsidianLightTextSecondary,
                onSecondary = ObsidianLightElevatedSurface,
                tertiary = accent,
                background = ObsidianLightPageBg,
                onBackground = ObsidianLightTextPrimary,
                surface = ObsidianLightBlockSurface,
                onSurface = ObsidianLightTextPrimary,
                surfaceVariant = ObsidianLightElevatedSurface,
                onSurfaceVariant = ObsidianLightTextSecondary,
                outline = if (obsidianConfig.highContrastBorders) ObsidianLightBorderStrong else ObsidianLightBorder
            )
        }
        ObsidianBaseTheme.SEPIA -> {
            lightColorScheme(
                primary = accent,
                onPrimary = onAccent,
                secondary = WarmSepiaTextSecondary,
                onSecondary = WarmSepiaElevatedSurface,
                tertiary = accent,
                background = WarmSepiaPageBg,
                onBackground = WarmSepiaTextPrimary,
                surface = WarmSepiaBlockSurface,
                onSurface = WarmSepiaTextPrimary,
                surfaceVariant = WarmSepiaElevatedSurface,
                onSurfaceVariant = WarmSepiaTextSecondary,
                outline = if (obsidianConfig.highContrastBorders) WarmSepiaBorderStrong else WarmSepiaBorder
            )
        }
    }

    val tokens = when (effectiveBaseTheme) {
        ObsidianBaseTheme.SOURCE_TEMPLATE -> {
            val border = if (obsidianConfig.highContrastBorders) SourceTemplateBorderStrong else SourceTemplateBorder
            ObsidianPageTokens(
                isDark = true,
                config = obsidianConfig,
                pageBackground = SourceTemplatePageBg,
                vaultBackground = SourceTemplateVaultBg,
                blockSurface = SourceTemplateBlockSurface,
                elevatedSurface = SourceTemplateElevatedSurface,
                pillMenuSurface = SourceTemplatePillSurface,
                borderColor = border,
                gridLineColor = border.copy(alpha = 0.35f),
                accentColor = accent,
                accentSoftBg = accentSoft,
                onAccentColor = onAccent,
                inkPrimary = SourceTemplateTextPrimary,
                inkSecondary = SourceTemplateTextSecondary
            )
        }
        ObsidianBaseTheme.DARK -> {
            val border = if (obsidianConfig.highContrastBorders) ObsidianDarkBorderStrong else ObsidianDarkBorder
            ObsidianPageTokens(
                isDark = true,
                config = obsidianConfig,
                pageBackground = ObsidianDarkPageBg,
                vaultBackground = ObsidianDarkVaultBg,
                blockSurface = ObsidianDarkBlockSurface,
                elevatedSurface = ObsidianDarkElevatedSurface,
                pillMenuSurface = ObsidianDarkPillSurface,
                borderColor = border,
                gridLineColor = border.copy(alpha = 0.35f),
                accentColor = accent,
                accentSoftBg = accentSoft,
                onAccentColor = onAccent,
                inkPrimary = ObsidianDarkTextPrimary,
                inkSecondary = ObsidianDarkTextSecondary
            )
        }
        ObsidianBaseTheme.LIGHT -> {
            val border = if (obsidianConfig.highContrastBorders) ObsidianLightBorderStrong else ObsidianLightBorder
            ObsidianPageTokens(
                isDark = false,
                config = obsidianConfig,
                pageBackground = ObsidianLightPageBg,
                vaultBackground = ObsidianLightVaultBg,
                blockSurface = ObsidianLightBlockSurface,
                elevatedSurface = ObsidianLightElevatedSurface,
                pillMenuSurface = ObsidianLightPillSurface,
                borderColor = border,
                gridLineColor = border.copy(alpha = 0.40f),
                accentColor = accent,
                accentSoftBg = accentSoft,
                onAccentColor = onAccent,
                inkPrimary = ObsidianLightTextPrimary,
                inkSecondary = ObsidianLightTextSecondary
            )
        }
        ObsidianBaseTheme.SEPIA -> {
            val border = if (obsidianConfig.highContrastBorders) WarmSepiaBorderStrong else WarmSepiaBorder
            ObsidianPageTokens(
                isDark = false,
                config = obsidianConfig,
                pageBackground = WarmSepiaPageBg,
                vaultBackground = WarmSepiaVaultBg,
                blockSurface = WarmSepiaBlockSurface,
                elevatedSurface = WarmSepiaElevatedSurface,
                pillMenuSurface = WarmSepiaPillSurface,
                borderColor = border,
                gridLineColor = border.copy(alpha = 0.40f),
                accentColor = accent,
                accentSoftBg = accentSoft,
                onAccentColor = onAccent,
                inkPrimary = WarmSepiaTextPrimary,
                inkSecondary = WarmSepiaTextSecondary
            )
        }
    }

    CompositionLocalProvider(LocalObsidianTheme provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
