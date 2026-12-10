package com.example

import com.example.data.model.EntryType
import com.example.util.OcrHelper
import org.junit.Assert.assertEquals
import org.junit.Test

class OcrHelperTest {

    @Test
    fun parseScannedSheetText_extractsDateAndCencosudWofpCodes_ignoringUiNoise() {
        val ocrText = """
            Resumen del 07/12/2026
            Órdenes Rutas
            v12524655wofp-01 Ruta 1 Entregado
            v12523930wofp-02 Ruta 3 Entrega parcial
            No entregado
        """.trimIndent()

        val result = OcrHelper.parseScannedSheetText(ocrText)

        assertEquals("2026-12-07", result.detectedDateIso)
        assertEquals(
            listOf(
                "12524655" to EntryType.PEDIDO,
                "12523930" to EntryType.PEDIDO
            ),
            result.entries
        )
    }

    @Test
    fun parseScannedSheetText_cleansAmbiguousHomoglyphsInCodes() {
        val ocrText = """
            07/12/26
            vl2524655wofp-01 Ruta 2 Entregado
            v1252393Owofp-02 Ruta 4 Entregado
            v12524655wop-01 Ruta 1 Entregado
        """.trimIndent()

        val result = OcrHelper.parseScannedSheetText(ocrText)

        assertEquals("2026-12-07", result.detectedDateIso)
        assertEquals(
            listOf(
                "12524655" to EntryType.PEDIDO,
                "12523930" to EntryType.PEDIDO,
                "12524655" to EntryType.PEDIDO
            ),
            result.entries
        )
    }

    @Test
    fun parseScannedSheetText_detectsCasoFromCasoOpAndLeadingZero() {
        val ocrText = """
            CASO 10485732
            OP 10485733
            010485734
            10485735
        """.trimIndent()

        val result = OcrHelper.parseScannedSheetText(ocrText)

        assertEquals(
            listOf(
                "10485732" to EntryType.CASO,
                "10485733" to EntryType.CASO,
                "10485734" to EntryType.CASO,
                "10485735" to EntryType.PEDIDO
            ),
            result.entries
        )
    }

    @Test
    fun parseManualImageText_extractsWofpAndCasoCodes() {
        val ocrText = """
            v12524655wofp-01 Entregado
            v1252393Owofp-02 Ruta 1
            CASO 10485732
        """.trimIndent()

        val candidates = OcrHelper.parseManualImageText(ocrText)

        assertEquals(3, candidates.size)
        assertEquals("12524655", candidates[0].code)
        assertEquals(EntryType.PEDIDO, candidates[0].type)
        assertEquals("12523930", candidates[1].code)
        assertEquals(EntryType.PEDIDO, candidates[1].type)
        assertEquals("10485732", candidates[2].code)
        assertEquals(EntryType.CASO, candidates[2].type)
    }
}
