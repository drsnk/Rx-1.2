package com.example.data

import android.content.Context
import com.example.model.ClinicProfile
import com.example.model.DatabaseExportFormat
import com.example.model.DatabaseScope
import com.example.model.DrugItem
import com.example.model.PatientRecord
import com.example.model.SymptomDiagnosisEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ParsedDatabasePayload(
    val patientRecords: List<PatientRecord>? = null,
    val drugDirectory: List<DrugItem>? = null,
    val symptomsDxDatabase: List<SymptomDiagnosisEntry>? = null,
    val clinicProfile: ClinicProfile? = null,
    val summaryDescription: String = ""
) {
    val isEmpty: Boolean
        get() = patientRecords.isNullOrEmpty() &&
            drugDirectory.isNullOrEmpty() &&
            symptomsDxDatabase.isNullOrEmpty() &&
            clinicProfile == null
}

data class SmartVaultMergeResult(
    val patientRecords: List<PatientRecord>,
    val drugDirectory: List<DrugItem>,
    val symptomsDxDatabase: List<SymptomDiagnosisEntry>,
    val clinicProfile: ClinicProfile,
    val addedCount: Int,
    val updatedCount: Int,
    val summaryText: String
)

object VaultDatabaseSerializer {

    private const val LOCAL_VAULT_FILENAME = "medglass_active_client_vault_v2.json"
    private const val DEFAULT_BASELINE_EPOCH_MS = 1764800000000L

    fun exportDatabase(
        scope: DatabaseScope,
        format: DatabaseExportFormat,
        patientRecords: List<PatientRecord>,
        drugDirectory: List<DrugItem>,
        symptomsDxDatabase: List<SymptomDiagnosisEntry>,
        clinicProfile: ClinicProfile
    ): String {
        if (format == DatabaseExportFormat.CSV && scope.supportsCsv) {
            return when (scope) {
                DatabaseScope.PATIENT_RECORDS -> exportRecordsCsv(patientRecords)
                DatabaseScope.DRUG_DIRECTORY -> exportDrugsCsv(drugDirectory)
                DatabaseScope.SYMPTOMS_DX -> exportSymptomsDxCsv(symptomsDxDatabase)
                DatabaseScope.ALL_VAULT -> exportFullVaultJson(
                    patientRecords = patientRecords,
                    drugDirectory = drugDirectory,
                    symptomsDxDatabase = symptomsDxDatabase,
                    clinicProfile = clinicProfile
                )
            }
        }

        return when (scope) {
            DatabaseScope.ALL_VAULT -> exportFullVaultJson(
                patientRecords = patientRecords,
                drugDirectory = drugDirectory,
                symptomsDxDatabase = symptomsDxDatabase,
                clinicProfile = clinicProfile
            )
            DatabaseScope.PATIENT_RECORDS -> {
                val root = JSONObject()
                root.put("schemaVersion", 1)
                root.put("databaseType", DatabaseScope.PATIENT_RECORDS.name)
                root.put("patientRecords", serializePatientRecords(patientRecords))
                root.toString(2)
            }
            DatabaseScope.DRUG_DIRECTORY -> {
                val root = JSONObject()
                root.put("schemaVersion", 1)
                root.put("databaseType", DatabaseScope.DRUG_DIRECTORY.name)
                root.put("drugDirectory", serializeDrugDirectory(drugDirectory))
                root.toString(2)
            }
            DatabaseScope.SYMPTOMS_DX -> {
                val root = JSONObject()
                root.put("schemaVersion", 1)
                root.put("databaseType", DatabaseScope.SYMPTOMS_DX.name)
                root.put("symptomsDxDatabase", serializeSymptomsDx(symptomsDxDatabase))
                root.toString(2)
            }
        }
    }

    fun exportFullVaultJson(
        patientRecords: List<PatientRecord>,
        drugDirectory: List<DrugItem>,
        symptomsDxDatabase: List<SymptomDiagnosisEntry>,
        clinicProfile: ClinicProfile
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("databaseType", DatabaseScope.ALL_VAULT.name)
        root.put("clinicProfile", serializeClinicProfile(clinicProfile))
        root.put("patientRecords", serializePatientRecords(patientRecords))
        root.put("drugDirectory", serializeDrugDirectory(drugDirectory))
        root.put("symptomsDxDatabase", serializeSymptomsDx(symptomsDxDatabase))
        return root.toString(2)
    }

