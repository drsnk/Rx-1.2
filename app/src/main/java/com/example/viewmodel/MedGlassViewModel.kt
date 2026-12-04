package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import com.example.data.Icd10ClassificationDatabase
import com.example.data.VaultDatabaseSerializer
import com.example.model.AppSection
import com.example.model.ClinicProfile
import com.example.model.DatabaseExportFormat
import com.example.model.DatabaseImportMode
import com.example.model.DatabaseScope
import com.example.model.DrugItem
import com.example.model.MenuBarPosition
import com.example.model.MenuDockSide
import com.example.model.ObsidianThemeConfig
import com.example.model.PatientRecord
import com.example.model.PrescriptionFormState
import com.example.model.PrescriptionPageSize
import com.example.model.SymptomDiagnosisEntry
import com.example.model.TemperatureUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

data class MedGlassUiState(
    val currentSection: AppSection = AppSection.HOME,
    val isDarkMode: Boolean = true,
    val obsidianTheme: ObsidianThemeConfig = ObsidianThemeConfig(),
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val printPageSize: PrescriptionPageSize = PrescriptionPageSize.A4,
    val isPrintPreviewDialogOpen: Boolean = false,
    val menuBarPosition: MenuBarPosition = MenuBarPosition(
        dockSide = MenuDockSide.RIGHT,
        verticalBias = 0.0f
    ),
    val showMenuBarText: Boolean = false,
    val showGridLinesOnPad: Boolean = false,
    val prescriptionForm: PrescriptionFormState = PrescriptionFormState(),
    val clinicProfile: ClinicProfile = ClinicProfile(),
    val homeSearchVisible: Boolean = false,
    val homeSearchQuery: String = "",
    val recordsSearchVisible: Boolean = false,
    val recordsSearchQuery: String = "",
    val drugsSearchVisible: Boolean = false,
    val drugsSearchQuery: String = "",
    val symptomsDxSearchVisible: Boolean = false,
    val symptomsDxSearchQuery: String = "",
    val symptomsDxCategoryFilter: String = "ALL",
    val editingRecord: PatientRecord? = null,
    val isAddingOrEditingRecord: Boolean = false,
    val editingDrug: DrugItem? = null,
    val isAddingOrEditingDrug: Boolean = false,
    val editingSymptomDx: SymptomDiagnosisEntry? = null,
    val isAddingOrEditingSymptomDx: Boolean = false,
    val selectedDatabaseScope: DatabaseScope = DatabaseScope.ALL_VAULT,
    val selectedImportMode: DatabaseImportMode = DatabaseImportMode.MERGE,
    val isRawDatabaseDialogOpen: Boolean = false,
    val rawDatabaseDialogScope: DatabaseScope = DatabaseScope.ALL_VAULT,
    val rawDatabaseDialogFormat: DatabaseExportFormat = DatabaseExportFormat.JSON,
    val rawDatabaseDialogText: String = "",
    val statusBannerMessage: String? = null,
    val patientRecords: List<PatientRecord> = defaultPatientRecords(),
    val drugDirectory: List<DrugItem> = defaultDrugDirectory(),
    val symptomsDxDatabase: List<SymptomDiagnosisEntry> = defaultSymptomsDxDatabase()
)

class MedGlassViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MedGlassUiState())
    val uiState: StateFlow<MedGlassUiState> = _uiState.asStateFlow()
    private var hasLoadedLocalVault = false

    fun initializeClientVaultIfNeeded(context: Context) {
        if (hasLoadedLocalVault) return
        hasLoadedLocalVault = true
        val saved = VaultDatabaseSerializer.loadVaultFromInternalStorage(context) ?: return
        _uiState.update { state ->
            state.copy(
                patientRecords = saved.patientRecords ?: state.patientRecords,
                drugDirectory = saved.drugDirectory ?: state.drugDirectory,
                symptomsDxDatabase = saved.symptomsDxDatabase ?: state.symptomsDxDatabase,
                clinicProfile = saved.clinicProfile ?: state.clinicProfile
            )
        }
    }

    fun persistCurrentVault(context: Context?) {
        if (context == null) return
        val state = _uiState.value
        VaultDatabaseSerializer.saveVaultToInternalStorage(
            context = context,
            patientRecords = state.patientRecords,
            drugDirectory = state.drugDirectory,
            symptomsDxDatabase = state.symptomsDxDatabase,
            clinicProfile = state.clinicProfile
        )
    }

    fun cycleNextSection() {
        _uiState.update { state ->
            state.copy(currentSection = state.currentSection.next())
        }
    }

    fun cyclePreviousSection() {
        _uiState.update { state ->
            state.copy(currentSection = state.currentSection.previous())
        }
    }

    fun selectSection(target: AppSection) {
        _uiState.update { state ->
            if (state.currentSection == target) state else state.copy(currentSection = target)
        }
    }

    fun toggleDarkMode() {
        _uiState.update { it.copy(isDarkMode = !it.isDarkMode) }
    }

    fun setDarkMode(enabled: Boolean) {
        _uiState.update { it.copy(isDarkMode = enabled) }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        _uiState.update { state ->
            if (state.temperatureUnit == unit) return@update state
            val currentTempValue = state.prescriptionForm.temp.trim().toDoubleOrNull()
            val convertedTemp = if (currentTempValue != null) {
                val result = when (unit) {
                    TemperatureUnit.CELSIUS -> (currentTempValue - 32.0) * 5.0 / 9.0
                    TemperatureUnit.FAHRENHEIT -> (currentTempValue * 9.0 / 5.0) + 32.0
                }
                String.format(Locale.US, "%.1f", result)
            } else {
                state.prescriptionForm.temp
            }
            state.copy(
                temperatureUnit = unit,
                prescriptionForm = state.prescriptionForm.copy(temp = convertedTemp),
                statusBannerMessage = "Temperature unit set to ${unit.displayName}"
            )
        }
    }

    fun setPrintPageSize(pageSize: PrescriptionPageSize) {
        _uiState.update {
            it.copy(
                printPageSize = pageSize,
                statusBannerMessage = "Print & PDF page size set to ${pageSize.shortTitle} (${pageSize.dimensionsLabel})"
            )
        }
    }

    fun openPrintPreviewDialog() {
        _uiState.update { it.copy(isPrintPreviewDialogOpen = true) }
    }

    fun closePrintPreviewDialog() {
        _uiState.update { it.copy(isPrintPreviewDialogOpen = false) }
    }

    fun updateObsidianTheme(transform: (ObsidianThemeConfig) -> ObsidianThemeConfig) {
        _uiState.update { it.copy(obsidianTheme = transform(it.obsidianTheme)) }
    }

    fun resetObsidianThemeDefaults() {
        _uiState.update {
            it.copy(
                isDarkMode = true,
                obsidianTheme = ObsidianThemeConfig(),
                statusBannerMessage = "Reset to Obsidian Vault Defaults"
            )
        }
    }

    fun updateMenuBarPosition(dockSide: MenuDockSide, verticalBias: Float) {
        _uiState.update { state ->
            val clampedBias = verticalBias.coerceIn(-0.85f, 0.85f)
            state.copy(
                menuBarPosition = state.menuBarPosition.copy(
                    dockSide = dockSide,
                    verticalBias = clampedBias
                )
            )
        }
    }

    fun toggleMenuDockSide() {
        _uiState.update { state ->
            val nextSide = if (state.menuBarPosition.dockSide == MenuDockSide.RIGHT) {
                MenuDockSide.LEFT
            } else {
                MenuDockSide.RIGHT
            }
            state.copy(
                menuBarPosition = state.menuBarPosition.copy(dockSide = nextSide)
            )
        }
    }

    fun setShowMenuBarText(enabled: Boolean) {
        _uiState.update {
            it.copy(
                showMenuBarText = enabled,
                statusBannerMessage = if (enabled) "Menu bar set to Vertical Text" else "Menu bar set to Tab Icons"
            )
        }
    }

    fun setShowGridLinesOnPad(enabled: Boolean) {
        _uiState.update { it.copy(showGridLinesOnPad = enabled) }
    }

    fun updatePrescriptionForm(transform: (PrescriptionFormState) -> PrescriptionFormState) {
        _uiState.update { it.copy(prescriptionForm = transform(it.prescriptionForm)) }
    }

    fun clearPrescriptionForm() {
        _uiState.update {
            it.copy(
                prescriptionForm = PrescriptionFormState(
                    patientName = "",
                    date = "2026-12-03",
                    age = "",
                    gender = "",
                    contact = "",
                    address = "",
                    weight = "",
                    bp = "",
                    hr = "",
                    temp = "",
                    spo2 = "",
                    chiefComplaint = "",
                    diagnosis = "",
                    prescription = "",
                    labWorks = ""
                ),
                statusBannerMessage = "Cleared note pad"
            )
        }
    }

    fun saveCurrentPrescriptionToRecords() {
        _uiState.update { state ->
            val form = state.prescriptionForm
            val name = form.patientName.ifBlank { "Walk-in Patient" }
            val ageText = if (form.age.isNotBlank()) "${form.age.trim()} yrs" else ""
            val tempSymbol = state.temperatureUnit.symbol
            val newRecord = PatientRecord(
                id = "PT-${1040 + state.patientRecords.size + 1}",
                patientName = name,
                ageGender = listOf(ageText, form.gender).filter { it.isNotBlank() }.joinToString(" / ").ifBlank { "N/A" },
                date = form.date.ifBlank { "2026-12-03" },
                vitalsSummary = "BP ${form.bp.ifBlank { "--" }} mmHg • HR ${form.hr.ifBlank { "--" }} bpm • Temp ${form.temp.ifBlank { "--" }} $tempSymbol • SpO2 ${form.spo2.ifBlank { "--" }}%",
                chiefComplaint = form.chiefComplaint.ifBlank { "Routine consultation" },
                diagnosis = form.diagnosis.ifBlank { "General checkup" },
                prescriptionSummary = form.prescription.lineSequence().firstOrNull()?.take(48) ?: "Rx logged",
                labWorksSummary = form.labWorks.ifBlank { "Routine panel" },
                contact = form.contact.trim(),
                address = form.address.trim()
            )
            state.copy(
                patientRecords = listOf(newRecord) + state.patientRecords,
                statusBannerMessage = "Saved $name to Patient Records"
            )
        }
    }

    fun loadRecordOntoPad(record: PatientRecord) {
        _uiState.update { state ->
            val parts = record.ageGender.split("/").map { it.trim() }
            val rawAge = parts.getOrNull(0)
                ?.replace("yrs", "", ignoreCase = true)
                ?.replace("y", "", ignoreCase = true)
                ?.trim()
                ?: state.prescriptionForm.age
            val rawGender = when (val g = parts.getOrNull(1)?.trim().orEmpty()) {
                "M" -> "Male"
                "F" -> "Female"
                "O" -> "Other"
                "" -> state.prescriptionForm.gender
                else -> g
            }
            state.copy(
                currentSection = AppSection.HOME,
                prescriptionForm = state.prescriptionForm.copy(
                    patientName = record.patientName,
                    date = record.date,
                    age = rawAge,
                    gender = rawGender,
                    contact = record.contact.ifBlank { state.prescriptionForm.contact },
                    address = record.address.ifBlank { state.prescriptionForm.address },
                    chiefComplaint = record.chiefComplaint,
                    diagnosis = record.diagnosis,
                    prescription = record.prescriptionSummary,
                    labWorks = record.labWorksSummary.ifBlank { state.prescriptionForm.labWorks }
                ),
                statusBannerMessage = "Loaded ${record.patientName} onto Home Page"
            )
        }
    }

    fun appendDrugToPrescription(drug: DrugItem) {
        _uiState.update { state ->
            val currentRx = state.prescriptionForm.prescription.trim()
            val lineNumber = if (currentRx.isEmpty()) 1 else currentRx.lines().size + 1
            val newLine = "$lineNumber. ${drug.name} (${drug.strengthAndForm}) — ${drug.defaultDosage}"
            val updatedRx = if (currentRx.isEmpty()) newLine else "$currentRx\n$newLine"
            state.copy(
                prescriptionForm = state.prescriptionForm.copy(prescription = updatedRx),
                statusBannerMessage = "Added ${drug.name} to Rx"
            )
        }
    }

    fun appendSymptomSuggestionToPad(symptomPhrase: String) {
        val clean = symptomPhrase.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val currentCo = state.prescriptionForm.chiefComplaint.trim().trimEnd('.', ',', ';')
            val updatedCo = when {
                currentCo.isEmpty() -> clean
                currentCo.contains(clean, ignoreCase = true) -> currentCo
                else -> "$currentCo, $clean"
            }
            state.copy(
                prescriptionForm = state.prescriptionForm.copy(chiefComplaint = updatedCo),
                statusBannerMessage = "Added '$clean' to Symptoms (C/o)"
            )
        }
    }

    fun appendPrescriptionSuggestionToPad(rxRegimen: String) {
        val clean = rxRegimen.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val currentRx = state.prescriptionForm.prescription.trim()
            if (currentRx.contains(clean, ignoreCase = true)) return@update state
            val lineNumber = if (currentRx.isEmpty()) 1 else currentRx.lines().filter { it.isNotBlank() }.size + 1
            val stripped = clean.replace(Regex("^\\d+\\.\\s*"), "")
            val newLine = "$lineNumber. $stripped"
            val updatedRx = if (currentRx.isEmpty()) newLine else "$currentRx\n$newLine"
            state.copy(
                prescriptionForm = state.prescriptionForm.copy(prescription = updatedRx),
                statusBannerMessage = "Added suggested medication to Rx"
            )
        }
    }

    fun appendLabWorkSuggestionToPad(labWork: String) {
        val clean = labWork.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val currentLabs = state.prescriptionForm.labWorks.trim()
            if (currentLabs.contains(clean, ignoreCase = true)) return@update state
            val lineNumber = if (currentLabs.isEmpty()) 1 else currentLabs.lines().filter { it.isNotBlank() }.size + 1
            val stripped = clean.replace(Regex("^\\d+\\.\\s*"), "")
            val newLine = "$lineNumber. $stripped"
            val updatedLabs = if (currentLabs.isEmpty()) newLine else "$currentLabs\n$newLine"
            state.copy(
                prescriptionForm = state.prescriptionForm.copy(labWorks = updatedLabs),
                statusBannerMessage = "Added '$stripped' to Lab Works"
            )
        }
    }

    fun applySmartClinicalBundleToPad(
        entry: SymptomDiagnosisEntry,
        suggestedRxLines: List<String>,
        suggestedLabLines: List<String>
    ) {
        _uiState.update { state ->
            val form = state.prescriptionForm
            val updatedCo = if (form.chiefComplaint.isBlank()) {
                entry.symptomCluster
            } else if (!form.chiefComplaint.contains(entry.symptomCluster.take(18), ignoreCase = true)) {
                "${form.chiefComplaint.trim().trimEnd('.')}; ${entry.symptomCluster}"
            } else {
                form.chiefComplaint
            }

            val updatedDx = "${entry.diagnosisTitle} (${entry.code})"

            val currentRxLines = form.prescription.lines().map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
            suggestedRxLines.forEach { rxItem ->
                val cleanItem = rxItem.replace(Regex("^\\d+\\.\\s*"), "").trim()
                if (cleanItem.isNotEmpty() && currentRxLines.none { it.contains(cleanItem.take(14), ignoreCase = true) }) {
                    currentRxLines.add("${currentRxLines.size + 1}. $cleanItem")
                }
            }
            val updatedRx = currentRxLines.joinToString("\n")

            val currentLabLines = form.labWorks.lines().map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
            suggestedLabLines.forEach { labItem ->
                val cleanLab = labItem.replace(Regex("^\\d+\\.\\s*"), "").trim()
                if (cleanLab.isNotEmpty() && currentLabLines.none { it.contains(cleanLab.take(12), ignoreCase = true) }) {
                    currentLabLines.add("${currentLabLines.size + 1}. $cleanLab")
                }
            }
            val updatedLabs = currentLabLines.joinToString("\n")

            state.copy(
                prescriptionForm = form.copy(
                    chiefComplaint = updatedCo,
                    diagnosis = updatedDx,
                    prescription = updatedRx,
                    labWorks = updatedLabs
                ),
                statusBannerMessage = "Auto-filled C/o, Dx (${entry.code}), Rx & Labs via Logic Engine"
            )
        }
    }

    fun applySymptomOrDiagnosisToPad(
        entry: SymptomDiagnosisEntry,
        applySymptom: Boolean,
        applyDiagnosis: Boolean
    ) {
        _uiState.update { state ->
            val currentCo = state.prescriptionForm.chiefComplaint.trim()
            val updatedCo = if (applySymptom) {
                if (currentCo.isEmpty()) entry.symptomCluster
                else if (currentCo.contains(entry.symptomCluster, ignoreCase = true)) currentCo
                else "$currentCo; ${entry.symptomCluster}"
            } else currentCo

            val updatedDx = if (applyDiagnosis) {
                "${entry.diagnosisTitle} (${entry.code})"
            } else state.prescriptionForm.diagnosis

            val label = when {
                applySymptom && applyDiagnosis -> "Applied C/o & Dx (${entry.code}) to Home Page"
                applySymptom -> "Added symptom to C/o"
                else -> "Set Dx to ${entry.diagnosisTitle} (${entry.code})"
            }

            state.copy(
                prescriptionForm = state.prescriptionForm.copy(
                    chiefComplaint = updatedCo,
                    diagnosis = updatedDx
                ),
                statusBannerMessage = label
            )
        }
    }

    // Home Combined Vault Search Actions
    fun toggleHomeSearch() {
        _uiState.update {
            val nextVisible = !it.homeSearchVisible
            it.copy(
                homeSearchVisible = nextVisible,
                homeSearchQuery = if (!nextVisible) "" else it.homeSearchQuery
            )
        }
    }

    fun setHomeSearchQuery(query: String) {
        _uiState.update { it.copy(homeSearchQuery = query) }
    }

    // Patient Records Actions
    fun toggleRecordsSearch() {
        _uiState.update {
            val nextVisible = !it.recordsSearchVisible
            it.copy(
                recordsSearchVisible = nextVisible,
                recordsSearchQuery = if (!nextVisible) "" else it.recordsSearchQuery
            )
        }
    }

    fun setRecordsSearchQuery(query: String) {
        _uiState.update { it.copy(recordsSearchQuery = query) }
    }

    fun openAddOrEditRecord(record: PatientRecord? = null) {
        _uiState.update {
            it.copy(
                editingRecord = record,
                isAddingOrEditingRecord = true
            )
        }
    }

    fun closeRecordDialog() {
        _uiState.update {
            it.copy(
                editingRecord = null,
                isAddingOrEditingRecord = false
            )
        }
    }

    fun savePatientRecord(
        existingId: String?,
        patientName: String,
        ageGender: String,
        date: String,
        vitalsSummary: String,
        diagnosis: String,
        prescriptionSummary: String
    ) {
        _uiState.update { state ->
            val updatedList = if (existingId != null) {
                state.patientRecords.map { rec ->
                    if (rec.id == existingId) {
                        rec.copy(
                            patientName = patientName.ifBlank { "Unnamed Patient" },
                            ageGender = ageGender.ifBlank { "--" },
                            date = date.ifBlank { "2026-12-03" },
                            vitalsSummary = vitalsSummary.ifBlank { "Stable" },
                            diagnosis = diagnosis.ifBlank { "Pending" },
                            prescriptionSummary = prescriptionSummary.ifBlank { "Observed" }
                        )
                    } else rec
                }
            } else {
                val created = PatientRecord(
                    id = "PT-${1040 + state.patientRecords.size + 1}",
                    patientName = patientName.ifBlank { "New Patient" },
                    ageGender = ageGender.ifBlank { "30 yrs / F" },
                    date = date.ifBlank { "2026-12-03" },
                    vitalsSummary = vitalsSummary.ifBlank { "BP 120/80 mmHg • HR 74 bpm" },
                    chiefComplaint = "Logged via Records Ledger",
                    diagnosis = diagnosis.ifBlank { "General Consultation" },
                    prescriptionSummary = prescriptionSummary.ifBlank { "Standard care" }
                )
                listOf(created) + state.patientRecords
            }
            state.copy(
                patientRecords = updatedList,
                editingRecord = null,
                isAddingOrEditingRecord = false,
                statusBannerMessage = if (existingId != null) "Updated patient record" else "Added patient record"
            )
        }
    }

    // Drug Directory Actions
    fun toggleDrugsSearch() {
        _uiState.update {
            val nextVisible = !it.drugsSearchVisible
            it.copy(
                drugsSearchVisible = nextVisible,
                drugsSearchQuery = if (!nextVisible) "" else it.drugsSearchQuery
            )
        }
    }

    fun setDrugsSearchQuery(query: String) {
        _uiState.update { it.copy(drugsSearchQuery = query) }
    }

    fun openAddOrEditDrug(drug: DrugItem? = null) {
        _uiState.update {
            it.copy(
                editingDrug = drug,
                isAddingOrEditingDrug = true
            )
        }
    }

    fun closeDrugDialog() {
        _uiState.update {
            it.copy(
                editingDrug = null,
                isAddingOrEditingDrug = false
            )
        }
    }

    fun saveDrugItem(
        existingId: String?,
        name: String,
        strengthAndForm: String,
        defaultDosage: String,
        categoryAndNotes: String
    ) {
        _uiState.update { state ->
            val updatedList = if (existingId != null) {
                state.drugDirectory.map { item ->
                    if (item.id == existingId) {
                        item.copy(
                            name = name.ifBlank { "Unnamed Drug" },
                            strengthAndForm = strengthAndForm.ifBlank { "500mg Tab" },
                            defaultDosage = defaultDosage.ifBlank { "1 tab OD" },
                            categoryAndNotes = categoryAndNotes.ifBlank { "General" }
                        )
                    } else item
                }
            } else {
                val created = DrugItem(
                    id = "DRG-${200 + state.drugDirectory.size + 1}",
                    name = name.ifBlank { "New Medication" },
                    strengthAndForm = strengthAndForm.ifBlank { "250mg Cap" },
                    defaultDosage = defaultDosage.ifBlank { "1 cap BD x 5d" },
                    categoryAndNotes = categoryAndNotes.ifBlank { "Clinical Formulary" }
                )
                listOf(created) + state.drugDirectory
            }
            state.copy(
                drugDirectory = updatedList,
                editingDrug = null,
                isAddingOrEditingDrug = false,
                statusBannerMessage = if (existingId != null) "Updated drug entry" else "Added drug to directory"
            )
        }
    }

    // Symptoms & Diagnosis Database Actions
    fun toggleSymptomsDxSearch() {
        _uiState.update {
            val nextVisible = !it.symptomsDxSearchVisible
            it.copy(
                symptomsDxSearchVisible = nextVisible,
                symptomsDxSearchQuery = if (!nextVisible) "" else it.symptomsDxSearchQuery
            )
        }
    }

    fun setSymptomsDxSearchQuery(query: String) {
        _uiState.update { it.copy(symptomsDxSearchQuery = query) }
    }

    fun setSymptomsDxCategoryFilter(category: String) {
        _uiState.update { it.copy(symptomsDxCategoryFilter = category) }
    }

    fun openAddOrEditSymptomDx(entry: SymptomDiagnosisEntry? = null) {
        _uiState.update {
            it.copy(
                editingSymptomDx = entry,
                isAddingOrEditingSymptomDx = true
            )
        }
    }

    fun closeSymptomDxDialog() {
        _uiState.update {
            it.copy(
                editingSymptomDx = null,
                isAddingOrEditingSymptomDx = false
            )
        }
    }

    fun saveSymptomDxEntry(
        existingId: String?,
        code: String,
        symptomCluster: String,
        diagnosisTitle: String,
        categorySystem: String,
        clinicalNotesAndProtocol: String
    ) {
        _uiState.update { state ->
            val updatedList = if (existingId != null) {
                state.symptomsDxDatabase.map { item ->
                    if (item.id == existingId) {
                        item.copy(
                            code = code.ifBlank { "J00.0" },
                            symptomCluster = symptomCluster.ifBlank { "Unspecified clinical symptoms" },
                            diagnosisTitle = diagnosisTitle.ifBlank { "Unclassified Diagnosis" },
                            categorySystem = categorySystem.ifBlank { "General Medicine" },
                            clinicalNotesAndProtocol = clinicalNotesAndProtocol.ifBlank { "Standard clinical protocol" }
                        )
                    } else item
                }
            } else {
                val created = SymptomDiagnosisEntry(
                    id = "SDX-${300 + state.symptomsDxDatabase.size + 1}",
                    code = code.ifBlank { "R69.0" },
                    symptomCluster = symptomCluster.ifBlank { "New Symptom Pattern" },
                    diagnosisTitle = diagnosisTitle.ifBlank { "New Clinical Diagnosis" },
                    categorySystem = categorySystem.ifBlank { "Internal Medicine" },
                    clinicalNotesAndProtocol = clinicalNotesAndProtocol.ifBlank { "Monitor vitals & symptomatic care" }
                )
                listOf(created) + state.symptomsDxDatabase
            }
            state.copy(
                symptomsDxDatabase = updatedList,
                editingSymptomDx = null,
                isAddingOrEditingSymptomDx = false,
                statusBannerMessage = if (existingId != null) "Updated Symptoms & Dx entry" else "Added to Symptoms & Diagnosis DB"
            )
        }
    }

    fun updateClinicProfile(transform: (ClinicProfile) -> ClinicProfile) {
        _uiState.update { it.copy(clinicProfile = transform(it.clinicProfile)) }
    }

    // Client Database Import & Export Operations
    fun setSelectedDatabaseScope(scope: DatabaseScope) {
        _uiState.update { it.copy(selectedDatabaseScope = scope) }
    }

    fun setSelectedImportMode(mode: DatabaseImportMode) {
        _uiState.update { it.copy(selectedImportMode = mode) }
    }

    fun buildExportContent(
        scope: DatabaseScope,
        format: DatabaseExportFormat
    ): String {
        val state = _uiState.value
        return VaultDatabaseSerializer.exportDatabase(
            scope = scope,
            format = format,
            patientRecords = state.patientRecords,
            drugDirectory = state.drugDirectory,
            symptomsDxDatabase = state.symptomsDxDatabase,
            clinicProfile = state.clinicProfile
        )
    }

    fun importDatabaseContent(
        rawContent: String,
        targetScope: DatabaseScope,
        importMode: DatabaseImportMode,
        context: Context? = null
    ): Boolean {
        val result = VaultDatabaseSerializer.parseImportPayload(
            rawContent = rawContent,
            targetScope = targetScope
        )

        val payload = result.getOrElse { err ->
            _uiState.update {
                it.copy(
                    statusBannerMessage = "Import failed: ${err.message ?: "Invalid database format"}"
                )
            }
            return false
        }

        _uiState.update { state ->
            val updatedRecords = payload.patientRecords?.let { incoming ->
                when (importMode) {
                    DatabaseImportMode.REPLACE -> incoming
                    DatabaseImportMode.MERGE -> mergePatientRecords(state.patientRecords, incoming)
                }
            } ?: state.patientRecords

            val updatedDrugs = payload.drugDirectory?.let { incoming ->
                when (importMode) {
                    DatabaseImportMode.REPLACE -> incoming
                    DatabaseImportMode.MERGE -> mergeDrugItems(state.drugDirectory, incoming)
                }
            } ?: state.drugDirectory

            val updatedSymptoms = payload.symptomsDxDatabase?.let { incoming ->
                when (importMode) {
                    DatabaseImportMode.REPLACE -> incoming
                    DatabaseImportMode.MERGE -> mergeSymptomsDx(state.symptomsDxDatabase, incoming)
                }
            } ?: state.symptomsDxDatabase

            val updatedClinic = payload.clinicProfile ?: state.clinicProfile

            state.copy(
                patientRecords = updatedRecords,
                drugDirectory = updatedDrugs,
                symptomsDxDatabase = updatedSymptoms,
                clinicProfile = updatedClinic,
                isRawDatabaseDialogOpen = false,
                statusBannerMessage = "Imported ${payload.summaryDescription} (${importMode.label})"
            )
        }

        persistCurrentVault(context)
        return true
    }

    fun openRawDatabaseModal(
        scope: DatabaseScope,
        format: DatabaseExportFormat
    ) {
        val effectiveFormat = if (format == DatabaseExportFormat.CSV && !scope.supportsCsv) {
            DatabaseExportFormat.JSON
        } else {
            format
        }
        val exported = buildExportContent(scope, effectiveFormat)
        _uiState.update {
            it.copy(
                selectedDatabaseScope = scope,
                isRawDatabaseDialogOpen = true,
                rawDatabaseDialogScope = scope,
                rawDatabaseDialogFormat = effectiveFormat,
                rawDatabaseDialogText = exported
            )
        }
    }

    fun switchRawDatabaseModalFormat(format: DatabaseExportFormat) {
        val state = _uiState.value
        val scope = state.rawDatabaseDialogScope
        val effectiveFormat = if (format == DatabaseExportFormat.CSV && !scope.supportsCsv) {
            DatabaseExportFormat.JSON
        } else {
            format
        }
        val exported = buildExportContent(scope, effectiveFormat)
        _uiState.update {
            it.copy(
                rawDatabaseDialogFormat = effectiveFormat,
                rawDatabaseDialogText = exported
            )
        }
    }

    fun updateRawDatabaseDialogText(text: String) {
        _uiState.update { it.copy(rawDatabaseDialogText = text) }
    }

    fun closeRawDatabaseModal() {
        _uiState.update { it.copy(isRawDatabaseDialogOpen = false) }
    }

    fun clearTargetDatabase(
        scope: DatabaseScope,
        context: Context? = null
    ) {
        _uiState.update { state ->
            when (scope) {
                DatabaseScope.ALL_VAULT -> state.copy(
                    patientRecords = emptyList(),
                    drugDirectory = emptyList(),
                    symptomsDxDatabase = emptyList(),
                    statusBannerMessage = "Cleared all databases for fresh client vault"
                )
                DatabaseScope.PATIENT_RECORDS -> state.copy(
                    patientRecords = emptyList(),
                    statusBannerMessage = "Cleared Patient Records database"
                )
                DatabaseScope.DRUG_DIRECTORY -> state.copy(
                    drugDirectory = emptyList(),
                    statusBannerMessage = "Cleared Drug Directory database"
                )
                DatabaseScope.SYMPTOMS_DX -> state.copy(
                    symptomsDxDatabase = emptyList(),
                    statusBannerMessage = "Cleared Symptoms & Diagnosis database"
                )
            }
        }
        persistCurrentVault(context)
    }

    fun restoreDefaultSampleDatabases(
        scope: DatabaseScope = DatabaseScope.ALL_VAULT,
        context: Context? = null
    ) {
        _uiState.update { state ->
            when (scope) {
                DatabaseScope.ALL_VAULT -> state.copy(
                    patientRecords = defaultPatientRecords(),
                    drugDirectory = defaultDrugDirectory(),
                    symptomsDxDatabase = defaultSymptomsDxDatabase(),
                    clinicProfile = ClinicProfile(),
                    statusBannerMessage = "Restored default sample clinical databases"
                )
                DatabaseScope.PATIENT_RECORDS -> state.copy(
                    patientRecords = defaultPatientRecords(),
                    statusBannerMessage = "Restored default Patient Records"
                )
                DatabaseScope.DRUG_DIRECTORY -> state.copy(
                    drugDirectory = defaultDrugDirectory(),
                    statusBannerMessage = "Restored default Drug Directory"
                )
                DatabaseScope.SYMPTOMS_DX -> state.copy(
                    symptomsDxDatabase = defaultSymptomsDxDatabase(),
                    statusBannerMessage = "Restored default Symptoms & Diagnosis DB"
                )
            }
        }
        if (scope == DatabaseScope.ALL_VAULT && context != null) {
            VaultDatabaseSerializer.deleteInternalStorageVault(context)
        } else {
            persistCurrentVault(context)
        }
    }

    fun postStatusMessage(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
    }

    fun dismissStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    private fun mergePatientRecords(
        existing: List<PatientRecord>,
        incoming: List<PatientRecord>
    ): List<PatientRecord> {
        val byId = existing.associateBy { it.id }.toMutableMap()
        val orderedIds = existing.map { it.id }.toMutableList()
        val prependedIds = mutableListOf<String>()

        incoming.forEach { rec ->
            if (byId.containsKey(rec.id)) {
                byId[rec.id] = rec
            } else {
                byId[rec.id] = rec
                prependedIds.add(rec.id)
            }
        }
        return (prependedIds + orderedIds).distinct().mapNotNull { byId[it] }
    }

    private fun mergeDrugItems(
        existing: List<DrugItem>,
        incoming: List<DrugItem>
    ): List<DrugItem> {
        val byId = existing.associateBy { it.id }.toMutableMap()
        val orderedIds = existing.map { it.id }.toMutableList()
        val prependedIds = mutableListOf<String>()

        incoming.forEach { drug ->
            val matchKey = byId.keys.firstOrNull { key ->
                key.equals(drug.id, ignoreCase = true) ||
                    byId[key]?.name?.equals(drug.name, ignoreCase = true) == true
            }
            if (matchKey != null) {
                byId[matchKey] = drug.copy(id = matchKey)
            } else {
                byId[drug.id] = drug
                prependedIds.add(drug.id)
            }
        }
        return (prependedIds + orderedIds).distinct().mapNotNull { byId[it] }
    }

    private fun mergeSymptomsDx(
        existing: List<SymptomDiagnosisEntry>,
        incoming: List<SymptomDiagnosisEntry>
    ): List<SymptomDiagnosisEntry> {
        val byId = existing.associateBy { it.id }.toMutableMap()
        val orderedIds = existing.map { it.id }.toMutableList()
        val prependedIds = mutableListOf<String>()

        incoming.forEach { entry ->
            val matchKey = byId.keys.firstOrNull { key ->
                key.equals(entry.id, ignoreCase = true) ||
                    (byId[key]?.code?.equals(entry.code, ignoreCase = true) == true &&
                        byId[key]?.diagnosisTitle?.equals(entry.diagnosisTitle, ignoreCase = true) == true)
            }
            if (matchKey != null) {
                byId[matchKey] = entry.copy(id = matchKey)
            } else {
                byId[entry.id] = entry
                prependedIds.add(entry.id)
            }
        }
        return (prependedIds + orderedIds).distinct().mapNotNull { byId[it] }
    }
}

