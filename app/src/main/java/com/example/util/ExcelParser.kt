package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.data.model.ExcelRowItem
import jxl.CellType
import jxl.DateCell
import jxl.NumberCell
import jxl.Workbook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipInputStream

object ExcelParser {

    // Exact 0-indexed column layout from Go! Scanner Pro v8.2 Plus
    private const val COL_DATE = 1
    private const val COL_GUIDE = 9
    private const val COL_NAME = 13
    private const val COL_PRICE = 22
    private const val COL_BONUS = 23
    private const val COL_OTHER_BONUS = 24

    private val GUIDE_8_REGEX = Regex("""(\d{8})""")
    private val NON_NUMERIC_REGEX = Regex("""[^\d.-]""")

    data class ParsedExcelResult(
        val fileName: String,
        val rows: List<ExcelRowItem>
    )

    suspend fun parseUri(
        context: Context,
        uri: Uri,
        onProgress: (Float) -> Unit
    ): ParsedExcelResult = withContext(Dispatchers.IO) {
        val fileName = getDisplayName(context, uri)
        onProgress(0.1f)

        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes()
        } ?: throw IllegalStateException("No se pudo abrir el archivo Excel.")

        onProgress(0.35f)

        val matrix: List<List<String?>> = if (fileName.endsWith(".xls", ignoreCase = true) && !isZipHeader(bytes)) {
            parseXlsWithJxl(bytes, onProgress)
        } else if (isZipHeader(bytes)) {
            parseXlsxNative(bytes, onProgress)
        } else {
            parseXlsWithJxl(bytes, onProgress)
        }

        onProgress(0.8f)

        val headerRowIdx = findHeaderRowIndex(matrix)
        val parsedRows = extractExcelRows(matrix, headerRowIdx)

