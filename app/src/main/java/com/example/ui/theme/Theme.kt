package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.BuiltInThemePlugins
import com.example.model.ObsidianThemeConfig
import com.example.model.ThemePlugin
import com.example.model.ThemeSurfaceStyle

@Immutable
data class ObsidianPageTokens(
    val isDark: Boolean,
    val activePlugin: ThemePlugin,
    val surfaceStyle: ThemeSurfaceStyle,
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
        activePlugin = BuiltInThemePlugins.DARK,
        surfaceStyle = ThemeSurfaceStyle.FLAT,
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
    val activePlugin = obsidianConfig.resolveActivePlugin()
    val isDarkPalette = activePlugin.isDark

    val preset = obsidianConfig.accentPreset
    val accent = if (obsidianConfig.useCustomAccentOverride) {
        if (isDarkPalette) Color(preset.darkAccentHex) else Color(preset.lightAccentHex)
    } else {
        Color(activePlugin.accentHex)
    }

    val accentSoft = if (obsidianConfig.useCustomAccentOverride) {
        if (isDarkPalette) Color(preset.darkSoftBgHex) else Color(preset.lightSoftBgHex)
    } else {
        Color(activePlugin.accentSoftBgHex)
    }

    val onAccent = if (isDarkPalette) {
        Color(0xFF131D22)
    } else {
        Color(0xFFF8F6F0)
    }

    val pageBg = Color(activePlugin.pageBgHex)
    val vaultBg = Color(activePlugin.vaultBgHex)
    val blockSurface = Color(activePlugin.blockSurfaceHex)
    val elevatedSurface = Color(activePlugin.elevatedSurfaceHex)
    val pillSurface = Color(activePlugin.pillMenuSurfaceHex)
    val border = if (obsidianConfig.highContrastBorders) {
        Color(activePlugin.borderStrongHex)
    } else {
        Color(activePlugin.borderHex)
    }
    val textPrimary = Color(activePlugin.textPrimaryHex)
    val textSecondary = Color(activePlugin.textSecondaryHex)

    val colorScheme = if (isDarkPalette) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = textSecondary,
            onSecondary = pageBg,
            tertiary = accent,
            background = pageBg,
            onBackground = textPrimary,
            surface = blockSurface,
            onSurface = textPrimary,
            surfaceVariant = elevatedSurface,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = textSecondary,
            onSecondary = elevatedSurface,
            tertiary = accent,
            background = pageBg,
            onBackground = textPrimary,
            surface = blockSurface,
            onSurface = textPrimary,
            surfaceVariant = elevatedSurface,
            onSurfaceVariant = textSecondary,
            outline = border
        )
    }

    val tokens = ObsidianPageTokens(
        isDark = isDarkPalette,
        activePlugin = activePlugin,
        surfaceStyle = activePlugin.styleMode,
        config = obsidianConfig,
        pageBackground = pageBg,
        vaultBackground = vaultBg,
        blockSurface = blockSurface,
        elevatedSurface = elevatedSurface,
        pillMenuSurface = pillSurface,
        borderColor = border,
        gridLineColor = border.copy(alpha = if (isDarkPalette) 0.35f else 0.40f),
        accentColor = accent,
        accentSoftBg = accentSoft,
        onAccentColor = onAccent,
        inkPrimary = textPrimary,
        inkSecondary = textSecondary
    )

    CompositionLocalProvider(LocalObsidianTheme provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
