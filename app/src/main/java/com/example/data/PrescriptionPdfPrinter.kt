package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.model.ClinicProfile
import com.example.model.PrescriptionFormState
import com.example.model.PrescriptionPageSize
import com.example.model.TemperatureUnit
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.min

object PrescriptionPdfPrinter {

    fun suggestedPdfFileName(
        form: PrescriptionFormState,
        pageSize: PrescriptionPageSize
    ): String {
        val cleanName = form.patientName
            .trim()
            .ifBlank { "patient" }
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        val cleanDate = form.date.trim().ifBlank { "rx" }.replace(Regex("[^0-9-]+"), "")
        return "rx_${cleanName}_${cleanDate}_${pageSize.shortTitle.lowercase().replace(" ", "_")}.pdf"
    }

    /**
     * Renders the exact single-page printable document onto a high-resolution [Bitmap]
     * so the in-app Print Preview displays the true single-page document being printed.
     */
    fun renderSinglePagePreviewBitmap(
        form: PrescriptionFormState,
        clinicProfile: ClinicProfile,
        temperatureUnit: TemperatureUnit,
        pageSize: PrescriptionPageSize,
        renderDensityMultiplier: Float = 2.0f
    ): Bitmap {
        val bmpWidth = (pageSize.widthPoints * renderDensityMultiplier).toInt().coerceAtLeast(400)
        val bmpHeight = (pageSize.heightPoints * renderDensityMultiplier).toInt().coerceAtLeast(560)
        val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.save()
        canvas.scale(renderDensityMultiplier, renderDensityMultiplier)
        drawPrescriptionPage(
            canvas = canvas,
            form = form,
            clinicProfile = clinicProfile,
            temperatureUnit = temperatureUnit,
            pageSize = pageSize
        )
        canvas.restore()
        return bitmap
    }

    /**
     * Launches the Android System Print / Save-as-PDF Spooler configured with the selected [PrescriptionPageSize].
     */
    fun printViaSystemPrintManager(
        context: Context,
        form: PrescriptionFormState,
        clinicProfile: ClinicProfile,
        temperatureUnit: TemperatureUnit,
        pageSize: PrescriptionPageSize,
        onStatusMessage: (String) -> Unit
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            onStatusMessage("System Print Service is unavailable on this device; use Save PDF File instead")
            return
        }

        val mediaSize = when (pageSize) {
            PrescriptionPageSize.A4 -> PrintAttributes.MediaSize.ISO_A4
            PrescriptionPageSize.A5 -> PrintAttributes.MediaSize.ISO_A5
            PrescriptionPageSize.LETTER -> PrintAttributes.MediaSize.NA_LETTER
            PrescriptionPageSize.B5 -> PrintAttributes.MediaSize.JIS_B5
        }

