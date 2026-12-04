package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.model.SymptomDiagnosisEntry
import com.example.ui.components.ObsidianBlockContainer
import com.example.ui.components.rememberResponsiveMenuPadding
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun SymptomsDxScreen(
    entries: List<SymptomDiagnosisEntry>,
    dockSide: MenuDockSide,
    searchVisible: Boolean,
    searchQuery: String,
    selectedCategory: String,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onEditEntry: (SymptomDiagnosisEntry) -> Unit,
    onApplyToPad: (SymptomDiagnosisEntry, Boolean, Boolean) -> Unit,
    onAddBlankRowClicked: () -> Unit,
    isDialogOpen: Boolean,
    editingEntry: SymptomDiagnosisEntry?,
    onDismissDialog: () -> Unit,
    onSaveEntry: (String?, String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val (startPad, endPad) = rememberResponsiveMenuPadding(dockSide)

    val categories = remember(entries) {
        listOf("ALL") + entries.map { it.categorySystem }.distinct()
    }

    val filteredEntries = remember(entries, searchQuery, selectedCategory) {
        entries.filter { item ->
            val matchesCategory = selectedCategory == "ALL" ||
                item.categorySystem.equals(selectedCategory, ignoreCase = true)
            val matchesQuery = searchQuery.isBlank() ||
                item.symptomCluster.contains(searchQuery, ignoreCase = true) ||
                item.diagnosisTitle.contains(searchQuery, ignoreCase = true) ||
                item.code.contains(searchQuery, ignoreCase = true) ||
                item.categorySystem.contains(searchQuery, ignoreCase = true) ||
                item.clinicalNotesAndProtocol.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }
    }

    val minTotalLedgerRows = 16
    val blankRowCount = (minTotalLedgerRows - filteredEntries.size).coerceAtLeast(5)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = startPad, end = endPad, top = 10.dp, bottom = 14.dp)
            .testTag("symptoms_dx_database_screen")
    ) {
        // Framed Obsidian Header Title "Symptoms & Diagnosis DB"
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
                    text = stringResource(R.string.title_symptoms_dx_db),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = obsidian.inkPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Text(
                text = "${filteredEntries.size} ICD protocols",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                color = obsidian.accentColor
            )
        }

        // Organ System Tag Filter Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            categories.forEach { cat ->
                val selected = cat == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelected(cat) },
                    shape = RoundedCornerShape(6.dp),
                    label = {
                        Text(
                            text = "#$cat",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = obsidian.accentColor,
                        selectedLabelColor = obsidian.onAccentColor,
                        containerColor = obsidian.blockSurface,
                        labelColor = obsidian.inkSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = obsidian.borderColor
                    )
                )
            }
        }

        // Instant Search Bar
        if (searchVisible) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        "Search symptoms (C/o), diagnosis (Dx), ICD-10 code, or organ system...",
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
                    .padding(top = 8.dp)
                    .testTag("symptoms_dx_search_input")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 4-Column Ruled Obsidian Symptoms & Diagnosis Database Table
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
                    LedgerHeaderCell(text = "ICD / SYSTEM", weight = 0.85f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "SYMPTOMS (C/o)", weight = 1.2f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "DIAGNOSIS (Dx)", weight = 1.05f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "CLINICAL & APPLY", weight = 1.15f)
                }

                HorizontalDivider(thickness = 1.2.dp, color = obsidian.gridLineColor)

                val columnRuleColor = obsidian.gridLineColor
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val totalW = 0.85f + 1.2f + 1.05f + 1.15f
                            val x1 = size.width * (0.85f / totalW)
                            val x2 = size.width * ((0.85f + 1.2f) / totalW)
                            val x3 = size.width * ((0.85f + 1.2f + 1.05f) / totalW)
                            drawLine(columnRuleColor, Offset(x1, 0f), Offset(x1, size.height), strokeWidth = 1.dp.toPx())
                            drawLine(columnRuleColor, Offset(x2, 0f), Offset(x2, size.height), strokeWidth = 1.dp.toPx())
                            drawLine(columnRuleColor, Offset(x3, 0f), Offset(x3, size.height), strokeWidth = 1.dp.toPx())
                        }
                        .testTag("symptoms_dx_table")
                ) {
                    itemsIndexed(filteredEntries, key = { _, item -> item.id }, contentType = { _, _ -> "symptom_dx_row" }) { index, entry ->
                        val rowBg = if (index % 2 == 0) {
                            Color.Transparent
                        } else {
                            obsidian.elevatedSurface.copy(alpha = 0.45f)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .clickable { onEditEntry(entry) }
                                .testTag("symptom_dx_row_${entry.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Column 1: ICD-10 Code & Organ System
                            LedgerDataCell(weight = 0.85f) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = obsidian.accentSoftBg,
                                    border = BorderStroke(0.8.dp, obsidian.accentColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = entry.code,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = obsidian.accentColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = entry.categorySystem,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LedgerVerticalDivider()

                            // Column 2: Presenting Symptoms Cluster (C/o)
                            LedgerDataCell(weight = 1.2f) {
                                Text(
                                    text = entry.symptomCluster,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LedgerVerticalDivider()

                            // Column 3: Associated Diagnosis (Dx)
                            LedgerDataCell(weight = 1.05f) {
                                Text(
                                    text = entry.diagnosisTitle,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LedgerVerticalDivider()

                            // Column 4: Clinical Protocol + 1-Tap Apply to C/o & Dx on Home Pad
                            LedgerDataCell(weight = 1.15f) {
                                Text(
                                    text = entry.clinicalNotesAndProtocol,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SmallObsidianActionPill(
                                        label = "+C/o",
                                        onClick = { onApplyToPad(entry, true, false) },
                                        testTag = "apply_co_${entry.id}"
                                    )
                                    SmallObsidianActionPill(
                                        label = "+Dx",
                                        onClick = { onApplyToPad(entry, false, true) },
                                        testTag = "apply_dx_${entry.id}"
                                    )
                                    SmallObsidianActionPill(
                                        label = "Both",
                                        highlighted = true,
                                        onClick = { onApplyToPad(entry, true, true) },
                                        testTag = "apply_both_${entry.id}"
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.8.dp, color = obsidian.gridLineColor)
                    }

                    // Blank ruled ledger rows extending to bottom of sheet
                    items(blankRowCount) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clickable { onAddBlankRowClicked() }
                        ) {
                            Box(modifier = Modifier.weight(0.85f).fillMaxHeight())
                            LedgerVerticalDivider()
                            Box(modifier = Modifier.weight(1.2f).fillMaxHeight())
                            LedgerVerticalDivider()
                            Box(modifier = Modifier.weight(1.05f).fillMaxHeight())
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
        SymptomDxEditorDialog(
            initialEntry = editingEntry,
            onDismiss = onDismissDialog,
            onSave = onSaveEntry,
            onApplyBothToPad = editingEntry?.let { item ->
                {
                    onDismissDialog()
                    onApplyToPad(item, true, true)
                }
            }
        )
    }
}

@Composable
private fun SmallObsidianActionPill(
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val obsidian = LocalObsidianTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        color = if (highlighted) obsidian.accentColor else obsidian.elevatedSurface,
        border = BorderStroke(0.8.dp, if (highlighted) obsidian.accentColor else obsidian.borderColor),
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = if (highlighted) obsidian.onAccentColor else obsidian.inkPrimary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SymptomDxEditorDialog(
    initialEntry: SymptomDiagnosisEntry?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String, String) -> Unit,
    onApplyBothToPad: (() -> Unit)?
) {
    val obsidian = LocalObsidianTheme.current
    var code by remember(initialEntry) { mutableStateOf(initialEntry?.code ?: "J06.9") }
    var category by remember(initialEntry) { mutableStateOf(initialEntry?.categorySystem ?: "Respiratory") }
    var symptoms by remember(initialEntry) { mutableStateOf(initialEntry?.symptomCluster ?: "") }
    var diagnosis by remember(initialEntry) { mutableStateOf(initialEntry?.diagnosisTitle ?: "") }
    var protocol by remember(initialEntry) { mutableStateOf(initialEntry?.clinicalNotesAndProtocol ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialEntry == null) "Add Symptom & Diagnosis" else "Edit Protocol (${initialEntry.code})",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("ICD-10 Code") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Organ System") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                }
                OutlinedTextField(
                    value = symptoms,
                    onValueChange = { symptoms = it },
                    label = { Text("Presenting Symptoms Cluster (C/o)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text("Clinical Diagnosis Title (Dx)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = protocol,
                    onValueChange = { protocol = it },
                    label = { Text("Workup & Suggested Rx Protocol") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (onApplyBothToPad != null) {
                    TextButton(
                        onClick = onApplyBothToPad,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Apply C/o & Dx to Home Pad")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialEntry?.id,
                        code,
                        symptoms,
                        diagnosis,
                        category,
                        protocol
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = obsidian.accentColor,
                    contentColor = obsidian.onAccentColor
                )
            ) {
                Text("Save Entry", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
