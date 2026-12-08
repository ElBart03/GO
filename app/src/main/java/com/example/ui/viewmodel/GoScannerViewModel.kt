package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AuditResult
import com.example.data.model.DayStatPoint
import com.example.data.model.EntryType
import com.example.data.model.ExcelRowItem
import com.example.data.model.ManualCandidate
import com.example.data.model.PastWeekSummary
import com.example.data.model.RouteEntry
import com.example.data.model.SummaryItem
import com.example.data.model.SundayArchiveItem
import com.example.data.model.UiState
import com.example.data.model.UrgentNoteItem
import com.example.data.model.UserSettings
import com.example.data.repository.GoScannerRepository
import com.example.util.ExcelParser
import com.example.util.FeedbackSound
import com.example.util.OcrHelper
import com.example.util.SoundAndBackupHelper
import com.example.util.ThemePreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class SummaryCategory { MANUAL_PEDIDOS, MANUAL_CASOS, SCAN_PEDIDOS, SCAN_CASOS }

data class MainDashboardState(
    val selectedDate: String = GoScannerViewModel.currentLocalIso(),
    val groupedRoutes: Map<String, List<RouteEntry>> = emptyMap(),
    val currentDayRoutes: List<RouteEntry> = emptyList(),
    val sortedDatesDesc: List<String> = emptyList(),
    val pedidosCount: Int = 0,
    val casosCount: Int = 0,
    val totalMontoDay: Double = 0.0,
    val hasDuplicatesDay: Boolean = false,
    val promedioDiario: Double = 0.0,
    val targetPromedioDiario: Double = 0.0,
    val chartDays: List<DayStatPoint> = emptyList(),
    val urgentNotes: List<UrgentNoteItem> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val sundayArchive: List<SundayArchiveItem> = emptyList(),
    val pastWeeks: List<PastWeekSummary> = emptyList(),
    val excelRows: List<ExcelRowItem> = emptyList(),
    val excelChunkIds: List<String> = emptyList(),
    val showLastWeekNotch: Boolean = false
)

