package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwipeVertical
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppSection
import com.example.model.ClinicProfile
import com.example.model.DatabaseExportFormat
import com.example.model.DatabaseImportMode
import com.example.model.DatabaseScope
import com.example.model.DiscoveredSyncPeer
import com.example.model.MenuBarPosition
import com.example.model.MenuDockSide
import com.example.model.ObsidianAccentPreset
import com.example.model.ObsidianBaseTheme
import com.example.model.ObsidianThemeConfig
import com.example.model.PrescriptionPageSize
import com.example.model.QrDeltaScope
import com.example.model.ServerlessSyncChannel
import com.example.model.TemperatureUnit
import com.example.ui.components.ClientDatabaseManagerCard
import com.example.ui.components.ObsidianBlockContainer
import com.example.ui.components.ServerlessSyncStudioCard
import com.example.ui.components.rememberResponsiveMenuPadding
import com.example.ui.components.tabIcon
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    isDarkMode: Boolean,
    obsidianConfig: ObsidianThemeConfig,
    temperatureUnit: TemperatureUnit,
    printPageSize: PrescriptionPageSize,
    menuPosition: MenuBarPosition,
    showMenuBarText: Boolean,
    showGridLinesOnPad: Boolean,
    clinicProfile: ClinicProfile,
    selectedDatabaseScope: DatabaseScope,
    selectedImportMode: DatabaseImportMode,
    recordsCount: Int,
    drugsCount: Int,
    symptomsDxCount: Int,
    // Serverless Multi-Device Sync Props
    activeSyncChannel: ServerlessSyncChannel,
    isLanSyncActive: Boolean,
    autoSyncDiscoveredPeers: Boolean,
    localDeviceName: String,
    localNodeEndpoint: String,
    discoveredPeers: List<DiscoveredSyncPeer>,
    manualPeerIp: String,
    isSyncInProgress: Boolean,
    lastSyncSummary: String,
    linkedVaultFileName: String,
    isVaultFileLinked: Boolean,
    linkedFileAutoSync: Boolean,
    selectedQrScope: QrDeltaScope,
    onSelectSyncChannel: (ServerlessSyncChannel) -> Unit,
    onToggleLanSyncActive: (Boolean) -> Unit,
    onToggleAutoSyncPeers: (Boolean) -> Unit,
    onBroadcastBeaconNow: () -> Unit,
    onSyncWithPeer: (DiscoveredSyncPeer) -> Unit,
    onManualPeerIpChange: (String) -> Unit,
    onSyncWithManualIp: () -> Unit,
    onLinkExistingVaultFile: () -> Unit,
    onCreateNewLinkedVaultFile: () -> Unit,
    onUnlinkVaultFile: () -> Unit,
    onToggleLinkedFileAutoSync: (Boolean) -> Unit,
    onPullAndMergeLinkedFileNow: () -> Unit,
    onPushToLinkedFileNow: () -> Unit,
    onSelectQrScope: (QrDeltaScope) -> Unit,
    onOpenQrDeltaModal: () -> Unit,
    onImportQrFromImageFile: () -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetTemperatureUnit: (TemperatureUnit) -> Unit,
    onSetPrintPageSize: (PrescriptionPageSize) -> Unit,
    onOpenPrintPreview: () -> Unit,
    onUpdateObsidianTheme: ((ObsidianThemeConfig) -> ObsidianThemeConfig) -> Unit,
    onResetObsidianTheme: () -> Unit,
    onUpdateMenuPosition: (MenuDockSide, Float) -> Unit,
    onToggleMenuBarText: (Boolean) -> Unit,
    onToggleGridLinesOnPad: (Boolean) -> Unit,
    onUpdateClinicProfile: ((ClinicProfile) -> ClinicProfile) -> Unit,
    onSelectDatabaseScope: (DatabaseScope) -> Unit,
    onSelectImportMode: (DatabaseImportMode) -> Unit,
    onImportDatabaseFromFile: (DatabaseScope) -> Unit,
    onExportDatabaseToFile: (DatabaseScope, DatabaseExportFormat) -> Unit,
    onShareDatabase: (DatabaseScope, DatabaseExportFormat) -> Unit,
    onOpenRawDatabaseModal: (DatabaseScope, DatabaseExportFormat) -> Unit,
    onClearDatabaseScope: (DatabaseScope) -> Unit,
    onRestoreDefaultsScope: (DatabaseScope) -> Unit,
    onJumpToSection: (AppSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val scrollState = rememberScrollState()
    val (startPad, endPad) = rememberResponsiveMenuPadding(menuPosition.dockSide)

    val activeBaseTheme = when (obsidianConfig.baseTheme) {
        ObsidianBaseTheme.SOURCE_TEMPLATE -> ObsidianBaseTheme.SOURCE_TEMPLATE
        ObsidianBaseTheme.SEPIA -> ObsidianBaseTheme.SEPIA
        ObsidianBaseTheme.DARK, ObsidianBaseTheme.LIGHT -> {
            if (isDarkMode) ObsidianBaseTheme.DARK else ObsidianBaseTheme.LIGHT
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = startPad, end = endPad, top = 10.dp, bottom = 18.dp)
            .testTag("settings_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Minimal Page Title
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = obsidian.blockSurface,
            border = BorderStroke(1.dp, obsidian.borderColor)
        ) {
            Text(
                text = "Settings",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = obsidian.inkPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
            )
        }

        // CARD 1: THEMES (Eye-Friendly Palettes: Dark, Light, Original, Warm)
        ObsidianBlockContainer(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(obsidian.accentSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = null,
                                tint = obsidian.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Themes",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = obsidian.inkPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = onResetObsidianTheme,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, obsidian.borderColor)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reset",
                            tint = obsidian.inkPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            fontSize = 11.sp,
                            color = obsidian.inkPrimary
                        )
                    }
                }

                // 2x2 Grid of Eye-Friendly Theme Cards: Dark, Light, Original, Warm
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianModeCard(
                            title = "Dark",
                            icon = Icons.Filled.DarkMode,
                            selected = activeBaseTheme == ObsidianBaseTheme.DARK,
                            bgColor = Color(0xFF21262D),
                            textColor = Color(0xFFD5DCE2),
                            accentColor = obsidian.accentColor,
                            onClick = {
                                onSetDarkMode(true)
                                onUpdateObsidianTheme { it.copy(baseTheme = ObsidianBaseTheme.DARK) }
                            },
                            testTag = "select_dark_mode_card",
                            modifier = Modifier.weight(1f)
                        )

                        ObsidianModeCard(
                            title = "Light",
                            icon = Icons.Filled.LightMode,
                            selected = activeBaseTheme == ObsidianBaseTheme.LIGHT,
                            bgColor = Color(0xFFEFECE4),
                            textColor = Color(0xFF2C3230),
                            accentColor = obsidian.accentColor,
                            onClick = {
                                onSetDarkMode(false)
                                onUpdateObsidianTheme { it.copy(baseTheme = ObsidianBaseTheme.LIGHT) }
                            },
                            testTag = "select_light_mode_card",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ObsidianModeCard(
                            title = "Original",
                            icon = Icons.Filled.AutoAwesome,
                            selected = activeBaseTheme == ObsidianBaseTheme.SOURCE_TEMPLATE,
                            bgColor = Color(0xFF1C2C33),
                            textColor = Color(0xFFD3E2E6),
                            accentColor = Color(0xFF5CA8AF),
                            onClick = {
                                onSetDarkMode(true)
                                onUpdateObsidianTheme {
                                    it.copy(
                                        baseTheme = ObsidianBaseTheme.SOURCE_TEMPLATE,
                                        accentPreset = ObsidianAccentPreset.TEMPLATE_CYAN
                                    )
                                }
                            },
                            testTag = "select_template_mode_card",
                            modifier = Modifier.weight(1f)
                        )

                        ObsidianModeCard(
                            title = "Warm",
                            icon = Icons.Filled.LightMode,
                            selected = activeBaseTheme == ObsidianBaseTheme.SEPIA,
                            bgColor = Color(0xFFEAE2D3),
                            textColor = Color(0xFF362E24),
                            accentColor = Color(0xFF8F6524),
                            onClick = {
                                onSetDarkMode(false)
                                onUpdateObsidianTheme {
                                    it.copy(
                                        baseTheme = ObsidianBaseTheme.SEPIA,
                                        accentPreset = ObsidianAccentPreset.AMBER_GOLD
                                    )
                                }
                            },
                            testTag = "select_sepia_mode_card",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Accent Swatches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isDarkPalette = activeBaseTheme.isDarkPalette
                    ObsidianAccentPreset.entries.forEach { preset ->
                        val selected = obsidianConfig.accentPreset == preset
                        val swatch = Color(if (isDarkPalette) preset.darkAccentHex else preset.lightAccentHex)
                        Surface(
                            onClick = { onUpdateObsidianTheme { it.copy(accentPreset = preset) } },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) obsidian.accentSoftBg else obsidian.pageBackground,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) swatch else obsidian.borderColor
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = preset.label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = obsidian.borderColor)

                // Clean Single-Line Toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dark Mode",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = obsidian.inkPrimary
                    )
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = onSetDarkMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = obsidian.onAccentColor,
                            checkedTrackColor = obsidian.accentColor
                        ),
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "High-Contrast Borders",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = obsidian.inkPrimary
                    )
                    Switch(
                        checked = obsidianConfig.highContrastBorders,
                        onCheckedChange = { enabled ->
                            onUpdateObsidianTheme { it.copy(highContrastBorders = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = obsidian.onAccentColor,
                            checkedTrackColor = obsidian.accentColor
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ruled Pad Lines",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = obsidian.inkPrimary
                    )
                    Switch(
                        checked = showGridLinesOnPad,
                        onCheckedChange = onToggleGridLinesOnPad,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = obsidian.onAccentColor,
                            checkedTrackColor = obsidian.accentColor
                        ),
                        modifier = Modifier.testTag("ruled_pad_switch")
                    )
                }
            }
        }

        // CARD 2: TEMPERATURE UNIT
        ObsidianBlockContainer(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(obsidian.accentSoftBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Thermostat,
                            contentDescription = null,
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Temperature Unit",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = obsidian.inkPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TemperatureUnit.entries.forEach { unit ->
                        val selected = temperatureUnit == unit
                        Surface(
                            onClick = { onSetTemperatureUnit(unit) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) obsidian.accentColor else obsidian.borderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_temp_unit_${unit.name.lowercase()}")
                        ) {
                            Text(
                                text = unit.displayName,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // CARD 3: PRINT PAGE SIZE
        ObsidianBlockContainer(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_print_page_size_card"),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(obsidian.accentSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Print,
                                contentDescription = null,
                                tint = obsidian.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Print Page Size",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = obsidian.inkPrimary
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenPrintPreview,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, obsidian.accentColor),
                        modifier = Modifier.testTag("settings_open_print_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Print,
                            contentDescription = "Preview PDF",
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Preview PDF",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = obsidian.inkPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrescriptionPageSize.entries.forEach { sizeOption ->
                        val selected = sizeOption == printPageSize
                        Surface(
                            onClick = { onSetPrintPageSize(sizeOption) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) obsidian.accentColor else obsidian.borderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_page_size_${sizeOption.name.lowercase()}")
                        ) {
                            Text(
                                text = sizeOption.shortTitle,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // CARD 4: MENU BAR POSITION
        ObsidianBlockContainer(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(obsidian.accentSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenWith,
                                contentDescription = null,
                                tint = obsidian.accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Menu Bar",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = obsidian.inkPrimary
                        )
                    }

                    Text(
                        text = "${menuPosition.dockSide.name} • ${(menuPosition.verticalBias * 100).roundToInt()}%",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = obsidian.accentColor
                    )
                }

                // Interactive Visual Screen-Edge Mini-Map
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(124.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(obsidian.pageBackground)
                        .border(1.dp, obsidian.borderColor, RoundedCornerShape(8.dp))
                        .testTag("interactive_menu_edge_map")
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val targetSide = if (offset.x < w * 0.5f) {
                                    MenuDockSide.LEFT
                                } else {
                                    MenuDockSide.RIGHT
                                }
                                val rawBias = ((offset.y / h) * 2f - 1f).coerceIn(-0.82f, 0.82f)
                                onUpdateMenuPosition(targetSide, rawBias)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val pos = change.position
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val targetSide = if (pos.x < w * 0.5f) {
                                    MenuDockSide.LEFT
                                } else {
                                    MenuDockSide.RIGHT
                                }
                                val rawBias = ((pos.y / h) * 2f - 1f).coerceIn(-0.82f, 0.82f)
                                onUpdateMenuPosition(targetSide, rawBias)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pad = 12.dp.toPx()
                        val innerHeight = size.height - pad * 2f

                        drawLine(
                            color = obsidian.borderColor,
                            start = Offset(size.width * 0.5f, pad),
                            end = Offset(size.width * 0.5f, size.height - pad),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = obsidian.borderColor.copy(alpha = 0.6f),
                            start = Offset(pad, size.height * 0.5f),
                            end = Offset(size.width - pad, size.height * 0.5f),
                            strokeWidth = 1.dp.toPx()
                        )

                        val isLeft = menuPosition.dockSide == MenuDockSide.LEFT
                        val anchorX = if (isLeft) pad + 10.dp.toPx() else size.width - pad - 10.dp.toPx()
                        val normalizedY = ((menuPosition.verticalBias + 1f) * 0.5f).coerceIn(0.08f, 0.92f)
                        val anchorY = pad + innerHeight * normalizedY

                        val previewRadius = 42.dp.toPx()
                        val startDeg = if (isLeft) -90f else 90f
                        drawArc(
                            color = obsidian.accentSoftBg,
                            startAngle = startDeg,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(anchorX - previewRadius, anchorY - previewRadius),
                            size = Size(previewRadius * 2f, previewRadius * 2f)
                        )
                        drawArc(
                            color = obsidian.accentColor,
                            startAngle = startDeg,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(anchorX - previewRadius, anchorY - previewRadius),
                            size = Size(previewRadius * 2f, previewRadius * 2f),
                            style = Stroke(width = 1.25.dp.toPx())
                        )

                        val pillW = 14.dp.toPx()
                        val pillH = 28.dp.toPx()
                        drawRoundRect(
                            color = obsidian.accentColor,
                            topLeft = Offset(anchorX - pillW * 0.5f, anchorY - pillH * 0.5f),
                            size = Size(pillW, pillH),
                            cornerRadius = CornerRadius(pillW * 0.5f, pillW * 0.5f)
                        )
                    }
                }

                // 5 Quick-Snap Vertical Presets
                val verticalSnapshots = listOf(
                    "Top" to -0.70f,
                    "Upper" to -0.35f,
                    "Center" to 0.0f,
                    "Lower" to 0.35f,
                    "Bottom" to 0.70f
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    verticalSnapshots.forEach { (label, targetBias) ->
                        val isNear = kotlin.math.abs(menuPosition.verticalBias - targetBias) < 0.14f
                        Surface(
                            onClick = { onUpdateMenuPosition(menuPosition.dockSide, targetBias) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (isNear) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isNear) obsidian.accentColor else obsidian.borderColor
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (isNear) obsidian.onAccentColor else obsidian.inkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 7.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MenuDockSide.entries.forEach { side ->
                        val selected = menuPosition.dockSide == side
                        Surface(
                            onClick = { onUpdateMenuPosition(side, menuPosition.verticalBias) },
                            shape = RoundedCornerShape(percent = 50),
                            color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(1.dp, if (selected) obsidian.accentColor else obsidian.borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dock_menu_${side.name.lowercase()}")
                        ) {
                            Text(
                                text = side.name,
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            )
                        }
                    }
                }

                Slider(
                    value = menuPosition.verticalBias,
                    onValueChange = { v -> onUpdateMenuPosition(menuPosition.dockSide, v) },
                    valueRange = -0.82f..0.82f,
                    colors = SliderDefaults.colors(
                        thumbColor = obsidian.accentColor,
                        activeTrackColor = obsidian.accentColor,
                        inactiveTrackColor = obsidian.borderColor
                    ),
                    modifier = Modifier.testTag("menu_vertical_offset_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Vertical Text Labels",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = obsidian.inkPrimary
                    )
                    Switch(
                        checked = showMenuBarText,
                        onCheckedChange = onToggleMenuBarText,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = obsidian.onAccentColor,
                            checkedTrackColor = obsidian.accentColor
                        ),
                        modifier = Modifier.testTag("menu_bar_text_toggle_switch")
                    )
                }
            }
        }

        // CARD 5: CLINIC PROFILE
        ObsidianBlockContainer(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(obsidian.accentSoftBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalHospital,
                            contentDescription = null,
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Clinic Profile",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = obsidian.inkPrimary
                    )
                }

                OutlinedTextField(
                    value = clinicProfile.doctorName,
                    onValueChange = { value -> onUpdateClinicProfile { it.copy(doctorName = value) } },
                    label = { Text("Doctor Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_doctor_name_input")
                )

                OutlinedTextField(
                    value = clinicProfile.signatureSealText,
                    onValueChange = { value -> onUpdateClinicProfile { it.copy(signatureSealText = value) } },
                    label = { Text("Seal / Registration Code") },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_seal_input")
                )

                OutlinedTextField(
                    value = clinicProfile.hospitalName,
                    onValueChange = { value -> onUpdateClinicProfile { it.copy(hospitalName = value) } },
                    label = { Text("Hospital Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_hospital_name_input")
                )

                OutlinedTextField(
                    value = clinicProfile.address,
                    onValueChange = { value -> onUpdateClinicProfile { it.copy(address = value) } },
                    label = { Text("Address") },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = clinicProfile.contact,
                    onValueChange = { value -> onUpdateClinicProfile { it.copy(contact = value) } },
                    label = { Text("Contact") },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // CARD 6: QUICK JUMP
        ObsidianBlockContainer(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwipeVertical,
                        contentDescription = null,
                        tint = obsidian.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Quick Jump",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = obsidian.inkPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppSection.entries.forEach { sec ->
                        val active = sec == AppSection.SETTINGS
                        Surface(
                            onClick = { onJumpToSection(sec) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (active) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(1.dp, if (active) obsidian.accentColor else obsidian.borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_jump_${sec.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                            ) {
                                Icon(
                                    imageVector = sec.tabIcon(),
                                    contentDescription = sec.displayTitle,
                                    tint = if (active) obsidian.onAccentColor else obsidian.inkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = sec.verticalTitle,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    color = if (active) obsidian.onAccentColor else obsidian.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // CARD 7: SERVERLESS MULTI-DEVICE VAULT SYNC STUDIO
        ServerlessSyncStudioCard(
            activeChannel = activeSyncChannel,
            onSelectChannel = onSelectSyncChannel,
            isLanSyncActive = isLanSyncActive,
            autoSyncDiscoveredPeers = autoSyncDiscoveredPeers,
            localDeviceName = localDeviceName,
            localNodeEndpoint = localNodeEndpoint,
            discoveredPeers = discoveredPeers,
            manualPeerIp = manualPeerIp,
            isSyncInProgress = isSyncInProgress,
            lastSyncSummary = lastSyncSummary,
            onToggleLanSyncActive = onToggleLanSyncActive,
            onToggleAutoSyncPeers = onToggleAutoSyncPeers,
            onBroadcastBeaconNow = onBroadcastBeaconNow,
            onSyncWithPeer = onSyncWithPeer,
            onManualPeerIpChange = onManualPeerIpChange,
            onSyncWithManualIp = onSyncWithManualIp,
            linkedVaultFileName = linkedVaultFileName,
            isVaultFileLinked = isVaultFileLinked,
            linkedFileAutoSync = linkedFileAutoSync,
            onLinkExistingVaultFile = onLinkExistingVaultFile,
            onCreateNewLinkedVaultFile = onCreateNewLinkedVaultFile,
            onUnlinkVaultFile = onUnlinkVaultFile,
            onToggleLinkedFileAutoSync = onToggleLinkedFileAutoSync,
            onPullAndMergeLinkedFileNow = onPullAndMergeLinkedFileNow,
            onPushToLinkedFileNow = onPushToLinkedFileNow,
            selectedQrScope = selectedQrScope,
            onSelectQrScope = onSelectQrScope,
            onOpenQrDeltaModal = onOpenQrDeltaModal,
            onImportQrFromImageFile = onImportQrFromImageFile
        )

        // CARD 8: CLIENT DATABASE IMPORT & EXPORT VAULT MANAGER
        ClientDatabaseManagerCard(
            selectedScope = selectedDatabaseScope,
            selectedImportMode = selectedImportMode,
            recordsCount = recordsCount,
            drugsCount = drugsCount,
            symptomsDxCount = symptomsDxCount,
            onSelectScope = onSelectDatabaseScope,
            onSelectImportMode = onSelectImportMode,
            onImportFromFile = onImportDatabaseFromFile,
            onExportToFile = onExportDatabaseToFile,
            onShareDatabase = onShareDatabase,
            onOpenRawDatabaseModal = onOpenRawDatabaseModal,
            onClearDatabaseScope = onClearDatabaseScope,
            onRestoreDefaultsScope = onRestoreDefaultsScope
        )
    }
}

@Composable
private fun ObsidianModeCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    bgColor: Color,
    textColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val shape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accentColor else obsidian.borderColor,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 10.dp)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) accentColor else textColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = textColor
            )
        }
    }
}
