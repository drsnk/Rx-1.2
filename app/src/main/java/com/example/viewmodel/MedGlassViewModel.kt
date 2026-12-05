package com.example.viewmodel

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Icd10ClassificationDatabase
import com.example.data.LocalLanP2pSyncNode
import com.example.data.ServerlessQrAndFileSync
import com.example.data.SmartVaultMergeResult
import com.example.data.VaultDatabaseSerializer
import com.example.model.AppSection
import com.example.model.ClinicProfile
import com.example.model.DatabaseExportFormat
import com.example.model.DatabaseImportMode
import com.example.model.DatabaseScope
import com.example.model.DiscoveredSyncPeer
import com.example.model.DrugItem
import com.example.model.MenuBarPosition
import com.example.model.MenuDockSide
import com.example.model.ObsidianThemeConfig
import com.example.model.PatientRecord
import com.example.model.PrescriptionFormState
import com.example.model.PrescriptionPageSize
import com.example.model.QrDeltaScope
import com.example.model.ServerlessSyncChannel
import com.example.model.SymptomDiagnosisEntry
import com.example.model.TemperatureUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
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
    // Serverless Multi-Device Sync State
    val activeSyncChannel: ServerlessSyncChannel = ServerlessSyncChannel.WIFI_P2P,
    val isLanP2pSyncActive: Boolean = true,
    val autoSyncDiscoveredPeers: Boolean = true,
    val localDeviceName: String = "MedGlass Node",
    val localNodeEndpoint: String = "0.0.0.0:43821",
    val discoveredPeers: List<DiscoveredSyncPeer> = emptyList(),
    val manualPeerIp: String = "",
    val isSyncInProgress: Boolean = false,
    val lastSyncSummary: String = "Serverless Sync Ready • Timestamp Smart-Merge Active",
    val linkedVaultFileName: String = "Not linked",
    val isVaultFileLinked: Boolean = false,
    val linkedFileAutoSync: Boolean = true,
    val selectedQrDeltaScope: QrDeltaScope = QrDeltaScope.RECENT_RECORDS,
    val isQrDeltaDialogOpen: Boolean = false,
    val statusBannerMessage: String? = null,
    val patientRecords: List<PatientRecord> = defaultPatientRecords(),
    val drugDirectory: List<DrugItem> = defaultDrugDirectory(),
    val symptomsDxDatabase: List<SymptomDiagnosisEntry> = defaultSymptomsDxDatabase()
)

class MedGlassViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MedGlassUiState())
    val uiState: StateFlow<MedGlassUiState> = _uiState.asStateFlow()
    @Volatile
    private var hasLoadedLocalVault = false
    @Volatile
    private var isInitialVaultLoadComplete = false
    private var persistVaultJob: kotlinx.coroutines.Job? = null
    private var lanP2pSyncNode: LocalLanP2pSyncNode? = null
    private val autoSyncedPeerTimestamps = mutableMapOf<String, Long>()

    fun initializeClientVaultIfNeeded(context: Context) {
        if (hasLoadedLocalVault) return
        hasLoadedLocalVault = true
        val appContext = context.applicationContext

        viewModelScope.launch(Dispatchers.IO) {
            val saved = VaultDatabaseSerializer.loadVaultFromInternalStorage(appContext)
            val linkedUri = ServerlessQrAndFileSync.getSavedLinkedVaultUri(appContext)
            val linkedName = ServerlessQrAndFileSync.getSavedLinkedVaultDisplayName(appContext)
            val linkedAuto = ServerlessQrAndFileSync.isLinkedFileAutoSyncEnabled(appContext)

            _uiState.update { state ->
                state.copy(
                    patientRecords = saved?.patientRecords ?: state.patientRecords,
                    drugDirectory = saved?.drugDirectory ?: state.drugDirectory,
                    symptomsDxDatabase = saved?.symptomsDxDatabase ?: state.symptomsDxDatabase,
                    clinicProfile = saved?.clinicProfile ?: state.clinicProfile,
                    isVaultFileLinked = linkedUri != null,
                    linkedVaultFileName = linkedName,
                    linkedFileAutoSync = linkedAuto
                )
            }
            isInitialVaultLoadComplete = true

            // If a linked local vault file exists and auto-sync is enabled, pull and smart-merge on startup
            if (linkedUri != null && linkedAuto) {
                pullAndSmartMergeFromLinkedFile(appContext, silentOnError = true)
            }

            // Start Zero-PIN Local Wi-Fi / Hotspot P2P Discovery & Sync Node
            startOrEnsureLanP2pNode(appContext)
        }
    }

    private val localNodeDeviceId: String = "MGRX-${(1000..9999).random()}"
    private val localNodeDeviceName: String =
        "${android.os.Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${android.os.Build.MODEL}".trim()
            .ifBlank { "MedGlass Clinic Node" }

    private fun startOrEnsureLanP2pNode(appContext: Context) {
        if (lanP2pSyncNode == null) {
            val node = LocalLanP2pSyncNode(
                provideLocalSnapshot = {
                    val s = _uiState.value
                    val maxEpoch = maxOf(
                        s.clinicProfile.lastModifiedEpochMs,
                        s.patientRecords.maxOfOrNull { it.lastModifiedEpochMs } ?: 0L,
                        s.drugDirectory.maxOfOrNull { it.lastModifiedEpochMs } ?: 0L,
                        s.symptomsDxDatabase.maxOfOrNull { it.lastModifiedEpochMs } ?: 0L
                    )
                    LocalLanP2pSyncNode.LocalVaultNodeSnapshot(
                        deviceId = localNodeDeviceId,
                        deviceName = localNodeDeviceName,
                        recordsCount = s.patientRecords.size,
                        drugsCount = s.drugDirectory.size,
                        symptomsDxCount = s.symptomsDxDatabase.size,
                        vaultRevisionEpochMs = maxEpoch,
                        fullVaultJson = buildExportContent(
                            DatabaseScope.ALL_VAULT,
                            DatabaseExportFormat.JSON
                        )
                    )
                },
                onMergeIncomingPeerVault = { peerDisplayName, peerVaultJson ->
                    val mergeResult = applySmartTimestampMergeFromJson(
                        rawJson = peerVaultJson,
                        sourceLabel = "Wi-Fi P2P ($peerDisplayName)",
                        context = appContext
                    )
                    val mergedFullVaultJson = buildExportContent(
                        DatabaseScope.ALL_VAULT,
                        DatabaseExportFormat.JSON
                    )
                    val summary = mergeResult?.summaryText ?: "Already in sync"
                    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                    _uiState.update {
                        it.copy(
                            lastSyncSummary = "[$timeStr] Wi-Fi P2P ($peerDisplayName): $summary"
                        )
                    }
                    LocalLanP2pSyncNode.MergeHandshakeOutcome(
                        unifiedVaultJson = mergedFullVaultJson,
                        summaryText = summary
                    )
                },
                onPeersChanged = { peers ->
                    _uiState.update {
                        it.copy(discoveredPeers = peers)
                    }
                },
                onServerStateChanged = { _, localIp, tcpPort ->
                    _uiState.update {
                        it.copy(
                            localDeviceName = localNodeDeviceName,
                            localNodeEndpoint = "$localIp:$tcpPort"
                        )
                    }
                },
                onAutoSyncCandidateFound = { peer ->
                    if (_uiState.value.autoSyncDiscoveredPeers) {
                        val lastAuto = autoSyncedPeerTimestamps[peer.deviceId] ?: 0L
                        val now = System.currentTimeMillis()
                        if (now - lastAuto > 20_000L) {
                            autoSyncedPeerTimestamps[peer.deviceId] = now
                            syncWithDiscoveredPeer(peer, appContext)
                        }
                    }
                }
            )
            lanP2pSyncNode = node
        }

        val node = lanP2pSyncNode ?: return
        if (_uiState.value.isLanP2pSyncActive) {
            node.start(appContext)
        }
        viewModelScope.launch(Dispatchers.IO) {
            val detectedIp = LocalLanP2pSyncNode.detectLocalIpv4Address()
            _uiState.update {
                it.copy(
                    localDeviceName = localNodeDeviceName,
                    localNodeEndpoint = "$detectedIp:${LocalLanP2pSyncNode.DEFAULT_TCP_PORT}"
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        persistVaultJob?.cancel()
        lanP2pSyncNode?.stop()
    }

    fun persistCurrentVault(context: Context?) {
        if (context == null || !isInitialVaultLoadComplete) return
        val appContext = context.applicationContext
        persistVaultJob?.cancel()
        persistVaultJob = viewModelScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(250L)
            val state = _uiState.value
            VaultDatabaseSerializer.saveVaultToInternalStorage(
                context = appContext,
                patientRecords = state.patientRecords,
                drugDirectory = state.drugDirectory,
                symptomsDxDatabase = state.symptomsDxDatabase,
                clinicProfile = state.clinicProfile
            )

            // If a linked local vault file is configured with auto-sync, write updated vault in background
            val linkedUri = ServerlessQrAndFileSync.getSavedLinkedVaultUri(appContext)
            if (linkedUri != null && state.linkedFileAutoSync) {
                val fullJson = buildExportContent(DatabaseScope.ALL_VAULT, DatabaseExportFormat.JSON)
                ServerlessQrAndFileSync.writeToLinkedVaultUri(appContext, linkedUri, fullJson)
            }
        }
    }

    // =========================================================================
    // Serverless Multi-Device Sync Controls (Wi-Fi P2P, Linked File, QR Delta)
    // =========================================================================

    fun setActiveSyncChannel(channel: ServerlessSyncChannel) {
        _uiState.update { it.copy(activeSyncChannel = channel) }
    }

    fun setLanP2pSyncActive(enabled: Boolean, context: Context) {
        _uiState.update { it.copy(isLanP2pSyncActive = enabled) }
        val appContext = context.applicationContext
        if (enabled) {
            startOrEnsureLanP2pNode(appContext)
            lanP2pSyncNode?.start(appContext)
            postStatusMessage("Local Wi-Fi / Hotspot P2P Sync Node active")
        } else {
            lanP2pSyncNode?.stop()
            postStatusMessage("Local Wi-Fi P2P Sync Node paused")
        }
    }

    fun setAutoSyncDiscoveredPeers(enabled: Boolean) {
        _uiState.update {
            it.copy(
                autoSyncDiscoveredPeers = enabled,
                statusBannerMessage = if (enabled) {
                    "Zero-PIN Auto-Merge enabled for discovered Wi-Fi peers"
                } else {
                    "Manual peer sync mode enabled"
                }
            )
        }
    }

    fun broadcastLanDiscoveryNow(context: Context) {
        startOrEnsureLanP2pNode(context.applicationContext)
        lanP2pSyncNode?.broadcastImmediatePresenceBeacon()
        val ip = LocalLanP2pSyncNode.detectLocalIpv4Address()
        _uiState.update {
            it.copy(
                localNodeEndpoint = "$ip:${LocalLanP2pSyncNode.DEFAULT_TCP_PORT}",
                statusBannerMessage = "Scanning local Wi-Fi / Hotspot for MedGlass peers..."
            )
        }
    }

    fun setManualPeerIp(ip: String) {
        _uiState.update { it.copy(manualPeerIp = ip) }
    }

    fun syncWithDiscoveredPeer(peer: DiscoveredSyncPeer, context: Context) {
        val node = lanP2pSyncNode ?: run {
            startOrEnsureLanP2pNode(context.applicationContext)
            lanP2pSyncNode
        } ?: return

        if (_uiState.value.isSyncInProgress) return
        _uiState.update { it.copy(isSyncInProgress = true) }

        viewModelScope.launch {
            val result = node.syncWithPeerAddress(peer.ipAddress, peer.tcpPort)
            result.onSuccess { peerName ->
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                _uiState.update {
                    it.copy(
                        isSyncInProgress = false,
                        lastSyncSummary = "[$timeStr] Synced with $peerName (${peer.ipAddress})",
                        statusBannerMessage = "Bi-directional Smart Merge completed with $peerName"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncInProgress = false,
                        statusBannerMessage = "Peer sync failed: ${err.message ?: "Connection refused"}"
                    )
                }
            }
        }
    }

    fun syncWithManualPeerIp(context: Context) {
        val rawInput = _uiState.value.manualPeerIp.trim()
        if (rawInput.isEmpty()) return

        val host = rawInput.substringBefore(":").trim()
        val port = rawInput.substringAfter(":", "").toIntOrNull()
            ?: LocalLanP2pSyncNode.DEFAULT_TCP_PORT

        val node = lanP2pSyncNode ?: run {
            startOrEnsureLanP2pNode(context.applicationContext)
            lanP2pSyncNode
        } ?: return

        if (_uiState.value.isSyncInProgress) return
        _uiState.update { it.copy(isSyncInProgress = true) }

        viewModelScope.launch {
            val result = node.syncWithPeerAddress(host, port)
            result.onSuccess { peerName ->
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                _uiState.update {
                    it.copy(
                        isSyncInProgress = false,
                        lastSyncSummary = "[$timeStr] Direct IP sync with $peerName ($host:$port)",
                        statusBannerMessage = "Synced with $peerName ($host)"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSyncInProgress = false,
                        statusBannerMessage = "Direct IP sync failed ($host:$port): ${err.message ?: "Unreachable"}"
                    )
                }
            }
        }
    }

    // Linked Local Vault File Auto-Sync Actions
    fun bindExistingLinkedVaultFileUri(context: Context, uri: Uri) {
        val displayName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
            ?: "medglass_shared_vault.json"
        ServerlessQrAndFileSync.saveLinkedVaultUri(context, uri, displayName)
        _uiState.update {
            it.copy(
                isVaultFileLinked = true,
                linkedVaultFileName = displayName
            )
        }
        pullAndSmartMergeFromLinkedFile(context, silentOnError = false)
    }

    fun bindCreatedLinkedVaultFileUri(context: Context, uri: Uri) {
        val displayName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
            ?: "medglass_shared_vault.json"
        ServerlessQrAndFileSync.saveLinkedVaultUri(context, uri, displayName)
        _uiState.update {
            it.copy(
                isVaultFileLinked = true,
                linkedVaultFileName = displayName
            )
        }
        pushCurrentVaultToLinkedFile(context)
    }

    fun unlinkVaultFile(context: Context) {
        ServerlessQrAndFileSync.clearLinkedVaultUri(context)
        _uiState.update {
            it.copy(
                isVaultFileLinked = false,
                linkedVaultFileName = "Not linked",
                statusBannerMessage = "Unlinked local shared vault file"
            )
        }
    }

    fun setLinkedFileAutoSync(context: Context, enabled: Boolean) {
        ServerlessQrAndFileSync.setLinkedFileAutoSyncEnabled(context, enabled)
        _uiState.update {
            it.copy(
                linkedFileAutoSync = enabled,
                statusBannerMessage = if (enabled) {
                    "Auto-Sync enabled for linked vault file"
                } else {
                    "Auto-Sync paused for linked vault file"
                }
            )
        }
    }

    fun pullAndSmartMergeFromLinkedFile(context: Context, silentOnError: Boolean = false) {
        val uri = ServerlessQrAndFileSync.getSavedLinkedVaultUri(context) ?: return
        viewModelScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                ServerlessQrAndFileSync.readFromLinkedVaultUri(context, uri)
            }
            readResult.onSuccess { rawJson ->
                if (rawJson.isNotBlank()) {
                    val mergeResult = applySmartTimestampMergeFromJson(
                        rawJson = rawJson,
                        sourceLabel = "Linked Vault File",
                        context = context
                    )
                    // Write back unified merged state so the shared file has both devices' newest records
                    val mergedFullJson = buildExportContent(
                        DatabaseScope.ALL_VAULT,
                        DatabaseExportFormat.JSON
                    )
                    withContext(Dispatchers.IO) {
                        ServerlessQrAndFileSync.writeToLinkedVaultUri(context, uri, mergedFullJson)
                    }
                    val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                    val summary = mergeResult?.summaryText ?: "Already up to date"
                    _uiState.update {
                        it.copy(
                            lastSyncSummary = "[$timeStr] Linked File Sync: $summary",
                            statusBannerMessage = "Linked File Smart Merge: $summary"
                        )
                    }
                }
            }.onFailure { err ->
                if (!silentOnError) {
                    postStatusMessage("Linked file read failed: ${err.message ?: "Permission lost"}")
                }
            }
        }
    }

    fun pushCurrentVaultToLinkedFile(context: Context) {
        val uri = ServerlessQrAndFileSync.getSavedLinkedVaultUri(context) ?: return
        val fullJson = buildExportContent(DatabaseScope.ALL_VAULT, DatabaseExportFormat.JSON)
        viewModelScope.launch {
            val writeResult = withContext(Dispatchers.IO) {
                ServerlessQrAndFileSync.writeToLinkedVaultUri(context, uri, fullJson)
            }
            writeResult.onSuccess {
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                _uiState.update {
                    it.copy(
                        lastSyncSummary = "[$timeStr] Wrote full vault to ${it.linkedVaultFileName}",
                        statusBannerMessage = "Saved full clinical vault to ${it.linkedVaultFileName}"
                    )
                }
            }.onFailure { err ->
                postStatusMessage("Failed writing to linked file: ${err.message ?: "Write error"}")
            }
        }
    }

    // Offline QR Code Delta Sync Actions
    fun setSelectedQrDeltaScope(scope: QrDeltaScope) {
        _uiState.update { it.copy(selectedQrDeltaScope = scope) }
    }

    fun openQrDeltaDialog() {
        _uiState.update { it.copy(isQrDeltaDialogOpen = true) }
    }

    fun closeQrDeltaDialog() {
        _uiState.update { it.copy(isQrDeltaDialogOpen = false) }
    }

    fun buildCurrentQrDeltaToken(): String {
        val state = _uiState.value
        val scopedJson = ServerlessQrAndFileSync.buildScopedDeltaJson(
            scope = state.selectedQrDeltaScope,
            clinicProfile = state.clinicProfile,
            patientRecords = state.patientRecords,
            drugs = state.drugDirectory,
            symptomsDxEntries = state.symptomsDxDatabase
        )
        return ServerlessQrAndFileSync.encodeJsonToDeltaToken(scopedJson)
    }

    fun applyIncomingQrDeltaToken(tokenOrJson: String, context: Context) {
        val decodedResult = ServerlessQrAndFileSync.decodeDeltaTokenToJson(tokenOrJson)
        decodedResult.onSuccess { rawJson ->
            val mergeResult = applySmartTimestampMergeFromJson(
                rawJson = rawJson,
                sourceLabel = "Offline QR Delta",
                context = context
            )
            if (mergeResult != null) {
                val timeStr = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                _uiState.update {
                    it.copy(
                        isQrDeltaDialogOpen = false,
                        lastSyncSummary = "[$timeStr] Offline QR Delta Merge: ${mergeResult.summaryText}",
                        statusBannerMessage = "QR Delta Merged: ${mergeResult.summaryText}"
                    )
                }
            }
        }.onFailure { err ->
            postStatusMessage("Invalid QR Delta Token: ${err.message ?: "Decompression error"}")
        }
    }

    fun decodeAndMergeQrImageUri(context: Context, imageUri: Uri) {
        viewModelScope.launch {
            val decodeResult = withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = context.contentResolver.openInputStream(imageUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    } ?: throw IllegalStateException("Could not decode selected image")
                    ServerlessQrAndFileSync.decodeDeltaFromQrBitmap(bitmap).getOrThrow()
                }
            }
            decodeResult.onSuccess { token ->
                applyIncomingQrDeltaToken(token, context)
            }.onFailure { err ->
                postStatusMessage("QR image decode failed: ${err.message ?: "Unrecognized QR format"}")
            }
        }
    }

    /**
     * Core deterministic Smart Timestamp Merge across all 4 vault tables.
     */
    private fun applySmartTimestampMergeFromJson(
        rawJson: String,
        sourceLabel: String,
        context: Context?
    ): SmartVaultMergeResult? {
        val parsed = VaultDatabaseSerializer.parseImportPayload(
            rawContent = rawJson,
            targetScope = DatabaseScope.ALL_VAULT
        ).getOrElse { err ->
            _uiState.update {
                it.copy(statusBannerMessage = "$sourceLabel parse failed: ${err.message}")
            }
            return null
        }

        var computedMerge: SmartVaultMergeResult? = null
        _uiState.update { state ->
            val merge = VaultDatabaseSerializer.smartTimestampMergePayload(
                currentRecords = state.patientRecords,
                currentDrugs = state.drugDirectory,
                currentSymptomsDx = state.symptomsDxDatabase,
                currentProfile = state.clinicProfile,
                incoming = parsed
            )
            computedMerge = merge
            state.copy(
                patientRecords = merge.patientRecords,
                drugDirectory = merge.drugDirectory,
                symptomsDxDatabase = merge.symptomsDxDatabase,
                clinicProfile = merge.clinicProfile
            )
        }

        persistCurrentVault(context)
        return computedMerge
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
        _uiState.update { state ->
            val nextDark = !state.isDarkMode
            val targetBase = if (nextDark) {
                com.example.model.ObsidianBaseTheme.DARK
            } else {
                com.example.model.ObsidianBaseTheme.LIGHT
            }
            state.copy(
                isDarkMode = nextDark,
                obsidianTheme = state.obsidianTheme.copy(
                    baseTheme = targetBase,
                    activePluginId = targetBase.pluginId,
                    useCustomAccentOverride = false
                )
            )
        }
    }

    fun setDarkMode(enabled: Boolean) {
        _uiState.update { state ->
            val targetBase = if (enabled) {
                com.example.model.ObsidianBaseTheme.DARK
            } else {
                com.example.model.ObsidianBaseTheme.LIGHT
            }
            state.copy(
                isDarkMode = enabled,
                obsidianTheme = state.obsidianTheme.copy(
                    baseTheme = targetBase,
                    activePluginId = targetBase.pluginId
                )
            )
        }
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
        _uiState.update { state ->
            val updatedTheme = transform(state.obsidianTheme)
            val resolvedPlugin = updatedTheme.resolveActivePlugin()
            state.copy(
                isDarkMode = resolvedPlugin.isDark,
                obsidianTheme = updatedTheme
            )
        }
    }

    fun resetObsidianThemeDefaults() {
        _uiState.update { state ->
            state.copy(
                isDarkMode = true,
                obsidianTheme = ObsidianThemeConfig(
                    installedCustomPlugins = state.obsidianTheme.installedCustomPlugins
                ),
                statusBannerMessage = "Reset to Default Theme"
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
        val nowMs = System.currentTimeMillis()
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
                address = form.address.trim(),
                lastModifiedEpochMs = nowMs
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
        val nowMs = System.currentTimeMillis()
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
                            prescriptionSummary = prescriptionSummary.ifBlank { "Observed" },
                            lastModifiedEpochMs = nowMs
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
                    prescriptionSummary = prescriptionSummary.ifBlank { "Standard care" },
                    lastModifiedEpochMs = nowMs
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
        val nowMs = System.currentTimeMillis()
        _uiState.update { state ->
            val updatedList = if (existingId != null) {
                state.drugDirectory.map { item ->
                    if (item.id == existingId) {
                        item.copy(
                            name = name.ifBlank { "Unnamed Drug" },
                            strengthAndForm = strengthAndForm.ifBlank { "500mg Tab" },
                            defaultDosage = defaultDosage.ifBlank { "1 tab OD" },
                            categoryAndNotes = categoryAndNotes.ifBlank { "General" },
                            lastModifiedEpochMs = nowMs
                        )
                    } else item
                }
            } else {
                val created = DrugItem(
                    id = "DRG-${200 + state.drugDirectory.size + 1}",
                    name = name.ifBlank { "New Medication" },
                    strengthAndForm = strengthAndForm.ifBlank { "250mg Cap" },
                    defaultDosage = defaultDosage.ifBlank { "1 cap BD x 5d" },
                    categoryAndNotes = categoryAndNotes.ifBlank { "Clinical Formulary" },
                    lastModifiedEpochMs = nowMs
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
        val nowMs = System.currentTimeMillis()
        _uiState.update { state ->
            val updatedList = if (existingId != null) {
                state.symptomsDxDatabase.map { item ->
                    if (item.id == existingId) {
                        item.copy(
                            code = code.ifBlank { "J00.0" },
                            symptomCluster = symptomCluster.ifBlank { "Unspecified clinical symptoms" },
                            diagnosisTitle = diagnosisTitle.ifBlank { "Unclassified Diagnosis" },
                            categorySystem = categorySystem.ifBlank { "General Medicine" },
                            clinicalNotesAndProtocol = clinicalNotesAndProtocol.ifBlank { "Standard clinical protocol" },
                            lastModifiedEpochMs = nowMs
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
                    clinicalNotesAndProtocol = clinicalNotesAndProtocol.ifBlank { "Monitor vitals & symptomatic care" },
                    lastModifiedEpochMs = nowMs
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
        val nowMs = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                clinicProfile = transform(it.clinicProfile).copy(lastModifiedEpochMs = nowMs)
            )
        }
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
            when (importMode) {
                DatabaseImportMode.REPLACE -> {
                    state.copy(
                        patientRecords = payload.patientRecords ?: state.patientRecords,
                        drugDirectory = payload.drugDirectory ?: state.drugDirectory,
                        symptomsDxDatabase = payload.symptomsDxDatabase ?: state.symptomsDxDatabase,
                        clinicProfile = payload.clinicProfile ?: state.clinicProfile,
                        isRawDatabaseDialogOpen = false,
                        statusBannerMessage = "Imported ${payload.summaryDescription} (${importMode.label})"
                    )
                }
                DatabaseImportMode.MERGE -> {
                    val smartMerge = VaultDatabaseSerializer.smartTimestampMergePayload(
                        currentRecords = state.patientRecords,
                        currentDrugs = state.drugDirectory,
                        currentSymptomsDx = state.symptomsDxDatabase,
                        currentProfile = state.clinicProfile,
                        incoming = payload
                    )
                    state.copy(
                        patientRecords = smartMerge.patientRecords,
                        drugDirectory = smartMerge.drugDirectory,
                        symptomsDxDatabase = smartMerge.symptomsDxDatabase,
                        clinicProfile = smartMerge.clinicProfile,
                        isRawDatabaseDialogOpen = false,
                        statusBannerMessage = "Smart Merged ${payload.summaryDescription} (${smartMerge.summaryText})"
                    )
                }
            }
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

