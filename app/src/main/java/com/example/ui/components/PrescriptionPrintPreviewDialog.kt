package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.PrescriptionPdfPrinter
import com.example.model.ClinicProfile
import com.example.model.PrescriptionFormState
import com.example.model.PrescriptionPageSize
import com.example.model.TemperatureUnit
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalObsidianTheme
import com.example.ui.theme.SpaceGroteskFamily

/**
 * Single-Page Printable Document Preview & PDF Export Dialog.
 *
 * Renders the exact single-page PDF document being printed (using [PrescriptionPdfPrinter.renderSinglePagePreviewBitmap])
 * in its true paper aspect ratio (A4, A5, US Letter, B5) so the entire printed page is visible on one screen without scrolling.
 */
@Composable
fun PrescriptionPrintPreviewDialog(
    formState: PrescriptionFormState,
    clinicProfile: ClinicProfile,
    temperatureUnit: TemperatureUnit,
    selectedPageSize: PrescriptionPageSize,
    onSelectPageSize: (PrescriptionPageSize) -> Unit,
    onSystemPrintClicked: () -> Unit,
    onSavePdfFileClicked: () -> Unit,
    onDismiss: () -> Unit
) {
    val obsidian = LocalObsidianTheme.current

    val pageBitmap = remember(formState, clinicProfile, temperatureUnit, selectedPageSize) {
        PrescriptionPdfPrinter.renderSinglePagePreviewBitmap(
            form = formState,
            clinicProfile = clinicProfile,
            temperatureUnit = temperatureUnit,
            pageSize = selectedPageSize,
            renderDensityMultiplier = 2.0f
        ).asImageBitmap()
    }

    val pageAspectRatio = selectedPageSize.widthPoints.toFloat() / selectedPageSize.heightPoints.toFloat()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .testTag("print_preview_dialog"),
        containerColor = obsidian.blockSurface,
        titleContentColor = obsidian.inkPrimary,
        textContentColor = obsidian.inkPrimary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Single-Page Print Preview",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = obsidian.inkPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = obsidian.accentSoftBg,
                        border = BorderStroke(1.dp, obsidian.accentColor.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${selectedPageSize.shortTitle} • 1 Page",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = obsidian.accentColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = selectedPageSize.dimensionsLabel,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = obsidian.inkSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Quick Page Size Switcher synced with Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrescriptionPageSize.entries.forEach { size ->
                        val isSelected = size == selectedPageSize
                        Surface(
                            onClick = { onSelectPageSize(size) },
                            shape = RoundedCornerShape(5.dp),
                            color = if (isSelected) obsidian.accentColor else obsidian.elevatedSurface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) obsidian.accentColor else obsidian.borderColor
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preview_page_size_${size.name.lowercase()}")
                        ) {
                            Text(
                                text = size.shortTitle,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = if (isSelected) obsidian.onAccentColor else obsidian.inkPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                // True Single-Page Printed Document Sheet Preview (exact rendered PDF page fitted in 1 view)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(obsidian.pageBackground)
                        .border(1.dp, obsidian.borderColor, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(pageAspectRatio, matchHeightConstraintsFirst = true)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFD2D6DE), RoundedCornerShape(4.dp))
                            .testTag("printable_document_preview_sheet"),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = pageBitmap,
                            contentDescription = "Single-page printable prescription preview (${selectedPageSize.shortTitle})",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onSavePdfFileClicked,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, obsidian.accentColor),
                    modifier = Modifier.testTag("dialog_save_pdf_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileDownload,
                        contentDescription = null,
                        tint = obsidian.accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Save PDF",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = obsidian.inkPrimary
                    )
                }

                Button(
                    onClick = onSystemPrintClicked,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = obsidian.accentColor,
                        contentColor = obsidian.onAccentColor
                    ),
                    modifier = Modifier.testTag("dialog_system_print_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Print,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Print (${selectedPageSize.shortTitle})",
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = obsidian.inkSecondary)
            }
        }
    )
}
