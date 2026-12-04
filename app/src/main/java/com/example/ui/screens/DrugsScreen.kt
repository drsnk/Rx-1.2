package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Clear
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
import com.example.model.DrugItem
import com.example.model.MenuDockSide
import com.example.ui.components.ObsidianBlockContainer
import com.example.ui.components.rememberResponsiveMenuPadding
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

@Composable
fun DrugsScreen(
    drugs: List<DrugItem>,
    dockSide: MenuDockSide,
    searchVisible: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onEditDrug: (DrugItem) -> Unit,
    onSendDrugToRxPad: (DrugItem) -> Unit,
    onAddBlankRowClicked: () -> Unit,
    isDialogOpen: Boolean,
    editingDrug: DrugItem?,
    onDismissDialog: () -> Unit,
    onSaveDrug: (String?, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val (startPad, endPad) = rememberResponsiveMenuPadding(dockSide)

    val filteredDrugs = remember(drugs, searchQuery) {
        if (searchQuery.isBlank()) drugs
        else drugs.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.strengthAndForm.contains(searchQuery, ignoreCase = true) ||
                it.categoryAndNotes.contains(searchQuery, ignoreCase = true) ||
                it.defaultDosage.contains(searchQuery, ignoreCase = true)
        }
    }

    val minTotalLedgerRows = 18
    val blankRowCount = (minTotalLedgerRows - filteredDrugs.size).coerceAtLeast(6)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = startPad, end = endPad, top = 10.dp, bottom = 14.dp)
            .testTag("drug_directory_screen")
    ) {
        // Framed Obsidian Header Title "Drug Directory"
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
                    text = stringResource(R.string.title_drug_directory),
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = obsidian.inkPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Text(
                text = "${filteredDrugs.size} formulary items",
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
                        "Search drug name, strength, dosage, or class...",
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
                    .testTag("drugs_search_input")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4-Column Ruled Obsidian Formulary Table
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
                    LedgerHeaderCell(text = "DRUG NAME", weight = 1.05f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "STRENGTH / FORM", weight = 0.95f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "STANDARD DOSAGE", weight = 1.0f)
                    LedgerVerticalDivider()
                    LedgerHeaderCell(text = "CLASS & RX ACTION", weight = 1.15f)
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
                        .testTag("drug_directory_table")
                ) {
                    itemsIndexed(filteredDrugs, key = { _, item -> item.id }, contentType = { _, _ -> "drug_row" }) { index, drug ->
                        val rowBg = if (index % 2 == 0) {
                            Color.Transparent
                        } else {
                            obsidian.elevatedSurface.copy(alpha = 0.45f)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .clickable { onEditDrug(drug) }
                                .testTag("drug_row_${drug.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LedgerDataCell(weight = 1.05f) {
                                Text(
                                    text = drug.name,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "[[${drug.id}]]",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.accentColor
                                )
                            }
                            LedgerVerticalDivider()

                            LedgerDataCell(weight = 0.95f) {
                                Text(
                                    text = drug.strengthAndForm,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = obsidian.inkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LedgerVerticalDivider()

                            LedgerDataCell(weight = 1.0f) {
                                Text(
                                    text = drug.defaultDosage,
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
                                        text = drug.categoryAndNotes,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        color = obsidian.inkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onSendDrugToRxPad(drug) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("add_drug_to_rx_${drug.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AddBox,
                                            contentDescription = "Add drug to Home Rx pad",
                                            tint = obsidian.accentColor,
                                            modifier = Modifier.size(17.dp)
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
        DrugEditorDialog(
            initialDrug = editingDrug,
            onDismiss = onDismissDialog,
            onSave = onSaveDrug,
            onSendToRx = editingDrug?.let { item ->
                {
                    onDismissDialog()
                    onSendDrugToRxPad(item)
                }
            }
        )
    }
}

@Composable
private fun DrugEditorDialog(
    initialDrug: DrugItem?,
    onDismiss: () -> Unit,
    onSave: (String?, String, String, String, String) -> Unit,
    onSendToRx: (() -> Unit)?
) {
    val obsidian = LocalObsidianTheme.current
    var name by remember(initialDrug) { mutableStateOf(initialDrug?.name ?: "") }
    var strength by remember(initialDrug) { mutableStateOf(initialDrug?.strengthAndForm ?: "500 mg Tablet") }
    var dosage by remember(initialDrug) { mutableStateOf(initialDrug?.defaultDosage ?: "1 tab BD x 5 days") }
    var category by remember(initialDrug) { mutableStateOf(initialDrug?.categoryAndNotes ?: "Clinical Formulary • In Stock") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialDrug == null) "Add Formulary Drug" else "Edit Drug (${initialDrug.id})",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Drug / Generic Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = strength,
                    onValueChange = { strength = it },
                    label = { Text("Strength & Form") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Standard Dosage Regimen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Therapeutic Class & Stock Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (onSendToRx != null) {
                    TextButton(
                        onClick = onSendToRx,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddBox,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Append to Home Prescription Pad")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialDrug?.id,
                        name,
                        strength,
                        dosage,
                        category
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = obsidian.accentColor,
                    contentColor = obsidian.onAccentColor
                )
            ) {
                Text("Save Drug", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
