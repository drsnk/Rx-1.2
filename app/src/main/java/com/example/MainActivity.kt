package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppSection
import com.example.model.MenuDockSide
import com.example.ui.components.MovableSwipeableVerticalMenuBar
import com.example.ui.components.ObsidianPageBackdrop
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
                        dockSide = uiState.menuBarPosition.dockSide,
                        quickDrugs = uiState.drugDirectory,
                        quickSymptomsDx = uiState.symptomsDxDatabase,
                        showGridLines = uiState.showGridLinesOnPad,
                        onUpdateForm = viewModel::updatePrescriptionForm,
                        onSaveToRecords = viewModel::saveCurrentPrescriptionToRecords,
                        onClearPad = viewModel::clearPrescriptionForm,
                        onQuickAddDrug = viewModel::appendDrugToPrescription,
                        onQuickApplySymptomDx = { entry ->
                            viewModel.applySymptomOrDiagnosisToPad(
                                entry = entry,
                                applySymptom = true,
                                applyDiagnosis = true
                            )
                        }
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
                        menuPosition = uiState.menuBarPosition,
                        showMenuBarText = uiState.showMenuBarText,
                        showGridLinesOnPad = uiState.showGridLinesOnPad,
                        clinicProfile = uiState.clinicProfile,
                        onSetDarkMode = viewModel::setDarkMode,
                        onSetTemperatureUnit = viewModel::setTemperatureUnit,
                        onUpdateObsidianTheme = viewModel::updateObsidianTheme,
                        onResetObsidianTheme = viewModel::resetObsidianThemeDefaults,
                        onUpdateMenuPosition = viewModel::updateMenuBarPosition,
                        onToggleMenuBarText = viewModel::setShowMenuBarText,
                        onToggleGridLinesOnPad = viewModel::setShowGridLinesOnPad,
                        onUpdateClinicProfile = viewModel::updateClinicProfile,
                        onJumpToSection = viewModel::selectSection
                    )
                }
            }

            // Instant 2D BiasAlignment for the Pill-Shaped Movable Vertical Menu Bar
            val horizontalBias = if (uiState.menuBarPosition.dockSide == MenuDockSide.LEFT) -1f else 1f
            val verticalBias = uiState.menuBarPosition.verticalBias

            MovableSwipeableVerticalMenuBar(
                currentSection = uiState.currentSection,
                menuPosition = uiState.menuBarPosition,
                showMenuBarText = uiState.showMenuBarText,
                containerWidthPx = containerWidthPx,
                containerHeightPx = containerHeightPx,
                showContextualTools = uiState.currentSection == AppSection.RECORDS ||
                    uiState.currentSection == AppSection.DRUGS ||
                    uiState.currentSection == AppSection.SYMPTOMS_DX,
                isSearchActive = when (uiState.currentSection) {
                    AppSection.RECORDS -> uiState.recordsSearchVisible
                    AppSection.DRUGS -> uiState.drugsSearchVisible
                    AppSection.SYMPTOMS_DX -> uiState.symptomsDxSearchVisible
                    else -> false
                },
                onSwipeUpNext = viewModel::cycleNextSection,
                onSwipeDownPrevious = viewModel::cyclePreviousSection,
                onUpdateMenuPosition = viewModel::updateMenuBarPosition,
                onToggleDockSide = viewModel::toggleMenuDockSide,
                onEditClicked = {
                    when (uiState.currentSection) {
                        AppSection.RECORDS -> viewModel.openAddOrEditRecord(null)
                        AppSection.DRUGS -> viewModel.openAddOrEditDrug(null)
                        AppSection.SYMPTOMS_DX -> viewModel.openAddOrEditSymptomDx(null)
                        else -> {}
                    }
                },
                onSearchClicked = {
                    when (uiState.currentSection) {
                        AppSection.RECORDS -> viewModel.toggleRecordsSearch()
                        AppSection.DRUGS -> viewModel.toggleDrugsSearch()
                        AppSection.SYMPTOMS_DX -> viewModel.toggleSymptomsDxSearch()
                        else -> {}
                    }
                },
                modifier = Modifier
                    .align(BiasAlignment(horizontalBias, verticalBias))
                    .padding(horizontal = 4.dp)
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
        }
    }
}
