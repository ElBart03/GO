package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AuditResult
import com.example.data.model.EntryType
import com.example.data.model.RouteEntry
import com.example.data.model.UiState
import com.example.ui.components.EarningsDonutChart
import com.example.ui.components.ExcelProcessingDialog
import com.example.ui.components.WeeklyLineChart
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGoColors
import com.example.ui.theme.SlatePrimary
import com.example.ui.viewmodel.GoScannerViewModel
import com.example.ui.viewmodel.MainDashboardState
import com.example.util.FeedbackSound
import com.example.util.SoundAndBackupHelper
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private const val GOOGLE_FORMS_URL =
    "https://docs.google.com/forms/d/e/1FAIpQLSdoqmno0DO0h9hvw4fp7hKTEK5PG7gez_y-uunra2PKkrTxBw/viewform"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScannerScreen(
    viewModel: GoScannerViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val checkedDates by viewModel.checkedDates.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val highlightedId by viewModel.highlightedRouteId.collectAsStateWithLifecycle()
    val ocrProgress by viewModel.ocrProgress.collectAsStateWithLifecycle()
    val excelProgress by viewModel.excelProgress.collectAsStateWithLifecycle()
    val manualCandidates by viewModel.manualCandidates.collectAsStateWithLifecycle()
    val showManualReview by viewModel.showManualReview.collectAsStateWithLifecycle()
    val lastDayBackup by viewModel.lastDayBackup.collectAsStateWithLifecycle()
    val weekClosurePopup by viewModel.weekClosurePopup.collectAsStateWithLifecycle()
    val alertDialog by viewModel.alertDialogMessage.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    var showScanSourceChooser by remember { mutableStateOf(false) }
    var showManualSheet by remember { mutableStateOf(false) }
    var showSearchOverlay by remember { mutableStateOf(false) }
    var editingRoute by remember { mutableStateOf<RouteEntry?>(null) }
    var editingDay by remember { mutableStateOf<String?>(null) }
    var showBackupModal by remember { mutableStateOf(false) }
    var showSundayArchiveModal by remember { mutableStateOf(false) }
    var showPrecioDialog by remember { mutableStateOf(false) }
    var showMetaDialog by remember { mutableStateOf(false) }
    var showSuffixDialog by remember { mutableStateOf(false) }
    var summarySelectionMode by remember { mutableStateOf<Boolean?>(null) }
    var activeAudit by remember { mutableStateOf<AuditResult?>(null) }
    var confirmDialog by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    // Camera capture URI helper
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingManualCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun createScanUri(): Uri {
        val dir = File(context.cacheDir, "scan_images").apply { mkdirs() }
        val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.processScannedImages(context, uris)
    }

    val cameraScanLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) viewModel.processScannedImages(context, listOf(uri))
    }

    val manualGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            showManualSheet = false
            viewModel.processManualImages(context, uris)
        }
    }

    val manualCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingManualCameraUri
        if (success && uri != null) {
            showManualSheet = false
            viewModel.processManualImages(context, listOf(uri))
        }
    }

    val excelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importExcelUris(context, uris) {
                val useSelected = summarySelectionMode ?: false
                val items = viewModel.buildSummaryItems(useSelected)
                val audit = viewModel.computeAudit(items)
                if (audit != null) {
                    activeAudit = audit
                    summarySelectionMode = null
                } else {
                    viewModel.showToast("Sin coincidencias exactas en Excel")
                }
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val data = (uiState as? UiState.Success)?.data ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                val json = SoundAndBackupHelper.exportRoutesToJson(data.groupedRoutes)
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                viewModel.showToast("Backup guardado")
                showBackupModal = false
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    confirmDialog = Triple(
                        "Restaurar Backup",
                        "Esto reemplazará todos los códigos actuales por los de la copia de seguridad. ¿Continuar?"
                    ) {
                        viewModel.importJsonBackup(context, content) { showBackupModal = false }
                    }
                }
            }
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val data = (uiState as? UiState.Success)?.data ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            val fechas = if (checkedDates.isNotEmpty()) checkedDates.toList() else listOf(data.selectedDate)
            val txt = SoundAndBackupHelper.generateProfessionalTxt(
                fechas = fechas,
                groupedRoutes = data.groupedRoutes,
                precioPorPedido = data.settings.precioPorPedido
            )
            if (txt != null) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                        out.write(txt.toByteArray(Charsets.UTF_8))
                    }
                    SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                    viewModel.showToast("TXT Descargado")
                }
            }
        }
    }

    when (val state = uiState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CyanAccent)
            }
        }

        is UiState.Error -> {
            val goColors = LocalGoColors.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("⚠️ Error de sincronización", style = MaterialTheme.typography.titleLarge, color = goColors.danger)
                    Spacer(Modifier.height(8.dp))
                    Text(state.message, color = goColors.textSec, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onSignOut) { Text("Cerrar sesión") }
                }
            }
        }

        is UiState.Success -> {
            val data = state.data
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    HistoryDrawerContent(
                        sortedDates = data.sortedDatesDesc,
                        groupedRoutes = data.groupedRoutes,
                        selectedDate = data.selectedDate,
                        checkedDates = checkedDates,
                        isDarkMode = data.settings.darkMode,
                        onSelectAll = {
                            SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                            viewModel.toggleSelectAllDates()
                        },
                        onOpenSelectedSummary = {
                            SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                            viewModel.ensureCurrentDateCheckedIfEmpty()
                            scope.launch { drawerState.close() }
                            summarySelectionMode = true
                        },
                        onSelectDay = { fecha ->
                            viewModel.selectDate(fecha)
                            scope.launch { drawerState.close() }
                        },
                        onLongPressDay = { fecha ->
                            SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                            editingDay = fecha
                        },
                        onToggleDayChecked = { viewModel.toggleDateChecked(it) },
                        onDeleteDay = { fecha ->
                            confirmDialog = Triple(
                                "Borrar Día",
                                "¿Seguro que deseas eliminar todos los registros del ${SoundAndBackupHelper.formatFechaShort(fecha)}?"
                            ) {
                                viewModel.deleteDay(context, fecha)
                            }
                        },
                        onOpenBackup = {
                            SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                            scope.launch { drawerState.close() }
                            showBackupModal = true
                        },
                        onOpenArchived = {
                            SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                            scope.launch { drawerState.close() }
                            showSundayArchiveModal = true
                        },
                        onToggleDarkMode = { viewModel.toggleDarkMode(context, data.settings.darkMode) },
                        onExportTxt = {
                            val fechas = if (checkedDates.isNotEmpty()) checkedDates.toList() else listOf(data.selectedDate)
                            val txt = SoundAndBackupHelper.generateProfessionalTxt(
                                fechas = fechas,
                                groupedRoutes = data.groupedRoutes,
                                precioPorPedido = data.settings.precioPorPedido
                            )
                            if (txt == null) {
                                viewModel.showToast("No hay datos para descargar")
                            } else {
                                exportTxtLauncher.launch("Reporte_Go_${GoScannerViewModel.currentLocalIso()}.txt")
                            }
                        },
                        onClearAllHistory = {
                            confirmDialog = Triple(
                                "¿Borrar Todo?",
                                "Se vaciará el panel principal y todo el historial de forma permanente."
                            ) {
                                viewModel.clearAllHistory(context)
                                scope.launch { drawerState.close() }
                            }
                        },
                        onSignOut = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        }
                    )
                }
            ) {
                HomeDashboardScaffold(
                    data = data,
                    highlightedId = highlightedId,
                    ocrProgress = ocrProgress,
                    toastMessage = toastMessage,
                    onOpenSearch = { showSearchOverlay = true },
                    onDismissNotch = { viewModel.dismissNotch() },
                    onOpenSummary = { summarySelectionMode = false },
                    onSwipeDate = { goNext ->
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                        viewModel.swipeDate(goNext)
                    },
                    onDeleteDuplicates = {
                        confirmDialog = Triple(
                            "Limpiar Duplicados",
                            "¿Seguro que deseas limpiar todos los códigos repetidos de este día?"
                        ) {
                            viewModel.deleteDuplicatesOnCurrentDay(context)
                        }
                    },
                    onLongPressRoute = { route ->
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                        editingRoute = route
                    },
                    onDeleteRoute = { route ->
                        confirmDialog = Triple(
                            "Eliminar Registro",
                            "¿Seguro que deseas eliminar permanentemente el código ${route.numero}?"
                        ) {
                            viewModel.deleteRouteEntry(context, route.id)
                        }
                    },
                    onJumpToRoute = { fecha, routeId -> viewModel.jumpToRoute(fecha, routeId) },
                    onCopyCode = { code ->
                        SoundAndBackupHelper.copyToClipboard(context, "Código", code)
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                        viewModel.showToast("Copiado: $code")
                    },
                    onOpenDrawer = {
                        viewModel.dismissNotch()
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                        scope.launch { drawerState.open() }
                    },
                    onClickScan = {
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                        showScanSourceChooser = true
                    },
                    onClickManual = {
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.CLICK)
                        showManualSheet = true
                    }
                )
            }

            // Search Overlay
            if (showSearchOverlay) {
                GlobalSearchDialog(
                    groupedRoutes = data.groupedRoutes,
                    onDismiss = { showSearchOverlay = false },
                    onSelectResult = { fecha, routeId ->
                        showSearchOverlay = false
                        viewModel.jumpToRoute(fecha, routeId)
                    }
                )
            }

            // Scan source chooser
            if (showScanSourceChooser) {
                ModalBottomSheet(onDismissRequest = { showScanSourceChooser = false }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Escanear Guías", style = MaterialTheme.typography.titleLarge)
                        Button(
                            onClick = {
                                showScanSourceChooser = false
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text("Seleccionar Fotos (Galería)", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                showScanSourceChooser = false
                                val uri = createScanUri()
                                pendingCameraUri = uri
                                cameraScanLauncher.launch(uri)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text("Tomar Foto con Cámara", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Manual Entry Sheet
            if (showManualSheet) {
                ManualEntrySheet(
                    onDismiss = { showManualSheet = false },
                    onProcessText = { text ->
                        if (viewModel.parseManualText(context, text)) {
                            showManualSheet = false
                        }
                    },
                    onPickManualGallery = {
                        manualGalleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onTakeManualPhoto = {
                        val uri = createScanUri()
                        pendingManualCameraUri = uri
                        manualCameraLauncher.launch(uri)
                    }
                )
            }

            // Manual Review Sheet
            if (showManualReview) {
                ManualReviewSheet(
                    candidates = manualCandidates,
                    onCodeChange = viewModel::updateManualCandidateCode,
                    onToggleType = viewModel::toggleManualCandidateType,
                    onRemove = viewModel::removeManualCandidate,
                    onDismiss = viewModel::closeManualReview,
                    onConfirmImport = { viewModel.confirmManualImport(context) }
                )
            }

            // Edit Route Dialog
            editingRoute?.let { route ->
                EditRouteDialog(
                    entry = route,
                    onDismiss = { editingRoute = null },
                    onSave = { code, type, price, note ->
                        viewModel.updateRouteEntry(context, route, code, type, price, note)
                        editingRoute = null
                    }
                )
            }

            // Mass Day Edit Dialog
            editingDay?.let { fecha ->
                DayMassEditDialog(
                    fecha = fecha,
                    canUndo = lastDayBackup?.first == fecha,
                    onDismiss = { editingDay = null },
                    onApply = { price, tag ->
                        viewModel.applyMassDayEdit(context, fecha, price, tag)
                        editingDay = null
                    },
                    onUndo = {
                        confirmDialog = Triple(
                            "Deshacer Cambios",
                            "¿Seguro que deseas deshacer el último cambio masivo de este día?"
                        ) {
                            viewModel.revertMassDayEdit(context, fecha)
                            editingDay = null
                        }
                    }
                )
            }

            // Weekly Summary Fullscreen
            summarySelectionMode?.let { useSelected ->
                val items = remember(data.groupedRoutes, data.settings, checkedDates, data.selectedDate, useSelected) {
                    viewModel.buildSummaryItems(useSelected)
                }
                WeeklySummaryDialog(
                    summaryItems = items,
                    settings = data.settings,
                    hasExcelLoaded = data.excelRows.isNotEmpty(),
                    onClose = { summarySelectionMode = null },
                    onEditPrecio = { showPrecioDialog = true },
                    onEditMeta = { showMetaDialog = true },
                    onEditSuffix = { showSuffixDialog = true },
                    onLoadExcel = {
                        excelPickerLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "*/*"
                            )
                        )
                    },
                    onOpenAudit = {
                        val audit = viewModel.computeAudit(items)
                        if (audit != null) {
                            activeAudit = audit
                            summarySelectionMode = null
                        } else {
                            viewModel.showToast("Registra más códigos escaneados para identificarte")
                        }
                    },
                    onDeleteExcel = {
                        confirmDialog = Triple(
                            "Borrar Planillas",
                            "¿Eliminar todas las planillas guardadas en memoria?"
                        ) {
                            viewModel.deleteAllExcels(context)
                        }
                    },
                    onOpenForms = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_FORMS_URL)))
                        }
                    },
                    onCopyItem = { item ->
                        val text = if (item.manual && data.settings.sufijoDistrito.isNotBlank()) {
                            "${item.codigo} - ${data.settings.sufijoDistrito}"
                        } else item.codigo
                        SoundAndBackupHelper.copyToClipboard(context, "Código", text)
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                        viewModel.showToast("Copiado: $text")
                    },
                    onCopyColumn = { list ->
                        val text = list.joinToString("\n") { item ->
                            if (item.manual && data.settings.sufijoDistrito.isNotBlank()) {
                                "${item.codigo} - ${data.settings.sufijoDistrito}"
                            } else item.codigo
                        }
                        SoundAndBackupHelper.copyToClipboard(context, "Columna", text)
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                        viewModel.showToast("¡${list.size} códigos copiados!")
                    }
                )
            }

            // Audit Dashboard Fullscreen
            activeAudit?.let { audit ->
                AuditDashboardDialog(
                    audit = audit,
                    onClose = { activeAudit = null },
                    onCloseWeek = { isPerfect ->
                        val msg = if (!isPerfect) {
                            "El cuadre NO es perfecto.\n\n¿Estás seguro de cerrar la semana y borrar todos los datos para iniciar una nueva?"
                        } else {
                            "Cuadre perfecto.\n\n¿Deseas cerrar la semana y limpiar los datos para empezar la siguiente?"
                        }
                        confirmDialog = Triple("Cerrar Semana", msg) {
                            activeAudit = null
                            viewModel.closeWeek(context, audit.totalApp)
                        }
                    },
                    onAddExcel = {
                        excelPickerLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel",
                                "*/*"
                            )
                        )
                    },
                    onCopyCode = { code, withDistrict ->
                        val text = if (withDistrict && data.settings.sufijoDistrito.isNotBlank()) {
                            "$code - ${data.settings.sufijoDistrito}"
                        } else code
                        SoundAndBackupHelper.copyToClipboard(context, "Código", text)
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                        viewModel.showToast("Copiado: $text")
                    },
                    onCopyAllMissing = { list ->
                        val text = list.joinToString("\n") { item ->
                            if (data.settings.sufijoDistrito.isNotBlank()) {
                                "${item.codigo} - ${data.settings.sufijoDistrito}"
                            } else item.codigo
                        }
                        SoundAndBackupHelper.copyToClipboard(context, "Faltantes", text)
                        SoundAndBackupHelper.playFeedback(context, FeedbackSound.SUCCESS)
                        viewModel.showToast("¡${list.size} códigos copiados!")
                    }
                )
            }

            // Backup & Past Weeks Dialog
            if (showBackupModal) {
                BackupAndPastWeeksDialog(
                    pastWeeks = data.pastWeeks,
                    onExportJson = {
                        exportBackupLauncher.launch("GoBackup_Semana_${GoScannerViewModel.currentMondayIso()}.json")
                    },
                    onImportJson = {
                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onDismiss = { showBackupModal = false }
                )
            }

            // Sunday Archive Dialog
            if (showSundayArchiveModal) {
                SundayArchiveDialog(
                    items = data.sundayArchive,
                    onClear = {
                        confirmDialog = Triple(
                            "Vaciar Archivo",
                            "¿Seguro que deseas vaciar el archivo de domingos?"
                        ) {
                            viewModel.clearSundayArchive(context)
                            showSundayArchiveModal = false
                        }
                    },
                    onDismiss = { showSundayArchiveModal = false }
                )
            }

            if (showPrecioDialog) {
                NumberInputDialog(
                    title = "Precio Base",
                    message = "Establece tu Precio Base por Pedido (S/.):",
                    initialValue = data.settings.precioPorPedido.toString(),
                    onDismiss = { showPrecioDialog = false },
                    onSave = {
                        viewModel.updatePrecioPorPedido(context, it)
                        showPrecioDialog = false
                    }
                )
            }

            if (showMetaDialog) {
                NumberInputDialog(
                    title = "Meta Semanal",
                    message = "Establece tu Meta Semanal (S/.):",
                    initialValue = data.settings.metaSemanal.toInt().toString(),
                    onDismiss = { showMetaDialog = false },
                    onSave = {
                        viewModel.updateMetaSemanal(context, it)
                        showMetaDialog = false
                    }
                )
            }

            if (showSuffixDialog) {
                SuffixDistrictDialog(
                    currentSuffix = data.settings.sufijoDistrito,
                    onDismiss = { showSuffixDialog = false },
                    onSave = {
                        viewModel.updateSufijoDistrito(context, it)
                        showSuffixDialog = false
                    }
                )
            }

            excelProgress?.let { progress ->
                ExcelProcessingDialog(progress = progress)
            }

            weekClosurePopup?.let { (metGoal, amount) ->
                WeekClosureResultDialog(
                    metGoal = metGoal,
                    totalAmount = amount,
                    onDismiss = viewModel::dismissWeekClosurePopup
                )
            }

            confirmDialog?.let { (title, msg, action) ->
                AlertDialog(
                    onDismissRequest = { confirmDialog = null },
                    title = { Text(title, fontWeight = FontWeight.Bold) },
                    text = { Text(msg) },
                    confirmButton = {
                        Button(onClick = {
                            confirmDialog = null
                            action()
                        }) { Text("Confirmar") }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDialog = null }) { Text("Cancelar") }
                    }
                )
            }

            alertDialog?.let { (title, msg) ->
                AlertDialog(
                    onDismissRequest = viewModel::clearAlert,
                    title = { Text(title, fontWeight = FontWeight.Bold) },
                    text = { Text(msg) },
                    confirmButton = {
                        Button(onClick = viewModel::clearAlert) { Text("Entendido") }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeDashboardScaffold(
    data: MainDashboardState,
    highlightedId: String?,
    ocrProgress: Float?,
    toastMessage: String?,
    onOpenSearch: () -> Unit,
    onDismissNotch: () -> Unit,
    onOpenSummary: () -> Unit,
    onSwipeDate: (Boolean) -> Unit,
    onDeleteDuplicates: () -> Unit,
    onLongPressRoute: (RouteEntry) -> Unit,
    onDeleteRoute: (RouteEntry) -> Unit,
    onJumpToRoute: (String, String) -> Unit,
    onCopyCode: (String) -> Unit,
    onOpenDrawer: () -> Unit,
    onClickScan: () -> Unit,
    onClickManual: () -> Unit
) {
    val goColors = LocalGoColors.current
    var avgExpanded by remember { mutableStateOf(false) }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }
    val listState = rememberLazyListState()

    LaunchedEffect(highlightedId, data.currentDayRoutes) {
        if (highlightedId != null) {
            val idx = data.currentDayRoutes.indexOfFirst { it.id == highlightedId }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Go!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text("📱", fontSize = 18.sp)
                        Text(
                            text = "v8.3 Plus",
                            fontSize = 12.sp,
                            color = goColors.textSec,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Buscar código",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            color = goColors.border,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = SoundAndBackupHelper.formatFechaShort(data.selectedDate).ifBlank { "HOY" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 3-Column KPI Dashboard
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = data.pedidosCount.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text("PEDIDOS", style = MaterialTheme.typography.labelSmall, color = goColors.textSec)
                    }
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(goColors.border))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = data.casosCount.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = CyanAccent
                        )
                        Text("CASOS", style = MaterialTheme.typography.labelSmall, color = goColors.textSec)
                    }
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(goColors.border))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenSummary)
                            .padding(vertical = 4.dp)
                            .testTag("total_summary_button"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "S/.${kotlin.math.round(data.totalMontoDay).toInt()}",
                            style = MaterialTheme.typography.headlineMedium.merge(
                                TextStyle(
                                    brush = Brush.linearGradient(listOf(CyanAccent, EmeraldSuccess)),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        )
                        Text("TOTAL EST. ↗", style = MaterialTheme.typography.labelSmall, color = goColors.textSec)
                    }
                }
            }
            HorizontalDivider(color = goColors.border)

            // Expandable Average Daily Banner
            val avgGood = data.promedioDiario >= data.targetPromedioDiario && data.promedioDiario > 0.0
            val avgBad = data.promedioDiario > 0.0 && data.promedioDiario < data.targetPromedioDiario
            val bannerBrush = when {
                avgGood -> if (goColors.isDark) {
                    Brush.linearGradient(listOf(Color(0xFF064E3B), Color(0xFF059669)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF10B981)))
                }
                avgBad -> if (goColors.isDark) {
                    Brush.linearGradient(listOf(Color(0xFF881337), Color(0xFFBE123C)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFFBE123C), Color(0xFFE11D48)))
                }
                else -> if (goColors.isDark) {
                    Brush.linearGradient(listOf(Color(0xFF1E293B), CyanAccent))
                } else {
                    Brush.linearGradient(listOf(SlatePrimary, CyanAccent))
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .border(1.dp, goColors.border, RoundedCornerShape(20.dp))
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bannerBrush)
                            .clickable { avgExpanded = !avgExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("average_banner"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.TrendingUp, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Promedio Diario", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                Text(
                                    text = "Meta: S/. ${String.format(Locale.US, "%.2f", data.targetPromedioDiario)}/día",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Text(
                            text = "S/. ${String.format(Locale.US, "%.2f", data.promedioDiario)}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    AnimatedVisibility(
                        visible = avgExpanded,
                        enter = expandVertically(spring(stiffness = Spring.StiffnessLow)) + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Text("Rendimiento Semanal", style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                            Spacer(Modifier.height(6.dp))
                            WeeklyLineChart(points = data.chartDays)
                            Spacer(Modifier.height(12.dp))
                            Text("Distribución por Día", style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                            Spacer(Modifier.height(6.dp))
                            EarningsDonutChart(points = data.chartDays)

                            if (data.urgentNotes.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                Text("⚠️ Notas Urgentes", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = goColors.danger)
                                Spacer(Modifier.height(6.dp))
                                Column(
                                    modifier = Modifier.heightIn(max = 180.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    data.urgentNotes.take(6).forEach { noteItem ->
                                        Surface(
                                            color = goColors.warnBg,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, goColors.warnBorder, RoundedCornerShape(12.dp))
                                                .clickable {
                                                    avgExpanded = false
                                                    onJumpToRoute(noteItem.fecha, noteItem.routeId)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${noteItem.numero} (${noteItem.fechaFormatted})",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp
                                                    )
                                                    Text(
                                                        text = noteItem.nota,
                                                        fontSize = 12.sp,
                                                        color = goColors.textSec,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(onClick = { onCopyCode(noteItem.numero) }) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copiar código", modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Main Route List Area (with horizontal swipe between days)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(data.sortedDatesDesc, data.selectedDate) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccumulated = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                            onDragEnd = {
                                if (dragAccumulated > 140f) onSwipeDate(false)
                                else if (dragAccumulated < -140f) onSwipeDate(true)
                                dragAccumulated = 0f
                            }
                        )
                    }
            ) {
                if (data.currentDayRoutes.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 110.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("📷", fontSize = 44.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Sin registros para este día\nToca el botón central para escanear guías",
                            color = goColors.textSec,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (data.hasDuplicatesDay) {
                            item {
                                Surface(
                                    color = goColors.dangerBg,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, goColors.dangerBorder, RoundedCornerShape(16.dp))
                                        .clickable(onClick = onDeleteDuplicates)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("⚠️ Se encontraron duplicados", color = goColors.danger, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("LIMPIAR", color = goColors.danger, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        itemsIndexed(data.currentDayRoutes, key = { _, item -> item.id }) { idx, route ->
                            val isHighlighted = highlightedId == route.id
                            val bgColor by animateColorAsState(
                                targetValue = when {
                                    isHighlighted -> goColors.infoBg
                                    route.repetido -> goColors.dangerBg
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                label = "cardBg"
                            )
                            val borderColor = when {
                                isHighlighted -> CyanAccent
                                route.repetido -> goColors.danger
                                else -> goColors.border
                            }

                            val isCaso = EntryType.fromRaw(route.tipo) == EntryType.CASO
                            val price = route.precioEspecial ?: data.settings.precioPorPedido

                            Surface(
                                color = bgColor,
                                shape = RoundedCornerShape(20.dp),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = { onLongPressRoute(route) }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "#${idx + 1}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = goColors.textSec.copy(alpha = 0.6f)
                                            )
                                            Text(
                                                text = route.numero,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(start = 24.dp)
                                        ) {
                                            Surface(
                                                color = if (isCaso) goColors.infoBg else MaterialTheme.colorScheme.background,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.border(
                                                    1.dp,
                                                    if (isCaso) goColors.infoBorder else goColors.border,
                                                    RoundedCornerShape(6.dp)
                                                )
                                            ) {
                                                Text(
                                                    text = route.tipo,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isCaso) goColors.info else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                            if (route.manual) {
                                                Text("✏️", fontSize = 12.sp)
                                            }
                                            if (!route.notaMasiva.isNullOrBlank()) {
                                                Surface(
                                                    color = goColors.warnBg,
                                                    shape = RoundedCornerShape(4.dp),
                                                    modifier = Modifier.border(1.dp, goColors.warnBorder, RoundedCornerShape(4.dp))
                                                ) {
                                                    Text(
                                                        text = route.notaMasiva,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = goColors.warnText,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (!route.nota.isNullOrBlank()) {
                                            Text(
                                                text = "📝 ${route.nota}",
                                                fontSize = 11.sp,
                                                color = goColors.textSec,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = 24.dp, top = 4.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "S/.${String.format(Locale.US, "%.2f", price)}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = goColors.success
                                        )
                                        Surface(
                                            color = goColors.dangerBg,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clickable { onDeleteRoute(route) }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Eliminar registro",
                                                    tint = goColors.danger,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Notch (48h previous week total)
        AnimatedVisibility(
            visible = data.showLastWeekNotch,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        ) {
            Surface(
                color = Color(0xFF111111),
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .border(1.dp, Color(0xFF333333), RoundedCornerShape(20.dp))
                    .clickable(onClick = onDismissNotch)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Semana anterior", fontSize = 11.sp, color = Color(0xFFA1A1AA))
                    Text(
                        text = "S/. ${String.format(Locale.US, "%.2f", data.settings.lastWeekTotal ?: 0.0)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF34D399)
                    )
                }
            }
        }

        // Autosave / Feedback Toast Pill
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            Surface(
                color = goColors.success,
                shape = RoundedCornerShape(30.dp),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = "✅ ${toastMessage.orEmpty()}",
                    color = MaterialTheme.colorScheme.onTertiary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Floating Bottom Dock with Navigation Bar Safe Insets
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(26.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .border(1.dp, goColors.border, RoundedCornerShape(26.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenDrawer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("history_dock_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = "Abrir historial",
                            tint = goColors.textSec,
                            modifier = Modifier.size(24.dp)
                        )
                        Text("Historial", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = goColors.textSec)
                    }

                    Spacer(modifier = Modifier.width(64.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onClickManual)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("manual_dock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Ingreso manual",
                            tint = goColors.textSec,
                            modifier = Modifier.size(24.dp)
                        )
                        Text("Manual", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = goColors.textSec)
                    }
                }
            }

            // Raised Center Scan FAB
            Surface(
                color = if (goColors.isDark) Color(0xFF1E293B) else SlatePrimary,
                shape = CircleShape,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-22).dp)
                    .size(64.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .clickable(enabled = ocrProgress == null, onClick = onClickScan)
                    .testTag("scan_fab_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (ocrProgress != null) {
                        CircularProgressIndicator(
                            progress = { ocrProgress },
                            color = EmeraldBright,
                            modifier = Modifier.size(56.dp),
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = "${(ocrProgress * 100).toInt()}%",
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "Escanear guías",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalSearchDialog(
    groupedRoutes: Map<String, List<RouteEntry>>,
    onDismiss: () -> Unit,
    onSelectResult: (String, String) -> Unit
) {
    val goColors = LocalGoColors.current
    var query by remember { mutableStateOf("") }
    val matches = remember(query, groupedRoutes) {
        val term = query.trim().lowercase()
        if (term.length < 2) emptyList()
        else {
            groupedRoutes.flatMap { (fecha, entries) ->
                entries.filter { it.numero.lowercase().contains(term) }.map { fecha to it }
            }
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        TextButton(onClick = onDismiss) { Text("Cerrar") }
                    },
                    placeholder = { Text("Buscar código...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (query.trim().length >= 2) {
                    if (matches.isEmpty()) {
                        Text(
                            text = "No se encontraron resultados",
                            color = goColors.textSec,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                            itemsIndexed(matches) { _, (fecha, item) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectResult(fecha, item.id) }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = item.numero,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = "${SoundAndBackupHelper.formatFechaShort(fecha)} - ${item.tipo}",
                                            fontSize = 12.sp,
                                            color = goColors.textSec
                                        )
                                    }
                                    Text("↗", color = goColors.info, fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider(color = goColors.border)
                            }
                        }
                    }
                }
            }
        }
    }
}
