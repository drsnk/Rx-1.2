package com.example

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PrescriptionPdfPrinter
import com.example.data.ServerlessQrAndFileSync
import com.example.model.AppSection
import com.example.model.DatabaseExportFormat
import com.example.model.DatabaseScope
import com.example.model.MenuDockSide
import com.example.ui.components.MenuColumnResourceDonutsOverlay
import com.example.ui.components.MovableSwipeableVerticalMenuBar
import com.example.ui.components.ObsidianPageBackdrop
import com.example.ui.components.PrescriptionPrintPreviewDialog
import com.example.ui.components.QrDeltaSyncDialog
import com.example.ui.components.RawDatabaseEditorDialog
import com.example.ui.components.SemiCircularRadialNavigationOverlay
import com.example.ui.components.SemiCircularRadialOverlayState
import com.example.ui.screens.DrugsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SymptomsDxScreen
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.MedGlassTheme
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.viewmodel.MedGlassViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MedGlassViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            MedGlassTheme(
                darkTheme = uiState.isDarkMode,
                obsidianConfig = uiState.obsidianTheme
            ) {
                MedGlassApp(
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
fun MedGlassApp(
    viewModel: MedGlassViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val obsidian = LocalObsidianTheme.current
    val density = LocalDensity.current
    val context = LocalContext.current

    var pendingImportScope by remember { mutableStateOf(DatabaseScope.ALL_VAULT) }
    var pendingExportPayload by remember { mutableStateOf("") }
    var pendingExportScope by remember { mutableStateOf(DatabaseScope.ALL_VAULT) }
    var pendingQrBitmapToSave by remember { mutableStateOf<Bitmap?>(null) }
    var radialOverlayState by remember { mutableStateOf(SemiCircularRadialOverlayState()) }
    var containerRootOffset by remember { mutableStateOf(Offset.Zero) }

    // Load client vault from local internal storage once on startup & start serverless P2P sync node
    LaunchedEffect(Unit) {
        viewModel.initializeClientVaultIfNeeded(context)
    }

    // Automatically persist active vault whenever records, drugs, symptoms/dx, or clinic profile change
    LaunchedEffect(
        uiState.patientRecords,
        uiState.drugDirectory,
        uiState.symptomsDxDatabase,
        uiState.clinicProfile
    ) {
        viewModel.persistCurrentVault(context)
    }

    // Zero-permission SAF Launcher to import .JSON or .CSV database files
    val openDatabaseDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                }
            }.onSuccess { content ->
                if (!content.isNullOrBlank()) {
                    viewModel.importDatabaseContent(
                        rawContent = content,
                        targetScope = pendingImportScope,
                        importMode = uiState.selectedImportMode,
                        context = context
                    )
                } else {
                    viewModel.postStatusMessage("Selected database file was empty")
                }
            }.onFailure { err ->
                viewModel.postStatusMessage("Unable to read file: ${err.message ?: "Read error"}")
            }
        }
    }

    // Zero-permission SAF Launcher to save exported .JSON database files
    val createJsonDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && pendingExportPayload.isNotEmpty()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(pendingExportPayload)
                }
            }.onSuccess {
                viewModel.postStatusMessage("Exported ${pendingExportScope.shortLabel} database (.JSON)")
            }.onFailure { err ->
                viewModel.postStatusMessage("Export failed: ${err.message ?: "Write error"}")
            }
        }
    }

    // Zero-permission SAF Launcher to save exported .CSV database files
    val createCsvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null && pendingExportPayload.isNotEmpty()) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(pendingExportPayload)
                }
            }.onSuccess {
                viewModel.postStatusMessage("Exported ${pendingExportScope.shortLabel} database (.CSV)")
            }.onFailure { err ->
                viewModel.postStatusMessage("Export failed: ${err.message ?: "Write error"}")
            }
        }
    }

    // Zero-permission SAF Launcher to save formatted Prescription .PDF file in the configured page size
    val createPdfDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { outStream ->
                    PrescriptionPdfPrinter.writePdfToStream(
                        outputStream = outStream,
                        form = uiState.prescriptionForm,
                        clinicProfile = uiState.clinicProfile,
                        temperatureUnit = uiState.temperatureUnit,
                        pageSize = uiState.printPageSize
                    )
                }
            }.onSuccess {
                viewModel.closePrintPreviewDialog()
                viewModel.postStatusMessage("Saved Prescription PDF (${uiState.printPageSize.shortTitle})")
            }.onFailure { err ->
                viewModel.postStatusMessage("PDF save failed: ${err.message ?: "Write error"}")
            }
        }
    }

    // Zero-permission SAF Launcher to link an existing local shared .JSON vault file for auto-sync
    val linkExistingVaultFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.bindExistingLinkedVaultFileUri(context, uri)
        }
    }

    // Zero-permission SAF Launcher to create and bind a new local shared .JSON vault file for auto-sync
    val createLinkedVaultFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.bindCreatedLinkedVaultFileUri(context, uri)
        }
    }

    // Zero-permission Android Photo Picker to decode a QR Delta PNG image from another device
    val pickQrImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.decodeAndMergeQrImageUri(context, uri)
        }
    }

    // Zero-permission SAF Launcher to save the generated QR Delta Matrix as a .PNG image
    val saveQrPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = pendingQrBitmapToSave
        if (uri != null && bmp != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }.onSuccess {
                viewModel.postStatusMessage("Saved Offline QR Delta Matrix (.PNG)")
            }.onFailure { err ->
                viewModel.postStatusMessage("QR PNG save failed: ${err.message ?: "Write error"}")
            }
        }
    }

    val launchImportFile: (DatabaseScope) -> Unit = { scope ->
        pendingImportScope = scope
        viewModel.setSelectedDatabaseScope(scope)
        openDatabaseDocumentLauncher.launch(
            arrayOf(
                "application/json",
                "text/csv",
                "text/comma-separated-values",
                "text/plain",
                "*/*"
            )
        )
    }

    val launchExportFile: (DatabaseScope, DatabaseExportFormat) -> Unit = { scope, format ->
        val effectiveFormat = if (format == DatabaseExportFormat.CSV && !scope.supportsCsv) {
            DatabaseExportFormat.JSON
        } else {
            format
        }
        pendingExportScope = scope
        pendingExportPayload = viewModel.buildExportContent(scope, effectiveFormat)
        val fileName = "${scope.baseFileName}.${effectiveFormat.extension}"
        if (effectiveFormat == DatabaseExportFormat.CSV) {
            createCsvDocumentLauncher.launch(fileName)
        } else {
            createJsonDocumentLauncher.launch(fileName)
        }
    }

    val launchShareDatabase: (DatabaseScope, DatabaseExportFormat) -> Unit = { scope, format ->
        val effectiveFormat = if (format == DatabaseExportFormat.CSV && !scope.supportsCsv) {
            DatabaseExportFormat.JSON
        } else {
            format
        }
        val payload = viewModel.buildExportContent(scope, effectiveFormat)
        runCatching {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "${scope.displayTitle} (${effectiveFormat.label})")
                putExtra(Intent.EXTRA_TEXT, payload)
            }
            context.startActivity(Intent.createChooser(sendIntent, "Export / Share ${scope.shortLabel} Database"))
        }.onFailure {
            viewModel.postStatusMessage("Unable to open Share menu on this device")
        }
    }

    // Return to HOME on Back press from secondary sections
    BackHandler(enabled = uiState.currentSection != AppSection.HOME) {
        viewModel.selectSection(AppSection.HOME)
    }

    // Auto-dismiss status banner after 2.2 seconds
    LaunchedEffect(uiState.statusBannerMessage) {
        if (uiState.statusBannerMessage != null) {
            delay(2200)
            viewModel.dismissStatusBanner()
        }
    }

    ObsidianPageBackdrop(
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .onGloballyPositioned { coords ->
                    containerRootOffset = coords.positionInRoot()
                }
        ) {
            val containerWidthPx = with(density) { maxWidth.toPx() }
            val containerHeightPx = with(density) { maxHeight.toPx() }

            // Instant, zero-animation section rendering in Obsidian Page Theme
            when (uiState.currentSection) {
                AppSection.HOME -> {
                    HomeScreen(
                        formState = uiState.prescriptionForm,
                        clinicProfile = uiState.clinicProfile,
                        temperatureUnit = uiState.temperatureUnit,
                        printPageSize = uiState.printPageSize,
                        dockSide = uiState.menuBarPosition.dockSide,
                        allRecords = uiState.patientRecords,
                        quickDrugs = uiState.drugDirectory,
                        quickSymptomsDx = uiState.symptomsDxDatabase,
                        searchVisible = uiState.homeSearchVisible,
                        searchQuery = uiState.homeSearchQuery,
                        showGridLines = uiState.showGridLinesOnPad,
                        onSearchQueryChange = viewModel::setHomeSearchQuery,
                        onCloseSearch = viewModel::toggleHomeSearch,
                        onUpdateForm = viewModel::updatePrescriptionForm,
                        onSaveToRecords = viewModel::saveCurrentPrescriptionToRecords,
                        onPrintPrescription = viewModel::openPrintPreviewDialog,
                        onLoadRecordToPad = viewModel::loadRecordOntoPad,
                        onQuickAddDrug = viewModel::appendDrugToPrescription,
                        onApplySymptomDx = viewModel::applySymptomOrDiagnosisToPad,
                        onAppendSymptomSuggestion = viewModel::appendSymptomSuggestionToPad,
                        onAppendPrescriptionSuggestion = viewModel::appendPrescriptionSuggestionToPad,
                        onAppendLabWorkSuggestion = viewModel::appendLabWorkSuggestionToPad,
                        onApplySmartClinicalBundle = viewModel::applySmartClinicalBundleToPad
                    )
                }

                AppSection.RECORDS -> {
                    RecordsScreen(
                        records = uiState.patientRecords,
                        dockSide = uiState.menuBarPosition.dockSide,
                        searchVisible = uiState.recordsSearchVisible,
                        searchQuery = uiState.recordsSearchQuery,
                        onSearchQueryChange = viewModel::setRecordsSearchQuery,
                        onEditRecord = { record -> viewModel.openAddOrEditRecord(record) },
                        onLoadRecordToPad = viewModel::loadRecordOntoPad,
                        onAddBlankRowClicked = { viewModel.openAddOrEditRecord(null) },
                        isDialogOpen = uiState.isAddingOrEditingRecord,
                        editingRecord = uiState.editingRecord,
                        onDismissDialog = viewModel::closeRecordDialog,
                        onSaveRecord = viewModel::savePatientRecord
                    )
                }

                AppSection.DRUGS -> {
                    DrugsScreen(
                        drugs = uiState.drugDirectory,
                        dockSide = uiState.menuBarPosition.dockSide,
                        searchVisible = uiState.drugsSearchVisible,
                        searchQuery = uiState.drugsSearchQuery,
                        onSearchQueryChange = viewModel::setDrugsSearchQuery,
                        onEditDrug = { drug -> viewModel.openAddOrEditDrug(drug) },
                        onSendDrugToRxPad = viewModel::appendDrugToPrescription,
                        onAddBlankRowClicked = { viewModel.openAddOrEditDrug(null) },
                        isDialogOpen = uiState.isAddingOrEditingDrug,
                        editingDrug = uiState.editingDrug,
                        onDismissDialog = viewModel::closeDrugDialog,
                        onSaveDrug = viewModel::saveDrugItem
                    )
                }

                AppSection.SYMPTOMS_DX -> {
                    SymptomsDxScreen(
                        entries = uiState.symptomsDxDatabase,
                        dockSide = uiState.menuBarPosition.dockSide,
                        searchVisible = uiState.symptomsDxSearchVisible,
                        searchQuery = uiState.symptomsDxSearchQuery,
                        selectedCategory = uiState.symptomsDxCategoryFilter,
                        onSearchQueryChange = viewModel::setSymptomsDxSearchQuery,
                        onCategorySelected = viewModel::setSymptomsDxCategoryFilter,
                        onEditEntry = { entry -> viewModel.openAddOrEditSymptomDx(entry) },
                        onApplyToPad = viewModel::applySymptomOrDiagnosisToPad,
                        onAddBlankRowClicked = { viewModel.openAddOrEditSymptomDx(null) },
                        isDialogOpen = uiState.isAddingOrEditingSymptomDx,
                        editingEntry = uiState.editingSymptomDx,
                        onDismissDialog = viewModel::closeSymptomDxDialog,
                        onSaveEntry = viewModel::saveSymptomDxEntry
                    )
                }

                AppSection.SETTINGS -> {
                    SettingsScreen(
                        isDarkMode = uiState.isDarkMode,
                        obsidianConfig = uiState.obsidianTheme,
                        temperatureUnit = uiState.temperatureUnit,
                        printPageSize = uiState.printPageSize,
                        menuPosition = uiState.menuBarPosition,
                        showMenuBarText = uiState.showMenuBarText,
                        showGridLinesOnPad = uiState.showGridLinesOnPad,
                        clinicProfile = uiState.clinicProfile,
                        selectedDatabaseScope = uiState.selectedDatabaseScope,
                        selectedImportMode = uiState.selectedImportMode,
                        recordsCount = uiState.patientRecords.size,
                        drugsCount = uiState.drugDirectory.size,
                        symptomsDxCount = uiState.symptomsDxDatabase.size,
                        activeSyncChannel = uiState.activeSyncChannel,
                        isLanSyncActive = uiState.isLanP2pSyncActive,
                        autoSyncDiscoveredPeers = uiState.autoSyncDiscoveredPeers,
                        localDeviceName = uiState.localDeviceName,
                        localNodeEndpoint = uiState.localNodeEndpoint,
                        discoveredPeers = uiState.discoveredPeers,
                        manualPeerIp = uiState.manualPeerIp,
                        isSyncInProgress = uiState.isSyncInProgress,
                        lastSyncSummary = uiState.lastSyncSummary,
                        linkedVaultFileName = uiState.linkedVaultFileName,
                        isVaultFileLinked = uiState.isVaultFileLinked,
                        linkedFileAutoSync = uiState.linkedFileAutoSync,
                        selectedQrScope = uiState.selectedQrDeltaScope,
                        onSelectSyncChannel = viewModel::setActiveSyncChannel,
                        onToggleLanSyncActive = { enabled -> viewModel.setLanP2pSyncActive(enabled, context) },
                        onToggleAutoSyncPeers = viewModel::setAutoSyncDiscoveredPeers,
                        onBroadcastBeaconNow = { viewModel.broadcastLanDiscoveryNow(context) },
                        onSyncWithPeer = { peer -> viewModel.syncWithDiscoveredPeer(peer, context) },
                        onManualPeerIpChange = viewModel::setManualPeerIp,
                        onSyncWithManualIp = { viewModel.syncWithManualPeerIp(context) },
                        onLinkExistingVaultFile = {
                            linkExistingVaultFileLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onCreateNewLinkedVaultFile = {
                            createLinkedVaultFileLauncher.launch("medglass_shared_vault.json")
                        },
                        onUnlinkVaultFile = { viewModel.unlinkVaultFile(context) },
                        onToggleLinkedFileAutoSync = { enabled -> viewModel.setLinkedFileAutoSync(context, enabled) },
                        onPullAndMergeLinkedFileNow = { viewModel.pullAndSmartMergeFromLinkedFile(context) },
                        onPushToLinkedFileNow = { viewModel.pushCurrentVaultToLinkedFile(context) },
                        onSelectQrScope = viewModel::setSelectedQrDeltaScope,
                        onOpenQrDeltaModal = viewModel::openQrDeltaDialog,
                        onImportQrFromImageFile = {
                            pickQrImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onSetDarkMode = viewModel::setDarkMode,
                        onSetTemperatureUnit = viewModel::setTemperatureUnit,
                        onSetPrintPageSize = viewModel::setPrintPageSize,
                        onOpenPrintPreview = viewModel::openPrintPreviewDialog,
                        onUpdateObsidianTheme = viewModel::updateObsidianTheme,
                        onResetObsidianTheme = viewModel::resetObsidianThemeDefaults,
                        onUpdateMenuPosition = viewModel::updateMenuBarPosition,
                        onToggleMenuBarText = viewModel::setShowMenuBarText,
                        onToggleGridLinesOnPad = viewModel::setShowGridLinesOnPad,
                        onUpdateClinicProfile = viewModel::updateClinicProfile,
                        onSelectDatabaseScope = viewModel::setSelectedDatabaseScope,
                        onSelectImportMode = viewModel::setSelectedImportMode,
                        onImportDatabaseFromFile = launchImportFile,
                        onExportDatabaseToFile = launchExportFile,
                        onShareDatabase = launchShareDatabase,
                        onOpenRawDatabaseModal = viewModel::openRawDatabaseModal,
                        onClearDatabaseScope = { scope -> viewModel.clearTargetDatabase(scope, context) },
                        onRestoreDefaultsScope = { scope -> viewModel.restoreDefaultSampleDatabases(scope, context) },
                        onJumpToSection = viewModel::selectSection
                    )
                }
            }

            // Instant 2D BiasAlignment for the Pill-Shaped Movable Vertical Menu Bar
            val horizontalBias = if (uiState.menuBarPosition.dockSide == MenuDockSide.LEFT) -1f else 1f
            val verticalBias = uiState.menuBarPosition.verticalBias

            val activeSectionDatabaseScope = when (uiState.currentSection) {
                AppSection.RECORDS -> DatabaseScope.PATIENT_RECORDS
                AppSection.DRUGS -> DatabaseScope.DRUG_DIRECTORY
                AppSection.SYMPTOMS_DX -> DatabaseScope.SYMPTOMS_DX
                AppSection.SETTINGS -> uiState.selectedDatabaseScope
                AppSection.HOME -> DatabaseScope.ALL_VAULT
            }

            // Hold-and-Drag Semi-Circular 5-Wedge Radial Navigation Dial & Double-Tap Reposition HUD
            SemiCircularRadialNavigationOverlay(
                overlayState = radialOverlayState,
                currentSection = uiState.currentSection,
                containerRootOffset = containerRootOffset,
                containerWidthPx = containerWidthPx,
                containerHeightPx = containerHeightPx
            )

            MovableSwipeableVerticalMenuBar(
                currentSection = uiState.currentSection,
                menuPosition = uiState.menuBarPosition,
                showMenuBarText = uiState.showMenuBarText,
                containerWidthPx = containerWidthPx,
                containerHeightPx = containerHeightPx,
                showContextualTools = uiState.currentSection == AppSection.HOME ||
                    uiState.currentSection == AppSection.RECORDS ||
                    uiState.currentSection == AppSection.DRUGS ||
                    uiState.currentSection == AppSection.SYMPTOMS_DX,
                isSearchActive = when (uiState.currentSection) {
                    AppSection.HOME -> uiState.homeSearchVisible
                    AppSection.RECORDS -> uiState.recordsSearchVisible
                    AppSection.DRUGS -> uiState.drugsSearchVisible
                    AppSection.SYMPTOMS_DX -> uiState.symptomsDxSearchVisible
                    else -> false
                },
                onSelectSection = viewModel::selectSection,
                onSwipeUpNext = viewModel::cycleNextSection,
                onSwipeDownPrevious = viewModel::cyclePreviousSection,
                onUpdateMenuPosition = viewModel::updateMenuBarPosition,
                onToggleDockSide = viewModel::toggleMenuDockSide,
                onRadialOverlayStateChanged = { radialOverlayState = it },
                onEditClicked = {
                    when (uiState.currentSection) {
                        AppSection.HOME -> viewModel.clearPrescriptionForm()
                        AppSection.RECORDS -> viewModel.openAddOrEditRecord(null)
                        AppSection.DRUGS -> viewModel.openAddOrEditDrug(null)
                        AppSection.SYMPTOMS_DX -> viewModel.openAddOrEditSymptomDx(null)
                        else -> {}
                    }
                },
                onSearchClicked = {
                    when (uiState.currentSection) {
                        AppSection.HOME -> viewModel.toggleHomeSearch()
                        AppSection.RECORDS -> viewModel.toggleRecordsSearch()
                        AppSection.DRUGS -> viewModel.toggleDrugsSearch()
                        AppSection.SYMPTOMS_DX -> viewModel.toggleSymptomsDxSearch()
                        else -> {}
                    }
                },
                onLogToRecordsClicked = viewModel::saveCurrentPrescriptionToRecords,
                onPrintClicked = viewModel::openPrintPreviewDialog,
                onImportClicked = {
                    launchImportFile(activeSectionDatabaseScope)
                },
                onExportClicked = {
                    launchExportFile(activeSectionDatabaseScope, DatabaseExportFormat.JSON)
                },
                modifier = Modifier
                    .align(BiasAlignment(horizontalBias, verticalBias))
                    .padding(horizontal = 4.dp)
            )

            // 2 Tiny Muted Real-Time Resource Donuts (CPU Power & RAM Usage)
            // Always shown in the same menubar column at the extreme edges of the screen based on menubar position
            MenuColumnResourceDonutsOverlay(
                menuPosition = uiState.menuBarPosition
            )

            // Instant Obsidian Status Notification Pill
            if (uiState.statusBannerMessage != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = obsidian.elevatedSurface,
                    border = BorderStroke(1.dp, obsidian.accentColor),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = obsidian.accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = uiState.statusBannerMessage.orEmpty(),
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = obsidian.inkPrimary
                        )
                    }
                }
            }

            // Formatted Printable Prescription Preview & PDF Export Modal
            if (uiState.isPrintPreviewDialogOpen) {
                PrescriptionPrintPreviewDialog(
                    formState = uiState.prescriptionForm,
                    clinicProfile = uiState.clinicProfile,
                    temperatureUnit = uiState.temperatureUnit,
                    selectedPageSize = uiState.printPageSize,
                    onSelectPageSize = viewModel::setPrintPageSize,
                    onSystemPrintClicked = {
                        viewModel.closePrintPreviewDialog()
                        PrescriptionPdfPrinter.printViaSystemPrintManager(
                            context = context,
                            form = uiState.prescriptionForm,
                            clinicProfile = uiState.clinicProfile,
                            temperatureUnit = uiState.temperatureUnit,
                            pageSize = uiState.printPageSize,
                            onStatusMessage = viewModel::postStatusMessage
                        )
                    },
                    onSavePdfFileClicked = {
                        val fileName = PrescriptionPdfPrinter.suggestedPdfFileName(
                            form = uiState.prescriptionForm,
                            pageSize = uiState.printPageSize
                        )
                        createPdfDocumentLauncher.launch(fileName)
                    },
                    onDismiss = viewModel::closePrintPreviewDialog
                )
            }

            // Offline QR Code Delta Payload Transfer Modal
            if (uiState.isQrDeltaDialogOpen) {
                val deltaToken = remember(
                    uiState.selectedQrDeltaScope,
                    uiState.patientRecords,
                    uiState.drugDirectory,
                    uiState.symptomsDxDatabase,
                    uiState.clinicProfile
                ) {
                    viewModel.buildCurrentQrDeltaToken()
                }
                val qrBitmap = remember(deltaToken) {
                    ServerlessQrAndFileSync.encodeDeltaToQrBitmap(deltaToken)
                }

                QrDeltaSyncDialog(
                    selectedScope = uiState.selectedQrDeltaScope,
                    deltaToken = deltaToken,
                    qrBitmap = qrBitmap,
                    onSelectScope = viewModel::setSelectedQrDeltaScope,
                    onSaveQrPngClicked = {
                        pendingQrBitmapToSave = qrBitmap
                        val fileName = "medglass_qr_delta_${uiState.selectedQrDeltaScope.name.lowercase()}.png"
                        saveQrPngLauncher.launch(fileName)
                    },
                    onScanQrImageClicked = {
                        pickQrImageLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onApplyIncomingToken = { incomingToken ->
                        viewModel.applyIncomingQrDeltaToken(incomingToken, context)
                    },
                    onCopyTokenSuccess = {
                        viewModel.postStatusMessage("Copied QR Delta Sync Token (${deltaToken.length} chars)")
                    },
                    onDismiss = viewModel::closeQrDeltaDialog
                )
            }

            // Raw Database JSON/CSV Inspector & Direct Paste Import Dialog
            if (uiState.isRawDatabaseDialogOpen) {
                RawDatabaseEditorDialog(
                    scope = uiState.rawDatabaseDialogScope,
                    format = uiState.rawDatabaseDialogFormat,
                    importMode = uiState.selectedImportMode,
                    rawText = uiState.rawDatabaseDialogText,
                    onTextChange = viewModel::updateRawDatabaseDialogText,
                    onSwitchFormat = viewModel::switchRawDatabaseModalFormat,
                    onSelectImportMode = viewModel::setSelectedImportMode,
                    onApplyImport = {
                        viewModel.importDatabaseContent(
                            rawContent = uiState.rawDatabaseDialogText,
                            targetScope = uiState.rawDatabaseDialogScope,
                            importMode = uiState.selectedImportMode,
                            context = context
                        )
                    },
                    onCopySuccess = {
                        viewModel.postStatusMessage("Copied ${uiState.rawDatabaseDialogScope.shortLabel} (${uiState.rawDatabaseDialogFormat.label}) to clipboard")
                    },
                    onDismiss = viewModel::closeRawDatabaseModal
                )
            }
        }
    }
}


