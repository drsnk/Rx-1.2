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

enum class ThemeSurfaceStyle(val displayName: String) {
    FLAT("Flat Matte"),
    NEUMORPHIC("Neumorphic"),
    GLASSMORPHIC("Glassmorphic")
}

enum class ObsidianBaseTheme(
    val pluginId: String,
    val title: String,
    val isDarkPalette: Boolean
) {
    DARK("plugin_dark", "Dark", true),
    LIGHT("plugin_light", "Light", false),
    SOURCE_TEMPLATE("plugin_original", "Original", true),
    SEPIA("plugin_warm", "Warm", false),
    NEUMORPHIC("plugin_neumorphic", "Neumorphic", false),
    GLASSMORPHIC("plugin_glassmorphic", "Glassmorphic", true)
}

data class ThemePlugin(
    val id: String,
    val name: String,
    val styleMode: ThemeSurfaceStyle = ThemeSurfaceStyle.FLAT,
    val isDark: Boolean = true,
    val isBuiltIn: Boolean = false,
    val pageBgHex: Long,
    val vaultBgHex: Long,
    val blockSurfaceHex: Long,
    val elevatedSurfaceHex: Long,
    val pillMenuSurfaceHex: Long,
    val borderHex: Long,
    val borderStrongHex: Long,
    val accentHex: Long,
    val accentSoftBgHex: Long,
    val textPrimaryHex: Long,
    val textSecondaryHex: Long
)

object BuiltInThemePlugins {
    val DARK = ThemePlugin(
        id = "plugin_dark",
        name = "Dark",
        styleMode = ThemeSurfaceStyle.FLAT,
        isDark = true,
        isBuiltIn = true,
        pageBgHex = 0xFF21262D,
        vaultBgHex = 0xFF1B2026,
        blockSurfaceHex = 0xFF282E37,
        elevatedSurfaceHex = 0xFF303842,
        pillMenuSurfaceHex = 0xFF2B323B,
        borderHex = 0xFF3B4450,
        borderStrongHex = 0xFF525E6E,
        accentHex = 0xFF5CA8AF,
        accentSoftBgHex = 0xFF21383D,
        textPrimaryHex = 0xFFD5DCE2,
        textSecondaryHex = 0xFF98A4B0
    )

    val LIGHT = ThemePlugin(
        id = "plugin_light",
        name = "Light",
        styleMode = ThemeSurfaceStyle.FLAT,
        isDark = false,
        isBuiltIn = true,
        pageBgHex = 0xFFEFECE4,
        vaultBgHex = 0xFFF6F4EE,
        blockSurfaceHex = 0xFFF5F2EB,
        elevatedSurfaceHex = 0xFFFAF8F3,
        pillMenuSurfaceHex = 0xFFE5E1D7,
        borderHex = 0xFFD5D0C3,
        borderStrongHex = 0xFFB7B0A0,
        accentHex = 0xFF2F757C,
        accentSoftBgHex = 0xFFDDEAEB,
        textPrimaryHex = 0xFF2C3230,
        textSecondaryHex = 0xFF616A66
    )

    val ORIGINAL = ThemePlugin(
        id = "plugin_original",
        name = "Original",
        styleMode = ThemeSurfaceStyle.FLAT,
        isDark = true,
        isBuiltIn = true,
        pageBgHex = 0xFF1C2C33,
        vaultBgHex = 0xFF16242A,
        blockSurfaceHex = 0xFF23363E,
        elevatedSurfaceHex = 0xFF2B414A,
        pillMenuSurfaceHex = 0xFF263B44,
        borderHex = 0xFF36515C,
        borderStrongHex = 0xFF4C6E7C,
        accentHex = 0xFF5CA8AF,
        accentSoftBgHex = 0xFF21383D,
        textPrimaryHex = 0xFFD3E2E6,
        textSecondaryHex = 0xFF95B0B9
    )