class GoScannerViewModel(
    private val repository: GoScannerRepository,
    val currentUserId: String,
    private val appContext: Context? = null
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(currentLocalIso())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _checkedDates = MutableStateFlow<Set<String>>(emptySet())
    val checkedDates: StateFlow<Set<String>> = _checkedDates.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _highlightedRouteId = MutableStateFlow<String?>(null)
    val highlightedRouteId: StateFlow<String?> = _highlightedRouteId.asStateFlow()

    private val _ocrProgress = MutableStateFlow<Float?>(null)
    val ocrProgress: StateFlow<Float?> = _ocrProgress.asStateFlow()

    private val _excelProgress = MutableStateFlow<Float?>(null)
    val excelProgress: StateFlow<Float?> = _excelProgress.asStateFlow()

    private val _manualCandidates = MutableStateFlow<List<ManualCandidate>>(emptyList())
    val manualCandidates: StateFlow<List<ManualCandidate>> = _manualCandidates.asStateFlow()

    private val _showManualReview = MutableStateFlow(false)
    val showManualReview: StateFlow<Boolean> = _showManualReview.asStateFlow()

    private val _lastDayBackup = MutableStateFlow<Pair<String, List<RouteEntry>>?>(null)
    val lastDayBackup: StateFlow<Pair<String, List<RouteEntry>>?> = _lastDayBackup.asStateFlow()

    private val _notchDismissed = MutableStateFlow(false)

    private val _weekClosurePopup = MutableStateFlow<Pair<Boolean, Double>?>(null)
    val weekClosurePopup: StateFlow<Pair<Boolean, Double>?> = _weekClosurePopup.asStateFlow()

    private val _alertDialogMessage = MutableStateFlow<Pair<String, String>?>(null)
    val alertDialogMessage: StateFlow<Pair<String, String>?> = _alertDialogMessage.asStateFlow()

    private val routesFlow = repository.observeRoutes(currentUserId)
    private val settingsFlow = repository.observeSettings(currentUserId)
    private val pastWeeksFlow = repository.observePastWeeks(currentUserId)
    private val sundayArchiveFlow = repository.observeSundayArchive(currentUserId)
    private val excelChunksFlow = repository.observeExcelChunks(currentUserId)

    private val baseDataFlow = combine(
        routesFlow,
        settingsFlow,
        pastWeeksFlow,
        sundayArchiveFlow,
        excelChunksFlow
    ) { routes, settings, pastWeeks, sundayArchive, excelChunks ->
        val now = System.currentTimeMillis()
        val activeSunday = sundayArchive.filter { it.expiresAtMillis > now }
        val allExcelRows = excelChunks.flatMap { doc ->
            doc.rows.map { ExcelRowItem.fromMap(it) }
        }
        val chunkIds = excelChunks.map { it.id }
        Quintet(routes, settings, pastWeeks, activeSunday, allExcelRows to chunkIds)
    }

    val dashboardState: StateFlow<UiState<MainDashboardState>> = combine(
        baseDataFlow,
        _selectedDate,
        _notchDismissed,
        ThemePreferences.isDarkMode
    ) { quintet, selDate, notchDismissed, localDarkMode ->
        val (routes, rawSettings, pastWeeks, sundayArchive, excelPair) = quintet
        appContext?.let { ThemePreferences.syncFromRemoteIfUnset(it, rawSettings.darkMode) }
        val settings = rawSettings.copy(darkMode = localDarkMode)
        val (excelRows, excelChunkIds) = excelPair
        val grouped = routes.groupBy { it.fecha }
        val currentDayList = grouped[selDate].orEmpty()
        val sortedDatesDesc = grouped.keys.sortedDescending()

        var pedidos = 0
        var casos = 0
        var montoDay = 0.0
        var hasDupes = false

        currentDayList.forEach { entry ->
            if (!entry.repetido) {
                val price = entry.precioEspecial ?: settings.precioPorPedido
                if (EntryType.fromRaw(entry.tipo) == EntryType.CASO) casos++ else pedidos++
                montoDay += price
            } else {
                hasDupes = true
            }
        }

        var diasActivos = 0
        var totalHistorico = 0.0
        grouped.forEach { (_, dayEntries) ->
            val daySum = dayEntries.sumOf { e ->
                if (!e.repetido) (e.precioEspecial ?: settings.precioPorPedido) else 0.0
            }
            if (daySum > 0.0) {
                diasActivos++
                totalHistorico += daySum
            }
        }
        val promedio = if (diasActivos > 0) totalHistorico / diasActivos else 0.0
        val divisor = if (diasActivos == 7) 7.0 else 6.0
        val targetPromedio = settings.metaSemanal / divisor

        val last7DatesAsc = grouped.keys.sorted().takeLast(7)
        val chartDays = last7DatesAsc.map { d ->
            val list = grouped[d].orEmpty()
            val valid = list.filter { !it.repetido }
            DayStatPoint(
                fecha = d,
                dayLabel = dayOfWeekShort(d),
                count = valid.size,
                totalEarnings = valid.sumOf { it.precioEspecial ?: settings.precioPorPedido }
            )
        }

        val urgentNotes = routes.mapNotNull { entry ->
            val noteText = entry.nota?.trim()
            if (!noteText.isNullOrEmpty()) {
                UrgentNoteItem(
                    routeId = entry.id,
                    fecha = entry.fecha,
                    fechaFormatted = SoundAndBackupHelper.formatFechaShort(entry.fecha),
                    numero = entry.numero,
                    nota = noteText
                )
            } else null
        }

        val closedAt = settings.lastWeekClosedAt
        val within48h = closedAt != null && (System.currentTimeMillis() - closedAt) <= 48L * 60L * 60L * 1000L
        val showNotch = within48h && !notchDismissed && settings.lastWeekTotal != null

        UiState.Success(
            MainDashboardState(
                selectedDate = selDate,
                groupedRoutes = grouped,
                currentDayRoutes = currentDayList,
                sortedDatesDesc = sortedDatesDesc,
                pedidosCount = pedidos,
                casosCount = casos,
                totalMontoDay = montoDay,
                hasDuplicatesDay = hasDupes,
                promedioDiario = promedio,
                targetPromedioDiario = targetPromedio,
                chartDays = chartDays,
                urgentNotes = urgentNotes,
                settings = settings,
                sundayArchive = sundayArchive,
                pastWeeks = pastWeeks,
                excelRows = excelRows,
                excelChunkIds = excelChunkIds,
                showLastWeekNotch = showNotch
            )
        ) as UiState<MainDashboardState>
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing dashboard state", rootError)
            emit(UiState.Error(rootError.message ?: "Error al sincronizar datos con Firestore"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            delay(5500L)
            _notchDismissed.value = true
        }
    }

    fun dismissNotch() {
        _notchDismissed.value = true
    }

    fun selectDate(fecha: String) {
        _selectedDate.value = fecha
    }

    fun swipeDate(goNext: Boolean) {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val ascDates = state.sortedDatesDesc.reversed()
        if (ascDates.size <= 1) return
        val currentIdx = ascDates.indexOf(state.selectedDate)
        if (currentIdx == -1) return
        val targetIdx = if (goNext) currentIdx + 1 else currentIdx - 1
        if (targetIdx in ascDates.indices) {
            _selectedDate.value = ascDates[targetIdx]
        }
    }

    fun jumpToRoute(fecha: String, routeId: String) {
        _selectedDate.value = fecha
        _highlightedRouteId.value = routeId
        viewModelScope.launch {
            delay(3200L)
            if (_highlightedRouteId.value == routeId) {
                _highlightedRouteId.value = null
            }
        }
    }

    fun toggleDateChecked(fecha: String) {
        val current = _checkedDates.value.toMutableSet()
        if (current.contains(fecha)) current.remove(fecha) else current.add(fecha)
        _checkedDates.value = current
    }

    fun ensureCurrentDateCheckedIfEmpty() {
        if (_checkedDates.value.isEmpty()) {
            _checkedDates.value = setOf(_selectedDate.value)
        }
    }

    fun toggleSelectAllDates() {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val all = state.sortedDatesDesc.toSet()
        _checkedDates.value = if (_checkedDates.value.containsAll(all) && all.isNotEmpty()) {
            emptySet()
        } else {
            all
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
        viewModelScope.launch {
            delay(2100L)
            if (_toastMessage.value == message) {
                _toastMessage.value = null
            }
        }
    }

    fun clearAlert() {
        _alertDialogMessage.value = null
    }

    fun dismissWeekClosurePopup() {
        _weekClosurePopup.value = null
    }

    fun processScannedImages(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val currentState = (dashboardState.value as? UiState.Success)?.data ?: return

        viewModelScope.launch {
            _ocrProgress.value = 0.05f
            val entriesToInsert = mutableListOf<RouteEntry>()
            val existingByType = currentState.groupedRoutes.values.flatten()
                .filter { !it.repetido }
                .map { it.numero to it.tipo }
                .toMutableSet()
            val sundaySet = currentState.sundayArchive.map { it.codigo to it.tipo }.toSet()
            var targetDate = _selectedDate.value

            try {
                uris.forEachIndexed { index, uri ->
                    val rawText = OcrHelper.recognizeTextFromUri(context, uri)
                    val parsed = OcrHelper.parseScannedSheetText(rawText)
                    val fechaHoja = parsed.detectedDateIso ?: targetDate
                    if (parsed.detectedDateIso != null) {
                        targetDate = parsed.detectedDateIso
                        _selectedDate.value = fechaHoja
                    }

                    parsed.entries.forEach { (code, type) ->
                        val key = code to type.name
                        val isDupe = existingByType.contains(key) || sundaySet.contains(key)
                        if (!isDupe) existingByType.add(key)
                        entriesToInsert.add(
                            RouteEntry(
                                userId = currentUserId,
                                fecha = fechaHoja,
                                numero = code,
                                tipo = type.name,
                                repetido = isDupe,
                                manual = false
                            )
                        )
                    }
                    _ocrProgress.value = (index + 1).toFloat() / uris.size.toFloat()
                }

                if (entriesToInsert.isNotEmpty()) {
                    val res = repository.addRoutesBatch(entriesToInsert)
                    if (res.isSuccess) {
                        val hasAnyDupe = entriesToInsert.any { it.repetido }
                        SoundAndBackupHelper.playFeedback(
                            context,
                            if (hasAnyDupe) FeedbackSound.ERROR else FeedbackSound.SUCCESS
                        )
                        showToast("Escaneados ${entriesToInsert.size} códigos")
                    } else {
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                        _alertDialogMessage.value = "Error" to (res.exceptionOrNull()?.localizedMessage ?: "No se pudieron guardar los códigos")
                    }
                } else {
                    SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                    _alertDialogMessage.value = "Sin Códigos" to "No se detectaron códigos de guía válidos en las imágenes."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                _alertDialogMessage.value = "Error OCR" to (e.localizedMessage ?: "No se pudo analizar la imagen")
            } finally {
                _ocrProgress.value = null
            }
        }
    }

    fun parseManualText(context: Context, input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return false
        val cleanedInput = trimmed.replace(Regex("""(?i)w[o0]?f?p[-\s]*\d{1,3}"""), " ")
        val regex = Regex("""\d+[cC]?""")
        val candidates = regex.findAll(cleanedInput).map { match ->
            val raw = match.value
            val isCaso = raw.endsWith("c", ignoreCase = true)
            val cleanCode = if (isCaso) raw.dropLast(1) else raw
            ManualCandidate(
                id = UUID.randomUUID().toString(),
                code = cleanCode,
                type = if (isCaso) EntryType.CASO else EntryType.PEDIDO
            )
        }.toList()

        return if (candidates.isNotEmpty()) {
            _manualCandidates.value = candidates
            _showManualReview.value = true
            SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
            true
        } else {
            SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
            _alertDialogMessage.value = "Sin Códigos" to "No se detectaron códigos válidos."
            false
        }
    }

    fun processManualImages(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _ocrProgress.value = 0.1f
            val candidates = mutableListOf<ManualCandidate>()
            try {
                uris.forEachIndexed { index, uri ->
                    val text = OcrHelper.recognizeTextFromUri(context, uri)
                    candidates.addAll(OcrHelper.parseManualImageText(text))
                    _ocrProgress.value = (index + 1).toFloat() / uris.size.toFloat()
                }
                if (candidates.isNotEmpty()) {
                    _manualCandidates.value = candidates
                    _showManualReview.value = true
                    SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                } else {
                    SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                    _alertDialogMessage.value = "Sin Resultados" to "No se detectaron códigos válidos."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                _alertDialogMessage.value = "Error OCR" to (e.localizedMessage ?: "Error al procesar la imagen")
            } finally {
                _ocrProgress.value = null
            }
        }
    }

    fun updateManualCandidateCode(id: String, code: String) {
        _manualCandidates.value = _manualCandidates.value.map {
            if (it.id == id) it.copy(code = code) else it
        }
    }

    fun toggleManualCandidateType(id: String) {
        _manualCandidates.value = _manualCandidates.value.map {
            if (it.id == id) {
                it.copy(type = if (it.type == EntryType.PEDIDO) EntryType.CASO else EntryType.PEDIDO)
            } else it
        }
    }

    fun removeManualCandidate(id: String) {
        _manualCandidates.value = _manualCandidates.value.filterNot { it.id == id }
    }

    fun closeManualReview() {
        _showManualReview.value = false
    }

    fun confirmManualImport(context: Context) {
        val candidates = _manualCandidates.value.filter { it.code.isNotBlank() }
        if (candidates.isEmpty()) {
            _showManualReview.value = false
            return
        }
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val fecha = _selectedDate.value

        val existingGlobal = state.groupedRoutes.values.flatten()
            .filter { !it.repetido }
            .map { it.numero to it.tipo }
            .toMutableSet()
        val existingDay = state.groupedRoutes[fecha].orEmpty()
            .map { it.numero to it.tipo }
            .toMutableSet()
        val sundaySet = state.sundayArchive.map { it.codigo to it.tipo }.toSet()

        val entries = candidates.map { c ->
            val cleanCode = c.code.trim()
            val key = cleanCode to c.type.name
            val isDupe = existingGlobal.contains(key) || existingDay.contains(key) || sundaySet.contains(key)
            if (!isDupe) existingGlobal.add(key)
            existingDay.add(key)
            RouteEntry(
                userId = currentUserId,
                fecha = fecha,
                numero = cleanCode,
                tipo = c.type.name,
                repetido = isDupe,
                manual = true
            )
        }

        viewModelScope.launch {
            val res = repository.addRoutesBatch(entries)
            if (res.isSuccess) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                _showManualReview.value = false
                _manualCandidates.value = emptyList()
                showToast("Importados ${entries.size} registros")
            } else {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                _alertDialogMessage.value = "Error" to (res.exceptionOrNull()?.localizedMessage ?: "No se pudieron importar")
            }
        }
    }

    fun updateRouteEntry(
        context: Context,
        entry: RouteEntry,
        newCode: String,
        newType: EntryType,
        newPrice: Double?,
        newNote: String?
    ) {
        val cleanCode = newCode.trim()
        if (cleanCode.isEmpty()) {
            _alertDialogMessage.value = "Dato Requerido" to "El código no puede estar vacío."
            return
        }
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val dayRoutes = state.groupedRoutes[entry.fecha].orEmpty()
        val isDupe = dayRoutes.any { it.id != entry.id && it.numero == cleanCode && it.tipo == newType.name }

        viewModelScope.launch {
            val res = repository.updateRoute(
                routeId = entry.id,
                numero = cleanCode,
                tipo = newType,
                repetido = isDupe,
                precioEspecial = newPrice,
                nota = newNote
            )
            if (res.isSuccess) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                showToast("Cambios guardados")
            } else {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                _alertDialogMessage.value = "Error" to (res.exceptionOrNull()?.localizedMessage ?: "No se pudo actualizar")
            }
        }
    }

    fun deleteRouteEntry(context: Context, entryId: String) {
        viewModelScope.launch {
            val res = repository.deleteRoutesByIds(listOf(entryId))
            if (res.isSuccess) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.DELETE)
            } else {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
            }
        }
    }

    fun deleteDuplicatesOnCurrentDay(context: Context) {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val dupeIds = state.currentDayRoutes.filter { it.repetido }.map { it.id }
        if (dupeIds.isEmpty()) return
        viewModelScope.launch {
            val res = repository.deleteRoutesByIds(dupeIds)
            if (res.isSuccess) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.DELETE)
                showToast("Duplicados eliminados")
            }
        }
    }

    fun deleteDay(context: Context, fecha: String) {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val ids = state.groupedRoutes[fecha]?.map { it.id }.orEmpty()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val res = repository.deleteRoutesByIds(ids)
            if (res.isSuccess) {
                if (_selectedDate.value == fecha) {
                    _selectedDate.value = currentLocalIso()
                }
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.DELETE)
                showToast("Día eliminado")
            }
        }
    }

    fun applyMassDayEdit(context: Context, fecha: String, precio: Double?, notaMasiva: String?) {
        if (precio == null && notaMasiva.isNullOrBlank()) {
            _alertDialogMessage.value = "Sin Cambios" to "Debes ingresar un precio o una nota para aplicar."
            return
        }
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val dayEntries = state.groupedRoutes[fecha].orEmpty()
        if (dayEntries.isEmpty()) return

        _lastDayBackup.value = fecha to dayEntries.map { it.copy() }

        viewModelScope.launch {
            val res = repository.applyDayMassEdit(dayEntries.map { it.id }, precio, notaMasiva)
            if (res.isSuccess) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                showToast("Día actualizado")
            } else {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
            }
        }
    }

    fun revertMassDayEdit(context: Context, fecha: String) {
        val backup = _lastDayBackup.value ?: return
        if (backup.first != fecha) return
        viewModelScope.launch {
            val res = repository.restoreDayRoutes(backup.second)
            if (res.isSuccess) {
                _lastDayBackup.value = null
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                showToast("Cambios revertidos")
            }
        }
    }

    fun updatePrecioPorPedido(context: Context, value: Double) {
        viewModelScope.launch {
            repository.saveSettings(precioPorPedido = value)
            SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
            showToast("Precio base actualizado")
        }
    }

    fun updateMetaSemanal(context: Context, value: Double) {
        viewModelScope.launch {
            repository.saveSettings(metaSemanal = value)
            SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
            showToast("Meta actualizada")
        }
    }

    fun updateSufijoDistrito(context: Context, suffix: String) {
        viewModelScope.launch {
            repository.saveSettings(sufijoDistrito = suffix.trim())
            SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
            showToast("Distrito guardado")
        }
    }

    fun toggleDarkMode(context: Context, currentDark: Boolean) {
        val newDark = !ThemePreferences.isDarkMode.value
        ThemePreferences.setDarkMode(context, newDark)
        SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
        showToast(if (newDark) "Modo oscuro activado" else "Modo claro activado")
        viewModelScope.launch {
            repository.saveSettings(darkMode = newDark)
        }
    }

    fun clearAllHistory(context: Context) {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val allRouteIds = state.groupedRoutes.values.flatten().map { it.id }
        viewModelScope.launch {
            val res = repository.clearAllCurrentData(allRouteIds, state.excelChunkIds)
            if (res.isSuccess) {
                _selectedDate.value = currentLocalIso()
                _checkedDates.value = emptySet()
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.DELETE)
                showToast("Historial eliminado")
            }
        }
    }

    fun clearSundayArchive(context: Context) {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val ids = state.sundayArchive.map { it.id }
        viewModelScope.launch {
            val res = repository.clearSundayArchive(ids)
            if (res.isSuccess) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.DELETE)
                showToast("Archivo vaciado")
            }
        }
    }

    fun importExcelUris(context: Context, uris: List<Uri>, onDone: () -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _excelProgress.value = 0.02f
            try {
                uris.forEachIndexed { idx, uri ->
                    val parsed = ExcelParser.parseUri(context, uri) { filePct ->
                        _excelProgress.value = (idx.toFloat() + filePct) / uris.size.toFloat()
                    }
                    if (parsed.rows.isNotEmpty()) {
                        repository.saveExcelFile(parsed.fileName, parsed.rows).getOrThrow()
                    }
                }
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                _excelProgress.value = 1f
                delay(350L)
                _excelProgress.value = null
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _excelProgress.value = null
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                _alertDialogMessage.value = "Error Excel" to (e.localizedMessage ?: "No se pudo leer el archivo Excel")
            }
        }
    }

    fun deleteAllExcels(context: Context) {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val res = repository.clearAllExcelChunks(state.excelChunkIds)
            if (res.isSuccess) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.DELETE)
                showToast("Planillas borradas")
            }
        }
    }

    fun importJsonBackup(context: Context, jsonContent: String, onSuccess: () -> Unit) {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            try {
                val restored = SoundAndBackupHelper.importRoutesFromJson(jsonContent, currentUserId)
                val existingIds = state.groupedRoutes.values.flatten().map { it.id }
                val res = repository.replaceAllRoutesFromBackup(existingIds, restored)
                if (res.isSuccess) {
                    SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                    onSuccess()
                    _alertDialogMessage.value = "Completado" to "Restauración completada con éxito (${restored.size} registros)."
                } else {
                    SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                    _alertDialogMessage.value = "Error" to (res.exceptionOrNull()?.localizedMessage ?: "No se pudo restaurar")
                }
            } catch (e: Exception) {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                _alertDialogMessage.value = "Error" to "Archivo de backup inválido."
            }
        }
    }

    fun buildSummaryItems(useSelectedDays: Boolean): List<SummaryItem> {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return emptyList()
        val dates = if (useSelectedDays) {
            val selected = _checkedDates.value
            if (selected.isEmpty()) listOf(state.selectedDate) else selected.sorted()
        } else {
            listOf(state.selectedDate)
        }

        val items = mutableListOf<SummaryItem>()
        dates.forEach { f ->
            state.groupedRoutes[f].orEmpty().forEach { r ->
                if (!r.repetido) {
                    items.add(
                        SummaryItem(
                            codigo = r.numero,
                            precio = r.precioEspecial ?: state.settings.precioPorPedido,
                            manual = r.manual,
                            tipo = EntryType.fromRaw(r.tipo),
                            fechaFormatted = SoundAndBackupHelper.formatFechaShort(f)
                        )
                    )
                }
            }
        }
        return items
    }

    fun computeAudit(summaryItems: List<SummaryItem>): AuditResult? {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return null
        val allExcelRows = state.excelRows
        if (allExcelRows.isEmpty()) return null

        val scannedCodes = summaryItems.filter { !it.manual }.map { it.codigo }.toSet()
        val nameHits = HashMap<String, Int>()
        var detectedName: String? = null
        var maxHits = 0

        allExcelRows.forEach { row ->
            if (row.codigo.isNotBlank() && scannedCodes.contains(row.codigo)) {
                val count = (nameHits[row.name] ?: 0) + 1
                nameHits[row.name] = count
                if (count > maxHits) {
                    maxHits = count
                    detectedName = row.name
                }
            }
        }

        if (detectedName == null) return null

        val userRows = allExcelRows.filter { it.name == detectedName }
        val excelPaidGuides = HashSet<String>()
        var totalExcel = 0.0
        var sumaBonos = 0.0
        var sumaBase = 0.0
        var sumaOtrosBonos = 0.0

        userRows.forEach { r ->
            if (r.codigo.isNotBlank()) excelPaidGuides.add(r.codigo)
            totalExcel += (r.basePrice + r.bonus + r.otherBonus)
            sumaBase += r.basePrice
            sumaBonos += r.bonus
            sumaOtrosBonos += r.otherBonus
        }

        val faltantes = summaryItems.filter { !it.manual && !excelPaidGuides.contains(it.codigo) }
        val sobrantes = excelPaidGuides.filter { code -> code != "S/N" && !scannedCodes.contains(code) }.sorted()
        val manuales = summaryItems.filter { it.manual }
        val escaneados = summaryItems.filter { !it.manual }
        val totalApp = summaryItems.sumOf { it.precio }

        return AuditResult(
            nombre = detectedName,
            faltantes = faltantes,
            sobrantes = sobrantes,
            manuales = manuales,
            escaneados = escaneados,
            sumaBonosExcel = sumaBonos,
            sumaBaseExcel = sumaBase,
            sumaOtrosBonosExcel = sumaOtrosBonos,
            totalApp = totalApp,
            totalExcel = totalExcel,
            diferencia = totalExcel - totalApp,
            userExcelRows = userRows,
            allExcelRows = allExcelRows
        )
    }

    fun closeWeek(context: Context, totalAuditado: Double) {
        val state = (dashboardState.value as? UiState.Success)?.data ?: return
        val allRoutes = state.groupedRoutes.values.flatten()
        val sundayItems = mutableListOf<RouteEntry>()
        var totalCount = 0

        state.groupedRoutes.forEach { (fecha, entries) ->
            val valid = entries.filter { !it.repetido }
            totalCount += valid.size
            if (isSundayIso(fecha)) {
                sundayItems.addAll(valid)
            }
        }

        val closedIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        viewModelScope.launch {
            val res = repository.closeWeekAndClear(
                closedAtIso = closedIso,
                totalAuditado = totalAuditado,
                metaSemanal = state.settings.metaSemanal,
                totalItemsCount = totalCount,
                sundayItems = sundayItems,
                routeIdsToDelete = allRoutes.map { it.id },
                excelChunkIdsToDelete = state.excelChunkIds
            )
            if (res.isSuccess) {
                _selectedDate.value = currentLocalIso()
                _checkedDates.value = emptySet()
                _notchDismissed.value = false
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                val metGoal = totalAuditado >= state.settings.metaSemanal
                _weekClosurePopup.value = metGoal to totalAuditado
            } else {
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.ERROR)
                _alertDialogMessage.value = "Error" to (res.exceptionOrNull()?.localizedMessage ?: "No se pudo cerrar la semana")
            }
        }
    }

    private fun dayOfWeekShort(fechaIso: String): String {
        return runCatching {
            val p = fechaIso.split("-")
            val cal = Calendar.getInstance().apply { set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt()) }
            val dias = arrayOf("DOM", "LUN", "MAR", "MIE", "JUE", "VIE", "SAB")
            dias[cal.get(Calendar.DAY_OF_WEEK) - 1]
        }.getOrDefault(fechaIso.takeLast(2))
    }

    private fun isSundayIso(fechaIso: String): Boolean {
        return runCatching {
            val p = fechaIso.split("-")
            val cal = Calendar.getInstance().apply { set(p[0].toInt(), p[1].toInt() - 1, p[2].toInt()) }
            cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        }.getOrDefault(false)
    }

    private data class Quintet<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

    companion object {
        private const val TAG = "GoScannerVM"

        fun currentLocalIso(): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }

        fun currentMondayIso(): String {
            val cal = Calendar.getInstance()
            val day = cal.get(Calendar.DAY_OF_WEEK)
            val diff = if (day == Calendar.SUNDAY) -6 else Calendar.MONDAY - day
            cal.add(Calendar.DAY_OF_MONTH, diff)
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
    }
}
