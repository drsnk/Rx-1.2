package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MenuDockSide
import com.example.model.PatientRecord
import com.example.ui.components.ObsidianBlockContainer
import com.example.ui.components.rememberResponsiveMenuPadding
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun RecordsScreen(
    records: List<PatientRecord>,
    dockSide: MenuDockSide,
    searchVisible: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onEditRecord: (PatientRecord) -> Unit,
    onLoadRecordToPad: (PatientRecord) -> Unit,
    onAddBlankRowClicked: () -> Unit,
    isDialogOpen: Boolean,
    editingRecord: PatientRecord?,
    onDismissDialog: () -> Unit,
    onSaveRecord: (String?, String, String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val (startPad, endPad) = rememberResponsiveMenuPadding(dockSide)

    val filteredRecords = remember(records, searchQuery) {
        if (searchQuery.isBlank()) records
        else records.filter {
            it.patientName.contains(searchQuery, ignoreCase = true) ||
                it.diagnosis.contains(searchQuery, ignoreCase = true) ||
                it.prescriptionSummary.contains(searchQuery, ignoreCase = true) ||
                it.id.contains(searchQuery, ignoreCase = true)
        }
    }

    val minTotalLedgerRows = 18
    val blankRowCount = (minTotalLedgerRows - filteredRecords.size).coerceAtLeast(6)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = startPad, end = endPad, top = 10.dp, bottom = 14.dp)
            .testTag("patient_records_screen")
    ) {
        // Framed Obsidian Page Header Title "Patient Records"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = obsidian.blockSurface,
                border = BorderStroke(1.dp, obsidian.borderColor)
            ) {
                Text(
                    text = stringResource(R.string.title_patient_records),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = obsidian.inkPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Text(
                text = "${filteredRecords.size} notes",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = obsidian.accentColor
            )
        }

        // Instant Search Bar
        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        "Filter vault records by patient, ID, Dx, or Rx...",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = obsidian.accentColor
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Clear search"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .testTag("records_search_input")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4-Column Ruled Obsidian Dataview Ledger Table
        ObsidianBlockContainer(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // 4-Column Table Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .background(obsidian.elevatedSurface)
                ) {
                    LedgerHeaderCell(text = "PATIENT / ID", weight = 1.05f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "DATE & VITALS", weight = 0.95f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "DIAGNOSIS (Dx)", weight = 1.0f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "PRESCRIPTION (Rx)", weight = 1.15f)
                }

                HorizontalDivider(thickness = 1.2.dp, color = obsidian.gridLineColor)

                val columnRuleColor = obsidian.gridLineColor
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val totalW = 1.05f + 0.95f + 1.0f + 1.15f
                            val x1 = size.width * (1.05f / totalW)
                            val x2 = size.width * ((1.05f + 0.95f) / totalW)
                            val x3 = size.width * ((1.05f + 0.95f + 1.0f) / totalW)
                            drawLine(columnRuleColor, Offset(x1, 0f), Offset(x1, size.height), strokeWidth = 1.dp.toPx())
                            drawLine(columnRuleColor, Offset(x2, 0f), Offset(x2, size.height), strokeWidth = 1.dp.toPx())
                            drawLine(columnRuleColor, Offset(x3, 0f), Offset(x3, size.height), strokeWidth = 1.dp.toPx())
                        }
                        .testTag("patient_records_table")
                ) {
                    itemsIndexed(filteredRecords, key = { _, item -> item.id }, contentType = { _, _ -> "record_row" }) { index, record ->
                        val rowBg = if (index % 2 == 0) {
                            Color.Transparent
                        } else {
                            obsidian.elevatedSurface.copy(alpha = 0.45f)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .clickable { onEditRecord(record) }
                                .testTag("record_row_${record.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LedgerDataCell(weight = 1.05f) {
                                Text(
                                    text = record.patientName,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${record.id} • ${record.ageGender}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.accentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LedgerVerticalDivider()

                            LedgerDataCell(weight = 0.95f) {
                                Text(
                                    text = record.date,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = record.vitalsSummary,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LedgerVerticalDivider()

                            LedgerDataCell(weight = 1.0f) {
                                Text(
                                    text = record.diagnosis,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LedgerVerticalDivider()

                            LedgerDataCell(weight = 1.15f) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = record.prescriptionSummary,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        color = obsidian.inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onLoadRecordToPad(record) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("load_record_to_pad_${record.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FileUpload,
                                            contentDescription = "Load record to Home Pad",
                                            tint = obsidian.accentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = obsidian.gridLineColor)
                    }

                    // Empty ruled ledger lines matching the wireframe sheet
                    items(blankRowCount) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clickable { onAddBlankRowClicked() }
                        ) {
                            Box(modifier = Modifier.weight(1.05f).fillMaxHeight())
                            LedgerVerticalDivider()
                            Box(modifier = Modifier.weight(0.95f).fillMaxHeight())
                            LedgerVerticalDivider()
                            Box(modifier = Modifier.weight(1.0f).fillMaxHeight())
                            LedgerVerticalDivider()
                            Box(modifier = Modifier.weight(1.15f).fillMaxHeight())
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = obsidian.gridLineColor)
                    }
                }
            }
        }
    }

    if (isDialogOpen) {
        RecordEditorDialog(
            initialRecord = editingRecord,
            onDismiss = onDismissDialog,
            onSave = onSaveRecord,
            onLoadToPad = editingRecord?.let { rec ->
                {
                    onDismissDialog()
                    onLoadRecordToPad(rec)
                }
            }
        )
    }
}

@Composable
fun RowScope.LedgerHeaderCell(
    text: String,
    weight: Float
) {
    val obsidian = LocalObsidianTheme.current
    Box(
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.5.sp,
            color = obsidian.inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RowScope.LedgerDataCell(
    weight: Float,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.Center
    ) {
        content()
    }
}

@Composable
fun LedgerVerticalDivider() {
    val obsidian = LocalObsidianTheme.current
    VerticalDivider(
        modifier = Modifier.fillMaxHeight(),
        thickness = 0.8.dp,
        color = obsidian.gridLineColor
    )
}

@Composable
private fun RecordEditorDialog(
    initialRecord: PatientRecord?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String, String) -> Unit,
    onLoadToPad: (() -> Unit)?
) {
    val obsidian = LocalObsidianTheme.current
    var patientName by remember(initialRecord) { mutableStateOf(initialRecord?.patientName ?: "") }
    var ageGender by remember(initialRecord) { mutableStateOf(initialRecord?.ageGender ?: "32y / F") }
    var date by remember(initialRecord) { mutableStateOf(initialRecord?.date ?: "2026-12-03") }
    var vitals by remember(initialRecord) { mutableStateOf(initialRecord?.vitalsSummary ?: "120/78 • 74bpm • 99%") }
    var diagnosis by remember(initialRecord) { mutableStateOf(initialRecord?.diagnosis ?: "") }
    var prescription by remember(initialRecord) { mutableStateOf(initialRecord?.prescriptionSummary ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialRecord == null) "Add Patient Record" else "Edit Record (${initialRecord.id})",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = patientName,
                    onValueChange = { patientName = it },
                    label = { Text("Patient Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageGender,
                        onValueChange = { ageGender = it },
                        label = { Text("Age / Gender") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = vitals,
                    onValueChange = { vitals = it },
                    label = { Text("Vitals Summary") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text("Diagnosis (Dx)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prescription,
                    onValueChange = { prescription = it },
                    label = { Text("Prescription (Rx)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (onLoadToPad != null) {
                    TextButton(
                        onClick = onLoadToPad,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open in Home Prescription Pad")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialRecord?.id,
                        patientName,
                        ageGender,
                        date,
                        vitals,
                        diagnosis,
                        prescription
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = obsidian.accentColor,
                    contentColor = obsidian.onAccentColor
                )
            ) {
                Text("Save Record", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