private fun defaultPatientRecords(): List<PatientRecord> = listOf(
    PatientRecord(
        id = "PT-1041",
        patientName = "Elena Rostova",
        ageGender = "34 yrs / Female",
        date = "2026-12-03",
        vitalsSummary = "118/76 mmHg • 72 bpm • 99%",
        chiefComplaint = "Dry cough 5d, mild throat irritation",
        diagnosis = "Acute URI (J06.9)",
        prescriptionSummary = "Azithromycin 500mg OD x3d, Cetirizine 10mg",
        contact = "+1 (555) 389-2210",
        address = "418 Oakridge Ave, Suite 4B"
    ),
    PatientRecord(
        id = "PT-1040",
        patientName = "Marcus Vance",
        ageGender = "52 yrs / Male",
        date = "2026-12-02",
        vitalsSummary = "136/86 mmHg • 78 bpm • 98%",
        chiefComplaint = "Occipital morning headache, dizziness",
        diagnosis = "Essential Hypertension (I10)",
        prescriptionSummary = "Telmisartan 40mg OD, Amlodipine 5mg HS",
        contact = "+1 (555) 412-7740",
        address = "192 Westlake Blvd"
    ),
    PatientRecord(
        id = "PT-1039",
        patientName = "Amina Al-Mansoor",
        ageGender = "28 yrs / F",
        date = "2026-12-02",
        vitalsSummary = "112/70 mmHg • 68 bpm • 100%",
        chiefComplaint = "Epigastric burning after meals",
        diagnosis = "Acute Gastritis / GERD (K21.9)",
        prescriptionSummary = "Pantoprazole 40mg AC, Sucralfate 10ml TDS"
    ),
    PatientRecord(
        id = "PT-1038",
        patientName = "Devon Brooks",
        ageGender = "41 yrs / M",
        date = "2026-12-01",
        vitalsSummary = "122/78 mmHg • 84 bpm • 99%",
        chiefComplaint = "Lower lumbar stiffness after lifting",
        diagnosis = "Lumbar Myofascial Strain (M54.5)",
        prescriptionSummary = "Aceclofenac 100mg BD, Thiocolchicoside 4mg"
    ),
    PatientRecord(
        id = "PT-1037",
        patientName = "Sora Takahashi",
        ageGender = "19 yrs / F",
        date = "2026-11-30",
        vitalsSummary = "110/68 mmHg • 76 bpm • 99%",
        chiefComplaint = "Seasonal sneezing, watery eyes",
        diagnosis = "Allergic Rhinitis (J30.4)",
        prescriptionSummary = "Fexofenadine 120mg OD, Fluticasone Spray"
    ),
    PatientRecord(
        id = "PT-1036",
        patientName = "Arthur Pendelton",
        ageGender = "67 yrs / M",
        date = "2026-11-29",
        vitalsSummary = "128/80 mmHg • 70 bpm • 97%",
        chiefComplaint = "Fasting glucose review, mild neuropathy",
        diagnosis = "Type 2 Diabetes Mellitus (E11.9)",
        prescriptionSummary = "Metformin SR 500mg BD, Methylcobalamin OD"
    ),
    PatientRecord(
        id = "PT-1035",
        patientName = "Priya Nair",
        ageGender = "31 yrs / F",
        date = "2026-11-28",
        vitalsSummary = "116/74 mmHg • 80 bpm • 99%",
        chiefComplaint = "Unilateral throbbing headache, photophobia",
        diagnosis = "Migraine w/o Aura (G43.0)",
        prescriptionSummary = "Rizatriptan 10mg SOS, Naproxen 500mg"
    ),
    PatientRecord(
        id = "PT-1034",
        patientName = "Lucas Meyer",
        ageGender = "45 yrs / M",
        date = "2026-11-27",
        vitalsSummary = "124/82 mmHg • 74 bpm • 98%",
        chiefComplaint = "Right ear fullness and mild otalgia",
        diagnosis = "Otitis Externa (H60.9)",
        prescriptionSummary = "Ciprofloxacin Ear Drops 3gtt TDS x 7d"
    )
)

