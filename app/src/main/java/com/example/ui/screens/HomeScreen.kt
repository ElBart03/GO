package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
import com.example.ui.theme.IosEase
import com.example.ui.theme.IosSpringEase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGoColors
import com.example.ui.theme.SlatePrimary
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.iosSpring
import com.example.ui.theme.iosTween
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

            // Floating Top Search Bar (HTML .floating-search-bar parity)
            BackHandler(enabled = showSearchOverlay) {
                showSearchOverlay = false
            }
            FloatingSearchOverlay(
                visible = showSearchOverlay,
                groupedRoutes = data.groupedRoutes,
                onDismiss = { showSearchOverlay = false },
                onSelectResult = { fecha, routeId ->
                    showSearchOverlay = false
                    viewModel.jumpToRoute(fecha, routeId)
                }
            )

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
    var verticalAvgDrag by remember { mutableFloatStateOf(0f) }
    var lastSwipeForward by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    val animatedOcrProgress by animateFloatAsState(
        targetValue = ocrProgress ?: 0f,
        animationSpec = iosTween(260),
        label = "topProgressLine"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pulseAnimations")
    val fabPulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = IosEase),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fabPulse"
    )
    val notaMasivaBlinkColor by infiniteTransition.animateColor(
        initialValue = if (goColors.isDark) Color(0xFFFDE68A) else Color(0xFFEA580C),
        targetValue = if (goColors.isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = IosEase),
            repeatMode = RepeatMode.Reverse
        ),
        label = "notaMasivaBlink"
    )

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
            // Top Bar (.top-bar)
            Surface(
                color = goColors.topBarBg,
                shadowElevation = 1.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "Go!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("📱", fontSize = 18.sp)
                            Text(
                                text = "v8.3 Plus",
                                fontSize = 12.sp,
                                color = goColors.textSec,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(start = 3.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier
                                    .iosPressScale(0.88f)
                                    .testTag("search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Buscar código",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                color = goColors.border,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = SoundAndBackupHelper.formatFechaShort(data.selectedDate).ifBlank { "HOY" },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = goColors.border)
                }
            }

            // 3-Column KPI Dashboard (.dashboard)
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = data.pedidosCount.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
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
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text("CASOS", style = MaterialTheme.typography.labelSmall, color = goColors.textSec)
                    }
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(goColors.border))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .iosPressScale(0.94f)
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
                                    brush = Brush.linearGradient(listOf(MaterialTheme.colorScheme.secondary, goColors.success))
                                )
                            )
                        )
                        Text("TOTAL EST.", style = MaterialTheme.typography.labelSmall, color = goColors.textSec)
                    }
                }
            }
            HorizontalDivider(color = goColors.border)

            // Expandable Average Daily Banner (.average-container)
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
                shadowElevation = if (goColors.isDark) 6.dp else 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .border(1.dp, goColors.border, RoundedCornerShape(20.dp))
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressScale(0.98f)
                            .background(bannerBrush)
                            .clickable { avgExpanded = !avgExpanded }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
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
                                Text(
                                    text = "Promedio Diario",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    letterSpacing = 0.5.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = "Meta: S/. ${String.format(Locale.US, "%.2f", data.targetPromedioDiario)}/día",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Text(
                            text = "S/. ${String.format(Locale.US, "%.2f", data.promedioDiario)}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp,
                            color = Color.White
                        )
                    }

                    AnimatedVisibility(
                        visible = avgExpanded,
                        enter = expandVertically(tween(420, easing = IosEase)) + fadeIn(iosTween(300)),
                        exit = shrinkVertically(tween(340, easing = IosEase)) + fadeOut(iosTween(220))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures(
                                        onDragStart = { verticalAvgDrag = 0f },
                                        onVerticalDrag = { _, dragAmount -> verticalAvgDrag += dragAmount },
                                        onDragEnd = {
                                            if (verticalAvgDrag < -75f) avgExpanded = false
                                            verticalAvgDrag = 0f
                                        }
                                    )
                                }
                                .padding(15.dp)
                        ) {
                            // Drag pill handle matching HTML
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(bottom = 12.dp)
                                    .width(40.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(goColors.border)
                            )
                            Text("Rendimiento Semanal", style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                            Spacer(Modifier.height(8.dp))
                            WeeklyLineChart(points = data.chartDays)
                            Spacer(Modifier.height(12.dp))
                            Text("Distribución por Día", style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
                            Spacer(Modifier.height(8.dp))
                            EarningsDonutChart(points = data.chartDays)

                            if (data.urgentNotes.isNotEmpty()) {
                                Spacer(Modifier.height(14.dp))
                                Text("⚠️ Notas Urgentes", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = goColors.danger)
                                Spacer(Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    data.urgentNotes.forEach { noteItem ->
                                        Surface(
                                            color = goColors.warnBg,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .iosPressScale(0.98f)
                                                .clickable {
                                                    avgExpanded = false
                                                    onJumpToRoute(noteItem.fecha, noteItem.routeId)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(IntrinsicSize.Min),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // 4dp Amber left accent border (.note-urgent-item)
                                                Box(
                                                    modifier = Modifier
                                                        .width(4.dp)
                                                        .fillMaxHeight()
                                                        .background(Color(0xFFF59E0B))
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Text(
                                                                text = noteItem.numero,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 12.sp,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Text(
                                                                text = "(${noteItem.fechaFormatted})",
                                                                fontSize = 10.sp,
                                                                color = goColors.textSec
                                                            )
                                                        }
                                                        Spacer(Modifier.height(3.dp))
                                                        Text(
                                                            text = noteItem.nota,
                                                            fontSize = 13.sp,
                                                            lineHeight = 18.sp,
                                                            color = goColors.textSec
                                                        )
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surface,
                                                        shape = RoundedCornerShape(8.dp),
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .border(1.dp, goColors.border, RoundedCornerShape(8.dp))
                                                            .iosPressScale(0.90f)
                                                            .clickable { onCopyCode(noteItem.numero) }
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                Icons.Rounded.ContentCopy,
                                                                contentDescription = "Copiar código",
                                                                tint = MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.size(16.dp)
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
                }
            }

            // Main Route List Area (iPhone carousel horizontal swipe + AnimatedContent)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(data.sortedDatesDesc, data.selectedDate) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccumulated = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                            onDragEnd = {
                                if (dragAccumulated > 140f) {
                                    lastSwipeForward = false
                                    onSwipeDate(false)
                                } else if (dragAccumulated < -140f) {
                                    lastSwipeForward = true
                                    onSwipeDate(true)
                                }
                                dragAccumulated = 0f
                            }
                        )
                    }
            ) {
                AnimatedContent(
                    targetState = data.selectedDate,
                    transitionSpec = {
                        val direction = if (lastSwipeForward) 1 else -1
                        (slideInHorizontally(tween(300, easing = IosEase)) { fullWidth -> direction * fullWidth / 2 } + fadeIn(iosTween(240)))
                            .togetherWith(slideOutHorizontally(tween(260, easing = IosEase)) { fullWidth -> -direction * fullWidth / 2 } + fadeOut(iosTween(200)))
                    },
                    label = "dayCarousel"
                ) { _ ->
                    if (data.currentDayRoutes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 120.dp)
                                .alpha(0.7f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("📷", fontSize = 42.sp)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Sin registros para hoy",
                                color = goColors.textSec,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = "Toca el botón central para escanear guías",
                                color = goColors.textSec,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 140.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (data.hasDuplicatesDay) {
                                item(key = "duplicate_banner") {
                                    Surface(
                                        color = goColors.dangerBg,
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(fadeInSpec = iosTween(260), placementSpec = iosSpring())
                                            .iosPressScale(0.97f)
                                            .border(1.dp, goColors.dangerBorder, RoundedCornerShape(20.dp))
                                            .clickable(onClick = onDeleteDuplicates)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("⚠️ Se encontraron duplicados", color = goColors.danger, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            Text(
                                                text = "LIMPIAR",
                                                color = goColors.danger,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 12.sp,
                                                textDecoration = TextDecoration.Underline
                                            )
                                        }
                                    }
                                }
                            }

                            itemsIndexed(data.currentDayRoutes, key = { _, item -> item.id }) { idx, route ->
                                val isHighlighted = highlightedId == route.id
                                val cardShape = RoundedCornerShape(20.dp)
                                val bgColor by animateColorAsState(
                                    targetValue = when {
                                        isHighlighted -> goColors.infoBg
                                        route.repetido -> goColors.dangerBg
                                        else -> MaterialTheme.colorScheme.surface
                                    },
                                    animationSpec = iosTween(260),
                                    label = "cardBg"
                                )
                                val cardScale by animateFloatAsState(
                                    targetValue = if (isHighlighted) 1.02f else 1f,
                                    animationSpec = iosSpring(),
                                    label = "highlightScale"
                                )
                                val borderColor = when {
                                    isHighlighted -> CyanAccent
                                    route.repetido -> goColors.danger
                                    else -> goColors.cardSubtleBorder
                                }

                                val isCaso = EntryType.fromRaw(route.tipo) == EntryType.CASO
                                val price = route.precioEspecial ?: data.settings.precioPorPedido

                                Surface(
                                    color = Color.Transparent,
                                    shape = cardShape,
                                    shadowElevation = if (goColors.isDark) 0.dp else 1.5.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            fadeInSpec = iosTween(280),
                                            placementSpec = iosSpring(),
                                            fadeOutSpec = iosTween(200)
                                        )
                                        .graphicsLayer {
                                            scaleX = cardScale
                                            scaleY = cardScale
                                        }
                                        .iosPressScale(0.96f)
                                        .clip(cardShape)
                                        .background(
                                            brush = if (!route.repetido && !isHighlighted) {
                                                Brush.linearGradient(
                                                    listOf(MaterialTheme.colorScheme.surface, goColors.cardGradientEnd)
                                                )
                                            } else {
                                                Brush.linearGradient(listOf(bgColor, bgColor))
                                            }
                                        )
                                        .border(1.dp, borderColor, cardShape)
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = { onLongPressRoute(route) }
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "#${idx + 1}",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = goColors.textSec.copy(alpha = 0.5f)
                                                )
                                                Text(
                                                    text = route.numero,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 17.sp,
                                                    letterSpacing = 0.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(start = 26.dp)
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
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 0.5.sp,
                                                        color = if (isCaso) goColors.info else MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                                                            color = notaMasivaBlinkColor,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (!route.nota.isNullOrBlank()) {
                                                Text(
                                                    text = "📝 ${route.nota}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = goColors.textSec.copy(alpha = 0.7f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(start = 26.dp, top = 4.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = "S/.${String.format(Locale.US, "%.2f", price)}",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp,
                                                color = goColors.success
                                            )
                                            Surface(
                                                color = goColors.dangerBg,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .iosPressScale(0.90f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onDeleteRoute(route) }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Eliminar registro",
                                                        tint = goColors.danger,
                                                        modifier = Modifier.size(17.dp)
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
        }

        // Top Progress Line (#progress-line in HTML)
        AnimatedVisibility(
            visible = ocrProgress != null,
            enter = fadeIn(iosTween(150)),
            exit = fadeOut(iosTween(300)),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedOcrProgress.coerceIn(0.03f, 1f))
                        .background(MaterialTheme.colorScheme.secondary)
                )
            }
        }

        // Dynamic Notch (48h previous week total)
        AnimatedVisibility(
            visible = data.showLastWeekNotch,
            enter = slideInVertically(tween(420, easing = IosSpringEase)) { -it } + fadeIn(iosTween(250)),
            exit = slideOutVertically(iosTween(260)) { -it } + fadeOut(iosTween(200)),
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
                    .iosPressScale(0.95f)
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

        // Autosave / Feedback Toast Pill (#autosave-pill)
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = slideInVertically(tween(380, easing = IosSpringEase)) { -it } + fadeIn(iosTween(200)),
            exit = slideOutVertically(iosTween(240)) { -it } + fadeOut(iosTween(180)),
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
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
            }
        }

        // Floating Bottom Dock (.bottom-dock) with Navigation Bar Safe Insets
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Surface(
                color = goColors.dockBg,
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .border(1.dp, goColors.dockBorder, RoundedCornerShape(24.dp))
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
                            .iosPressScale(0.90f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenDrawer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("history_dock_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                            contentDescription = "Abrir historial",
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier.size(24.dp)
                        )
                        Text("Historial", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8E8E93))
                    }

                    Spacer(modifier = Modifier.width(64.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .iosPressScale(0.90f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onClickManual)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("manual_dock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Ingreso manual",
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier.size(24.dp)
                        )
                        Text("Manual", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8E8E93))
                    }
                }
            }

            // Raised Center Scan FAB (.scan-fab)
            Surface(
                color = if (goColors.isDark) Color(0xFF1E293B) else SlatePrimary,
                shape = CircleShape,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-24).dp)
                    .size(62.dp)
                    .graphicsLayer {
                        val s = if (ocrProgress != null) fabPulseScale else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .iosPressScale(0.90f, enabled = ocrProgress == null)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .clickable(enabled = ocrProgress == null, onClick = onClickScan)
                    .testTag("scan_fab_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (ocrProgress != null) {
                        CircularProgressIndicator(
                            progress = { animatedOcrProgress },
                            color = EmeraldBright,
                            modifier = Modifier.size(54.dp),
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = "${(animatedOcrProgress * 100).toInt()}%",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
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
private fun FloatingSearchOverlay(
    visible: Boolean,
    groupedRoutes: Map<String, List<RouteEntry>>,
    onDismiss: () -> Unit,
    onSelectResult: (String, String) -> Unit
) {
    val goColors = LocalGoColors.current
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val backdropInteraction = remember { MutableInteractionSource() }

    LaunchedEffect(visible) {
        if (visible) {
            focusRequester.requestFocus()
        } else {
            query = ""
        }
    }

    val matches = remember(query, groupedRoutes) {
        val term = query.trim().lowercase()
        if (term.length < 2) emptyList()
        else {
            groupedRoutes.flatMap { (fecha, entries) ->
                entries.filter { it.numero.lowercase().contains(term) }.map { fecha to it }
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(iosTween(250)),
        exit = fadeOut(iosTween(220))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = backdropInteraction,
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(360, easing = IosEase)) { -it } + fadeIn(iosTween(250)),
        exit = slideOutVertically(tween(260, easing = IosEase)) { -it } + fadeOut(iosTween(200))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .border(1.dp, goColors.border, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(15.dp)) {
                    Surface(
                        color = goColors.surfaceSec,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, goColors.border, RoundedCornerShape(12.dp))
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = goColors.textSec) },
                            trailingIcon = {
                                TextButton(onClick = onDismiss) {
                                    Text("Cancelar", fontWeight = FontWeight.SemiBold, color = goColors.textSec)
                                }
                            },
                            placeholder = { Text("Buscar código...") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }

                    if (query.trim().length >= 2) {
                        Spacer(Modifier.height(10.dp))
                        if (matches.isEmpty()) {
                            Text(
                                text = "No se encontraron resultados",
                                color = goColors.textSec,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                textAlign = TextAlign.Center
                            )
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                                itemsIndexed(matches) { _, (fecha, item) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .iosPressScale(0.98f)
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
                                                fontSize = 15.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${SoundAndBackupHelper.formatFechaShort(fecha)} - ${item.tipo}",
                                                fontSize = 11.sp,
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
}
