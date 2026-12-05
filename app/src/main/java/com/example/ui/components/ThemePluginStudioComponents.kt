package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuiltInThemePlugins
import com.example.model.ObsidianBaseTheme
import com.example.model.ThemePlugin
import com.example.model.ThemeSurfaceStyle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import org.json.JSONArray
import org.json.JSONObject

object ThemePluginSerializer {
    private const val PREFS_NAME = "medglass_theme_plugins_prefs"
    private const val KEY_CUSTOM_PLUGINS_JSON = "custom_theme_plugins_json"
    private const val KEY_ACTIVE_PLUGIN_ID = "active_theme_plugin_id"

    fun pluginToJsonObject(plugin: ThemePlugin): JSONObject {
        return JSONObject().apply {
            put("id", plugin.id)
            put("name", plugin.name)
            put("styleMode", plugin.styleMode.name)
            put("isDark", plugin.isDark)
            put("isBuiltIn", false)
            put("pageBgHex", formatHex(plugin.pageBgHex))
            put("vaultBgHex", formatHex(plugin.vaultBgHex))
            put("blockSurfaceHex", formatHex(plugin.blockSurfaceHex))
            put("elevatedSurfaceHex", formatHex(plugin.elevatedSurfaceHex))
            put("pillMenuSurfaceHex", formatHex(plugin.pillMenuSurfaceHex))
            put("borderHex", formatHex(plugin.borderHex))
            put("borderStrongHex", formatHex(plugin.borderStrongHex))
            put("accentHex", formatHex(plugin.accentHex))
            put("accentSoftBgHex", formatHex(plugin.accentSoftBgHex))
            put("textPrimaryHex", formatHex(plugin.textPrimaryHex))
            put("textSecondaryHex", formatHex(plugin.textSecondaryHex))
        }
    }

    fun pluginToJsonString(plugin: ThemePlugin): String {
        return pluginToJsonObject(plugin).toString(2)
    }

    fun parsePluginFromJsonString(rawJson: String): Result<ThemePlugin> = runCatching {
        val obj = JSONObject(rawJson.trim())
        parsePluginFromJsonObject(obj)
    }

    private fun parsePluginFromJsonObject(obj: JSONObject): ThemePlugin {
        val rawName = obj.optString("name", "Custom Theme").trim().ifBlank { "Custom Theme" }
        val rawId = obj.optString("id", "").trim().ifBlank {
            "custom_${System.currentTimeMillis()}"
        }
        val styleStr = obj.optString("styleMode", ThemeSurfaceStyle.FLAT.name).uppercase()
        val styleMode = ThemeSurfaceStyle.entries.firstOrNull { it.name == styleStr }
            ?: ThemeSurfaceStyle.FLAT
        val isDark = obj.optBoolean("isDark", true)

        val defaultRef = if (isDark) BuiltInThemePlugins.DARK else BuiltInThemePlugins.LIGHT
        val pageBg = parseHexColor(obj.optString("pageBgHex"), defaultRef.pageBgHex)
        val blockSurface = parseHexColor(obj.optString("blockSurfaceHex"), defaultRef.blockSurfaceHex)
        val accent = parseHexColor(obj.optString("accentHex"), defaultRef.accentHex)
        val textPrimary = parseHexColor(obj.optString("textPrimaryHex"), defaultRef.textPrimaryHex)

        return ThemePlugin(
            id = if (BuiltInThemePlugins.findById(rawId) != null) "custom_${System.currentTimeMillis()}" else rawId,
            name = rawName,
            styleMode = styleMode,
            isDark = isDark,
            isBuiltIn = false,
            pageBgHex = pageBg,
            vaultBgHex = parseHexColor(obj.optString("vaultBgHex"), pageBg),
            blockSurfaceHex = blockSurface,
            elevatedSurfaceHex = parseHexColor(obj.optString("elevatedSurfaceHex"), blockSurface),
            pillMenuSurfaceHex = parseHexColor(obj.optString("pillMenuSurfaceHex"), blockSurface),
            borderHex = parseHexColor(obj.optString("borderHex"), defaultRef.borderHex),
            borderStrongHex = parseHexColor(obj.optString("borderStrongHex"), defaultRef.borderStrongHex),
            accentHex = accent,
            accentSoftBgHex = parseHexColor(obj.optString("accentSoftBgHex"), defaultRef.accentSoftBgHex),
            textPrimaryHex = textPrimary,
            textSecondaryHex = parseHexColor(obj.optString("textSecondaryHex"), defaultRef.textSecondaryHex)
        )
    }

