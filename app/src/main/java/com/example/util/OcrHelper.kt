package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import com.example.data.model.EntryType
import com.example.data.model.ManualCandidate
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs

object OcrHelper {

    // Exact regexes from Go! Scanner Pro HTML
    private val DATE_REGEX = Regex("""(\d{1,2})[/\- ](\d{1,2})[/\- ](\d{2,4})""")
    private val GUIDE_LINE_REGEX = Regex("""(?:0)?(1\d{7,10})""")
    private val MANUAL_GUIDE_REGEX = Regex("""(?<!\d)(?:0)?(1\d{7,10})(?!\d)""")

    // Noise phrases from delivery summary screenshots (e.g. "Ruta 1", "Entregado", etc.)
    private val UI_NOISE_REGEX = Regex(
        """(?i)\b(ruta\s*\d*|entregado|entrega\s*parcial|no\s*entregado|resumen\s+del?|[oó]rdenes|rutas)\b"""
    )
    private val DATE_STRIP_REGEX = Regex("""\b\d{1,2}[/\-]\d{1,2}[/\-]\d{2,4}\b""")
    private val TIME_STRIP_REGEX = Regex("""\b\d{1,2}:\d{2}\b""")
    private val WOFP_SUFFIX_REGEX = Regex("""(?i)w[o0]?f?p[-\s]*\d{1,3}""")

    // Matches tokens like "v12524655wofp-01", "vl2524655wofp-01", "v1252393Owofp-02", or standalone 8-11 digit tokens with OCR homoglyphs
    private val CODE_TOKEN_REGEX = Regex(
        """(?i)(?:^|\s)[vuy]?([0-9lI|OoSsZzB]{8,12})(?:[-–—_ ]?(?:w[o0]?f?p|[a-z]{2,6})(?:[-–—_ ]?[0-9lI|Oo]{1,3})?)?(?=\s|$|[,.;:])"""
    )
    private val DIGIT_SPACE_COLLAPSE_REGEX = Regex("""(\d)\s+(?=\d)""")

    private const val MAX_BITMAP_WIDTH = 2048
    private const val TILE_HEIGHT = 1600
    private const val TILE_OVERLAP = 320

    data class ScannedSheetResult(
        val detectedDateIso: String?,
        val entries: List<Pair<String, EntryType>>
    )

    private data class RecognizedLine(
        val text: String,
        val left: Int,
        val top: Int,
        val bottom: Int
    ) {
        val centerY: Float get() = (top + bottom) / 2f
        val height: Int get() = (bottom - top).coerceAtLeast(12)
    }

    suspend fun recognizeTextFromUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val bitmap = decodeOrientedBitmap(context, uri)
            ?: return@withContext run {
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val image = InputImage.fromFilePath(context, uri)
                recognizer.process(image).await().text
            }

        try {
            recognizeTextFromBitmap(bitmap)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private suspend fun recognizeTextFromBitmap(bitmap: Bitmap): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val width = bitmap.width
        val height = bitmap.height

        // Tall scrolling screenshots (e.g. 1220x9726) lose detail if sent whole to ML Kit.
        // Slice into overlapping vertical tiles at full width and reconstruct ordered visual lines.
        val isTallImage = height > 2000 || height > width * 2
        if (!isTallImage) {
            val visionText = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()
            val lines = visionText.textBlocks.flatMap { block ->
                block.lines.map { line ->
                    val box = line.boundingBox
                    RecognizedLine(
                        text = line.text,
                        left = box?.left ?: 0,
                        top = box?.top ?: 0,
                        bottom = box?.bottom ?: 20
                    )
                }
            }
            return reconstructVisualLines(lines).ifBlank { visionText.text }
        }

        val collectedLines = mutableListOf<RecognizedLine>()
        val step = (TILE_HEIGHT - TILE_OVERLAP).coerceAtLeast(600)
        var y = 0
        while (y < height) {
            val sliceHeight = minOf(TILE_HEIGHT, height - y)
            val tile = Bitmap.createBitmap(bitmap, 0, y, width, sliceHeight)
            try {
                val visionText = recognizer.process(InputImage.fromBitmap(tile, 0)).await()
                visionText.textBlocks.forEach { block ->
                    block.lines.forEach { line ->
                        val box = line.boundingBox
                        val localTop = box?.top ?: 0
                        val localBottom = box?.bottom ?: (localTop + 20)
                        collectedLines.add(
                            RecognizedLine(
                                text = line.text,
                                left = box?.left ?: 0,
                                top = y + localTop,
                                bottom = y + localBottom
                            )
                        )
                    }
                }
            } finally {
                if (!tile.isRecycled) tile.recycle()
            }
            if (y + sliceHeight >= height) break
            y += step
        }

        return reconstructVisualLines(collectedLines)
    }

