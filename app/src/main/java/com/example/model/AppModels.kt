package com.example.model

enum class AppSection(val verticalTitle: String, val displayTitle: String) {
    HOME("HOME", "Clinical Pad"),
    RECORDS("RECORDS", "Patient Records"),
    DRUGS("DRUGS", "Drug Directory"),
    SYMPTOMS_DX("DX&CO", "Symptoms & Diagnosis"),
    SETTINGS("SETTINGS", "Settings");

    fun next(): AppSection {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }

    fun previous(): AppSection {
        val all = entries
        return all[(ordinal - 1 + all.size) % all.size]
    }
}

enum class MenuDockSide {
    LEFT,
    RIGHT
}

enum class TemperatureUnit(val symbol: String, val displayName: String) {
    FAHRENHEIT("°F", "Fahrenheit (°F)"),
    CELSIUS("°C", "Celsius (°C)")
}

enum class PrescriptionPageSize(
    val shortTitle: String,
    val dimensionsLabel: String,
    val widthPoints: Int,
    val heightPoints: Int
) {
    A4(
        shortTitle = "A4",
        dimensionsLabel = "210 × 297 mm • Standard Full Sheet",
        widthPoints = 595,
        heightPoints = 842
    ),
    A5(
        shortTitle = "A5",
        dimensionsLabel = "148 × 210 mm • Clinical Rx Pad",
        widthPoints = 420,
        heightPoints = 595
    ),
    LETTER(
        shortTitle = "US Letter",
        dimensionsLabel = "8.5 × 11 in • 216 × 279 mm",
        widthPoints = 612,
        heightPoints = 792
    ),
    B5(
        shortTitle = "B5",
        dimensionsLabel = "182 × 257 mm • Medium Medical Pad",
        widthPoints = 516,
        heightPoints = 729
    )
}

enum class ObsidianAccentPreset(
    val label: String,
    val darkAccentHex: Long,
    val lightAccentHex: Long,
    val darkSoftBgHex: Long,
    val lightSoftBgHex: Long
) {
    AMETHYST(
        label = "Obsidian Purple",
        darkAccentHex = 0xFF8A6CF5,
        lightAccentHex = 0xFF6B4EE6,
        darkSoftBgHex = 0xFF28223D,
        lightSoftBgHex = 0xFFEDE8FC
    ),
    GRAPHITE(
        label = "Minimal Graphite",
        darkAccentHex = 0xFFD4D4D8,
        lightAccentHex = 0xFF27272A,
        darkSoftBgHex = 0xFF2C2C30,
        lightSoftBgHex = 0xFFE4E4E7
    ),
    AMBER_GOLD(
        label = "Vault Amber",
        darkAccentHex = 0xFFE5A93C,
        lightAccentHex = 0xFFB87A14,
        darkSoftBgHex = 0xFF33291A,
        lightSoftBgHex = 0xFFF9EEDB
    ),
    SAGE_LEAF(
        label = "Clinical Sage",
        darkAccentHex = 0xFF56B886,
        lightAccentHex = 0xFF288256,
        darkSoftBgHex = 0xFF1C2E24,
        lightSoftBgHex = 0xFFE3F3EA
    )
}

data class ObsidianThemeConfig(
    val accentPreset: ObsidianAccentPreset = ObsidianAccentPreset.AMETHYST,
    val highContrastBorders: Boolean = false,
    val showFrontmatterHeader: Boolean = true
)

data class MenuBarPosition(
    val dockSide: MenuDockSide = MenuDockSide.RIGHT,
    val verticalBias: Float = 0.0f // -0.85f (top) to +0.85f (bottom)
)

/**
 * PrescriptionFormState stores clean raw values for vitals so permanent unit badges
 * (yrs, kg, mmHg, bpm, °F/°C, %) are never accidentally erased or cut off.
 */
data class PrescriptionFormState(
    val patientName: String = "Elena Rostova",
    val date: String = "2026-12-03",
    val age: String = "34",
    val gender: String = "Female",
    val contact: String = "+1 (555) 389-2210",
    val address: String = "418 Oakridge Ave, Suite 4B",
    val weight: String = "61",
    val bp: String = "118/76",
    val hr: String = "72",
    val temp: String = "36.9",
    val spo2: String = "99",
    val chiefComplaint: String = "Persistent dry cough for 5 days, mild evening fatigue, seasonal throat irritation.",
    val diagnosis: String = "Acute Upper Respiratory Tract Sub-Inflammation (J06.9)",
    val prescription: String = "1. Tab. Azithromycin 500mg — 1 tab OD x 3 days\n2. Syp. Levodropropizine 10ml — TDS x 5 days\n3. Tab. Cetirizine 10mg — 1 tab HS x 5 days\n4. Steam inhalation twice daily",
    val labWorks: String = "1. CBC with Differential & ESR\n2. Quantitative CRP\n3. Chest X-Ray PA View (if cough persists >7 days)",
    val digitalSealCode: String = "REG-MD-40928 • VERIFIED"
)

data class PatientRecord(
    val id: String,
    val patientName: String,
    val ageGender: String,
    val date: String,
    val vitalsSummary: String,
    val chiefComplaint: String,
    val diagnosis: String,
    val prescriptionSummary: String,
    val labWorksSummary: String = "CBC, CRP",
    val contact: String = "",
    val address: String = ""
)

data class DrugItem(
    val id: String,
    val name: String,
    val strengthAndForm: String,
    val defaultDosage: String,
    val categoryAndNotes: String
)

data class SymptomDiagnosisEntry(
    val id: String,
    val code: String,
    val symptomCluster: String,
    val diagnosisTitle: String,
    val categorySystem: String,
    val clinicalNotesAndProtocol: String
)

data class ClinicProfile(
    val doctorName: String = "Dr. S. N. Karthik, MD",
    val signatureSealText: String = "SEAL #MD-98210",
    val hospitalName: String = "OBSIDIAN CLINICAL MEDICAL CENTER",
    val address: String = "742 Evergreen Clinical Plaza, Suite 400",
    val contact: String = "+1 (555) 234-8900 • rx@obsidianclinic.org"
)

enum class DatabaseScope(
    val displayTitle: String,
    val shortLabel: String,
    val baseFileName: String,
    val supportsCsv: Boolean
) {
    ALL_VAULT(
        displayTitle = "Full Clinical Vault (All Databases + Profile)",
        shortLabel = "Full Vault",
        baseFileName = "medglass_full_vault",
        supportsCsv = false
    ),
    PATIENT_RECORDS(
        displayTitle = "Patient Records Ledger",
        shortLabel = "Records",
        baseFileName = "medglass_patient_records",
        supportsCsv = true
    ),
    DRUG_DIRECTORY(
        displayTitle = "Drug Directory Formulary",
        shortLabel = "Drugs",
        baseFileName = "medglass_drug_directory",
        supportsCsv = true
    ),
    SYMPTOMS_DX(
        displayTitle = "Symptoms & Diagnosis Protocols",
        shortLabel = "Dx & C/o",
        baseFileName = "medglass_symptoms_dx",
        supportsCsv = true
    )
}

enum class DatabaseExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    JSON("JSON", "json", "application/json"),
    CSV("CSV", "csv", "text/csv")
}

enum class DatabaseImportMode(
    val label: String,
    val description: String
) {
    MERGE(
        label = "Merge & Append",
        description = "Update matching IDs and append new entries to current data"
    ),
    REPLACE(
        label = "Replace Database",
        description = "Overwrite target database with the imported client database"
    )
}