    fun parseImportPayload(
        rawContent: String,
        targetScope: DatabaseScope
    ): Result<ParsedDatabasePayload> {
        val trimmed = rawContent.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("The selected database file is empty."))
        }

        return runCatching {
            if (trimmed.startsWith("{")) {
                parseJsonObjectPayload(JSONObject(trimmed), targetScope)
            } else if (trimmed.startsWith("[")) {
                parseJsonArrayPayload(JSONArray(trimmed), targetScope)
            } else {
                parseCsvPayload(trimmed, targetScope)
            }
        }
    }

    fun saveVaultToInternalStorage(
        context: Context,
        patientRecords: List<PatientRecord>,
        drugDirectory: List<DrugItem>,
        symptomsDxDatabase: List<SymptomDiagnosisEntry>,
        clinicProfile: ClinicProfile
    ) {
        runCatching {
            val json = exportFullVaultJson(
                patientRecords = patientRecords,
                drugDirectory = drugDirectory,
                symptomsDxDatabase = symptomsDxDatabase,
                clinicProfile = clinicProfile
            )
            File(context.filesDir, LOCAL_VAULT_FILENAME).writeText(json, Charsets.UTF_8)
        }
    }

    fun loadVaultFromInternalStorage(context: Context): ParsedDatabasePayload? {
        return runCatching {
            val file = File(context.filesDir, LOCAL_VAULT_FILENAME)
            if (!file.exists()) return null
            val content = file.readText(Charsets.UTF_8)
            parseImportPayload(content, DatabaseScope.ALL_VAULT).getOrNull()
        }.getOrNull()
    }

    fun deleteInternalStorageVault(context: Context) {
        runCatching {
            val file = File(context.filesDir, LOCAL_VAULT_FILENAME)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    /**
     * Smart Timestamp Merge Engine:
     * Merges an incoming [ParsedDatabasePayload] with the current local vault state by comparing
     * `lastModifiedEpochMs` on each matching ID / key, keeping the newest edits and appending all unique additions.
     */
    fun smartTimestampMergePayload(
        currentRecords: List<PatientRecord>,
        currentDrugs: List<DrugItem>,
        currentSymptomsDx: List<SymptomDiagnosisEntry>,
        currentProfile: ClinicProfile,
        incoming: ParsedDatabasePayload
    ): SmartVaultMergeResult {
        var addedTotal = 0
        var updatedTotal = 0
        val diffLabels = mutableListOf<String>()

        // 1. Merge Patient Records
        val mergedRecords = if (incoming.patientRecords != null) {
            val byId = currentRecords.associateBy { it.id }.toMutableMap()
            val orderedIds = currentRecords.map { it.id }.toMutableList()
            val prependedIds = mutableListOf<String>()
            var recAdded = 0
            var recUpdated = 0

            incoming.patientRecords.forEach { inc ->
                val existing = byId[inc.id]
                if (existing == null) {
                    byId[inc.id] = inc
                    prependedIds.add(inc.id)
                    recAdded++
                } else if (existing != inc) {
                    if (inc.lastModifiedEpochMs >= existing.lastModifiedEpochMs) {
                        byId[inc.id] = inc
                        recUpdated++
                    }
                }
            }
            addedTotal += recAdded
            updatedTotal += recUpdated
            if (recAdded > 0 || recUpdated > 0) {
                diffLabels.add("Records (+$recAdded / ~$recUpdated)")
            }
            (prependedIds + orderedIds).distinct().mapNotNull { byId[it] }
        } else {
            currentRecords
        }

        // 2. Merge Drug Directory
        val mergedDrugs = if (incoming.drugDirectory != null) {
            val byId = currentDrugs.associateBy { it.id }.toMutableMap()
            val orderedIds = currentDrugs.map { it.id }.toMutableList()
            val prependedIds = mutableListOf<String>()
            var drugAdded = 0
            var drugUpdated = 0

            incoming.drugDirectory.forEach { inc ->
                val matchKey = byId.keys.firstOrNull { key ->
                    key.equals(inc.id, ignoreCase = true) ||
                        byId[key]?.name?.equals(inc.name, ignoreCase = true) == true
                }
                if (matchKey == null) {
                    byId[inc.id] = inc
                    prependedIds.add(inc.id)
                    drugAdded++
                } else {
                    val existing = byId[matchKey]!!
                    val normalizedInc = inc.copy(id = matchKey)
                    if (existing != normalizedInc && normalizedInc.lastModifiedEpochMs >= existing.lastModifiedEpochMs) {
                        byId[matchKey] = normalizedInc
                        drugUpdated++
                    }
                }
            }
            addedTotal += drugAdded
            updatedTotal += drugUpdated
            if (drugAdded > 0 || drugUpdated > 0) {
                diffLabels.add("Drugs (+$drugAdded / ~$drugUpdated)")
            }
            (prependedIds + orderedIds).distinct().mapNotNull { byId[it] }
        } else {
            currentDrugs
        }

        // 3. Merge Symptoms & Diagnosis Protocols
        val mergedSymptoms = if (incoming.symptomsDxDatabase != null) {
            val byId = currentSymptomsDx.associateBy { it.id }.toMutableMap()
            val orderedIds = currentSymptomsDx.map { it.id }.toMutableList()
            val prependedIds = mutableListOf<String>()
            var sdxAdded = 0
            var sdxUpdated = 0

            incoming.symptomsDxDatabase.forEach { inc ->
                val matchKey = byId.keys.firstOrNull { key ->
                    key.equals(inc.id, ignoreCase = true) ||
                        (byId[key]?.code?.equals(inc.code, ignoreCase = true) == true &&
                            byId[key]?.diagnosisTitle?.equals(inc.diagnosisTitle, ignoreCase = true) == true)
                }
                if (matchKey == null) {
                    byId[inc.id] = inc
                    prependedIds.add(inc.id)
                    sdxAdded++
                } else {
                    val existing = byId[matchKey]!!
                    val normalizedInc = inc.copy(id = matchKey)
                    if (existing != normalizedInc && normalizedInc.lastModifiedEpochMs >= existing.lastModifiedEpochMs) {
                        byId[matchKey] = normalizedInc
                        sdxUpdated++
                    }
                }
            }
            addedTotal += sdxAdded
            updatedTotal += sdxUpdated
            if (sdxAdded > 0 || sdxUpdated > 0) {
                diffLabels.add("Dx (+$sdxAdded / ~$sdxUpdated)")
            }
            (prependedIds + orderedIds).distinct().mapNotNull { byId[it] }
        } else {
            currentSymptomsDx
        }

        // 4. Merge Clinic Profile
        val mergedProfile = if (incoming.clinicProfile != null &&
            incoming.clinicProfile != currentProfile &&
            incoming.clinicProfile.lastModifiedEpochMs >= currentProfile.lastModifiedEpochMs
        ) {
            updatedTotal++
            diffLabels.add("Clinic Profile updated")
            incoming.clinicProfile
        } else {
            currentProfile
        }

        val summary = if (diffLabels.isEmpty()) {
            "All databases already up-to-date (0 changes)"
        } else {
            diffLabels.joinToString(" • ")
        }

        return SmartVaultMergeResult(
            patientRecords = mergedRecords,
            drugDirectory = mergedDrugs,
            symptomsDxDatabase = mergedSymptoms,
            clinicProfile = mergedProfile,
            addedCount = addedTotal,
            updatedCount = updatedTotal,
            summaryText = summary
        )
    }

    private fun parseJsonObjectPayload(
        obj: JSONObject,
        targetScope: DatabaseScope
    ): ParsedDatabasePayload {
        val hasRecordsKey = obj.has("patientRecords")
        val hasDrugsKey = obj.has("drugDirectory")
        val hasSymptomsKey = obj.has("symptomsDxDatabase")
        val hasClinicKey = obj.has("clinicProfile")

        val records = if (hasRecordsKey && (targetScope == DatabaseScope.ALL_VAULT || targetScope == DatabaseScope.PATIENT_RECORDS || (!hasDrugsKey && !hasSymptomsKey))) {
            parsePatientRecordsJson(obj.optJSONArray("patientRecords"))
        } else null

        val drugs = if (hasDrugsKey && (targetScope == DatabaseScope.ALL_VAULT || targetScope == DatabaseScope.DRUG_DIRECTORY || (!hasRecordsKey && !hasSymptomsKey))) {
            parseDrugDirectoryJson(obj.optJSONArray("drugDirectory"))
        } else null

        val symptomsDx = if (hasSymptomsKey && (targetScope == DatabaseScope.ALL_VAULT || targetScope == DatabaseScope.SYMPTOMS_DX || (!hasRecordsKey && !hasDrugsKey))) {
            parseSymptomsDxJson(obj.optJSONArray("symptomsDxDatabase"))
        } else null

        val profile = if (hasClinicKey && targetScope == DatabaseScope.ALL_VAULT) {
            obj.optJSONObject("clinicProfile")?.let { parseClinicProfileJson(it) }
        } else null

        // Fallback if the user selected a specific tab scope and imported a full vault file
        val finalRecords = records ?: if (targetScope == DatabaseScope.PATIENT_RECORDS && hasRecordsKey) {
            parsePatientRecordsJson(obj.optJSONArray("patientRecords"))
        } else null

        val finalDrugs = drugs ?: if (targetScope == DatabaseScope.DRUG_DIRECTORY && hasDrugsKey) {
            parseDrugDirectoryJson(obj.optJSONArray("drugDirectory"))
        } else null

        val finalSymptoms = symptomsDx ?: if (targetScope == DatabaseScope.SYMPTOMS_DX && hasSymptomsKey) {
            parseSymptomsDxJson(obj.optJSONArray("symptomsDxDatabase"))
        } else null

        val parts = mutableListOf<String>()
        finalRecords?.let { parts.add("${it.size} records") }
        finalDrugs?.let { parts.add("${it.size} drugs") }
        finalSymptoms?.let { parts.add("${it.size} protocols") }
        if (profile != null) parts.add("clinic profile")

        if (parts.isEmpty()) {
            throw IllegalArgumentException("No matching database tables found in JSON file.")
        }

        return ParsedDatabasePayload(
            patientRecords = finalRecords,
            drugDirectory = finalDrugs,
            symptomsDxDatabase = finalSymptoms,
            clinicProfile = profile,
            summaryDescription = parts.joinToString(", ")
        )
    }

    private fun parseJsonArrayPayload(
        array: JSONArray,
        targetScope: DatabaseScope
    ): ParsedDatabasePayload {
        if (array.length() == 0) {
            return when (targetScope) {
                DatabaseScope.PATIENT_RECORDS -> ParsedDatabasePayload(patientRecords = emptyList(), summaryDescription = "0 records")
                DatabaseScope.DRUG_DIRECTORY -> ParsedDatabasePayload(drugDirectory = emptyList(), summaryDescription = "0 drugs")
                DatabaseScope.SYMPTOMS_DX -> ParsedDatabasePayload(symptomsDxDatabase = emptyList(), summaryDescription = "0 protocols")
                DatabaseScope.ALL_VAULT -> throw IllegalArgumentException("Empty JSON array; select a specific database table to import.")
            }
        }

        val first = array.optJSONObject(0)
            ?: throw IllegalArgumentException("JSON array must contain database objects.")

        val detectedScope = when {
            first.has("patientName") || first.has("vitalsSummary") -> DatabaseScope.PATIENT_RECORDS
            first.has("strengthAndForm") || first.has("defaultDosage") -> DatabaseScope.DRUG_DIRECTORY
            first.has("symptomCluster") || first.has("diagnosisTitle") || first.has("code") -> DatabaseScope.SYMPTOMS_DX
            else -> targetScope
        }

        return when (detectedScope) {
            DatabaseScope.PATIENT_RECORDS -> {
                val list = parsePatientRecordsJson(array)
                ParsedDatabasePayload(
                    patientRecords = list,
                    summaryDescription = "${list.size} records"
                )
            }
            DatabaseScope.DRUG_DIRECTORY -> {
                val list = parseDrugDirectoryJson(array)
                ParsedDatabasePayload(
                    drugDirectory = list,
                    summaryDescription = "${list.size} drugs"
                )
            }
            DatabaseScope.SYMPTOMS_DX -> {
                val list = parseSymptomsDxJson(array)
                ParsedDatabasePayload(
                    symptomsDxDatabase = list,
                    summaryDescription = "${list.size} protocols"
                )
            }
            DatabaseScope.ALL_VAULT -> {
                throw IllegalArgumentException("Unrecognized JSON array format. Please choose Records, Drugs, or Dx & C/o.")
            }
        }
    }

    private fun parseCsvPayload(
        csvText: String,
        targetScope: DatabaseScope
    ): ParsedDatabasePayload {
        val rows = parseCsvRows(csvText).filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) {
            throw IllegalArgumentException("No valid rows found in CSV.")
        }

        val firstRowLower = rows.first().map { it.trim().lowercase() }
        val hasHeader = firstRowLower.any {
            it == "id" || it == "patientname" || it == "patient_name" ||
                it == "name" || it == "drugname" || it == "strengthandform" ||
                it == "code" || it == "icd" || it == "symptomcluster" || it == "diagnosistitle"
        }

        val detectedScope = when {
            firstRowLower.any { it.contains("patient") || it.contains("vitals") } -> DatabaseScope.PATIENT_RECORDS
            firstRowLower.any { it.contains("strength") || it.contains("dosage") || it == "drug" } -> DatabaseScope.DRUG_DIRECTORY
            firstRowLower.any { it.contains("symptom") || it.contains("icd") || it == "code" } -> DatabaseScope.SYMPTOMS_DX
            targetScope != DatabaseScope.ALL_VAULT -> targetScope
            else -> {
                val colCount = rows.first().size
                when {
                    colCount >= 7 -> DatabaseScope.PATIENT_RECORDS
                    colCount == 6 -> DatabaseScope.SYMPTOMS_DX
                    else -> DatabaseScope.DRUG_DIRECTORY
                }
            }
        }

        val dataRows = if (hasHeader) rows.drop(1) else rows

        return when (detectedScope) {
            DatabaseScope.PATIENT_RECORDS -> {
                val records = dataRows.mapIndexed { idx, cols ->
                    PatientRecord(
                        id = cols.getOrNull(0)?.trim().takeUnless { it.isNullOrEmpty() } ?: "PT-${2000 + idx + 1}",
                        patientName = cols.getOrNull(1)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Imported Patient ${idx + 1}",
                        ageGender = cols.getOrNull(2)?.trim().takeUnless { it.isNullOrEmpty() } ?: "--",
                        date = cols.getOrNull(3)?.trim().takeUnless { it.isNullOrEmpty() } ?: "2026-12-04",
                        vitalsSummary = cols.getOrNull(4)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Stable",
                        chiefComplaint = cols.getOrNull(5)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Imported consultation",
                        diagnosis = cols.getOrNull(6)?.trim().takeUnless { it.isNullOrEmpty() } ?: "General review",
                        prescriptionSummary = cols.getOrNull(7)?.trim().takeUnless { it.isNullOrEmpty() }
                            ?: cols.getOrNull(5)?.trim().orEmpty(),
                        labWorksSummary = cols.getOrNull(8)?.trim().takeUnless { it.isNullOrEmpty() } ?: "CBC, CRP",
                        contact = cols.getOrNull(9)?.trim().orEmpty(),
                        address = cols.getOrNull(10)?.trim().orEmpty()
                    )
                }
                ParsedDatabasePayload(
                    patientRecords = records,
                    summaryDescription = "${records.size} records (CSV)"
                )
            }

            DatabaseScope.DRUG_DIRECTORY -> {
                val drugs = dataRows.mapIndexed { idx, cols ->
                    DrugItem(
                        id = cols.getOrNull(0)?.trim().takeUnless { it.isNullOrEmpty() } ?: "DRG-${300 + idx + 1}",
                        name = cols.getOrNull(1)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Imported Drug ${idx + 1}",
                        strengthAndForm = cols.getOrNull(2)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Standard Form",
                        defaultDosage = cols.getOrNull(3)?.trim().takeUnless { it.isNullOrEmpty() } ?: "As directed",
                        categoryAndNotes = cols.getOrNull(4)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Imported Formulary"
                    )
                }
                ParsedDatabasePayload(
                    drugDirectory = drugs,
                    summaryDescription = "${drugs.size} drugs (CSV)"
                )
            }

            DatabaseScope.SYMPTOMS_DX, DatabaseScope.ALL_VAULT -> {
                val entries = dataRows.mapIndexed { idx, cols ->
                    SymptomDiagnosisEntry(
                        id = cols.getOrNull(0)?.trim().takeUnless { it.isNullOrEmpty() } ?: "SDX-${400 + idx + 1}",
                        code = cols.getOrNull(1)?.trim().takeUnless { it.isNullOrEmpty() } ?: "R69",
                        symptomCluster = cols.getOrNull(2)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Imported symptoms",
                        diagnosisTitle = cols.getOrNull(3)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Imported Diagnosis",
                        categorySystem = cols.getOrNull(4)?.trim().takeUnless { it.isNullOrEmpty() } ?: "General",
                        clinicalNotesAndProtocol = cols.getOrNull(5)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Standard protocol"
                    )
                }
                ParsedDatabasePayload(
                    symptomsDxDatabase = entries,
                    summaryDescription = "${entries.size} protocols (CSV)"
                )
            }
        }
    }

    private fun serializeClinicProfile(profile: ClinicProfile): JSONObject {
        return JSONObject().apply {
            put("doctorName", profile.doctorName)
            put("signatureSealText", profile.signatureSealText)
            put("hospitalName", profile.hospitalName)
            put("address", profile.address)
            put("contact", profile.contact)
            put("lastModifiedEpochMs", profile.lastModifiedEpochMs)
        }
    }

    private fun parseClinicProfileJson(obj: JSONObject): ClinicProfile {
        val defaults = ClinicProfile()
        return ClinicProfile(
            doctorName = obj.optString("doctorName", defaults.doctorName).ifBlank { defaults.doctorName },
            signatureSealText = obj.optString("signatureSealText", defaults.signatureSealText).ifBlank { defaults.signatureSealText },
            hospitalName = obj.optString("hospitalName", defaults.hospitalName).ifBlank { defaults.hospitalName },
            address = obj.optString("address", defaults.address).ifBlank { defaults.address },
            contact = obj.optString("contact", defaults.contact).ifBlank { defaults.contact },
            lastModifiedEpochMs = obj.optLong("lastModifiedEpochMs", DEFAULT_BASELINE_EPOCH_MS)
        )
    }

    private fun serializePatientRecords(records: List<PatientRecord>): JSONArray {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("patientName", rec.patientName)
                    put("ageGender", rec.ageGender)
                    put("date", rec.date)
                    put("vitalsSummary", rec.vitalsSummary)
                    put("chiefComplaint", rec.chiefComplaint)
                    put("diagnosis", rec.diagnosis)
                    put("prescriptionSummary", rec.prescriptionSummary)
                    put("labWorksSummary", rec.labWorksSummary)
                    put("contact", rec.contact)
                    put("address", rec.address)
                    put("lastModifiedEpochMs", rec.lastModifiedEpochMs)
                }
            )
        }
        return arr
    }

    private fun parsePatientRecordsJson(arr: JSONArray?): List<PatientRecord> {
        if (arr == null) return emptyList()
        val list = mutableListOf<PatientRecord>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                PatientRecord(
                    id = obj.optString("id").ifBlank { "PT-${2000 + i + 1}" },
                    patientName = obj.optString("patientName").ifBlank { "Unnamed Patient" },
                    ageGender = obj.optString("ageGender").ifBlank { "--" },
                    date = obj.optString("date").ifBlank { "2026-12-04" },
                    vitalsSummary = obj.optString("vitalsSummary").ifBlank { "Stable" },
                    chiefComplaint = obj.optString("chiefComplaint").ifBlank { "Routine consultation" },
                    diagnosis = obj.optString("diagnosis").ifBlank { "General checkup" },
                    prescriptionSummary = obj.optString("prescriptionSummary").ifBlank { "Observed" },
                    labWorksSummary = obj.optString("labWorksSummary").ifBlank { "CBC, Routine Panel" },
                    contact = obj.optString("contact"),
                    address = obj.optString("address"),
                    lastModifiedEpochMs = obj.optLong("lastModifiedEpochMs", DEFAULT_BASELINE_EPOCH_MS)
                )
            )
        }
        return list
    }

    private fun serializeDrugDirectory(drugs: List<DrugItem>): JSONArray {
        val arr = JSONArray()
        drugs.forEach { drug ->
            arr.put(
                JSONObject().apply {
                    put("id", drug.id)
                    put("name", drug.name)
                    put("strengthAndForm", drug.strengthAndForm)
                    put("defaultDosage", drug.defaultDosage)
                    put("categoryAndNotes", drug.categoryAndNotes)
                    put("lastModifiedEpochMs", drug.lastModifiedEpochMs)
                }
            )
        }
        return arr
    }

    private fun parseDrugDirectoryJson(arr: JSONArray?): List<DrugItem> {
        if (arr == null) return emptyList()
        val list = mutableListOf<DrugItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                DrugItem(
                    id = obj.optString("id").ifBlank { "DRG-${300 + i + 1}" },
                    name = obj.optString("name").ifBlank { "Unnamed Drug" },
                    strengthAndForm = obj.optString("strengthAndForm").ifBlank { "Standard Form" },
                    defaultDosage = obj.optString("defaultDosage").ifBlank { "As directed" },
                    categoryAndNotes = obj.optString("categoryAndNotes").ifBlank { "Clinical Formulary" },
                    lastModifiedEpochMs = obj.optLong("lastModifiedEpochMs", DEFAULT_BASELINE_EPOCH_MS)
                )
            )
        }
        return list
    }

    private fun serializeSymptomsDx(entries: List<SymptomDiagnosisEntry>): JSONArray {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("code", entry.code)
                    put("symptomCluster", entry.symptomCluster)
                    put("diagnosisTitle", entry.diagnosisTitle)
                    put("categorySystem", entry.categorySystem)
                    put("clinicalNotesAndProtocol", entry.clinicalNotesAndProtocol)
                    put("lastModifiedEpochMs", entry.lastModifiedEpochMs)
                }
            )
        }
        return arr
    }

    private fun parseSymptomsDxJson(arr: JSONArray?): List<SymptomDiagnosisEntry> {
        if (arr == null) return emptyList()
        val list = mutableListOf<SymptomDiagnosisEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            list.add(
                SymptomDiagnosisEntry(
                    id = obj.optString("id").ifBlank { "SDX-${400 + i + 1}" },
                    code = obj.optString("code").ifBlank { "R69" },
                    symptomCluster = obj.optString("symptomCluster").ifBlank { "Clinical symptoms" },
                    diagnosisTitle = obj.optString("diagnosisTitle").ifBlank { "Clinical Diagnosis" },
                    categorySystem = obj.optString("categorySystem").ifBlank { "General Medicine" },
                    clinicalNotesAndProtocol = obj.optString("clinicalNotesAndProtocol").ifBlank { "Standard protocol" },
                    lastModifiedEpochMs = obj.optLong("lastModifiedEpochMs", DEFAULT_BASELINE_EPOCH_MS)
                )
            )
        }
        return list
    }

    private fun exportRecordsCsv(records: List<PatientRecord>): String {
        val sb = StringBuilder()
        sb.appendLine("id,patientName,ageGender,date,vitalsSummary,chiefComplaint,diagnosis,prescriptionSummary,labWorksSummary,contact,address")
        records.forEach { r ->
            sb.appendLine(
                listOf(
                    r.id,
                    r.patientName,
                    r.ageGender,
                    r.date,
                    r.vitalsSummary,
                    r.chiefComplaint,
                    r.diagnosis,
                    r.prescriptionSummary,
                    r.labWorksSummary,
                    r.contact,
                    r.address
                ).joinToString(",") { escapeCsvField(it) }
            )
        }
        return sb.toString().trimEnd()
    }

    private fun exportDrugsCsv(drugs: List<DrugItem>): String {
        val sb = StringBuilder()
        sb.appendLine("id,name,strengthAndForm,defaultDosage,categoryAndNotes")
        drugs.forEach { d ->
            sb.appendLine(
                listOf(
                    d.id,
                    d.name,
                    d.strengthAndForm,
                    d.defaultDosage,
                    d.categoryAndNotes
                ).joinToString(",") { escapeCsvField(it) }
            )
        }
        return sb.toString().trimEnd()
    }

    private fun exportSymptomsDxCsv(entries: List<SymptomDiagnosisEntry>): String {
        val sb = StringBuilder()
        sb.appendLine("id,code,symptomCluster,diagnosisTitle,categorySystem,clinicalNotesAndProtocol")
        entries.forEach { e ->
            sb.appendLine(
                listOf(
                    e.id,
                    e.code,
                    e.symptomCluster,
                    e.diagnosisTitle,
                    e.categorySystem,
                    e.clinicalNotesAndProtocol
                ).joinToString(",") { escapeCsvField(it) }
            )
        }
        return sb.toString().trimEnd()
    }

    private fun escapeCsvField(value: String): String {
        val cleaned = value.replace("\r\n", " ").replace("\n", " ")
        return if (cleaned.contains(",") || cleaned.contains("\"")) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }

    private fun parseCsvRows(csvText: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < csvText.length) {
            val c = csvText[i]
            when {
                inQuotes -> {
                    if (c == '"') {
                        if (i + 1 < csvText.length && csvText[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(c)
                    }
                }
                c == '"' -> {
                    inQuotes = true
                }
                c == ',' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                c == '\r' -> {
                    // ignore CR
                }
                c == '\n' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> {
                    currentField.append(c)
                }
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }

        return rows
    }
}