private fun defaultDrugDirectory(): List<DrugItem> = listOf(
    DrugItem(
        id = "DRG-201",
        name = "Azithromycin",
        strengthAndForm = "500 mg Tablet",
        defaultDosage = "1 tab OD x 3 days",
        categoryAndNotes = "Macrolide Antibiotic • In Stock"
    ),
    DrugItem(
        id = "DRG-202",
        name = "Amoxicillin + Clavulanate",
        strengthAndForm = "625 mg Tablet",
        defaultDosage = "1 tab BD PC x 5 days",
        categoryAndNotes = "Beta-Lactam Antibiotic • In Stock"
    ),
    DrugItem(
        id = "DRG-203",
        name = "Pantoprazole",
        strengthAndForm = "40 mg EC Tablet",
        defaultDosage = "1 tab OD BBF x 14 days",
        categoryAndNotes = "Proton Pump Inhibitor • In Stock"
    ),
    DrugItem(
        id = "DRG-204",
        name = "Telmisartan",
        strengthAndForm = "40 mg Tablet",
        defaultDosage = "1 tab OD morning",
        categoryAndNotes = "ARB Antihypertensive • In Stock"
    ),
    DrugItem(
        id = "DRG-205",
        name = "Paracetamol",
        strengthAndForm = "650 mg Tablet",
        defaultDosage = "1 tab TDS / SOS fever",
        categoryAndNotes = "Analgesic & Antipyretic • In Stock"
    ),
    DrugItem(
        id = "DRG-206",
        name = "Cetirizine",
        strengthAndForm = "10 mg Tablet",
        defaultDosage = "1 tab HS x 5 days",
        categoryAndNotes = "H1 Antihistamine • In Stock"
    ),
    DrugItem(
        id = "DRG-207",
        name = "Metformin SR",
        strengthAndForm = "500 mg Sustained Rel.",
        defaultDosage = "1 tab BD with meals",
        categoryAndNotes = "Biguanide Antidiabetic • In Stock"
    ),
    DrugItem(
        id = "DRG-208",
        name = "Aceclofenac + Paracetamol",
        strengthAndForm = "100mg / 325mg Tab",
        defaultDosage = "1 tab BD PC x 5 days",
        categoryAndNotes = "NSAID Analgesic • In Stock"
    ),
    DrugItem(
        id = "DRG-209",
        name = "Levodropropizine",
        strengthAndForm = "30mg/5ml Syrup",
        defaultDosage = "10 ml TDS x 5 days",
        categoryAndNotes = "Peripheral Antitussive • In Stock"
    ),
    DrugItem(
        id = "DRG-210",
        name = "Atorvastatin",
        strengthAndForm = "20 mg Tablet",
        defaultDosage = "1 tab HS daily",
        categoryAndNotes = "HMG-CoA Statin • In Stock"
    )
)

private fun defaultSymptomsDxDatabase(): List<SymptomDiagnosisEntry> =
    Icd10ClassificationDatabase.allEntries()

