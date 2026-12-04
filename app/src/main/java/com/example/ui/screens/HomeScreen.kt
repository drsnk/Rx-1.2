package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ClinicalSuggestionEngine
import com.example.model.ClinicProfile
import com.example.model.DrugItem
import com.example.model.MenuDockSide
import com.example.model.PatientRecord
import com.example.model.PrescriptionFormState
import com.example.model.PrescriptionPageSize
import com.example.model.SymptomDiagnosisEntry
import com.example.model.TemperatureUnit
import com.example.ui.components.ObsidianBlockContainer
import com.example.ui.components.rememberResponsiveMenuPadding
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    formState: PrescriptionFormState,
    clinicProfile: ClinicProfile,
    temperatureUnit: TemperatureUnit,
    printPageSize: PrescriptionPageSize = PrescriptionPageSize.A4,
    dockSide: MenuDockSide,
    allRecords: List<PatientRecord>,
    quickDrugs: List<DrugItem>,
    quickSymptomsDx: List<SymptomDiagnosisEntry>,
    searchVisible: Boolean,
    searchQuery: String,
    showGridLines: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onUpdateForm: ((PrescriptionFormState) -> PrescriptionFormState) -> Unit,
    onSaveToRecords: () -> Unit,
    onPrintPrescription: () -> Unit = {},
    onLoadRecordToPad: (PatientRecord) -> Unit,
    onQuickAddDrug: (DrugItem) -> Unit,
    onApplySymptomDx: (SymptomDiagnosisEntry, Boolean, Boolean) -> Unit,
    onAppendSymptomSuggestion: (String) -> Unit = {},
    onAppendPrescriptionSuggestion: (String) -> Unit = {},
    onAppendLabWorkSuggestion: (String) -> Unit = {},
    onApplySmartClinicalBundle: (SymptomDiagnosisEntry, List<String>, List<String>) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val scrollState = rememberScrollState()
    val (startPad, endPad) = rememberResponsiveMenuPadding(dockSide)

    var isLogicEngineExpanded by remember { mutableStateOf(false) }

    val suggestionReport = remember(
        isLogicEngineExpanded,
        formState.chiefComplaint,
        formState.diagnosis,
        formState.prescription,
        formState.labWorks,
        formState.age,
        formState.gender,
        formState.weight,
        formState.bp,
        formState.hr,
        formState.temp,
        formState.spo2,
        temperatureUnit,
        quickSymptomsDx,
        quickDrugs
    ) {
        ClinicalSuggestionEngine.evaluate(
            form = formState,
            temperatureUnit = temperatureUnit,
            symptomsDxDatabase = if (isLogicEngineExpanded) quickSymptomsDx else quickSymptomsDx.take(40),
            drugDirectory = if (isLogicEngineExpanded) quickDrugs else quickDrugs.take(15)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = startPad, end = endPad, top = 10.dp, bottom = 14.dp)
            .testTag("home_prescription_screen"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // COMBINED VAULT SEARCH PANEL (Searches across ALL data entries regardless of class: Records, Drugs, Symptoms & Dx)
        if (searchVisible) {
            CombinedAllDataSearchPanel(
                query = searchQuery,
                allRecords = allRecords,
                allDrugs = quickDrugs,
                allSymptomsDx = quickSymptomsDx,
                onQueryChange = onSearchQueryChange,
                onCloseSearch = onCloseSearch,
                onSelectRecord = onLoadRecordToPad,
                onSelectDrug = onQuickAddDrug,
                onSelectSymptomDx = onApplySymptomDx,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            )
        }

        // TOP VITALS & PATIENT HEADER (Spacious 2-Column Layout with Permanent Clinical Units)
        ObsidianBlockContainer(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (obsidian.config.showFrontmatterHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PROPERTIES • PATIENT VITALS",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = obsidian.accentColor
                        )
                        Text(
                            text = "Temp: ${temperatureUnit.symbol}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = obsidian.inkSecondary
                        )
                    }
                }

                // Row 1: Full-width Patient Name so long names are never cut off
                InlineVitalsField(
                    label = stringResource(R.string.label_name),
                    value = formState.patientName,
                    placeholder = "Enter full patient name",
                    permanentUnit = null,
                    onValueChange = { value -> onUpdateForm { it.copy(patientName = value) } },
                    testTag = "input_patient_name",
                    modifier = Modifier.fillMaxWidth()
                )

                // Row 2: Gender field with 3 selection buttons (Male, Female, Other) to input selection into the field
                GenderSelectionVitalsField(
                    label = stringResource(R.string.label_gender),
                    value = formState.gender,
                    onSelectGender = { selectedGender ->
                        onUpdateForm { it.copy(gender = selectedGender) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Row 3: Date & Contact (Phone / Email)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InlineVitalsField(
                        label = stringResource(R.string.label_date),
                        value = formState.date,
                        placeholder = "YYYY-MM-DD",
                        permanentUnit = null,
                        onValueChange = { value -> onUpdateForm { it.copy(date = value) } },
                        testTag = "input_date",
                        modifier = Modifier.weight(0.92f)
                    )
                    InlineVitalsField(
                        label = stringResource(R.string.label_contact),
                        value = formState.contact,
                        placeholder = "Phone / Contact",
                        permanentUnit = null,
                        onValueChange = { value -> onUpdateForm { it.copy(contact = value) } },
                        testTag = "input_contact",
                        modifier = Modifier.weight(1.08f)
                    )
                }

                // Row 4: Full-width Patient Address
                InlineVitalsField(
                    label = stringResource(R.string.label_address),
                    value = formState.address,
                    placeholder = "Enter patient residential address",
                    permanentUnit = null,
                    onValueChange = { value -> onUpdateForm { it.copy(address = value) } },
                    testTag = "input_address",
                    modifier = Modifier.fillMaxWidth()
                )

                // Row 5: Age (permanent "yrs") & Weight (permanent "kg")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InlineVitalsField(
                        label = stringResource(R.string.label_age),
                        value = formState.age,
                        placeholder = "0",
                        permanentUnit = "yrs",
                        onValueChange = { value -> onUpdateForm { it.copy(age = value) } },
                        testTag = "input_age",
                        modifier = Modifier.weight(1f)
                    )
                    InlineVitalsField(
                        label = stringResource(R.string.label_weight),
                        value = formState.weight,
                        placeholder = "0.0",
                        permanentUnit = "kg",
                        onValueChange = { value -> onUpdateForm { it.copy(weight = value) } },
                        testTag = "input_weight",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 4: BP (permanent "mmHg") & HR (permanent "bpm")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InlineVitalsField(
                        label = stringResource(R.string.label_bp),
                        value = formState.bp,
                        placeholder = "120/80",
                        permanentUnit = "mmHg",
                        onValueChange = { value -> onUpdateForm { it.copy(bp = value) } },
                        testTag = "input_bp",
                        modifier = Modifier.weight(1.08f)
                    )
                    InlineVitalsField(
                        label = stringResource(R.string.label_hr),
                        value = formState.hr,
                        placeholder = "72",
                        permanentUnit = "bpm",
                        onValueChange = { value -> onUpdateForm { it.copy(hr = value) } },
                        testTag = "input_hr",
                        modifier = Modifier.weight(0.92f)
                    )
                }

                // Row 5: Temp (permanent "°F" or "°C" from Settings) & SpO2 (permanent "%")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InlineVitalsField(
                        label = stringResource(R.string.label_temp),
                        value = formState.temp,
                        placeholder = if (temperatureUnit == TemperatureUnit.FAHRENHEIT) "98.6" else "37.0",
                        permanentUnit = temperatureUnit.symbol,
                        onValueChange = { value -> onUpdateForm { it.copy(temp = value) } },
                        testTag = "input_temp",
                        modifier = Modifier.weight(1.05f)
                    )
                    InlineVitalsField(
                        label = stringResource(R.string.label_spo2),
                        value = formState.spo2,
                        placeholder = "99",
                        permanentUnit = "%",
                        onValueChange = { value -> onUpdateForm { it.copy(spo2 = value) } },
                        testTag = "input_spo2",
                        modifier = Modifier.weight(0.95f)
                    )
                }
            }
        }

        // Crisp Obsidian Page Divider Rule below patient vitals
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            thickness = 1.5.dp,
            color = obsidian.borderColor
        )

        // MAIN CLINICAL NOTES & PRESCRIPTION CANVAS (Obsidian Markdown Page Editor Blocks: C/o:, Dx:, Rx:)
        ObsidianBlockContainer(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            val gridLineColor = obsidian.gridLineColor
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        if (showGridLines) {
                            val step = 28.dp.toPx()
                            var y = step
                            while (y < size.height) {
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                y += step
                            }
                        }
                    }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // C/o: Chief Complaints Section
                ClinicalSectionField(
                    badgeText = stringResource(R.string.label_co),
                    subtitle = "Chief Complaints & History",
                    value = formState.chiefComplaint,
                    placeholder = "Enter symptoms, duration, and clinical history...",
                    minLines = 2,
                    testTag = "input_chief_complaint",
                    onValueChange = { value -> onUpdateForm { it.copy(chiefComplaint = value) } }
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = obsidian.borderColor
                )

                // Dx: Diagnosis Section
                ClinicalSectionField(
                    badgeText = stringResource(R.string.label_dx),
                    subtitle = "Provisional / Final Diagnosis",
                    value = formState.diagnosis,
                    placeholder = "Enter clinical diagnosis & ICD code...",
                    minLines = 2,
                    testTag = "input_diagnosis",
                    onValueChange = { value -> onUpdateForm { it.copy(diagnosis = value) } }
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = obsidian.borderColor
                )

                // Rx: Prescription Section
                ClinicalSectionField(
                    badgeText = stringResource(R.string.label_rx),
                    subtitle = "Medications, Dosage & Regimen",
                    value = formState.prescription,
                    placeholder = "Enter prescription medications, dosage & duration...",
                    minLines = 5,
                    testTag = "input_prescription",
                    onValueChange = { value -> onUpdateForm { it.copy(prescription = value) } }
                )

                HorizontalDivider(
                    thickness = 1.dp,
                    color = obsidian.borderColor
                )

                // Labs: Lab Works & Diagnostic Investigations Section (Below Rx)
                ClinicalSectionField(
                    badgeText = stringResource(R.string.label_labs),
                    subtitle = "Lab Works, Imaging & Diagnostic Panel",
                    value = formState.labWorks,
                    placeholder = "Enter laboratory works & diagnostic investigations...",
                    minLines = 3,
                    testTag = "input_lab_works",
                    onValueChange = { value -> onUpdateForm { it.copy(labWorks = value) } }
                )

                // Print / PDF Action + Signature/Seal & Doctor Name Row
                // Note: "New Note" is docked above the Home menu button and "Log to Records" is docked right below the Home menu button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedButton(
                        onClick = onPrintPrescription,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, obsidian.accentColor),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("home_print_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Print,
                            contentDescription = "Print or Save PDF",
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Print / PDF (${printPageSize.shortTitle})",
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = obsidian.inkPrimary
                        )
                    }

                    // Boxed Signature/Seal and Doctor Name
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(obsidian.elevatedSurface)
                                .border(
                                    width = 1.dp,
                                    color = obsidian.borderColor,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("signature_seal_box")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified Seal",
                                        tint = obsidian.accentColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.label_signature_seal),
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = obsidian.inkPrimary
                                    )
                                }
                                Text(
                                    text = clinicProfile.signatureSealText,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkSecondary
                                )
                            }
                        }

                        Text(
                            text = clinicProfile.doctorName,
                            fontFamily = SpaceGroteskFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = obsidian.inkPrimary,
                            modifier = Modifier.testTag("doctor_name_text")
                        )
                    }
                }
            }
        }

        // BOTTOM FOOTER RULE & HOSPITAL DETAILS (Hospital Name, Address, Contact centered below divider)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = obsidian.borderColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            ObsidianBlockContainer(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                elevated = false
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = clinicProfile.hospitalName,
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = obsidian.inkPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("hospital_name_footer")
                    )
                    Text(
                        text = clinicProfile.address,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = obsidian.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = clinicProfile.contact,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = obsidian.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // COLLAPSIBLE LOGIC ENGINE SECTION AT THE END OF THE HOME PAGE (Collapsed / Hidden by default)
        val topMatch = suggestionReport.diagnosisSuggestions.firstOrNull()

        Spacer(modifier = Modifier.height(10.dp))

        ObsidianBlockContainer(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("clinical_logic_engine_bar"),
            shape = RoundedCornerShape(8.dp),
            elevated = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isLogicEngineExpanded = !isLogicEngineExpanded }
                        .testTag("toggle_logic_engine_button"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Column {
                            Text(
                                text = "LOGIC ENGINE • CLINICAL SUGGESTIONS",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = obsidian.accentColor
                            )
                            Text(
                                text = if (isLogicEngineExpanded) {
                                    "Tap to collapse suggestions for C/o, Dx, Rx & Labs"
                                } else {
                                    val matchLabel = topMatch?.let { "Top Match: ${it.entry.code}" } ?: "Ready"
                                    "Collapsed • $matchLabel • Tap to expand suggestions"
                                },
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                color = obsidian.inkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { isLogicEngineExpanded = !isLogicEngineExpanded },
                        shape = RoundedCornerShape(5.dp),
                        color = obsidian.elevatedSurface,
                        border = BorderStroke(1.dp, obsidian.borderColor)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isLogicEngineExpanded) "Hide" else "Expand",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = obsidian.inkPrimary
                            )
                            Icon(
                                imageVector = if (isLogicEngineExpanded) {
                                    Icons.Filled.KeyboardArrowUp
                                } else {
                                    Icons.Filled.KeyboardArrowDown
                                },
                                contentDescription = if (isLogicEngineExpanded) "Collapse Logic Engine" else "Expand Logic Engine",
                                tint = obsidian.accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (isLogicEngineExpanded) {
                    HorizontalDivider(thickness = 1.dp, color = obsidian.borderColor)

                    // Vitals Signals + 1-Tap Auto-Fill Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (suggestionReport.vitalAlerts.isNotEmpty()) {
                                Text(
                                    text = "Vitals Signals: ${suggestionReport.vitalAlerts.joinToString(" • ")}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    color = obsidian.inkPrimary
                                )
                            }
                            if (topMatch != null) {
                                Text(
                                    text = "Top Protocol: ${topMatch.entry.diagnosisTitle} (${topMatch.entry.code}) • ${topMatch.matchReason}",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = obsidian.inkSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (topMatch != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                onClick = {
                                    onApplySmartClinicalBundle(
                                        topMatch.entry,
                                        topMatch.extractedRxRegimens,
                                        suggestionReport.labWorkSuggestions.take(3)
                                    )
                                },
                                shape = RoundedCornerShape(5.dp),
                                color = obsidian.accentColor,
                                modifier = Modifier.testTag("logic_engine_autofill_all_button")
                            ) {
                                Text(
                                    text = "Auto-Fill (${topMatch.entry.code})",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = obsidian.onAccentColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // 1. Suggested Symptoms (+C/o)
                    if (suggestionReport.symptomSuggestions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Suggested Correlated Symptoms (+C/o):",
                                style = MaterialTheme.typography.labelSmall,
                                color = obsidian.inkSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                suggestionReport.symptomSuggestions.take(5).forEach { symptom ->
                                    AssistChip(
                                        onClick = { onAppendSymptomSuggestion(symptom) },
                                        shape = RoundedCornerShape(6.dp),
                                        label = {
                                            Text(
                                                text = "+ ${symptom.take(30)}",
                                                fontSize = 10.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = obsidian.elevatedSurface,
                                            labelColor = obsidian.inkPrimary
                                        ),
                                        border = BorderStroke(1.dp, obsidian.borderColor)
                                    )
                                }
                            }
                        }
                    }

                    // 2. Suggested Diagnoses (#ICD-10)
                    if (suggestionReport.diagnosisSuggestions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Suggested Diagnoses (#ICD-10):",
                                style = MaterialTheme.typography.labelSmall,
                                color = obsidian.inkSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                suggestionReport.diagnosisSuggestions.take(4).forEach { scored ->
                                    val entry = scored.entry
                                    AssistChip(
                                        onClick = { onApplySymptomDx(entry, false, true) },
                                        shape = RoundedCornerShape(6.dp),
                                        label = {
                                            Text(
                                                text = "#${entry.code} ${entry.diagnosisTitle.take(22)}",
                                                fontSize = 10.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = obsidian.accentSoftBg,
                                            labelColor = obsidian.accentColor
                                        ),
                                        border = BorderStroke(1.dp, obsidian.accentColor.copy(alpha = 0.4f))
                                    )
                                }
                            }
                        }
                    }

                    // 3. Suggested Prescriptions & Formulary Links (+Rx)
                    if (suggestionReport.prescriptionSuggestions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Suggested Prescriptions & Formulary Links (+Rx):",
                                style = MaterialTheme.typography.labelSmall,
                                color = obsidian.inkSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                suggestionReport.prescriptionSuggestions.take(5).forEach { rxSug ->
                                    AssistChip(
                                        onClick = {
                                            if (rxSug.linkedDrug != null) {
                                                onQuickAddDrug(rxSug.linkedDrug)
                                            } else {
                                                onAppendPrescriptionSuggestion(rxSug.fullRegimenLine)
                                            }
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        label = {
                                            Text(
                                                text = rxSug.displayChipLabel,
                                                fontSize = 10.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = obsidian.elevatedSurface,
                                            labelColor = obsidian.accentColor
                                        ),
                                        border = BorderStroke(1.dp, obsidian.borderColor)
                                    )
                                }
                            }
                        }
                    }

                    // 4. Suggested Lab Works & Investigations (+Labs)
                    if (suggestionReport.labWorkSuggestions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Suggested Lab Works & Investigations (+Labs):",
                                style = MaterialTheme.typography.labelSmall,
                                color = obsidian.inkSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                suggestionReport.labWorkSuggestions.take(5).forEach { labItem ->
                                    AssistChip(
                                        onClick = { onAppendLabWorkSuggestion(labItem) },
                                        shape = RoundedCornerShape(6.dp),
                                        label = {
                                            Text(
                                                text = "+Lab: ${labItem.take(30)}",
                                                fontSize = 10.sp,
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Medium
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = obsidian.accentSoftBg,
                                            labelColor = obsidian.accentColor
                                        ),
                                        border = BorderStroke(1.dp, obsidian.accentColor.copy(alpha = 0.4f))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Non-clipping Vitals Input Field with a permanent clinical unit suffix badge.
 * - The label, value, and permanent unit badge never cut off or overlap.
 * - Value text wraps cleanly if long rather than truncating characters.
 */
@Composable
private fun InlineVitalsField(
    label: String,
    value: String,
    placeholder: String,
    permanentUnit: String?,
    onValueChange: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(obsidian.pageBackground)
            .border(1.dp, obsidian.borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Permanent Field Label (never clips)
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = obsidian.inkSecondary,
            softWrap = false
        )
        Spacer(modifier = Modifier.width(6.dp))

        // Editable Value (expands and wraps without cutting off text)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = false,
            maxLines = 2,
            textStyle = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = obsidian.inkPrimary
            ),
            cursorBrush = SolidColor(obsidian.accentColor),
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 12.sp,
                            color = obsidian.inkSecondary.copy(alpha = 0.45f)
                        )
                    }
                    innerTextField()
                }
            }
        )

        // Permanent Clinical Unit Badge (yrs, kg, mmHg, bpm, °F / °C, %)
        if (permanentUnit != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = obsidian.accentSoftBg,
                border = BorderStroke(0.8.dp, obsidian.accentColor.copy(alpha = 0.4f))
            ) {
                Text(
                    text = permanentUnit,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = obsidian.accentColor,
                    softWrap = false,
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("${testTag}_unit_badge")
                )
            }
        }
    }
}

/**
 * Gender Field in Patient Details with 3 interactive buttons (Male, Female, Other)
 * that input the selection directly into the Gender field.
 */
@Composable
private fun GenderSelectionVitalsField(
    label: String,
    value: String,
    onSelectGender: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val genderOptions = listOf("Male", "Female", "Other")

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(obsidian.pageBackground)
            .border(1.dp, obsidian.borderColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = obsidian.inkSecondary,
                softWrap = false
            )
            Spacer(modifier = Modifier.width(6.dp))
            BasicTextField(
                value = value,
                onValueChange = onSelectGender,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = obsidian.inkPrimary
                ),
                cursorBrush = SolidColor(obsidian.accentColor),
                modifier = Modifier
                    .weight(1f)
                    .testTag("input_gender"),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = "Select",
                                fontSize = 12.sp,
                                color = obsidian.inkSecondary.copy(alpha = 0.45f)
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            genderOptions.forEach { option ->
                val isSelected = value.equals(option, ignoreCase = true)
                Surface(
                    onClick = { onSelectGender(option) },
                    shape = RoundedCornerShape(5.dp),
                    color = if (isSelected) obsidian.accentColor else obsidian.elevatedSurface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) obsidian.accentColor else obsidian.borderColor
                    ),
                    modifier = Modifier.testTag("gender_button_${option.lowercase()}")
                ) {
                    Text(
                        text = option,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (isSelected) obsidian.onAccentColor else obsidian.inkPrimary,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ClinicalSectionField(
    badgeText: String,
    subtitle: String,
    value: String,
    placeholder: String,
    minLines: Int,
    testTag: String,
    onValueChange: (String) -> Unit
) {
    val obsidian = LocalObsidianTheme.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = obsidian.accentSoftBg,
                border = BorderStroke(1.dp, obsidian.accentColor.copy(alpha = 0.5f))
            ) {
                Text(
                    text = badgeText,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = obsidian.accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = obsidian.inkSecondary
            )
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = obsidian.inkPrimary
            ),
            cursorBrush = SolidColor(obsidian.accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(obsidian.pageBackground)
                .border(1.dp, obsidian.borderColor, RoundedCornerShape(6.dp))
                .padding(10.dp)
                .testTag(testTag),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((minLines * 22).dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 13.sp,
                            color = obsidian.inkSecondary.copy(alpha = 0.55f)
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

/**
 * Unified Search Panel on the Home tab that searches across ALL data entries regardless of class:
 * - Patient Records (`PatientRecord`)
 * - Drug Directory (`DrugItem`)
 * - Symptoms & Diagnosis DB (`SymptomDiagnosisEntry`)
 */
@Composable
private fun CombinedAllDataSearchPanel(
    query: String,
    allRecords: List<PatientRecord>,
    allDrugs: List<DrugItem>,
    allSymptomsDx: List<SymptomDiagnosisEntry>,
    onQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onSelectRecord: (PatientRecord) -> Unit,
    onSelectDrug: (DrugItem) -> Unit,
    onSelectSymptomDx: (SymptomDiagnosisEntry, Boolean, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val trimmed = query.trim()

    val matchedRecords = remember(allRecords, trimmed) {
        if (trimmed.isEmpty()) allRecords.take(3)
        else allRecords.filter {
            it.patientName.contains(trimmed, ignoreCase = true) ||
                it.id.contains(trimmed, ignoreCase = true) ||
                it.ageGender.contains(trimmed, ignoreCase = true) ||
                it.date.contains(trimmed, ignoreCase = true) ||
                it.contact.contains(trimmed, ignoreCase = true) ||
                it.address.contains(trimmed, ignoreCase = true) ||
                it.vitalsSummary.contains(trimmed, ignoreCase = true) ||
                it.chiefComplaint.contains(trimmed, ignoreCase = true) ||
                it.diagnosis.contains(trimmed, ignoreCase = true) ||
                it.prescriptionSummary.contains(trimmed, ignoreCase = true) ||
                it.labWorksSummary.contains(trimmed, ignoreCase = true)
        }
    }

    val matchedDrugs = remember(allDrugs, trimmed) {
        if (trimmed.isEmpty()) allDrugs.take(3)
        else allDrugs.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.id.contains(trimmed, ignoreCase = true) ||
                it.strengthAndForm.contains(trimmed, ignoreCase = true) ||
                it.defaultDosage.contains(trimmed, ignoreCase = true) ||
                it.categoryAndNotes.contains(trimmed, ignoreCase = true)
        }
    }

    val matchedSymptomsDx = remember(allSymptomsDx, trimmed) {
        if (trimmed.isEmpty()) allSymptomsDx.take(4)
        else allSymptomsDx.filter {
            it.code.contains(trimmed, ignoreCase = true) ||
                it.id.contains(trimmed, ignoreCase = true) ||
                it.symptomCluster.contains(trimmed, ignoreCase = true) ||
                it.diagnosisTitle.contains(trimmed, ignoreCase = true) ||
                it.categorySystem.contains(trimmed, ignoreCase = true) ||
                it.clinicalNotesAndProtocol.contains(trimmed, ignoreCase = true)
        }.sortedWith(
            compareByDescending<SymptomDiagnosisEntry> {
                it.code.startsWith(trimmed, ignoreCase = true)
            }.thenByDescending {
                it.diagnosisTitle.contains(trimmed, ignoreCase = true)
            }
        ).take(25)
    }

    val totalMatches = matchedRecords.size + matchedDrugs.size + matchedSymptomsDx.size

    ObsidianBlockContainer(
        modifier = modifier.testTag("home_combined_search_panel"),
        shape = RoundedCornerShape(8.dp),
        elevated = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COMBINED VAULT SEARCH • ALL DATA CLASSES",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                    color = obsidian.accentColor
                )
                Text(
                    text = if (trimmed.isEmpty()) "Showing Top Entries ($totalMatches)" else "$totalMatches match(es)",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = obsidian.inkSecondary
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Search any Patient Record, Drug, Symptom or Diagnosis...",
                        fontSize = 12.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = obsidian.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (query.isNotEmpty()) onQueryChange("") else onCloseSearch()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = "Clear or close search",
                            tint = obsidian.inkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_combined_search_input")
            )

            if (totalMatches == 0) {
                Text(
                    text = "No matching entries found across Records, Drugs, or Symptoms & Diagnosis.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = obsidian.inkSecondary,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. Matched Patient Records
                    matchedRecords.forEach { rec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(obsidian.pageBackground)
                                .border(1.dp, obsidian.borderColor, RoundedCornerShape(6.dp))
                                .clickable { onSelectRecord(rec) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = obsidian.accentSoftBg
                                    ) {
                                        Text(
                                            text = "RECORD",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = obsidian.accentColor,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${rec.patientName} (${rec.ageGender})",
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = obsidian.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${rec.diagnosis} • ${rec.prescriptionSummary}",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = obsidian.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = obsidian.accentColor
                            ) {
                                Text(
                                    text = "Load",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = obsidian.onAccentColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // 2. Matched Drug Directory Items
                    matchedDrugs.forEach { drug ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(obsidian.pageBackground)
                                .border(1.dp, obsidian.borderColor, RoundedCornerShape(6.dp))
                                .clickable { onSelectDrug(drug) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = obsidian.accentSoftBg
                                    ) {
                                        Text(
                                            text = "DRUG",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = obsidian.accentColor,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${drug.name} (${drug.strengthAndForm})",
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = obsidian.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${drug.defaultDosage} • ${drug.categoryAndNotes}",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = obsidian.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = obsidian.accentColor
                            ) {
                                Text(
                                    text = "+Rx",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = obsidian.onAccentColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // 3. Matched Symptoms & Diagnosis Entries
                    matchedSymptomsDx.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(obsidian.pageBackground)
                                .border(1.dp, obsidian.borderColor, RoundedCornerShape(6.dp))
                                .clickable { onSelectSymptomDx(entry, true, true) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = obsidian.accentSoftBg
                                    ) {
                                        Text(
                                            text = "DX & C/O",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = obsidian.accentColor,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${entry.diagnosisTitle} (${entry.code})",
                                        fontFamily = SpaceGroteskFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = obsidian.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = entry.symptomCluster,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = obsidian.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    onClick = { onSelectSymptomDx(entry, true, false) },
                                    shape = RoundedCornerShape(4.dp),
                                    color = obsidian.elevatedSurface,
                                    border = BorderStroke(1.dp, obsidian.borderColor)
                                ) {
                                    Text(
                                        text = "+C/o",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = obsidian.inkPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    onClick = { onSelectSymptomDx(entry, false, true) },
                                    shape = RoundedCornerShape(4.dp),
                                    color = obsidian.accentColor
                                ) {
                                    Text(
                                        text = "+Dx",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        color = obsidian.onAccentColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