        onProgress(1.0f)
        ParsedExcelResult(fileName = fileName, rows = parsedRows)
    }

    private fun isZipHeader(bytes: ByteArray): Boolean {
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()
    }

    private fun getDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return cursor.getString(idx) ?: "planilla.xlsx"
                }
            }
        return uri.lastPathSegment ?: "planilla.xlsx"
    }

    private fun findHeaderRowIndex(rows: List<List<String?>>): Int {
        val limit = minOf(30, rows.size)
        for (i in 0 until limit) {
            val joined = rows[i].filterNotNull().joinToString(" ").lowercase(Locale.getDefault())
            if (joined.contains("activación") || joined.contains("activacion") || joined.contains("guia") || joined.contains("guía")) {
                return i
            }
        }
        return 0
    }

    private fun extractExcelRows(matrix: List<List<String?>>, headerIdx: Int): List<ExcelRowItem> {
        val result = mutableListOf<ExcelRowItem>()
        for (i in (headerIdx + 1) until matrix.size) {
            val row = matrix[i]
            val rawName = row.getOrNull(COL_NAME)
            val rawGuide = row.getOrNull(COL_GUIDE)

            if (rawName.isNullOrBlank() && rawGuide.isNullOrBlank()) continue

            val name = rawName?.uppercase(Locale.getDefault())?.trim()?.replace(Regex("\\s+"), " ")
                ?: "SIN NOMBRE"
            if (name.contains("TOTAL") || name.contains("PÁGINA") || name.contains("PAGINA")) continue

            val rawGuideStr = rawGuide?.trim().orEmpty()
            val simpleGuide = GUIDE_8_REGEX.find(rawGuideStr)?.value ?: rawGuideStr

            val basePrice = parseMoney(row.getOrNull(COL_PRICE))
            val bonus = parseMoney(row.getOrNull(COL_BONUS))
            val otherBonus = parseMoney(row.getOrNull(COL_OTHER_BONUS))
            val dateStr = formatRawDate(row.getOrNull(COL_DATE))

            if (basePrice > 0.0 || bonus > 0.0 || otherBonus > 0.0 || simpleGuide.isNotEmpty()) {
                result.add(
                    ExcelRowItem(
                        name = name,
                        codigo = simpleGuide,
                        basePrice = basePrice,
                        bonus = bonus,
                        otherBonus = otherBonus,
                        dateStr = dateStr
                    )
                )
            }
        }
        return result
    }

    private fun parseMoney(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val cleaned = raw.replace(NON_NUMERIC_REGEX, "")
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    private fun formatRawDate(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val trimmed = raw.trim()
        val serial = trimmed.toDoubleOrNull()
        if (serial != null && serial in 20000.0..80000.0) {
            return excelSerialToDateString(serial)
        }
        return trimmed
    }

    private fun excelSerialToDateString(serial: Double): String {
        val days = serial.toInt()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(1899, Calendar.DECEMBER, 30, 0, 0, 0)
        cal.add(Calendar.DAY_OF_YEAR, days)
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale("es", "PE"))
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(cal.time)
    }

    private fun parseXlsWithJxl(bytes: ByteArray, onProgress: (Float) -> Unit): List<List<String?>> {
        val workbook = Workbook.getWorkbook(ByteArrayInputStream(bytes))
        return try {
            onProgress(0.55f)
            val targetSheet = workbook.sheets.firstOrNull { sheet ->
                val lower = sheet.name.lowercase(Locale.getDefault())
                lower.contains("planilla") || lower.contains("pagos") || lower.contains("reporte")
            } ?: workbook.getSheet(0)

            val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale("es", "PE"))
            val rows = ArrayList<List<String?>>(targetSheet.rows)
            for (r in 0 until targetSheet.rows) {
                val cols = ArrayList<String?>(targetSheet.columns)
                for (c in 0 until targetSheet.columns) {
                    val cell = targetSheet.getCell(c, r)
                    val value: String? = when (cell.type) {
                        CellType.EMPTY -> null
                        CellType.DATE -> (cell as? DateCell)?.date?.let { dateFormatter.format(it) } ?: cell.contents
                        CellType.NUMBER, CellType.NUMBER_FORMULA -> (cell as? NumberCell)?.value?.toString() ?: cell.contents
                        else -> cell.contents
                    }
                    cols.add(value)
                }
                rows.add(cols)
            }
            onProgress(0.75f)
            rows
        } finally {
            workbook.close()
        }
    }

    private fun parseXlsxNative(bytes: ByteArray, onProgress: (Float) -> Unit): List<List<String?>> {
        val zipEntries = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.trimStart('/')
                    if (name == "xl/workbook.xml" ||
                        name == "xl/_rels/workbook.xml.rels" ||
                        name == "xl/sharedStrings.xml" ||
                        name.startsWith("xl/worksheets/sheet")
                    ) {
                        zipEntries[name] = readEntryBytes(zis)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        onProgress(0.5f)

        val sharedStrings = zipEntries["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val targetSheetPath = resolveTargetSheetPath(
            workbookBytes = zipEntries["xl/workbook.xml"],
            relsBytes = zipEntries["xl/_rels/workbook.xml.rels"],
            availableSheets = zipEntries.keys.filter { it.startsWith("xl/worksheets/sheet") }
        )

        val sheetBytes = zipEntries[targetSheetPath]
            ?: throw IllegalStateException("No se encontró la hoja principal en el archivo Excel.")
        onProgress(0.65f)

        return parseWorksheetXml(sheetBytes, sharedStrings)
    }

    private fun readEntryBytes(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var read: Int
        while (input.read(buffer).also { read = it } != -1) {
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var event = parser.eventType
        var insideSi = false
        var insideT = false
        val current = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            insideSi = true
                            current.clear()
                        }
                        "t" -> if (insideSi) insideT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideSi && insideT) current.append(parser.text)
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> insideT = false
                        "si" -> {
                            list.add(current.toString())
                            insideSi = false
                        }
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun resolveTargetSheetPath(
        workbookBytes: ByteArray?,
        relsBytes: ByteArray?,
        availableSheets: List<String>
    ): String {
        val fallback = availableSheets.sorted().firstOrNull() ?: "xl/worksheets/sheet1.xml"
        if (workbookBytes == null || relsBytes == null) return fallback

        val relMap = HashMap<String, String>()
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(ByteArrayInputStream(relsBytes), "UTF-8")
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
                    val id = parser.getAttributeValue(null, "Id")
                    val target = parser.getAttributeValue(null, "Target")?.trimStart('/')
                    if (id != null && target != null) {
                        val fullPath = if (target.startsWith("xl/")) target else "xl/$target"
                        relMap[id] = fullPath
                    }
                }
                event = parser.next()
            }
        }

        var firstSheetTarget: String? = null
        runCatching {
            val parser = Xml.newPullParser()
            parser.setInput(ByteArrayInputStream(workbookBytes), "UTF-8")
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                    val name = parser.getAttributeValue(null, "name").orEmpty().lowercase(Locale.getDefault())
                    var rId: String? = null
                    for (i in 0 until parser.attributeCount) {
                        if (parser.getAttributeName(i).endsWith("id") && parser.getAttributeName(i) != "sheetId") {
                            rId = parser.getAttributeValue(i)
                        }
                    }
                    val path = rId?.let { relMap[it] }
                    if (firstSheetTarget == null && path != null) firstSheetTarget = path
                    if (path != null && (name.contains("planilla") || name.contains("pagos") || name.contains("reporte"))) {
                        return path
                    }
                }
                event = parser.next()
            }
        }

        return firstSheetTarget ?: fallback
    }

    private fun parseWorksheetXml(bytes: ByteArray, sharedStrings: List<String>): List<List<String?>> {
        val rows = mutableListOf<List<String?>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var event = parser.eventType
        var currentRow: MutableList<String?>? = null
        var currentColIdx = 0
        var cellType: String? = null
        var insideV = false
        var insideIs = false
        var insideT = false
        val valueBuilder = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> currentRow = mutableListOf()
                        "c" -> {
                            val ref = parser.getAttributeValue(null, "r")
                            currentColIdx = if (ref != null) columnRefToIndex(ref) else (currentRow?.size ?: 0)
                            cellType = parser.getAttributeValue(null, "t")
                            valueBuilder.clear()
                        }
                        "v" -> {
                            insideV = true
                            valueBuilder.clear()
                        }
                        "is" -> {
                            insideIs = true
                            valueBuilder.clear()
                        }
                        "t" -> if (insideIs) insideT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideV || (insideIs && insideT)) {
                        valueBuilder.append(parser.text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> insideV = false
                        "t" -> insideT = false
                        "is" -> insideIs = false
                        "c" -> {
                            val row = currentRow
                            if (row != null) {
                                while (row.size <= currentColIdx) row.add(null)
                                val raw = valueBuilder.toString()
                                val resolved: String? = when (cellType) {
                                    "s" -> {
                                        val idx = raw.trim().toIntOrNull()
                                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else raw
                                    }
                                    else -> raw.ifEmpty { null }
                                }
                                row[currentColIdx] = resolved
                            }
                            cellType = null
                        }
                        "row" -> {
                            currentRow?.let { rows.add(it) }
                            currentRow = null
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun columnRefToIndex(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch.isLetter()) {
                col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }
}
