package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DatabaseExportFormat
import com.example.model.DatabaseImportMode
import com.example.model.DatabaseScope
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun DatabaseHeaderQuickActions(
    scope: DatabaseScope,
    countText: String,
    onImportFileClicked: (DatabaseScope) -> Unit,
    onExportFileClicked: (DatabaseScope, DatabaseExportFormat) -> Unit,
    onOpenRawEditorClicked: (DatabaseScope) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = countText,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            color = obsidian.accentColor,
            maxLines = 1
        )

        Surface(
            onClick = { onImportFileClicked(scope) },
            shape = RoundedCornerShape(5.dp),
            color = obsidian.elevatedSurface,
            border = BorderStroke(1.dp, obsidian.borderColor),
            modifier = Modifier.testTag("quick_import_${scope.name.lowercase()}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FileUpload,
                    contentDescription = "Import ${scope.shortLabel}",
                    tint = obsidian.accentColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Import",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = obsidian.inkPrimary
                )
            }
        }

        Surface(
            onClick = { onExportFileClicked(scope, DatabaseExportFormat.JSON) },
            shape = RoundedCornerShape(5.dp),
            color = obsidian.elevatedSurface,
            border = BorderStroke(1.dp, obsidian.borderColor),
            modifier = Modifier.testTag("quick_export_${scope.name.lowercase()}")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FileDownload,
                    contentDescription = "Export ${scope.shortLabel}",
                    tint = obsidian.accentColor,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = "Export",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = obsidian.inkPrimary
                )
            }
        }

        Surface(
            onClick = { onOpenRawEditorClicked(scope) },
            shape = RoundedCornerShape(5.dp),
            color = obsidian.accentSoftBg,
            border = BorderStroke(1.dp, obsidian.accentColor.copy(alpha = 0.5f)),
            modifier = Modifier.testTag("quick_raw_${scope.name.lowercase()}")
        ) {
            Text(
                text = "CSV/JSON",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = obsidian.accentColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun ClientDatabaseManagerCard(
    selectedScope: DatabaseScope,
    selectedImportMode: DatabaseImportMode,
    recordsCount: Int,
    drugsCount: Int,
    symptomsDxCount: Int,
    onSelectScope: (DatabaseScope) -> Unit,
    onSelectImportMode: (DatabaseImportMode) -> Unit,
    onImportFromFile: (DatabaseScope) -> Unit,
    onExportToFile: (DatabaseScope, DatabaseExportFormat) -> Unit,
    onShareDatabase: (DatabaseScope, DatabaseExportFormat) -> Unit,
    onOpenRawDatabaseModal: (DatabaseScope, DatabaseExportFormat) -> Unit,
    onClearDatabaseScope: (DatabaseScope) -> Unit,
    onRestoreDefaultsScope: (DatabaseScope) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current

    ObsidianBlockContainer(
        modifier = modifier
            .fillMaxWidth()
            .testTag("client_database_manager_card"),
        shape = RoundedCornerShape(8.dp),
        elevated = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(obsidian.accentSoftBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Storage,
                        contentDescription = null,
                        tint = obsidian.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Client Database Import & Export",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = obsidian.inkPrimary
                    )
                    Text(
                        text = "Import or export custom client JSON & CSV databases for any clinic",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = obsidian.inkSecondary
                    )
                }
            }

            // Live Vault Counts Summary Strip
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = obsidian.pageBackground,
                border = BorderStroke(1.dp, obsidian.borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ACTIVE VAULT:",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = obsidian.inkSecondary
                    )
                    Text(
                        text = "Records: $recordsCount • Drugs: $drugsCount • Dx & C/o: $symptomsDxCount",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = obsidian.accentColor
                    )
                }
            }

            // Step 1: Select Target Database Scope
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "1. Target Database Table / Vault Bundle",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = obsidian.inkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DatabaseScope.entries.forEach { scope ->
                        val selected = scope == selectedScope
                        Surface(
                            onClick = { onSelectScope(scope) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) obsidian.accentColor else obsidian.borderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("db_scope_${scope.name.lowercase()}")
                        ) {
                            Text(
                                text = scope.shortLabel,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Selected: ${selectedScope.displayTitle}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = obsidian.inkSecondary
                )
            }

            // Step 2: Select Import Mode (Merge vs Replace)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "2. When Importing Client Database",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = obsidian.inkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DatabaseImportMode.entries.forEach { mode ->
                        val selected = mode == selectedImportMode
                        Surface(
                            onClick = { onSelectImportMode(mode) },
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) obsidian.accentSoftBg else obsidian.elevatedSurface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) obsidian.accentColor else obsidian.borderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("db_import_mode_${mode.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (selected) obsidian.accentColor else obsidian.inkPrimary
                                )
                                Text(
                                    text = mode.description,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = obsidian.borderColor)

            // Primary Import & Export File Buttons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onImportFromFile(selectedScope) },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = obsidian.accentColor,
                            contentColor = obsidian.onAccentColor
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_import_db_file_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Import File (.JSON/.CSV)",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { onExportToFile(selectedScope, DatabaseExportFormat.JSON) },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = obsidian.elevatedSurface,
                            contentColor = obsidian.inkPrimary
                        ),
                        border = BorderStroke(1.dp, obsidian.accentColor),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_export_db_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FileDownload,
                            contentDescription = null,
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Export JSON File",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                }

                // Secondary Row: Export CSV (when individual table selected), Paste/Edit Raw, & Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedScope.supportsCsv) {
                        OutlinedButton(
                            onClick = { onExportToFile(selectedScope, DatabaseExportFormat.CSV) },
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, obsidian.borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_export_db_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FileDownload,
                                contentDescription = null,
                                tint = obsidian.accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Export CSV",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = obsidian.inkPrimary,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onOpenRawDatabaseModal(selectedScope, DatabaseExportFormat.JSON) },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, obsidian.borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_paste_raw_db_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null,
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Paste / Raw Data",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = obsidian.inkPrimary,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = { onShareDatabase(selectedScope, DatabaseExportFormat.JSON) },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, obsidian.borderColor),
                        modifier = Modifier.testTag("settings_share_db_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share Database",
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = obsidian.inkPrimary
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = obsidian.borderColor)

            // Step 3: Client Vault Preset (Start Blank vs Restore Default Clinical Catalog)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "3. Client Vault Presets",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = obsidian.inkPrimary
                    )
                    Text(
                        text = "Target: ${selectedScope.shortLabel}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = obsidian.accentColor
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { onClearDatabaseScope(selectedScope) },
                        shape = RoundedCornerShape(6.dp),
                        color = obsidian.elevatedSurface,
                        border = BorderStroke(1.dp, obsidian.borderColor),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_clear_blank_db_button")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = obsidian.inkSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Start Blank",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Clear ${selectedScope.shortLabel} for a fresh client database",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                color = obsidian.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { onRestoreDefaultsScope(selectedScope) },
                        shape = RoundedCornerShape(6.dp),
                        color = obsidian.elevatedSurface,
                        border = BorderStroke(1.dp, obsidian.accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_restore_default_db_button")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Restore,
                                    contentDescription = null,
                                    tint = obsidian.accentColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Restore Default",
                                    fontFamily = SpaceGroteskFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = obsidian.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Reload built-in ${selectedScope.shortLabel} catalog",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                color = obsidian.inkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RawDatabaseEditorDialog(
    scope: DatabaseScope,
    format: DatabaseExportFormat,
    importMode: DatabaseImportMode,
    rawText: String,
    onTextChange: (String) -> Unit,
    onSwitchFormat: (DatabaseExportFormat) -> Unit,
    onSelectImportMode: (DatabaseImportMode) -> Unit,
    onApplyImport: () -> Unit,
    onCopySuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val obsidian = LocalObsidianTheme.current
    @Suppress("DEPRECATION")
    val clipboardManager = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = obsidian.blockSurface,
        titleContentColor = obsidian.inkPrimary,
        textContentColor = obsidian.inkPrimary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Database Raw Inspector (${scope.shortLabel})",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = obsidian.inkPrimary
                )
                Text(
                    text = "Copy exported data or paste your own JSON / CSV rows below to import",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    color = obsidian.inkSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Format & Clipboard Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DatabaseExportFormat.entries.forEach { fmt ->
                            if (fmt == DatabaseExportFormat.CSV && !scope.supportsCsv) return@forEach
                            val selected = fmt == format
                            Surface(
                                onClick = { onSwitchFormat(fmt) },
                                shape = RoundedCornerShape(5.dp),
                                color = if (selected) obsidian.accentColor else obsidian.elevatedSurface,
                                border = BorderStroke(1.dp, if (selected) obsidian.accentColor else obsidian.borderColor)
                            ) {
                                Text(
                                    text = fmt.label,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = if (selected) obsidian.onAccentColor else obsidian.inkPrimary,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(rawText))
                                onCopySuccess()
                            },
                            shape = RoundedCornerShape(5.dp),
                            color = obsidian.elevatedSurface,
                            border = BorderStroke(1.dp, obsidian.borderColor),
                            modifier = Modifier.testTag("raw_db_copy_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = obsidian.accentColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Copy",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkPrimary
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                clipboardManager.getText()?.text?.let { clip ->
                                    if (clip.isNotBlank()) {
                                        onTextChange(clip)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(5.dp),
                            color = obsidian.elevatedSurface,
                            border = BorderStroke(1.dp, obsidian.borderColor),
                            modifier = Modifier.testTag("raw_db_paste_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = "Paste",
                                    tint = obsidian.accentColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Paste",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkPrimary
                                )
                            }
                        }
                    }
                }

                // Import mode toggle pills inside modal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DatabaseImportMode.entries.forEach { mode ->
                        val selected = mode == importMode
                        Surface(
                            onClick = { onSelectImportMode(mode) },
                            shape = RoundedCornerShape(5.dp),
                            color = if (selected) obsidian.accentSoftBg else obsidian.pageBackground,
                            border = BorderStroke(1.dp, if (selected) obsidian.accentColor else obsidian.borderColor),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = mode.label,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (selected) obsidian.accentColor else obsidian.inkSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = rawText,
                    onValueChange = onTextChange,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = obsidian.inkPrimary
                    ),
                    minLines = 10,
                    maxLines = 14,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .testTag("raw_database_editor_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onApplyImport,
                colors = ButtonDefaults.buttonColors(
                    containerColor = obsidian.accentColor,
                    contentColor = obsidian.onAccentColor
                ),
                modifier = Modifier.testTag("raw_db_apply_import_button")
            ) {
                Text(
                    text = "Import & Apply (${importMode.label})",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = obsidian.inkSecondary)
            }
        }
    )
}
