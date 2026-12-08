package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.model.EntryType
import com.example.data.model.ManualCandidate
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await
import java.util.UUID

object OcrHelper {

    private val DATE_REGEX = Regex("""(\d{1,2})[/\- ](\d{1,2})[/\- ](\d{2,4})""")
    private val GUIDE_LINE_REGEX = Regex("""(?:0)?(1\d{7,10})""")
    private val MANUAL_GUIDE_REGEX = Regex("""\b1\d{7}\b""")

    data class ScannedSheetResult(
        val detectedDateIso: String?,
        val entries: List<Pair<String, EntryType>>
    )

    suspend fun recognizeTextFromUri(context: Context, uri: Uri): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = InputImage.fromFilePath(context, uri)
        val visionText = recognizer.process(image).await()
        return visionText.text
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
            if (dInt in 1..31 && mInt in 1..12) {
                detectedDate = "$a-$m-$d"
            }
        }

        val entries = mutableListOf<Pair<String, EntryType>>()
        text.split('\n').forEach { line ->
            val match = GUIDE_LINE_REGEX.find(line)
            if (match != null) {
                val upper = line.uppercase()
                val isCaso = upper.contains("CASO") || upper.contains("OP") || line.trimStart().startsWith("0")
                entries.add(match.groupValues[1] to if (isCaso) EntryType.CASO else EntryType.PEDIDO)
            }
        }

        return ScannedSheetResult(detectedDateIso = detectedDate, entries = entries)
    }

    fun parseManualImageText(text: String): List<ManualCandidate> {
        val candidates = mutableListOf<ManualCandidate>()
        MANUAL_GUIDE_REGEX.findAll(text).forEach { match ->
            val start = maxOf(0, match.range.first - 20)
            val end = minOf(text.length, match.range.last + 20)
            val contextStr = text.substring(start, end).uppercase()
            val isCaso = contextStr.contains("CASO") || contextStr.contains("OP")
            candidates.add(
                ManualCandidate(
                    id = UUID.randomUUID().toString(),
                    code = match.value,
                    type = if (isCaso) EntryType.CASO else EntryType.PEDIDO
                )
            )
        }
        return candidates
    }
}
