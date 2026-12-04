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

enum class ObsidianBaseTheme(val title: String, val isDarkPalette: Boolean) {
    DARK("Dark", true),
    LIGHT("Light", false),
    SOURCE_TEMPLATE("Original", true),
    SEPIA("Warm", false)
}

enum class ObsidianAccentPreset(
    val label: String,
    val darkAccentHex: Long,
    val lightAccentHex: Long,
    val darkSoftBgHex: Long,
    val lightSoftBgHex: Long
) {
    TEMPLATE_CYAN(
        label = "Teal",
        darkAccentHex = 0xFF5CA8AF,
        lightAccentHex = 0xFF2F757C,
        darkSoftBgHex = 0xFF21383D,
        lightSoftBgHex = 0xFFDDEAEB
    ),
    SAGE_LEAF(
        label = "Sage",
        darkAccentHex = 0xFF6BAF8D,
        lightAccentHex = 0xFF3B7A5A,
        darkSoftBgHex = 0xFF22362E,
        lightSoftBgHex = 0xFFDCEBE3
    ),
    AMETHYST(
        label = "Lavender",
        darkAccentHex = 0xFF8F84C2,
        lightAccentHex = 0xFF5D5394,
        darkSoftBgHex = 0xFF2B283C,
        lightSoftBgHex = 0xFFE4E1F0
    ),
    AMBER_GOLD(
        label = "Amber",
        darkAccentHex = 0xFFC89B57,
        lightAccentHex = 0xFF8F6524,
        darkSoftBgHex = 0xFF352C20,
        lightSoftBgHex = 0xFFEDE3D2
    ),
    GRAPHITE(
        label = "Slate",
        darkAccentHex = 0xFF8FA0B0,
        lightAccentHex = 0xFF4A5866,
        darkSoftBgHex = 0xFF2A3139,
        lightSoftBgHex = 0xFFE0E5E9
    )
}

data class ObsidianThemeConfig(
    val baseTheme: ObsidianBaseTheme = ObsidianBaseTheme.DARK,
    val accentPreset: ObsidianAccentPreset = ObsidianAccentPreset.TEMPLATE_CYAN,
    val highContrastBorders: Boolean = false,
    val showFrontmatterHeader: Boolean = false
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
    val address: String = "",
    val lastModifiedEpochMs: Long = 1764800000000L
)

data class DrugItem(
    val id: String,
    val name: String,
    val strengthAndForm: String,
    val defaultDosage: String,
    val categoryAndNotes: String,
    val lastModifiedEpochMs: Long = 1764800000000L
)

data class SymptomDiagnosisEntry(
    val id: String,
    val code: String,
    val symptomCluster: String,
    val diagnosisTitle: String,
    val categorySystem: String,
    val clinicalNotesAndProtocol: String,
    val lastModifiedEpochMs: Long = 1764800000000L
)

data class ClinicProfile(
    val doctorName: String = "Dr. S. N. Karthik, MD",
    val signatureSealText: String = "SEAL #MD-98210",
    val hospitalName: String = "OBSIDIAN CLINICAL MEDICAL CENTER",
    val address: String = "742 Evergreen Clinical Plaza, Suite 400",
    val contact: String = "+1 (555) 234-8900 • rx@obsidianclinic.org",
    val lastModifiedEpochMs: Long = 1764800000000L
)

enum class ServerlessSyncChannel(
    val shortTitle: String,
    val subtitle: String
) {
    WIFI_P2P(
        shortTitle = "Wi-Fi / Hotspot P2P",
        subtitle = "Zero-PIN automatic local network discovery & instant 1-RTT bi-directional merge"
    ),
    LINKED_FILE(
        shortTitle = "Linked Vault File",
        subtitle = "Auto-sync with a shared local .JSON vault file in device storage"
    ),
    QR_DELTA(
        shortTitle = "Offline QR Delta",
        subtitle = "Air-gapped optical QR code & compact delta token transfer"
    )
}

enum class QrDeltaScope(
    val label: String,
    val description: String
) {
    RECENT_RECORDS(
        label = "Recent Records + Profile",
        description = "Latest 8 patient records & clinic seal profile"
    ),
    DRUG_FORMULARY(
        label = "Custom Drugs Delta",
        description = "Latest 12 drug formulary items"
    ),
    CUSTOM_PROTOCOLS(
        label = "Recent Dx Protocols",
        description = "Recently added or edited diagnosis protocols"
    )
}

data class DiscoveredSyncPeer(
    val deviceId: String,
    val deviceName: String,
    val ipAddress: String,
    val tcpPort: Int,
    val recordsCount: Int,
    val drugsCount: Int,
    val symptomsDxCount: Int,
    val vaultRevisionEpochMs: Long,
    val lastSeenEpochMs: Long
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
        description = "Smart timestamp merge keeping newest edits and additions"
    ),
    REPLACE(
        label = "Replace Database",
        description = "Overwrite target database with the imported client database"
    )
}