    val WARM = ThemePlugin(
        id = "plugin_warm",
        name = "Warm",
        styleMode = ThemeSurfaceStyle.FLAT,
        isDark = false,
        isBuiltIn = true,
        pageBgHex = 0xFFEAE2D3,
        vaultBgHex = 0xFFF2ECE0,
        blockSurfaceHex = 0xFFF0E9DC,
        elevatedSurfaceHex = 0xFFF7F2E7,
        pillMenuSurfaceHex = 0xFFE0D7C6,
        borderHex = 0xFFCEC3B0,
        borderStrongHex = 0xFFB0A38D,
        accentHex = 0xFF8F6524,
        accentSoftBgHex = 0xFFEDE3D2,
        textPrimaryHex = 0xFF362E24,
        textSecondaryHex = 0xFF6C5F50
    )

    val NEUMORPHIC = ThemePlugin(
        id = "plugin_neumorphic",
        name = "Neumorphic",
        styleMode = ThemeSurfaceStyle.NEUMORPHIC,
        isDark = false,
        isBuiltIn = true,
        pageBgHex = 0xFFE3E8EF,
        vaultBgHex = 0xFFDCE2EA,
        blockSurfaceHex = 0xFFE3E8EF,
        elevatedSurfaceHex = 0xFFECF1F7,
        pillMenuSurfaceHex = 0xFFE3E8EF,
        borderHex = 0xFFC5CEDB,
        borderStrongHex = 0xFFA6B2C4,
        accentHex = 0xFF3A7B8C,
        accentSoftBgHex = 0xFFD3E3E8,
        textPrimaryHex = 0xFF2A3441,
        textSecondaryHex = 0xFF5D6B7A
    )

    val GLASSMORPHIC = ThemePlugin(
        id = "plugin_glassmorphic",
        name = "Glassmorphic",
        styleMode = ThemeSurfaceStyle.GLASSMORPHIC,
        isDark = true,
        isBuiltIn = true,
        pageBgHex = 0xFF13232B,
        vaultBgHex = 0xFF0F1D24,
        blockSurfaceHex = 0xFF1E3642,
        elevatedSurfaceHex = 0xFF264352,
        pillMenuSurfaceHex = 0xFF213B48,
        borderHex = 0xFF4A7B8C,
        borderStrongHex = 0xFF68A2B5,
        accentHex = 0xFF62C1C9,
        accentSoftBgHex = 0xFF1D3E47,
        textPrimaryHex = 0xFFDCEBEF,
        textSecondaryHex = 0xFF98B7C2
    )

    val allBuiltIn: List<ThemePlugin> = listOf(
        DARK,
        LIGHT,
        ORIGINAL,
        WARM,
        NEUMORPHIC,
        GLASSMORPHIC
    )

    fun findById(id: String): ThemePlugin? = allBuiltIn.firstOrNull { it.id == id }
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
    val activePluginId: String = BuiltInThemePlugins.DARK.id,
    val installedCustomPlugins: List<ThemePlugin> = emptyList(),
    val useCustomAccentOverride: Boolean = false,
    val accentPreset: ObsidianAccentPreset = ObsidianAccentPreset.TEMPLATE_CYAN,
    val highContrastBorders: Boolean = false,
    val showFrontmatterHeader: Boolean = false
) {
    val allAvailablePlugins: List<ThemePlugin>
        get() = BuiltInThemePlugins.allBuiltIn + installedCustomPlugins

    fun resolveActivePlugin(): ThemePlugin {
        allAvailablePlugins.firstOrNull { it.id == activePluginId }?.let { return it }
        return when (baseTheme) {
            ObsidianBaseTheme.DARK -> BuiltInThemePlugins.DARK
            ObsidianBaseTheme.LIGHT -> BuiltInThemePlugins.LIGHT
            ObsidianBaseTheme.SOURCE_TEMPLATE -> BuiltInThemePlugins.ORIGINAL
            ObsidianBaseTheme.SEPIA -> BuiltInThemePlugins.WARM
            ObsidianBaseTheme.NEUMORPHIC -> BuiltInThemePlugins.NEUMORPHIC
            ObsidianBaseTheme.GLASSMORPHIC -> BuiltInThemePlugins.GLASSMORPHIC
        }
    }
}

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