    fun saveCustomPluginsToPrefs(
        context: Context,
        customPlugins: List<ThemePlugin>,
        activePluginId: String
    ) {
        runCatching {
            val arr = JSONArray()
            customPlugins.forEach { plugin ->
                arr.put(pluginToJsonObject(plugin))
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_PLUGINS_JSON, arr.toString())
                .putString(KEY_ACTIVE_PLUGIN_ID, activePluginId)
                .apply()
        }
    }

    fun loadCustomPluginsFromPrefs(context: Context): Pair<List<ThemePlugin>, String?> {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val rawArr = prefs.getString(KEY_CUSTOM_PLUGINS_JSON, null)
            val activeId = prefs.getString(KEY_ACTIVE_PLUGIN_ID, null)
            val list = mutableListOf<ThemePlugin>()
            if (!rawArr.isNullOrBlank()) {
                val arr = JSONArray(rawArr)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    runCatching { parsePluginFromJsonObject(obj) }.onSuccess { list.add(it) }
                }
            }
            list to activeId
        }.getOrDefault(emptyList<ThemePlugin>() to null)
    }

    fun formatHex(colorHex: Long): String {
        val rgb = colorHex and 0xFFFFFFL
        return String.format("#%06X", rgb)
    }

    fun parseHexColor(input: String?, fallbackHex: Long): Long {
        if (input.isNullOrBlank()) return fallbackHex
        val cleaned = input.trim().removePrefix("#").removePrefix("0x").removePrefix("0X")
        return runCatching {
            when (cleaned.length) {
                6 -> 0xFF000000L or cleaned.toLong(16)
                8 -> cleaned.toLong(16)
                else -> fallbackHex
            }
        }.getOrDefault(fallbackHex)
    }
}

/**
 * Returns the canonical testTag for each built-in or user-added ThemePlugin.
 */
fun ThemePlugin.cardTestTag(): String = when (id) {
    BuiltInThemePlugins.DARK.id -> "select_dark_mode_card"
    BuiltInThemePlugins.LIGHT.id -> "select_light_mode_card"
    BuiltInThemePlugins.ORIGINAL.id -> "select_template_mode_card"
    BuiltInThemePlugins.WARM.id -> "select_sepia_mode_card"
    BuiltInThemePlugins.NEUMORPHIC.id -> "select_neumorphic_mode_card"
    BuiltInThemePlugins.GLASSMORPHIC.id -> "select_glassmorphic_mode_card"
    else -> "select_custom_plugin_$id"
}

fun ThemePlugin.pluginIcon(): ImageVector = when {
    id == BuiltInThemePlugins.DARK.id -> Icons.Filled.DarkMode
    id == BuiltInThemePlugins.LIGHT.id -> Icons.Filled.LightMode
    id == BuiltInThemePlugins.ORIGINAL.id -> Icons.Filled.AutoAwesome
    id == BuiltInThemePlugins.WARM.id -> Icons.Filled.LightMode
    styleMode == ThemeSurfaceStyle.NEUMORPHIC -> Icons.Filled.Layers
    styleMode == ThemeSurfaceStyle.GLASSMORPHIC -> Icons.Filled.BlurOn
    else -> Icons.Filled.Extension
}

fun ThemePlugin.correspondingBaseTheme(): ObsidianBaseTheme = when (id) {
    BuiltInThemePlugins.DARK.id -> ObsidianBaseTheme.DARK
    BuiltInThemePlugins.LIGHT.id -> ObsidianBaseTheme.LIGHT
    BuiltInThemePlugins.ORIGINAL.id -> ObsidianBaseTheme.SOURCE_TEMPLATE
    BuiltInThemePlugins.WARM.id -> ObsidianBaseTheme.SEPIA
    BuiltInThemePlugins.NEUMORPHIC.id -> ObsidianBaseTheme.NEUMORPHIC
    BuiltInThemePlugins.GLASSMORPHIC.id -> ObsidianBaseTheme.GLASSMORPHIC
    else -> if (isDark) ObsidianBaseTheme.DARK else ObsidianBaseTheme.LIGHT
}

