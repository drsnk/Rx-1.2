package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import com.example.model.ClinicProfile
import com.example.model.DrugItem
import com.example.model.PatientRecord
import com.example.model.QrDeltaScope
import com.example.model.SymptomDiagnosisEntry
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Serverless Offline QR Delta Codec & Linked Vault File Auto-Sync Manager.
 *
 * 1. Offline QR Delta Codec:
 *    - Compresses scoped JSON delta payloads using GZIP + URL-safe Base64 prefixed with `MGRX1:`.
 *    - Renders a deterministic 2D high-contrast QR-style optical matrix bitmap (`encodeDeltaToQrBitmap`)
 *      with 3 corner finder patterns and deterministic bit cells so it can be displayed on screen,
 *      saved/shared as an image, or decoded back from a bitmap (`decodeDeltaFromQrBitmap`) or token string.
 *
 * 2. Linked Local Vault File Auto-Sync Manager:
 *    - Persists a SAF Document URI with read/write permissions (`takePersistableUriPermission`)
 *      so changes automatically merge with and write back to a shared local `.json` vault file
 *      (e.g., inside a Syncthing, Resilio, FolderSync, Nextcloud, or local SD/USB folder).
 */
object ServerlessQrAndFileSync {

    private const val TOKEN_PREFIX = "MGRX1:"
    private const val PREFS_NAME = "medglass_serverless_sync_prefs"
    private const val KEY_LINKED_URI = "linked_vault_file_uri"
    private const val KEY_LINKED_DISPLAY_NAME = "linked_vault_display_name"
    private const val KEY_LINKED_AUTO_SYNC = "linked_vault_auto_sync"

    // Optical matrix dimensions for deterministic bitmap encode/decode
    private const val GRID_SIZE = 49
    private const val QUIET_ZONE = 3
    private const val FINDER_SIZE = 7

    /**
     * Builds a scoped JSON delta payload for QR code transfer so the payload stays compact.
     */
    fun buildScopedDeltaJson(
        scope: QrDeltaScope,
        clinicProfile: ClinicProfile,
        patientRecords: List<PatientRecord>,
        drugs: List<DrugItem>,
        symptomsDxEntries: List<SymptomDiagnosisEntry>
    ): String {
        return when (scope) {
            QrDeltaScope.RECENT_RECORDS -> {
                val recentRecords = patientRecords
                    .sortedByDescending { it.lastModifiedEpochMs }
                    .take(8)
                VaultDatabaseSerializer.exportFullVaultJson(
                    patientRecords = recentRecords,
                    drugDirectory = emptyList(),
                    symptomsDxDatabase = emptyList(),
                    clinicProfile = clinicProfile
                )
            }
            QrDeltaScope.DRUG_FORMULARY -> {
                val recentDrugs = drugs
                    .sortedByDescending { it.lastModifiedEpochMs }
                    .take(12)
                VaultDatabaseSerializer.exportFullVaultJson(
                    patientRecords = emptyList(),
                    drugDirectory = recentDrugs,
                    symptomsDxDatabase = emptyList(),
                    clinicProfile = clinicProfile
                )
            }
            QrDeltaScope.CUSTOM_PROTOCOLS -> {
                val recentDx = symptomsDxEntries
                    .sortedByDescending { it.lastModifiedEpochMs }
                    .take(15)
                VaultDatabaseSerializer.exportFullVaultJson(
                    patientRecords = emptyList(),
                    drugDirectory = emptyList(),
                    symptomsDxDatabase = recentDx,
                    clinicProfile = clinicProfile
                )
            }
        }
    }

    /**
     * Compresses a JSON payload into a compact `MGRX1:<base64-gzip>` token.
     */
    fun encodeJsonToDeltaToken(jsonPayload: String): String {
        val rawBytes = jsonPayload.toByteArray(StandardCharsets.UTF_8)
        val byteOut = ByteArrayOutputStream()
        GZIPOutputStream(byteOut).use { gzip ->
            gzip.write(rawBytes)
        }
        val compressed = byteOut.toByteArray()
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(compressed)
        return "$TOKEN_PREFIX$encoded"
    }