    private fun reconstructVisualLines(rawLines: List<RecognizedLine>): String {
        if (rawLines.isEmpty()) return ""

        // Deduplicate lines captured twice inside vertical tile overlap zones
        val deduped = mutableListOf<RecognizedLine>()
        val sortedByY = rawLines.sortedWith(compareBy<RecognizedLine> { it.top }.thenBy { it.left })
        for (candidate in sortedByY) {
            val normText = candidate.text.trim().lowercase()
            if (normText.isEmpty()) continue
            val candidateCode = extractFirstCodeFromLine(candidate.text)
            val alreadyCaptured = deduped.any { existing ->
                val yClose = abs(existing.centerY - candidate.centerY) <= maxOf(existing.height, candidate.height) * 0.75f
                val xClose = abs(existing.left - candidate.left) <= 80
                if (!yClose || !xClose) return@any false
                val existingNorm = existing.text.trim().lowercase()
                if (existingNorm == normText || existingNorm.contains(normText) || normText.contains(existingNorm)) {
                    true
                } else if (candidateCode != null) {
                    extractFirstCodeFromLine(existing.text) == candidateCode
                } else {
                    false
                }
            }
            if (!alreadyCaptured) {
                deduped.add(candidate)
            }
        }

        // Group tokens/segments sitting on the same visual horizontal row
        val rows = mutableListOf<MutableList<RecognizedLine>>()
        for (line in deduped) {
            val targetRow = rows.lastOrNull { row ->
                val ref = row.first()
                abs(ref.centerY - line.centerY) <= maxOf(ref.height, line.height) * 0.6f
            }
            if (targetRow != null) {
                targetRow.add(line)
            } else {
                rows.add(mutableListOf(line))
            }
        }

        return rows.joinToString("\n") { row ->
            row.sortedBy { it.left }.joinToString(" ") { it.text.trim() }
        }
    }

