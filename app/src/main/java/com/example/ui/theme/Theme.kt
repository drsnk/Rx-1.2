package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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
        pillMenuSurface = Color(0xFF28282C),
        borderColor = ObsidianDarkBorder,
        gridLineColor = ObsidianDarkBorder,
        accentColor = Color(0xFF8A6CF5),
        accentSoftBg = Color(0xFF28223D),
        onAccentColor = Color.White,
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
    val preset = obsidianConfig.accentPreset
    val accent = if (darkTheme) Color(preset.darkAccentHex) else Color(preset.lightAccentHex)
    val accentSoft = if (darkTheme) Color(preset.darkSoftBgHex) else Color(preset.lightSoftBgHex)
    val onAccent = if (darkTheme && preset.darkAccentHex == 0xFFD4D4D8L) {
        Color(0xFF141416)
    } else {
        Color.White
    }

    val colorScheme = if (darkTheme) {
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
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = ObsidianLightTextSecondary,
            onSecondary = Color.White,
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

    val tokens = if (darkTheme) {
        val border = if (obsidianConfig.highContrastBorders) ObsidianDarkBorderStrong else ObsidianDarkBorder
        ObsidianPageTokens(
            isDark = true,
            config = obsidianConfig,
            pageBackground = ObsidianDarkPageBg,
            vaultBackground = ObsidianDarkVaultBg,
            blockSurface = ObsidianDarkBlockSurface,
            elevatedSurface = ObsidianDarkElevatedSurface,
            pillMenuSurface = Color(0xFF26262B),
            borderColor = border,
            gridLineColor = border,
            accentColor = accent,
            accentSoftBg = accentSoft,
            onAccentColor = onAccent,
            inkPrimary = ObsidianDarkTextPrimary,
            inkSecondary = ObsidianDarkTextSecondary
        )
    } else {
        val border = if (obsidianConfig.highContrastBorders) ObsidianLightBorderStrong else ObsidianLightBorder
        ObsidianPageTokens(
            isDark = false,
            config = obsidianConfig,
            pageBackground = ObsidianLightPageBg,
            vaultBackground = ObsidianLightVaultBg,
            blockSurface = ObsidianLightBlockSurface,
            elevatedSurface = ObsidianLightElevatedSurface,
            pillMenuSurface = Color(0xFFECEAE4),
            borderColor = border,
            gridLineColor = border,
            accentColor = accent,
            accentSoftBg = accentSoft,
            onAccentColor = onAccent,
            inkPrimary = ObsidianLightTextPrimary,
            inkSecondary = ObsidianLightTextSecondary
        )
    }

    CompositionLocalProvider(LocalObsidianTheme provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