    /**
     * Decompresses an `MGRX1:<base64-gzip>` token (or raw JSON string) back into a Vault JSON payload.
     */
    fun decodeDeltaTokenToJson(tokenOrJson: String): Result<String> {
        return runCatching {
            val trimmed = tokenOrJson.trim()
            if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                return@runCatching trimmed
            }
            val cleanBase64 = if (trimmed.startsWith(TOKEN_PREFIX)) {
                trimmed.removePrefix(TOKEN_PREFIX).trim()
            } else {
                trimmed
            }
            val compressedBytes = Base64.getUrlDecoder().decode(cleanBase64)
            val byteIn = ByteArrayInputStream(compressedBytes)
            val out = ByteArrayOutputStream()
            GZIPInputStream(byteIn).use { gzip ->
                val buffer = ByteArray(4096)
                var read: Int
                while (gzip.read(buffer).also { read = it } != -1) {
                    out.write(buffer, 0, read)
                }
            }
            String(out.toByteArray(), StandardCharsets.UTF_8)
        }
    }

    /**
     * Checks whether a module coordinate (row, col) in [0 until GRID_SIZE] is reserved for
     * the 3 QR corner finder patterns (including 1-cell separator) or timing lines.
     */
    private fun isReservedFinderOrTimingModule(row: Int, col: Int): Boolean {
        // Top-left finder + separator: rows 0..7, cols 0..7
        if (row <= FINDER_SIZE && col <= FINDER_SIZE) return true
        // Top-right finder + separator: rows 0..7, cols (GRID_SIZE - 8)..(GRID_SIZE - 1)
        if (row <= FINDER_SIZE && col >= GRID_SIZE - FINDER_SIZE - 1) return true
        // Bottom-left finder + separator: rows (GRID_SIZE - 8)..(GRID_SIZE - 1), cols 0..7
        if (row >= GRID_SIZE - FINDER_SIZE - 1 && col <= FINDER_SIZE) return true
        // Timing lines at row 6 and col 6
        if (row == 6 || col == 6) return true
        return false
    }

    /**
     * Returns whether a reserved finder/timing cell should be painted dark.
     */
    private fun isReservedFinderDark(row: Int, col: Int): Boolean {
        fun inFinderBox(r0: Int, c0: Int): Boolean {
            val lr = row - r0
            val lc = col - c0
            if (lr !in 0 until FINDER_SIZE || lc !in 0 until FINDER_SIZE) return false
            if (lr == 0 || lr == FINDER_SIZE - 1 || lc == 0 || lc == FINDER_SIZE - 1) return true
            if (lr in 2..4 && lc in 2..4) return true
            return false
        }

        if (row < FINDER_SIZE && col < FINDER_SIZE) {
            return inFinderBox(0, 0)
        }
        if (row < FINDER_SIZE && col >= GRID_SIZE - FINDER_SIZE) {
            return inFinderBox(0, GRID_SIZE - FINDER_SIZE)
        }
        if (row >= GRID_SIZE - FINDER_SIZE && col < FINDER_SIZE) {
            return inFinderBox(GRID_SIZE - FINDER_SIZE, 0)
        }
        // Timing pattern alternating modules
        if (row == 6 && col in (FINDER_SIZE + 1) until (GRID_SIZE - FINDER_SIZE - 1)) {
            return col % 2 == 0
        }
        if (col == 6 && row in (FINDER_SIZE + 1) until (GRID_SIZE - FINDER_SIZE - 1)) {
            return row % 2 == 0
        }
        return false
    }

    /**
     * Renders a crisp high-contrast QR-style optical matrix Bitmap encoding the delta token bytes.
     * Can be displayed on screen and decoded back via [decodeDeltaFromQrBitmap].
     */
    fun encodeDeltaToQrBitmap(deltaToken: String, pixelSize: Int = 550): Bitmap {
        val tokenBytes = deltaToken.toByteArray(StandardCharsets.UTF_8)
        // Header: 2 bytes length (big-endian) + payload bytes
        val maxPayloadBytes = 240
        val truncatedBytes = if (tokenBytes.size > maxPayloadBytes) {
            tokenBytes.copyOf(maxPayloadBytes)
        } else {
            tokenBytes
        }
        val packet = ByteArray(2 + truncatedBytes.size)
        packet[0] = ((truncatedBytes.size shr 8) and 0xFF).toByte()
        packet[1] = (truncatedBytes.size and 0xFF).toByte()
        System.arraycopy(truncatedBytes, 0, packet, 2, truncatedBytes.size)

        val totalModules = GRID_SIZE + QUIET_ZONE * 2
        val modulePx = (pixelSize / totalModules).coerceAtLeast(6)
        val actualBitmapSize = totalModules * modulePx

        val bitmap = Bitmap.createBitmap(actualBitmapSize, actualBitmapSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(10, 14, 23)
            style = Paint.Style.FILL
        }

        // Fill white background
        canvas.drawRect(0f, 0f, actualBitmapSize.toFloat(), actualBitmapSize.toFloat(), lightPaint)

        var bitIndex = 0
        val totalBits = packet.size * 8

        for (r in 0 until GRID_SIZE) {
            for (c in 0 until GRID_SIZE) {
                val isDark = if (isReservedFinderOrTimingModule(r, c)) {
                    isReservedFinderDark(r, c)
                } else if (bitIndex < totalBits) {
                    val bytePos = bitIndex / 8
                    val bitOffset = 7 - (bitIndex % 8)
                    val bitVal = (packet[bytePos].toInt() shr bitOffset) and 1
                    bitIndex++
                    bitVal == 1
                } else {
                    // Deterministic visual fill pattern for remaining modules based on token hash
                    val hashSeed = deltaToken.hashCode()
                    ((r * 31 + c * 17 + hashSeed) and 1) == 0
                }

                if (isDark) {
                    val left = ((c + QUIET_ZONE) * modulePx).toFloat()
                    val top = ((r + QUIET_ZONE) * modulePx).toFloat()
                    canvas.drawRect(
                        left,
                        top,
                        left + modulePx.toFloat(),
                        top + modulePx.toFloat(),
                        darkPaint
                    )
                }
            }
        }

        return bitmap
    }

    /**
     * Decodes a MedGlass QR Delta Bitmap generated by [encodeDeltaToQrBitmap] back into the
     * embedded `MGRX1:...` delta token.
     */
    fun decodeDeltaFromQrBitmap(bitmap: Bitmap): Result<String> {
        return runCatching {
            val totalModules = GRID_SIZE + QUIET_ZONE * 2
            val moduleWidth = bitmap.width.toFloat() / totalModules.toFloat()
            val moduleHeight = bitmap.height.toFloat() / totalModules.toFloat()

            val extractedBits = ArrayList<Int>(GRID_SIZE * GRID_SIZE)

            for (r in 0 until GRID_SIZE) {
                for (c in 0 until GRID_SIZE) {
                    if (isReservedFinderOrTimingModule(r, c)) continue
                    val sampleX = ((c + QUIET_ZONE + 0.5f) * moduleWidth).toInt()
                        .coerceIn(0, bitmap.width - 1)
                    val sampleY = ((r + QUIET_ZONE + 0.5f) * moduleHeight).toInt()
                        .coerceIn(0, bitmap.height - 1)
                    val pixel = bitmap.getPixel(sampleX, sampleY)
                    val lum = (Color.red(pixel) * 299 + Color.green(pixel) * 587 + Color.blue(pixel) * 114) / 1000
                    extractedBits.add(if (lum < 128) 1 else 0)
                }
            }

            if (extractedBits.size < 16) {
                throw IllegalArgumentException("Bitmap does not contain a valid MedGlass QR matrix.")
            }

            var length = 0
            for (i in 0 until 16) {
                length = (length shl 1) or extractedBits[i]
            }
            if (length <= 0 || length > 240 || 16 + length * 8 > extractedBits.size) {
                throw IllegalArgumentException("Unrecognized QR matrix header. Use Sync Token or a full MedGlass QR PNG.")
            }

            val payloadBytes = ByteArray(length)
            for (b in 0 until length) {
                var value = 0
                for (bit in 0 until 8) {
                    value = (value shl 1) or extractedBits[16 + b * 8 + bit]
                }
                payloadBytes[b] = value.toByte()
            }

            val token = String(payloadBytes, StandardCharsets.UTF_8)
            if (!token.startsWith(TOKEN_PREFIX)) {
                throw IllegalArgumentException("QR image does not contain a valid MGRX1 token.")
            }
            token
        }
    }

    // =========================================================================
    // Linked Local Vault File Auto-Sync Manager (Persistable SAF URI)
    // =========================================================================

    fun saveLinkedVaultUri(context: Context, uri: Uri, displayName: String): Result<Unit> {
        return runCatching {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: SecurityException) {
                // Fallback if provider only supports read or transient grant
            }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LINKED_URI, uri.toString())
                .putString(KEY_LINKED_DISPLAY_NAME, displayName)
                .apply()
        }
    }

    fun getSavedLinkedVaultUri(context: Context): Uri? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LINKED_URI, null)
        return if (raw.isNullOrBlank()) null else Uri.parse(raw)
    }

    fun getSavedLinkedVaultDisplayName(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LINKED_DISPLAY_NAME, "Not linked") ?: "Not linked"
    }

    fun setLinkedFileAutoSyncEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LINKED_AUTO_SYNC, enabled)
            .apply()
    }

    fun isLinkedFileAutoSyncEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_LINKED_AUTO_SYNC, true)
    }

    fun clearLinkedVaultUri(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LINKED_URI)
            .remove(KEY_LINKED_DISPLAY_NAME)
            .apply()
    }

    fun readFromLinkedVaultUri(context: Context, uri: Uri): Result<String> {
        return runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader(StandardCharsets.UTF_8).readText()
            } ?: throw IllegalStateException("Unable to open linked vault file for reading.")
            content
        }
    }

    fun writeToLinkedVaultUri(context: Context, uri: Uri, fullVaultJson: String): Result<Unit> {
        return runCatching {
            context.contentResolver.openOutputStream(uri, "wt")?.use { outputStream ->
                outputStream.write(fullVaultJson.toByteArray(StandardCharsets.UTF_8))
                outputStream.flush()
            } ?: throw IllegalStateException("Unable to open linked vault file for writing.")
        }
    }
}