/**
 * Renders an individual Theme Plugin Card with live surface physics preview
 * (Flat Matte, Soft 3D Neumorphic bevels, or Frosted Glassmorphic specular border)
 * and optional delete action for user-created theme plugins.
 */
@Composable
fun ThemePluginSelectorCard(
    plugin: ThemePlugin,
    selected: Boolean,
    onSelect: () -> Unit,
    onDeleteCustomPlugin: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val bgColor = Color(plugin.blockSurfaceHex)
    val pageColor = Color(plugin.pageBgHex)
    val textColor = Color(plugin.textPrimaryHex)
    val accentColor = Color(plugin.accentHex)
    val borderColor = Color(plugin.borderHex)
    val shape = RoundedCornerShape(10.dp)

    val cardModifier = when (plugin.styleMode) {
        ThemeSurfaceStyle.NEUMORPHIC -> {
            val topHighlight = if (plugin.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.90f)
            val bottomShadow = if (plugin.isDark) Color.Black.copy(alpha = 0.50f) else Color(0xFFA2B0C2).copy(alpha = 0.60f)
            modifier
                .drawBehind {
                    val cornerPx = 10.dp.toPx()
                    val shiftPx = 2.dp.toPx()
                    drawRoundRect(
                        color = topHighlight,
                        topLeft = Offset(-shiftPx, -shiftPx),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                    drawRoundRect(
                        color = bottomShadow,
                        topLeft = Offset(shiftPx, shiftPx),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                }
                .clip(shape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(plugin.elevatedSurfaceHex), bgColor)
                    )
                )
                .border(
                    width = if (selected) 2.dp else 1.2.dp,
                    brush = if (selected) {
                        Brush.linearGradient(listOf(accentColor, accentColor))
                    } else {
                        Brush.linearGradient(listOf(topHighlight, bottomShadow))
                    },
                    shape = shape
                )
        }

        ThemeSurfaceStyle.GLASSMORPHIC -> {
            val rimTop = Color.White.copy(alpha = if (plugin.isDark) 0.48f else 0.78f)
            val rimBottom = accentColor.copy(alpha = 0.45f)
            modifier
                .clip(shape)
                .background(pageColor)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            bgColor.copy(alpha = 0.86f),
                            accentColor.copy(alpha = 0.18f)
                        )
                    )
                )
                .border(
                    width = if (selected) 2.dp else 1.2.dp,
                    brush = if (selected) {
                        Brush.linearGradient(listOf(accentColor, rimTop))
                    } else {
                        Brush.linearGradient(listOf(rimTop, rimBottom))
                    },
                    shape = shape
                )
        }

        ThemeSurfaceStyle.FLAT -> {
            modifier
                .clip(shape)
                .background(bgColor)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) accentColor else borderColor,
                    shape = shape
                )
        }
    }

    Box(
        modifier = cardModifier
            .clickable(onClick = onSelect)
            .padding(vertical = 11.dp, horizontal = 10.dp)
            .testTag(plugin.cardTestTag())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.18f))
                        .border(1.dp, accentColor.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = plugin.pluginIcon(),
                        contentDescription = plugin.name,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Text(
                    text = plugin.name,
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!plugin.isBuiltIn && onDeleteCustomPlugin != null) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(pageColor.copy(alpha = 0.65f))
                        .clickable(onClick = onDeleteCustomPlugin)
                        .testTag("delete_custom_plugin_${plugin.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove ${plugin.name}",
                        tint = textColor,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

private data class QuickPaletteTemplate(
    val label: String,
    val isDark: Boolean,
    val pageHex: Long,
    val surfaceHex: Long,
    val accentHex: Long,
    val textHex: Long
)

private val curatedPluginTemplates = listOf(
    QuickPaletteTemplate(
        label = "Soft Clay",
        isDark = false,
        pageHex = 0xFFE3E8EF,
        surfaceHex = 0xFFE3E8EF,
        accentHex = 0xFF3A7B8C,
        textHex = 0xFF2A3441
    ),
    QuickPaletteTemplate(
        label = "Sea Glass",
        isDark = true,
        pageHex = 0xFF13232B,
        surfaceHex = 0xFF1E3642,
        accentHex = 0xFF62C1C9,
        textHex = 0xFFDCEBEF
    ),
    QuickPaletteTemplate(
        label = "Emerald Mist",
        isDark = true,
        pageHex = 0xFF182622,
        surfaceHex = 0xFF21332E,
        accentHex = 0xFF68B692,
        textHex = 0xFFD8E8E0
    ),
    QuickPaletteTemplate(
        label = "Rose Linen",
        isDark = false,
        pageHex = 0xFFF2ECEB,
        surfaceHex = 0xFFF7F2F1,
        accentHex = 0xFF9E5A6D,
        textHex = 0xFF362A2E
    ),
    QuickPaletteTemplate(
        label = "Nordic Frost",
        isDark = true,
        pageHex = 0xFF242933,
        surfaceHex = 0xFF2E3440,
        accentHex = 0xFF88C0D0,
        textHex = 0xFFD8DEE9
    ),
    QuickPaletteTemplate(
        label = "Matcha Paper",
        isDark = false,
        pageHex = 0xFFE9EFE8,
        surfaceHex = 0xFFF1F5F0,
        accentHex = 0xFF3D7A5A,
        textHex = 0xFF28332C
    )
)

/**
 * Interactive Theme Plugin Creator & JSON Importer Dialog allowing users
 * to build or import their own custom Flat, Neumorphic, or Glassmorphic theme plugins.
 */
@Composable
fun AddThemePluginDialog(
    activePlugin: ThemePlugin,
    onInstallPlugin: (ThemePlugin) -> Unit,
    onDismiss: () -> Unit
) {
    val obsidian = LocalObsidianTheme.current
    val clipboard = LocalClipboardManager.current

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Visual Builder, 1 = JSON Plugin
    var themeName by remember { mutableStateOf("Custom Theme") }
    var selectedStyle by remember { mutableStateOf(ThemeSurfaceStyle.NEUMORPHIC) }
    var isDarkPalette by remember { mutableStateOf(false) }

    var pageHexInput by remember { mutableStateOf("#E3E8EF") }
    var surfaceHexInput by remember { mutableStateOf("#E3E8EF") }
    var accentHexInput by remember { mutableStateOf("#3A7B8C") }
    var textHexInput by remember { mutableStateOf("#2A3441") }

    var jsonInput by remember {
        mutableStateOf(
            ThemePluginSerializer.pluginToJsonString(
                activePlugin.copy(
                    id = "custom_plugin_1",
                    name = "${activePlugin.name} Custom",
                    isBuiltIn = false
                )
            )
        )
    }
    var jsonError by remember { mutableStateOf<String?>(null) }

    val previewPlugin = remember(
        themeName,
        selectedStyle,
        isDarkPalette,
        pageHexInput,
        surfaceHexInput,
        accentHexInput,
        textHexInput
    ) {
        val defaultRef = if (isDarkPalette) BuiltInThemePlugins.DARK else BuiltInThemePlugins.LIGHT
        val pHex = ThemePluginSerializer.parseHexColor(pageHexInput, defaultRef.pageBgHex)
        val sHex = ThemePluginSerializer.parseHexColor(surfaceHexInput, defaultRef.blockSurfaceHex)
        val aHex = ThemePluginSerializer.parseHexColor(accentHexInput, defaultRef.accentHex)
        val tHex = ThemePluginSerializer.parseHexColor(textHexInput, defaultRef.textPrimaryHex)

        ThemePlugin(
            id = "custom_${System.currentTimeMillis()}",
            name = themeName.trim().ifBlank { "Custom Theme" },
            styleMode = selectedStyle,
            isDark = isDarkPalette,
            isBuiltIn = false,
            pageBgHex = pHex,
            vaultBgHex = pHex,
            blockSurfaceHex = sHex,
            elevatedSurfaceHex = sHex,
            pillMenuSurfaceHex = sHex,
            borderHex = if (isDarkPalette) 0xFF3E4B59 else 0xFFC8D0DC,
            borderStrongHex = if (isDarkPalette) 0xFF5A6B7C else 0xFFA5B1C2,
            accentHex = aHex,
            accentSoftBgHex = if (isDarkPalette) 0xFF223840 else 0xFFD8E6EA,
            textPrimaryHex = tHex,
            textSecondaryHex = if (isDarkPalette) 0xFF97ABB5 else 0xFF5F6C7A
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("add_theme_plugin_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New Theme Plugin",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Builder" to 0, "JSON" to 1).forEach { (label, idx) ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(1.dp, if (selected) obsidian.accentColor else obsidian.borderColor)
                        ) {
                            Text(
                                text = label,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        },
        text = {
            if (activeTab == 0) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Live Preview of the Theme Plugin Card
                    ThemePluginSelectorCard(
                        plugin = previewPlugin,
                        selected = true,
                        onSelect = {},
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = themeName,
                        onValueChange = { themeName = it },
                        label = { Text("Plugin Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_theme_name_input")
                    )

                    // Surface Style Selector: Flat, Neumorphic, Glassmorphic
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeSurfaceStyle.entries.forEach { style ->
                            val selected = selectedStyle == style
                            Surface(
                                onClick = { selectedStyle = style },
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) obsidian.accentColor else obsidian.borderColor
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("select_plugin_style_${style.name.lowercase()}")
                            ) {
                                Text(
                                    text = style.displayName,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                                )
                            }
                        }
                    }

                    // Quick Curated Base Templates
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        curatedPluginTemplates.chunked(3).forEach { rowTemplates ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowTemplates.forEach { tpl ->
                                    Surface(
                                        onClick = {
                                            themeName = tpl.label
                                            isDarkPalette = tpl.isDark
                                            pageHexInput = ThemePluginSerializer.formatHex(tpl.pageHex)
                                            surfaceHexInput = ThemePluginSerializer.formatHex(tpl.surfaceHex)
                                            accentHexInput = ThemePluginSerializer.formatHex(tpl.accentHex)
                                            textHexInput = ThemePluginSerializer.formatHex(tpl.textHex)
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(tpl.surfaceHex),
                                        border = BorderStroke(1.dp, Color(tpl.accentHex)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(tpl.accentHex))
                                            )
                                            Text(
                                                text = tpl.label,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                color = Color(tpl.textHex),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Hex Color Inputs (2x2 Grid)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = pageHexInput,
                            onValueChange = { pageHexInput = it },
                            label = { Text("Page Hex") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = surfaceHexInput,
                            onValueChange = { surfaceHexInput = it },
                            label = { Text("Card Hex") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = accentHexInput,
                            onValueChange = { accentHexInput = it },
                            label = { Text("Accent Hex") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = textHexInput,
                            onValueChange = { textHexInput = it },
                            label = { Text("Text Hex") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                // JSON Plugin Import / Export Tab
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(jsonInput))
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy JSON",
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy JSON", fontSize = 11.sp)
                        }
                    }

                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = {
                            jsonInput = it
                            jsonError = null
                        },
                        label = { Text("Theme Plugin JSON") },
                        minLines = 7,
                        maxLines = 10,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_theme_plugin_json_input")
                    )

                    if (jsonError != null) {
                        Text(
                            text = jsonError.orEmpty(),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = Color(0xFFD97757)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (activeTab == 0) {
                        onInstallPlugin(previewPlugin)
                    } else {
                        ThemePluginSerializer.parsePluginFromJsonString(jsonInput)
                            .onSuccess { parsed ->
                                onInstallPlugin(parsed)
                            }
                            .onFailure { err ->
                                jsonError = "Invalid plugin JSON: ${err.message ?: "Parse error"}"
                            }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = obsidian.accentColor,
                    contentColor = obsidian.onAccentColor
                ),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("confirm_install_theme_plugin_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Plugin", fontFamily = SpaceGroteskFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = obsidian.inkSecondary)
            }
        }
    )
}
