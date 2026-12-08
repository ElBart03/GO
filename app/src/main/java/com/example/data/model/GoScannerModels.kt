package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EntryType(val label: String) {
    PEDIDO("PEDIDO"),
    CASO("CASO");

    companion object {
        fun fromRaw(raw: String?): EntryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PEDIDO
    }
}

@Keep
@IgnoreExtraProperties
data class RouteEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fecha: String = "",
    val numero: String = "",
    val tipo: String = EntryType.PEDIDO.name,
    val repetido: Boolean = false,
    val manual: Boolean = false,
    val precioEspecial: Double? = null,
    val nota: String? = null,
    val notaMasiva: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val precioPorPedido: Double = 5.0,
    val metaSemanal: Double = 500.0,
    val sufijoDistrito: String = "Miraflores",
    val darkMode: Boolean = false,
    val lastWeekTotal: Double? = null,
    val lastWeekClosedAt: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PastWeekSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val closedAtIso: String = "",
    val total: Double = 0.0,
    val meta: Double = 500.0,
    val count: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SundayArchiveItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val codigo: String = "",
    val tipo: String = EntryType.PEDIDO.name,
    val manual: Boolean = false,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExcelRowItem(
    val name: String = "",
    val codigo: String = "",
    val basePrice: Double = 0.0,
    val bonus: Double = 0.0,
    val otherBonus: Double = 0.0,
    val dateStr: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "codigo" to codigo,
        "basePrice" to basePrice,
        "bonus" to bonus,
        "otherBonus" to otherBonus,
        "dateStr" to dateStr
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): ExcelRowItem = ExcelRowItem(
            name = (map["name"] as? String).orEmpty(),
            codigo = (map["codigo"] as? String).orEmpty(),
            basePrice = (map["basePrice"] as? Number)?.toDouble() ?: 0.0,
            bonus = (map["bonus"] as? Number)?.toDouble() ?: 0.0,
            otherBonus = (map["otherBonus"] as? Number)?.toDouble() ?: 0.0,
            dateStr = (map["dateStr"] as? String).orEmpty()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class ExcelChunkDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sheetId: String = "",
    val sheetName: String = "",
    val chunkIndex: Long = 0L,
    val rows: List<Map<String, Any?>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class ManualCandidate(
    val id: String,
    val code: String,
    val type: EntryType
)

data class SummaryItem(
    val codigo: String,
    val precio: Double,
    val manual: Boolean,
    val tipo: EntryType,
    val fechaFormatted: String
)

data class AuditResult(
    val nombre: String,
    val faltantes: List<SummaryItem>,
    val sobrantes: List<String>,
    val manuales: List<SummaryItem>,
    val escaneados: List<SummaryItem>,
    val sumaBonosExcel: Double,
    val sumaBaseExcel: Double,
    val sumaOtrosBonosExcel: Double,
    val totalApp: Double,
    val totalExcel: Double,
    val diferencia: Double,
    val userExcelRows: List<ExcelRowItem>,
    val allExcelRows: List<ExcelRowItem>
)

data class UrgentNoteItem(
    val routeId: String,
    val fecha: String,
    val fechaFormatted: String,
    val numero: String,
    val nota: String
)

data class DayStatPoint(
    val fecha: String,
    val dayLabel: String,
    val count: Int,
    val totalEarnings: Double
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
