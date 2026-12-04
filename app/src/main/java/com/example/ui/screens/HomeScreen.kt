package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ClinicProfile
import com.example.model.DrugItem
import com.example.model.MenuDockSide
import com.example.model.PrescriptionFormState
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
    dockSide: MenuDockSide,
    quickDrugs: List<DrugItem>,
    quickSymptomsDx: List<SymptomDiagnosisEntry>,
    showGridLines: Boolean,
    onUpdateForm: ((PrescriptionFormState) -> PrescriptionFormState) -> Unit,
    onSaveToRecords: () -> Unit,
    onClearPad: () -> Unit,
    onQuickAddDrug: (DrugItem) -> Unit,
    onQuickApplySymptomDx: (SymptomDiagnosisEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val obsidian = LocalObsidianTheme.current
    val scrollState = rememberScrollState()
    val (startPad, endPad) = rememberResponsiveMenuPadding(dockSide)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = startPad, end = endPad, top = 10.dp, bottom = 14.dp)
            .testTag("home_prescription_screen"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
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

                // Row 2: Date & Gender (2 spacious columns)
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
                        modifier = Modifier.weight(1.05f)
                    )
                    InlineVitalsField(
                        label = stringResource(R.string.label_gender),
                        value = formState.gender,
                        placeholder = "Female / Male",
                        permanentUnit = null,
                        onValueChange = { value -> onUpdateForm { it.copy(gender = value) } },
                        testTag = "input_gender",
                        modifier = Modifier.weight(0.95f)
                    )
                }

                // Row 3: Age (permanent "yrs") & Weight (permanent "kg")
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

                // Dx: Diagnosis Section + Quick Insert from Symptoms & Diagnosis DB
                ClinicalSectionField(
                    badgeText = stringResource(R.string.label_dx),
                    subtitle = "Provisional / Final Diagnosis",
                    value = formState.diagnosis,
                    placeholder = "Enter clinical diagnosis & ICD code...",
                    minLines = 2,
                    testTag = "input_diagnosis",
                    onValueChange = { value -> onUpdateForm { it.copy(diagnosis = value) } }
                )

                // Quick-Insert Symptoms & Diagnosis Protocol Chips (Obsidian Tag style #Code)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Linked Symptoms & Diagnosis Tags:",
                        style = MaterialTheme.typography.labelSmall,
                        color = obsidian.inkSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickSymptomsDx.take(3).forEach { entry ->
                            AssistChip(
                                onClick = { onQuickApplySymptomDx(entry) },
                                shape = RoundedCornerShape(6.dp),
                                label = {
                                    Text(
                                        text = "#${entry.code} ${entry.diagnosisTitle.take(18)}",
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

                HorizontalDivider(
                    thickness = 1.dp,
                    color = obsidian.borderColor
                )

                // Rx: Prescription Section
                ClinicalSectionField(
                    badgeText = stringResource(R.string.label_rx),
                    subtitle = "Medications, Dosage & Regimen",
                    value = formState.prescription,
                    placeholder = "Tap wikilink drugs below or type prescription regimen...",
                    minLines = 5,
                    testTag = "input_prescription",
                    onValueChange = { value -> onUpdateForm { it.copy(prescription = value) } }
                )

                // Quick-Insert Drug Directory Chips (Obsidian Wikilink style [[Drug]])
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Quick Insert Formulary Links:",
                        style = MaterialTheme.typography.labelSmall,
                        color = obsidian.inkSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickDrugs.take(4).forEach { drug ->
                            AssistChip(
                                onClick = { onQuickAddDrug(drug) },
                                shape = RoundedCornerShape(6.dp),
                                label = {
                                    Text(
                                        text = "[[${drug.name}]]",
                                        fontSize = 11.sp,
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

                // Action Row + Signature/Seal & Doctor Name
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = onSaveToRecords,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = obsidian.accentColor,
                                contentColor = obsidian.onAccentColor
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("save_prescription_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Save to Records",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Log to Records",
                                fontFamily = SpaceGroteskFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        OutlinedButton(
                            onClick = onClearPad,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, obsidian.borderColor),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("clear_prescription_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CleaningServices,
                                contentDescription = "New Pad",
                                tint = obsidian.inkSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "New Note",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = obsidian.inkSecondary
                            )
                        }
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
