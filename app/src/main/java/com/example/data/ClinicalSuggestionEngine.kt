package com.example.data

import com.example.model.DrugItem
import com.example.model.PrescriptionFormState
import com.example.model.SymptomDiagnosisEntry
import com.example.model.TemperatureUnit

data class ScoredDiagnosisSuggestion(
    val entry: SymptomDiagnosisEntry,
    val score: Int,
    val matchReason: String,
    val extractedLabs: List<String>,
    val extractedRxRegimens: List<String>
)

data class PrescriptionSuggestion(
    val displayChipLabel: String,
    val fullRegimenLine: String,
    val linkedDrug: DrugItem? = null
)

data class ClinicalSuggestionReport(
    val vitalAlerts: List<String>,
    val symptomSuggestions: List<String>,
    val diagnosisSuggestions: List<ScoredDiagnosisSuggestion>,
    val prescriptionSuggestions: List<PrescriptionSuggestion>,
    val labWorkSuggestions: List<String>
)

object ClinicalSuggestionEngine {

    private val STOP_WORDS = setOf(
        "and", "the", "for", "with", "without", "from", "that", "this", "have", "has",
        "days", "day", "week", "weeks", "month", "months", "year", "years", "mild",
        "moderate", "severe", "acute", "chronic", "history", "patient", "pain", "after",
        "before", "daily", "twice", "tab", "cap", "syp", "mg", "ml"
    )