        val printAttributes = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        val jobName = "MedGlass_Rx_${form.patientName.ifBlank { "Prescription" }}_${pageSize.shortTitle}"

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(suggestedPdfFileName(form, pageSize))
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                if (destination == null) {
                    callback.onWriteFailed("Destination file descriptor is null")
                    return
                }
                runCatching {
                    FileOutputStream(destination.fileDescriptor).use { outStream ->
                        writePdfToStream(
                            outputStream = outStream,
                            form = form,
                            clinicProfile = clinicProfile,
                            temperatureUnit = temperatureUnit,
                            pageSize = pageSize
                        )
                    }
                }.onSuccess {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.message ?: "Failed to write prescription PDF")
                }
            }
        }

        runCatching {
            printManager.print(jobName, adapter, printAttributes)
            onStatusMessage("Opened System Print (${pageSize.shortTitle})")
        }.onFailure { err ->
            onStatusMessage("Unable to launch print dialog: ${err.message ?: "Print error"}")
        }
    }

    /**
     * Generates a single-page formatted PDF document in the exact [PrescriptionPageSize] set in Settings
     * and writes it to [outputStream].
     *
     * Document layout strictly follows:
     * 1. Top Header: Hospital Name, Hospital Address, and Hospital Contact
     * 2. Patient Details (EXCLUDING patient phone number/contact and residential address):
     *    Name, Date, Age, Gender, Weight, BP, HR, Temp, SpO2
     * 3. Clinical Sections: C/o, Dx, Rx, and Labs
     * 4. Bottom Details: Doctor Name, Signature / Registration Seal, and Page Metadata
     */
    fun writePdfToStream(
        outputStream: OutputStream,
        form: PrescriptionFormState,
        clinicProfile: ClinicProfile,
        temperatureUnit: TemperatureUnit,
        pageSize: PrescriptionPageSize
    ) {
        val pdfDocument = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(
                pageSize.widthPoints,
                pageSize.heightPoints,
                1
            ).create()
            val page = pdfDocument.startPage(pageInfo)
            drawPrescriptionPage(
                canvas = page.canvas,
                form = form,
                clinicProfile = clinicProfile,
                temperatureUnit = temperatureUnit,
                pageSize = pageSize
            )
            pdfDocument.finishPage(page)
            pdfDocument.writeTo(outputStream)
            outputStream.flush()
        } finally {
            pdfDocument.close()
        }
    }

    private fun drawPrescriptionPage(
        canvas: Canvas,
        form: PrescriptionFormState,
        clinicProfile: ClinicProfile,
        temperatureUnit: TemperatureUnit,
        pageSize: PrescriptionPageSize
    ) {
        val pageW = pageSize.widthPoints.toFloat()
        val pageH = pageSize.heightPoints.toFloat()
        // Fit both width and height so every paper format (A4, A5, US Letter, B5) fits cleanly on 1 single page
        val scale = min(pageW / 595f, pageH / 842f).coerceIn(0.65f, 1.05f)

        val margin = 24f * scale
        val contentLeft = margin
        val contentRight = pageW - margin
        val contentWidth = contentRight - contentLeft

        // Clean white paper background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, pageW, pageH, bgPaint)

        // Subtle outer document page border
        val pageOutlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 224, 232)
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * scale
        }
        canvas.drawRect(
            8f * scale,
            8f * scale,
            pageW - 8f * scale,
            pageH - 8f * scale,
            pageOutlinePaint
        )

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(206, 210, 220)
            style = Paint.Style.STROKE
            strokeWidth = 1f * scale
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(176, 182, 196)
            style = Paint.Style.STROKE
            strokeWidth = 1.1f * scale
        }
        val accentFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 238, 252)
            style = Paint.Style.FILL
        }
        val boxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(247, 248, 251)
            style = Paint.Style.FILL
        }

        val hospitalTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 24, 32)
            textSize = 16f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val hospitalSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(72, 78, 94)
            textSize = 9.6f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val hospitalContactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 70, 210)
            textSize = 9.2f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sectionBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(92, 70, 210)
            textSize = 10.2f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(88, 94, 108)
            textSize = 9.4f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(22, 24, 32)
            textSize = 10.2f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 30, 38)
            textSize = 10.2f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val smallMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(106, 112, 126)
            textSize = 8.4f * scale
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        var y = margin

        // 1. TOP HEADER: Hospital Name, Address, and Contact
        val headerBoxHeight = 56f * scale
        val headerRect = RectF(contentLeft, y, contentRight, y + headerBoxHeight)
        canvas.drawRoundRect(headerRect, 6f * scale, 6f * scale, accentFillPaint)
        canvas.drawRoundRect(headerRect, 6f * scale, 6f * scale, borderPaint)

        val centerX = pageW / 2f
        canvas.drawText(
            clinicProfile.hospitalName.ifBlank { "CLINICAL MEDICAL CENTER" },
            centerX,
            y + 19f * scale,
            hospitalTitlePaint
        )
        canvas.drawText(
            clinicProfile.address.ifBlank { "Hospital Clinical Plaza" },
            centerX,
            y + 34f * scale,
            hospitalSubPaint
        )
        canvas.drawText(
            clinicProfile.contact.ifBlank { "Clinical Contact" },
            centerX,
            y + 47f * scale,
            hospitalContactPaint
        )

        y += headerBoxHeight + 8f * scale

        // 2. PATIENT DETAILS & VITALS (Strictly EXCLUDING patient phone number/contact and address)
        val patientBoxHeight = 58f * scale
        val patientRect = RectF(contentLeft, y, contentRight, y + patientBoxHeight)
        canvas.drawRoundRect(patientRect, 6f * scale, 6f * scale, boxFillPaint)
        canvas.drawRoundRect(patientRect, 6f * scale, 6f * scale, borderPaint)

        val innerLeft = contentLeft + 10f * scale
        val midColX = contentLeft + contentWidth * 0.56f

        val patientNameText = form.patientName.ifBlank { "Walk-in Patient" }
        val dateText = form.date.ifBlank { "--" }
        val ageText = if (form.age.isNotBlank()) "${form.age.trim()} yrs" else "--"
        val genderText = form.gender.ifBlank { "--" }
        val weightText = if (form.weight.isNotBlank()) "${form.weight.trim()} kg" else "--"

        // Row 1 inside Patient Box: Name & Date
        canvas.drawText("Name: ", innerLeft, y + 16f * scale, labelPaint)
        canvas.drawText(
            patientNameText,
            innerLeft + labelPaint.measureText("Name: "),
            y + 16f * scale,
            valuePaint
        )
        canvas.drawText("Date: ", midColX, y + 16f * scale, labelPaint)
        canvas.drawText(
            dateText,
            midColX + labelPaint.measureText("Date: "),
            y + 16f * scale,
            valuePaint
        )

        // Row 2 inside Patient Box: Age, Gender, Weight (No Contact, No Address)
        canvas.drawText("Age/Gender: ", innerLeft, y + 32f * scale, labelPaint)
        canvas.drawText(
            "$ageText / $genderText",
            innerLeft + labelPaint.measureText("Age/Gender: "),
            y + 32f * scale,
            valuePaint
        )
        canvas.drawText("Weight: ", midColX, y + 32f * scale, labelPaint)
        canvas.drawText(
            weightText,
            midColX + labelPaint.measureText("Weight: "),
            y + 32f * scale,
            valuePaint
        )

        // Row 3 inside Patient Box: Clinical Vitals (BP, HR, Temp, SpO2)
        val bpVal = if (form.bp.isNotBlank()) "${form.bp.trim()} mmHg" else "--"
        val hrVal = if (form.hr.isNotBlank()) "${form.hr.trim()} bpm" else "--"
        val tempVal = if (form.temp.isNotBlank()) "${form.temp.trim()} ${temperatureUnit.symbol}" else "--"
        val spo2Val = if (form.spo2.isNotBlank()) "${form.spo2.trim()}%" else "--"
        val vitalsLine = "BP: $bpVal  •  HR: $hrVal  •  Temp: $tempVal  •  SpO2: $spo2Val"

        canvas.drawText("Vitals: ", innerLeft, y + 48f * scale, labelPaint)
        canvas.drawText(
            vitalsLine,
            innerLeft + labelPaint.measureText("Vitals: "),
            y + 48f * scale,
            bodyPaint
        )

        y += patientBoxHeight + 8f * scale
        canvas.drawLine(contentLeft, y, contentRight, y, dividerPaint)
        y += 10f * scale

        // Reserve space at the bottom for Doctor Details, Signature/Seal, and Footer
        val footerReservedHeight = 76f * scale
        val footerTopY = pageH - margin - 64f * scale
        val availableBodyHeight = (footerTopY - 8f * scale - y).coerceAtLeast(180f * scale)
        val gapBetweenSections = 14f * scale
        val usableSectionsHeight = (availableBodyHeight - gapBetweenSections * 3f).coerceAtLeast(140f * scale)

        // Proportional single-page height allocation for C/o (18%), Dx (15%), Rx (40%), Labs (27%)
        val coBudget = usableSectionsHeight * 0.18f
        val dxBudget = usableSectionsHeight * 0.15f
        val rxBudget = usableSectionsHeight * 0.40f
        val labsBudget = usableSectionsHeight * 0.27f

        // 3. CLINICAL SECTIONS: C/o, Dx, Rx, Labs (all guaranteed to fit on this single page)
        y = drawClinicalSectionBlock(
            canvas = canvas,
            badge = "C/o:",
            title = "Chief Complaints & Clinical History",
            content = form.chiefComplaint.ifBlank { "—" },
            left = contentLeft,
            right = contentRight,
            startY = y,
            sectionMaxY = y + coBudget,
            scale = scale,
            badgePaint = sectionBadgePaint,
            labelPaint = labelPaint,
            bodyPaint = bodyPaint,
            accentFillPaint = accentFillPaint,
            borderPaint = borderPaint,
            minBlockHeight = coBudget * 0.72f
        )

        y += 6f * scale
        canvas.drawLine(contentLeft, y, contentRight, y, borderPaint)
        y += 8f * scale

        y = drawClinicalSectionBlock(
            canvas = canvas,
            badge = "Dx:",
            title = "Provisional / Final Diagnosis",
            content = form.diagnosis.ifBlank { "—" },
            left = contentLeft,
            right = contentRight,
            startY = y,
            sectionMaxY = y + dxBudget,
            scale = scale,
            badgePaint = sectionBadgePaint,
            labelPaint = labelPaint,
            bodyPaint = valuePaint,
            accentFillPaint = accentFillPaint,
            borderPaint = borderPaint,
            minBlockHeight = dxBudget * 0.72f
        )

        y += 6f * scale
        canvas.drawLine(contentLeft, y, contentRight, y, borderPaint)
        y += 8f * scale

        y = drawClinicalSectionBlock(
            canvas = canvas,
            badge = "Rx:",
            title = "Medications, Dosage & Regimen",
            content = form.prescription.ifBlank { "—" },
            left = contentLeft,
            right = contentRight,
            startY = y,
            sectionMaxY = y + rxBudget,
            scale = scale,
            badgePaint = sectionBadgePaint,
            labelPaint = labelPaint,
            bodyPaint = bodyPaint,
            accentFillPaint = accentFillPaint,
            borderPaint = borderPaint,
            minBlockHeight = rxBudget * 0.78f
        )

        y += 6f * scale
        canvas.drawLine(contentLeft, y, contentRight, y, borderPaint)
        y += 8f * scale

        drawClinicalSectionBlock(
            canvas = canvas,
            badge = "Labs:",
            title = "Laboratory Works & Diagnostic Investigations",
            content = form.labWorks.ifBlank { "—" },
            left = contentLeft,
            right = contentRight,
            startY = y,
            sectionMaxY = (y + labsBudget).coerceAtMost(pageH - margin - footerReservedHeight),
            scale = scale,
            badgePaint = sectionBadgePaint,
            labelPaint = labelPaint,
            bodyPaint = bodyPaint,
            accentFillPaint = accentFillPaint,
            borderPaint = borderPaint,
            minBlockHeight = labsBudget * 0.65f
        )

        // 4. BOTTOM DETAILS: Signature / Registration Seal, Doctor Name, and Page Size Details
        canvas.drawLine(contentLeft, footerTopY, contentRight, footerTopY, dividerPaint)

        // Left side: Document & Verification Details
        canvas.drawText(
            "Verification: ${form.digitalSealCode}",
            contentLeft,
            footerTopY + 18f * scale,
            smallMetaPaint
        )
        canvas.drawText(
            "Page Size: ${pageSize.shortTitle} (${pageSize.dimensionsLabel})",
            contentLeft,
            footerTopY + 32f * scale,
            smallMetaPaint
        )
        canvas.drawText(
            "Single-Page Clinical Prescription Document",
            contentLeft,
            footerTopY + 46f * scale,
            smallMetaPaint
        )

        // Right side: Boxed Signature/Seal & Doctor Name
        val sealBoxW = 165f * scale
        val sealBoxH = 34f * scale
        val sealRect = RectF(
            contentRight - sealBoxW,
            footerTopY + 7f * scale,
            contentRight,
            footerTopY + 7f * scale + sealBoxH
        )
        canvas.drawRoundRect(sealRect, 5f * scale, 5f * scale, boxFillPaint)
        canvas.drawRoundRect(sealRect, 5f * scale, 5f * scale, borderPaint)

        val sealCenterX = sealRect.centerX()
        val sealTitlePaint = Paint(labelPaint).apply {
            textAlign = Paint.Align.CENTER
            color = Color.rgb(40, 44, 56)
        }
        val sealCodePaint = Paint(smallMetaPaint).apply {
            textAlign = Paint.Align.CENTER
            color = Color.rgb(92, 70, 210)
        }
        canvas.drawText(
            "Signature / Seal",
            sealCenterX,
            sealRect.top + 13f * scale,
            sealTitlePaint
        )
        canvas.drawText(
            clinicProfile.signatureSealText.ifBlank { "VERIFIED SEAL" },
            sealCenterX,
            sealRect.top + 26f * scale,
            sealCodePaint
        )

        val doctorNamePaint = Paint(valuePaint).apply {
            textSize = 11.2f * scale
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(
            clinicProfile.doctorName.ifBlank { "Attending Physician" },
            contentRight,
            sealRect.bottom + 16f * scale,
            doctorNamePaint
        )
    }

    private fun drawClinicalSectionBlock(
        canvas: Canvas,
        badge: String,
        title: String,
        content: String,
        left: Float,
        right: Float,
        startY: Float,
        sectionMaxY: Float,
        scale: Float,
        badgePaint: Paint,
        labelPaint: Paint,
        bodyPaint: Paint,
        accentFillPaint: Paint,
        borderPaint: Paint,
        minBlockHeight: Float
    ): Float {
        if (startY >= sectionMaxY) return startY

        var cursorY = startY
        val badgeW = badgePaint.measureText(badge) + 14f * scale
        val badgeH = 17f * scale
        val badgeRect = RectF(left, cursorY, left + badgeW, cursorY + badgeH)
        canvas.drawRoundRect(badgeRect, 4f * scale, 4f * scale, accentFillPaint)
        canvas.drawRoundRect(badgeRect, 4f * scale, 4f * scale, borderPaint)

        canvas.drawText(
            badge,
            left + 7f * scale,
            cursorY + 12.5f * scale,
            badgePaint
        )
        canvas.drawText(
            title,
            left + badgeW + 8f * scale,
            cursorY + 12.5f * scale,
            labelPaint
        )

        cursorY += badgeH + 13f * scale
        val lineHeight = 13.8f * scale
        val textMaxWidth = (right - left) - 8f * scale

        val wrappedLines = wrapMultilineText(content, bodyPaint, textMaxWidth)
        for (line in wrappedLines) {
            if (cursorY + lineHeight > sectionMaxY) break
            canvas.drawText(line, left + 4f * scale, cursorY, bodyPaint)
            cursorY += lineHeight
        }

        val elapsed = cursorY - startY
        return if (elapsed < minBlockHeight) {
            (startY + minBlockHeight).coerceAtMost(sectionMaxY)
        } else {
            cursorY
        }
    }

    private fun wrapMultilineText(
        text: String,
        paint: Paint,
        maxWidth: Float
    ): List<String> {
        val result = mutableListOf<String>()
        val paragraphs = text.lines()
        for (paragraph in paragraphs) {
            val trimmed = paragraph.trim()
            if (trimmed.isEmpty()) {
                result.add("")
                continue
            }
            val words = trimmed.split(Regex("\\s+"))
            val currentLine = StringBuilder()
            for (word in words) {
                val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    currentLine.clear()
                    currentLine.append(candidate)
                } else {
                    if (currentLine.isNotEmpty()) {
                        result.add(currentLine.toString())
                        currentLine.clear()
                    }
                    currentLine.append(word)
                }
            }
            if (currentLine.isNotEmpty()) {
                result.add(currentLine.toString())
            }
        }
        return if (result.isEmpty()) listOf("—") else result
    }
}