    private fun decodeOrientedBitmap(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            val decoded: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    if (w > MAX_BITMAP_WIDTH) {
                        val scale = MAX_BITMAP_WIDTH.toFloat() / w.toFloat()
                        decoder.setTargetSize(MAX_BITMAP_WIDTH, (info.size.height * scale).toInt().coerceAtLeast(1))
                    }
                }
            } else {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                var sampleSize = 1
                while (boundsOpts.outWidth / sampleSize > MAX_BITMAP_WIDTH * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val raw = context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@runCatching null

                val orientation = context.contentResolver.openInputStream(uri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

                val rotated = applyExifOrientation(raw, orientation)
                if (rotated !== raw && !raw.isRecycled) raw.recycle()
                rotated
            }

            if (decoded.width > MAX_BITMAP_WIDTH) {
                val targetHeight = (decoded.height * (MAX_BITMAP_WIDTH.toFloat() / decoded.width.toFloat()))
                    .toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(decoded, MAX_BITMAP_WIDTH, targetHeight, true)
                if (scaled !== decoded && !decoded.isRecycled) decoded.recycle()
                scaled
            } else {
                decoded
            }
        }.getOrNull()
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun parseScannedSheetText(text: String): ScannedSheetResult {
        var detectedDate: String? = null
        val dateMatch = DATE_REGEX.find(text)
        if (dateMatch != null) {
            val d = dateMatch.groupValues[1].padStart(2, '0')
            val m = dateMatch.groupValues[2].padStart(2, '0')
            var a = dateMatch.groupValues[3]
            if (a.length == 2) a = "20$a"
            val dInt = d.toIntOrNull() ?: 0
            val mInt = m.toIntOrNull() ?: 0
            if (dInt in 1..31 && mInt in 1..12 && a.length == 4) {
                detectedDate = "$a-$m-$d"
            }
        }

        val entries = mutableListOf<Pair<String, EntryType>>()
        text.split('\n').forEach { rawLine ->
            val codes = extractCodesFromLine(rawLine)
            if (codes.isNotEmpty()) {
                val isCaso = detectIsCaso(rawLine)
                val entryType = if (isCaso) EntryType.CASO else EntryType.PEDIDO
                codes.forEach { code ->
                    entries.add(code to entryType)
                }
            }
        }

        return ScannedSheetResult(detectedDateIso = detectedDate, entries = entries)
    }

    fun parseManualImageText(text: String): List<ManualCandidate> {
        val candidates = mutableListOf<ManualCandidate>()
        text.split('\n').forEach { rawLine ->
            val codes = extractCodesFromLine(rawLine)
            if (codes.isNotEmpty()) {
                val isCaso = detectIsCaso(rawLine)
                val entryType = if (isCaso) EntryType.CASO else EntryType.PEDIDO
                codes.forEach { code ->
                    candidates.add(
                        ManualCandidate(
                            id = UUID.randomUUID().toString(),
                            code = code,
                            type = entryType
                        )
                    )
                }
            }
        }
        return candidates
    }

    private fun detectIsCaso(rawLine: String): Boolean {
        // Remove tracking suffixes like "wofp-01" / "wop-01" and UI noise before checking for "CASO" / "OP"
        val withoutTrackingSuffix = rawLine
            .replace(WOFP_SUFFIX_REGEX, " ")
            .replace(UI_NOISE_REGEX, " ")
        val upper = withoutTrackingSuffix.uppercase()
        return upper.contains("CASO") ||
            upper.contains("OP") ||
            rawLine.trimStart().startsWith("0")
    }

    private fun extractFirstCodeFromLine(rawLine: String): String? =
        extractCodesFromLine(rawLine).firstOrNull()

    private fun extractCodesFromLine(rawLine: String): List<String> {
        if (rawLine.isBlank()) return emptyList()

        val cleanedLine = rawLine
            .replace(UI_NOISE_REGEX, " ")
            .replace(DATE_STRIP_REGEX, " ")
            .replace(TIME_STRIP_REGEX, " ")
            .trim()
        if (cleanedLine.isEmpty()) return emptyList()

        // 1. Direct HTML regex match: /(?:0)?(1\d{7,10})/
        val directMatches = GUIDE_LINE_REGEX.findAll(cleanedLine).map { it.groupValues[1] }.toList()
        if (directMatches.isNotEmpty()) {
            return directMatches
        }

        // 2. Clean ambiguous OCR homoglyphs inside code-like tokens (e.g., "vl2524655wofp-01", "v1252393Owofp-02")
        val tokenMatches = mutableListOf<String>()
        CODE_TOKEN_REGEX.findAll(cleanedLine).forEach { match ->
            val core = cleanAmbiguousDigits(match.groupValues[1])
            val guideMatch = MANUAL_GUIDE_REGEX.find(core)
            if (guideMatch != null) {
                tokenMatches.add(guideMatch.groupValues[1])
            }
        }
        if (tokenMatches.isNotEmpty()) {
            return tokenMatches
        }

        // 3. Fallback: collapse accidental OCR spaces between digits (e.g., "v 1252 4655 wofp-01")
        val collapsedDigits = cleanedLine.replace(DIGIT_SPACE_COLLAPSE_REGEX, "$1")
        return GUIDE_LINE_REGEX.findAll(collapsedDigits).map { it.groupValues[1] }.toList()
    }

    private fun cleanAmbiguousDigits(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            sb.append(
                when (ch) {
                    'l', 'I', '|' -> '1'
                    'O', 'o' -> '0'
                    'S', 's' -> '5'
                    'Z', 'z' -> '2'
                    'B' -> '8'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }
}