    fun evaluate(
        form: PrescriptionFormState,
        temperatureUnit: TemperatureUnit,
        symptomsDxDatabase: List<SymptomDiagnosisEntry>,
        drugDirectory: List<DrugItem>
    ): ClinicalSuggestionReport {
        // 1. Parse Vitals Signals
        val bpParts = form.bp.split("/").mapNotNull { it.trim().toIntOrNull() }
        val systolic = bpParts.getOrNull(0)
        val diastolic = bpParts.getOrNull(1)
        val hr = form.hr.trim().toIntOrNull()
        val rawTemp = form.temp.trim().toDoubleOrNull()
        val tempFahrenheit = when {
            rawTemp == null -> null
            temperatureUnit == TemperatureUnit.FAHRENHEIT -> rawTemp
            else -> (rawTemp * 9.0 / 5.0) + 32.0
        }
        val spo2 = form.spo2.trim().toIntOrNull()

        val isHypertensiveCrisis = (systolic != null && systolic >= 180) || (diastolic != null && diastolic >= 120)
        val isHypertensive = (systolic != null && systolic >= 140) || (diastolic != null && diastolic >= 90)
        val isHypotensive = (systolic != null && systolic < 90) || (diastolic != null && diastolic < 60)
        val isTachycardic = hr != null && hr > 100
        val isBradycardic = hr != null && hr < 60
        val isFebrile = tempFahrenheit != null && tempFahrenheit >= 99.8
        val isHighFever = tempFahrenheit != null && tempFahrenheit >= 102.0
        val isHypoxic = spo2 != null && spo2 <= 94

        val vitalAlerts = buildList {
            if (isHypertensiveCrisis) add("BP ${form.bp} mmHg (Hypertensive Crisis)")
            else if (isHypertensive) add("BP ${form.bp} mmHg (Elevated / HTN)")
            else if (isHypotensive) add("BP ${form.bp} mmHg (Hypotension)")

            if (isTachycardic) add("HR ${form.hr} bpm (Tachycardia)")
            else if (isBradycardic) add("HR ${form.hr} bpm (Bradycardia)")

            if (isHighFever) add("Temp ${form.temp}${temperatureUnit.symbol} (High Pyrexia)")
            else if (isFebrile) add("Temp ${form.temp}${temperatureUnit.symbol} (Febrile)")

            if (isHypoxic) add("SpO2 ${form.spo2}% (Hypoxemia)")
        }

        // 2. Tokenize Clinical Text
        val coTokens = extractTokens(form.chiefComplaint)
        val dxTokens = extractTokens(form.diagnosis)
        val rxTokens = extractTokens(form.prescription)
        val allActiveTokens = (coTokens + dxTokens + rxTokens).distinct()

        // 3. Score ICD-10 Symptoms & Diagnosis Database
        val scoredEntries = symptomsDxDatabase.map { entry ->
            var score = 0
            val reasons = mutableListOf<String>()

            // Direct ICD code match
            if (form.diagnosis.contains(entry.code, ignoreCase = true) ||
                form.chiefComplaint.contains(entry.code, ignoreCase = true)
            ) {
                score += 60
                reasons.add("ICD ${entry.code}")
            }

            // Diagnosis title overlap
            val dxOverlap = dxTokens.count { token ->
                entry.diagnosisTitle.contains(token, ignoreCase = true) ||
                    entry.symptomCluster.contains(token, ignoreCase = true)
            }
            if (dxOverlap > 0) {
                score += dxOverlap * 22
                reasons.add("Dx Match")
            }

            // Symptom cluster overlap with C/o
            val coOverlap = coTokens.count { token ->
                entry.symptomCluster.contains(token, ignoreCase = true) ||
                    entry.diagnosisTitle.contains(token, ignoreCase = true) ||
                    entry.clinicalNotesAndProtocol.contains(token, ignoreCase = true)
            }
            if (coOverlap > 0) {
                score += coOverlap * 16
                reasons.add("C/o Match ($coOverlap)")
            }

            // Vitals correlation scoring
            if (isHypertensive && (
                    entry.code.startsWith("I1") ||
                        entry.diagnosisTitle.contains("Hypertension", ignoreCase = true)
                    )
            ) {
                score += 32
                reasons.add("BP Signal")
            }

            if (isFebrile && (
                    entry.symptomCluster.contains("fever", ignoreCase = true) ||
                        entry.categorySystem.startsWith("Infectious", ignoreCase = true) ||
                        entry.code.startsWith("J0") || entry.code.startsWith("J1") ||
                        entry.code.startsWith("A9") || entry.code.startsWith("R50")
                    )
            ) {
                score += 24
                reasons.add("Febrile Signal")
            }

            if (isHypoxic && (
                    entry.categorySystem.startsWith("Respiratory", ignoreCase = true) ||
                        entry.symptomCluster.contains("dyspnea", ignoreCase = true) ||
                        entry.code.startsWith("J")
                    )
            ) {
                score += 28
                reasons.add("SpO2 Signal")
            }

            if (isTachycardic && (
                    entry.code.startsWith("I47") || entry.code.startsWith("I48") ||
                        entry.code.startsWith("R00") || entry.code.startsWith("E05") ||
                        entry.symptomCluster.contains("palpitations", ignoreCase = true)
                    )
            ) {
                score += 22
                reasons.add("HR Signal")
            }

            val (labsFromProtocol, rxFromProtocol) = parseProtocolWorkupAndTreatment(entry.clinicalNotesAndProtocol)

            ScoredDiagnosisSuggestion(
                entry = entry,
                score = score,
                matchReason = reasons.distinct().take(2).joinToString(" + ").ifBlank { entry.categorySystem },
                extractedLabs = labsFromProtocol,
                extractedRxRegimens = rxFromProtocol
            )
        }

        val topDiagnoses = scoredEntries
            .sortedWith(compareByDescending<ScoredDiagnosisSuggestion> { it.score }.thenBy { it.entry.code })
            .let { sorted ->
                val withPositiveScore = sorted.filter { it.score > 0 }
                if (withPositiveScore.size >= 4) withPositiveScore.take(5)
                else (withPositiveScore + sorted.filter { it.score == 0 }).distinctBy { it.entry.id }.take(5)
            }

        // 4. Generate Correlated Symptoms (C/o) Suggestions
        val currentCoLower = form.chiefComplaint.lowercase()
        val candidateSymptoms = mutableListOf<String>()

        if (isFebrile) {
            candidateSymptoms.add("Evening rise of fever with chills")
            candidateSymptoms.add("Generalized myalgia & malaise")
        }
        if (isHypertensive) {
            candidateSymptoms.add("Morning occipital headache")
            candidateSymptoms.add("Mild postural dizziness")
        }
        if (isHypoxic) {
            candidateSymptoms.add("Exertional dyspnea & chest tightness")
        }
        if (isTachycardic) {
            candidateSymptoms.add("Episodic palpitations")
        }

        topDiagnoses.forEach { scored ->
            scored.entry.symptomCluster
                .split(",", ";")
                .map { it.trim().replaceFirstChar { c -> c.uppercase() } }
                .filter { it.length in 4..48 }
                .forEach { phrase ->
                    candidateSymptoms.add(phrase)
                }
        }

        val symptomSuggestions = candidateSymptoms
            .distinctBy { it.lowercase() }
            .filter { phrase ->
                !currentCoLower.contains(phrase.lowercase()) &&
                    !currentCoLower.contains(phrase.take(12).lowercase())
            }
            .take(6)

        // 5. Generate Prescription (Rx) Suggestions (Formulary Drugs + Protocol Regimens)
        val currentRxLower = form.prescription.lowercase()
        val rxSuggestions = mutableListOf<PrescriptionSuggestion>()

        // Match drugs from client's Drug Directory against top matched ICD protocols & active tokens
        val topProtocolText = topDiagnoses.take(3).joinToString(" ") {
            "${it.entry.diagnosisTitle} ${it.entry.clinicalNotesAndProtocol} ${it.entry.categorySystem}"
        }.lowercase()

        val scoredDrugs = drugDirectory.map { drug ->
            var dScore = 0
            val drugFirstWord = drug.name.substringBefore(" ").substringBefore("+").trim().lowercase()
            if (drugFirstWord.length >= 4 && topProtocolText.contains(drugFirstWord)) {
                dScore += 35
            }
            allActiveTokens.forEach { token ->
                if (drug.name.contains(token, ignoreCase = true) ||
                    drug.categoryAndNotes.contains(token, ignoreCase = true)
                ) {
                    dScore += 18
                }
            }
            if (isFebrile && (drug.name.contains("Paracetamol", true) || drug.categoryAndNotes.contains("Antipyretic", true))) {
                dScore += 20
            }
            if (isHypertensive && (drug.name.contains("Telmisartan", true) || drug.name.contains("Amlodipine", true) || drug.categoryAndNotes.contains("Antihypertensive", true))) {
                dScore += 25
            }
            drug to dScore
        }.sortedByDescending { it.second }

        scoredDrugs.forEach { (drug, dScore) ->
            val alreadyInRx = currentRxLower.contains(drug.name.lowercase())
            if (!alreadyInRx && (dScore > 0 || rxSuggestions.size < 3)) {
                rxSuggestions.add(
                    PrescriptionSuggestion(
                        displayChipLabel = "[[${drug.name}]] ${drug.strengthAndForm}",
                        fullRegimenLine = "${drug.name} (${drug.strengthAndForm}) — ${drug.defaultDosage}",
                        linkedDrug = drug
                    )
                )
            }
        }

        // Also add protocol-specific regimens from top diagnoses
        topDiagnoses.take(2).forEach { scored ->
            scored.extractedRxRegimens.forEach { regimen ->
                val cleanRegimen = regimen.trim()
                val alreadyInRx = currentRxLower.contains(cleanRegimen.take(12).lowercase())
                val alreadySuggested = rxSuggestions.any {
                    it.fullRegimenLine.contains(cleanRegimen.take(10), ignoreCase = true)
                }
                if (!alreadyInRx && !alreadySuggested && cleanRegimen.length >= 5) {
                    rxSuggestions.add(
                        PrescriptionSuggestion(
                            displayChipLabel = "+Rx: ${cleanRegimen.take(30)}",
                            fullRegimenLine = cleanRegimen,
                            linkedDrug = null
                        )
                    )
                }
            }
        }

        // 6. Generate Lab Works (Labs) Suggestions
        val currentLabsLower = form.labWorks.lowercase()
        val candidateLabs = mutableListOf<String>()

        // Vitals-driven mandatory labs
        if (isFebrile) {
            candidateLabs.add("CBC with Differential & ESR")
            candidateLabs.add("Quantitative CRP")
            if (isHighFever) {
                candidateLabs.add("Dengue NS1 / Malaria RDT & Blood Culture")
            }
        }
        if (isHypertensive) {
            candidateLabs.add("12-Lead ECG")
            candidateLabs.add("Renal Function Panel (Creatinine, eGFR) & Urine ACR")
            candidateLabs.add("Fasting Lipid Profile")
        }
        if (isHypoxic) {
            candidateLabs.add("Chest X-Ray PA View")
            candidateLabs.add("Arterial Blood Gas (ABG) & Pulse Oximetry")
        }
        if (isTachycardic) {
            candidateLabs.add("12-Lead ECG & Thyroid Profile (TSH, Free T4)")
        }

        // Protocol-derived labs from top matched ICD-10 diagnoses
        topDiagnoses.take(3).forEach { scored ->
            candidateLabs.addAll(scored.extractedLabs)
        }

        // Baseline clinical panels if few labs matched
        candidateLabs.addAll(
            listOf(
                "CBC with Differential & ESR",
                "Fasting & PP Blood Glucose / HbA1c",
                "Renal Function Test (Serum Creatinine & Electrolytes)",
                "Liver Function Test (LFT Panel)",
                "Urine Routine & Microscopy (R/M)",
                "Chest X-Ray PA View",
                "12-Lead Electrocardiogram (ECG)"
            )
        )

        val labSuggestions = candidateLabs
            .map { it.trim() }
            .filter { it.length >= 3 }
            .distinctBy { it.lowercase() }
            .filter { lab ->
                !currentLabsLower.contains(lab.lowercase()) &&
                    !currentLabsLower.contains(lab.take(10).lowercase())
            }
            .take(6)

        return ClinicalSuggestionReport(
            vitalAlerts = vitalAlerts,
            symptomSuggestions = symptomSuggestions,
            diagnosisSuggestions = topDiagnoses,
            prescriptionSuggestions = rxSuggestions.take(6),
            labWorkSuggestions = labSuggestions
        )
    }

    private fun extractTokens(text: String): List<String> {
        return text
            .lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .distinct()
    }

    /**
     * Splits an ICD-10 `clinicalNotesAndProtocol` string (formatted as `"Workup / Labs • Treatment / Rx"`)
     * into clean laboratory/diagnostic items and prescription regimen items.
     */
    private fun parseProtocolWorkupAndTreatment(protocol: String): Pair<List<String>, List<String>> {
        val parts = protocol.split("•")
        val workupRaw = if (parts.size >= 2) parts.first() else ""
        val treatmentRaw = if (parts.size >= 2) parts.drop(1).joinToString(" • ") else protocol

        val labs = workupRaw
            .split(",", ";", "+")
            .map { it.trim() }
            .filter { item ->
                item.length in 3..55 &&
                    !item.startsWith("Avoid", ignoreCase = true) &&
                    !item.startsWith("Keep", ignoreCase = true) &&
                    !item.startsWith("Dark room", ignoreCase = true) &&
                    !item.startsWith("Elevate", ignoreCase = true)
            }

        val regimens = treatmentRaw
            .split("+", ";", ",")
            .map { it.trim() }
            .filter { item ->
                item.length in 4..60
            }

        return labs to regimens
    }
}
