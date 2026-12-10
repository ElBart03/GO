package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AuditResult
import com.example.data.model.EntryType
import com.example.data.model.SummaryItem
import com.example.data.model.UserSettings
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IosEase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGoColors
import com.example.ui.theme.iosPressScale
import com.example.ui.theme.iosTween
import com.example.ui.viewmodel.SummaryCategory
import java.util.Locale
import kotlin.math.abs

@Composable
fun WeeklySummaryDialog(
    summaryItems: List<SummaryItem>,
    settings: UserSettings,
    hasExcelLoaded: Boolean,
    onClose: () -> Unit,
    onEditPrecio: () -> Unit,
    onEditMeta: () -> Unit,
    onEditSuffix: () -> Unit,
    onLoadExcel: () -> Unit,
    onOpenAudit: () -> Unit,
    onDeleteExcel: () -> Unit,
    onOpenForms: () -> Unit,
    onCopyItem: (SummaryItem) -> Unit,
    onCopyColumn: (List<SummaryItem>) -> Unit
) {
    val goColors = LocalGoColors.current
    val pMan = remember(summaryItems) { summaryItems.filter { it.tipo == EntryType.PEDIDO && it.manual } }
    val cMan = remember(summaryItems) { summaryItems.filter { it.tipo == EntryType.CASO && it.manual } }
    val pScan = remember(summaryItems) { summaryItems.filter { it.tipo == EntryType.PEDIDO && !it.manual } }
    val cScan = remember(summaryItems) { summaryItems.filter { it.tipo == EntryType.CASO && !it.manual } }

    var selectedCategory by remember(summaryItems) {
        mutableStateOf(
            when {
                pMan.isNotEmpty() -> SummaryCategory.MANUAL_PEDIDOS
                cMan.isNotEmpty() -> SummaryCategory.MANUAL_CASOS
                else -> SummaryCategory.SCAN_PEDIDOS
            }
        )
    }

    val activeList = when (selectedCategory) {
        SummaryCategory.MANUAL_PEDIDOS -> pMan
        SummaryCategory.MANUAL_CASOS -> cMan
        SummaryCategory.SCAN_PEDIDOS -> pScan
        SummaryCategory.SCAN_CASOS -> cScan
    }
    val totalMonto = summaryItems.sumOf { it.precio }
    val enterAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enterAnim.animateTo(1f, animationSpec = tween(320, easing = IosEase)) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .graphicsLayer {
                    alpha = enterAnim.value
                    translationY = (1f - enterAnim.value) * 32.dp.toPx()
                },
            color = goColors.surfaceSec
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Resumen Semanal", style = MaterialTheme.typography.titleLarge)
                            TextButton(onClick = onClose) {
                                Text("Cerrar", color = goColors.info, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "TOTAL GENERADO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = goColors.textSec,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "S/. ${String.format(Locale.US, "%.2f", totalMonto)}",
                            style = MaterialTheme.typography.displaySmall.merge(
                                TextStyle(
                                    brush = Brush.linearGradient(listOf(CyanAccent, EmeraldSuccess))
                                )
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SettingQuickCard(
                                label = "Precio Base",
                                value = "S/. ${String.format(Locale.US, "%.2f", settings.precioPorPedido)}",
                                onEdit = onEditPrecio,
                                modifier = Modifier.weight(1f)
                            )
                            SettingQuickCard(
                                label = "Meta Semanal",
                                value = "S/. ${settings.metaSemanal.toInt()}",
                                onEdit = onEditMeta,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text(
                            text = "OPCIONES RÁPIDAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = goColors.textSec
                        )
                        Spacer(Modifier.height(8.dp))
                        if (hasExcelLoaded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    QuickActionTile(
                                        icon = Icons.Rounded.Assessment,
                                        label = "Auditoría",
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        onClick = onOpenAudit,
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickActionTile(
                                        icon = Icons.Rounded.Add,
                                        label = "Añadir Excel",
                                        containerColor = goColors.successBg,
                                        contentColor = goColors.success,
                                        onClick = onLoadExcel,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    QuickActionTile(
                                        icon = Icons.Rounded.Delete,
                                        label = "Borrar Excel",
                                        containerColor = goColors.dangerBg,
                                        contentColor = goColors.danger,
                                        onClick = onDeleteExcel,
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickActionTile(
                                        icon = Icons.Rounded.Description,
                                        label = "Forms Manual",
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = goColors.info,
                                        onClick = onOpenForms,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                QuickActionTile(
                                    icon = Icons.Rounded.TableChart,
                                    label = "Cargar Excel",
                                    containerColor = goColors.success,
                                    contentColor = MaterialTheme.colorScheme.onTertiary,
                                    onClick = onLoadExcel,
                                    modifier = Modifier.weight(1f)
                                )
                                QuickActionTile(
                                    icon = Icons.Rounded.Description,
                                    label = "Forms Manual",
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = goColors.info,
                                    onClick = onOpenForms,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "RESUMEN Y LISTAS",
                                style = MaterialTheme.typography.labelSmall,
                                color = goColors.textSec
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .border(1.dp, goColors.border, RoundedCornerShape(10.dp))
                                    .clickable(onClick = onEditSuffix)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text("DISTRITO:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = goColors.textSec)
                                    Text(
                                        text = settings.sufijoDistrito.ifBlank { "Sin distrito" },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = goColors.info
                                    )
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar distrito", modifier = Modifier.size(12.dp), tint = goColors.textSec)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, goColors.border, RoundedCornerShape(20.dp))
                        ) {
                            Column {
                                CategorySummaryRow(
                                    emoji = "✏️",
                                    title = "Pedidos Manual",
                                    count = pMan.size,
                                    total = pMan.sumOf { it.precio },
                                    titleColor = goColors.warnText,
                                    selected = selectedCategory == SummaryCategory.MANUAL_PEDIDOS,
                                    onClick = { selectedCategory = SummaryCategory.MANUAL_PEDIDOS }
                                )
                                HorizontalDivider(color = goColors.border)
                                CategorySummaryRow(
                                    emoji = "⚠️",
                                    title = "Casos Manual",
                                    count = cMan.size,
                                    total = cMan.sumOf { it.precio },
                                    titleColor = goColors.warnText,
                                    selected = selectedCategory == SummaryCategory.MANUAL_CASOS,
                                    onClick = { selectedCategory = SummaryCategory.MANUAL_CASOS }
                                )
                                HorizontalDivider(color = goColors.border)
                                CategorySummaryRow(
                                    emoji = "📦",
                                    title = "Pedidos Scan",
                                    count = pScan.size,
                                    total = pScan.sumOf { it.precio },
                                    titleColor = MaterialTheme.colorScheme.onSurface,
                                    selected = selectedCategory == SummaryCategory.SCAN_PEDIDOS,
                                    onClick = { selectedCategory = SummaryCategory.SCAN_PEDIDOS }
                                )
                                HorizontalDivider(color = goColors.border)
                                CategorySummaryRow(
                                    emoji = "📂",
                                    title = "Casos Scan",
                                    count = cScan.size,
                                    total = cScan.sumOf { it.precio },
                                    titleColor = MaterialTheme.colorScheme.onSurface,
                                    selected = selectedCategory == SummaryCategory.SCAN_CASOS,
                                    onClick = { selectedCategory = SummaryCategory.SCAN_CASOS }
                                )
                                HorizontalDivider(color = goColors.border)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(goColors.successBg)
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "TOTAL GENERAL",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            color = goColors.success
                                        )
                                        Text(
                                            text = "${pScan.size + pMan.size} Pedidos | ${cScan.size + cMan.size} Casos",
                                            fontSize = 11.sp,
                                            color = goColors.success
                                        )
                                    }
                                    Text(
                                        text = "${summaryItems.size} ítems",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = goColors.success
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, goColors.border, RoundedCornerShape(20.dp))
                        ) {
                            AnimatedContent(
                                targetState = selectedCategory,
                                transitionSpec = {
                                    (slideInVertically(tween(340, easing = IosEase)) { -it / 5 } + fadeIn(iosTween(260)))
                                        .togetherWith(fadeOut(iosTween(160)))
                                },
                                label = "summaryCategorySlide"
                            ) { cat ->
                                val listForCat = when (cat) {
                                    SummaryCategory.MANUAL_PEDIDOS -> pMan
                                    SummaryCategory.MANUAL_CASOS -> cMan
                                    SummaryCategory.SCAN_PEDIDOS -> pScan
                                    SummaryCategory.SCAN_CASOS -> cScan
                                }
                                Column {
                                    if (listForCat.isEmpty()) {
                                        Text(
                                            text = "Ningún registro en esta categoría",
                                            color = goColors.textSec,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(20.dp),
                                            textAlign = TextAlign.Center
                                        )
                                    } else {
                                        OutlinedButton(
                                            onClick = { onCopyColumn(listForCat) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp)
                                                .iosPressScale(0.97f),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, goColors.border)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = goColors.info)
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "COPIAR TODA LA COLUMNA (${listForCat.size})",
                                                fontWeight = FontWeight.Bold,
                                                color = goColors.info
                                            )
                                        }
                                        listForCat.forEach { item ->
                                            HorizontalDivider(color = goColors.border)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = item.codigo,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 16.sp
                                                    )
                                                    Text(
                                                        text = item.fechaFormatted,
                                                        fontSize = 11.sp,
                                                        color = goColors.textSec
                                                    )
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    if (item.manual) Text("✏️", fontSize = 13.sp)
                                                    Text(
                                                        text = "S/.${String.format(Locale.US, "%.2f", item.precio)}",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = goColors.success,
                                                        fontSize = 14.sp
                                                    )
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.background,
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier
                                                            .iosPressScale(0.92f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { onCopyItem(item) }
                                                    ) {
                                                        Text(
                                                            text = "Copiar",
                                                            color = goColors.info,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp,
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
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
    }
}

@Composable
private fun SettingQuickCard(
    label: String,
    value: String,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val goColors = LocalGoColors.current
    Surface(
        color = goColors.surfaceSec,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, goColors.border, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, color = goColors.textSec, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .iosPressScale(0.92f)
                        .border(1.dp, goColors.border, RoundedCornerShape(8.dp))
                        .clickable(onClick = onEdit)
                ) {
                    Text(
                        text = "Editar",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = goColors.info,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(78.dp)
            .iosPressScale(0.95f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, color = contentColor, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun CategorySummaryRow(
    emoji: String,
    title: String,
    count: Int,
    total: Double,
    titleColor: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val goColors = LocalGoColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .iosPressScale(0.98f)
            .background(if (selected) goColors.infoBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(30.dp)
                    .background(if (selected) CyanAccent else Color.Transparent, RoundedCornerShape(2.dp))
            )
            Text(emoji, fontSize = 20.sp)
            Column {
                Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = titleColor)
                Text("$count ítems", fontSize = 12.sp, color = goColors.textSec)
            }
        }
        Text(
            text = "S/.${String.format(Locale.US, "%.2f", total)}",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun AuditDashboardDialog(
    audit: AuditResult,
    onClose: () -> Unit,
    onCloseWeek: (Boolean) -> Unit,
    onAddExcel: () -> Unit,
    onCopyCode: (String, Boolean) -> Unit,
    onCopyAllMissing: (List<SummaryItem>) -> Unit
) {
    val goColors = LocalGoColors.current
    var searchQuery by remember { mutableStateOf("") }
    val esPerfecto = abs(audit.diferencia) < 1.0
    val filteredRows = remember(audit, searchQuery) {
        if (searchQuery.isBlank()) audit.userExcelRows
        else {
            val q = searchQuery.trim().uppercase()
            audit.allExcelRows.filter {
                it.codigo.uppercase().contains(q) ||
                    it.name.uppercase().contains(q) ||
                    it.dateStr.uppercase().contains(q)
            }
        }
    }

    val totalManualesApp = audit.manuales.sumOf { it.precio }
    val totalEscaneadosApp = audit.escaneados.sumOf { it.precio }
    val diffBonos = audit.sumaBonosExcel - totalManualesApp
    val bonosCubiertos = diffBonos >= -1.0

    val enterAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enterAnim.animateTo(1f, animationSpec = tween(320, easing = IosEase)) }

    val pulseTransition = rememberInfiniteTransition(label = "closeWeekPulse")
    val closeBtnScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = IosEase),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseBtn"
    )

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .graphicsLayer {
                    alpha = enterAnim.value
                    translationY = (1f - enterAnim.value) * 32.dp.toPx()
                },
            color = goColors.surfaceSec
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Auditoría Excel", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = onClose) {
                            Text("Listo", color = goColors.info, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onCloseWeek(esPerfecto) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .graphicsLayer {
                                        scaleX = closeBtnScale
                                        scaleY = closeBtnScale
                                    }
                                    .iosPressScale(0.95f)
                                    .testTag("close_week_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (esPerfecto) goColors.success else goColors.danger
                                )
                            ) {
                                Text(
                                    text = if (esPerfecto) "✅ CUADRE PERFECTO: CERRAR SEMANA" else "⚠️ CUADRE INEXACTO: CERRAR SEMANA",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .iosPressScale(0.94f)
                                    .drawBehind {
                                        drawRoundRect(
                                            color = goColors.success,
                                            style = Stroke(
                                                width = 2.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                            ),
                                            cornerRadius = CornerRadius(16.dp.toPx())
                                        )
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(onClick = onAddExcel)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("➕ Excel", fontWeight = FontWeight.ExtraBold, color = goColors.success, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    // Financial Breakdown Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, goColors.border, RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "Análisis financiero: ${audit.nombre}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = goColors.textSec,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("CÁLCULO APP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = goColors.textSec)
                                        Text("S/. ${String.format(Locale.US, "%.2f", audit.totalApp)}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("PAGO EXCEL", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = goColors.textSec)
                                        Text("S/. ${String.format(Locale.US, "%.2f", audit.totalExcel)}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = goColors.info)
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    color = goColors.surfaceSec,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, goColors.border, RoundedCornerShape(12.dp))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("📦 Escaneados (${audit.escaneados.size})", fontSize = 12.sp, color = goColors.textSec, fontWeight = FontWeight.Bold)
                                            Text("S/. ${String.format(Locale.US, "%.2f", totalEscaneadosApp)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("💵 Pago Base Excel", fontSize = 12.sp, color = goColors.info, fontWeight = FontWeight.Bold)
                                            Text("S/. ${String.format(Locale.US, "%.2f", audit.sumaBaseExcel)}", fontSize = 12.sp, color = goColors.info, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                val bColor = if (bonosCubiertos) goColors.success else goColors.danger
                                Surface(
                                    color = if (bonosCubiertos) goColors.successBg else goColors.dangerBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, if (bonosCubiertos) goColors.successBorder else goColors.dangerBorder, RoundedCornerShape(12.dp))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("✏️ Manuales (${audit.manuales.size})", fontSize = 12.sp, color = bColor, fontWeight = FontWeight.Bold)
                                            Text("S/. ${String.format(Locale.US, "%.2f", totalManualesApp)}", fontSize = 12.sp, color = bColor, fontWeight = FontWeight.Bold)
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("🎁 Bonos Excel", fontSize = 12.sp, color = bColor, fontWeight = FontWeight.Bold)
                                            Text("S/. ${String.format(Locale.US, "%.2f", audit.sumaBonosExcel)}", fontSize = 12.sp, color = bColor, fontWeight = FontWeight.Bold)
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Otros Bonos", fontSize = 12.sp, color = goColors.warnText, fontWeight = FontWeight.Bold)
                                            Text("S/. ${String.format(Locale.US, "%.2f", audit.sumaOtrosBonosExcel)}", fontSize = 12.sp, color = goColors.warnText, fontWeight = FontWeight.Bold)
                                        }
                                        HorizontalDivider(color = bColor.copy(alpha = 0.4f))
                                        Text(
                                            text = if (bonosCubiertos) "Excel cubre manuales (Sobra S/.${String.format(Locale.US, "%.2f", diffBonos)})" else "FALTAN S/. ${String.format(Locale.US, "%.2f", abs(diffBonos))} EN BONOS",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = bColor,
                                            modifier = Modifier.fillMaxWidth(),
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(color = goColors.border)
                                Spacer(Modifier.height(12.dp))
                                val diffColor = if (audit.diferencia >= 0) goColors.success else goColors.danger
                                val diffMsg = when {
                                    esPerfecto -> "✅ Cuadre Perfecto"
                                    audit.diferencia > 0 -> "💰 Planilla te paga más"
                                    else -> "⚠️ Planilla te paga menos"
                                }
                                Text(
                                    text = "BALANCE / DIFERENCIA TOTAL",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = goColors.textSec,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${if (audit.diferencia > 0) "+" else ""}S/. ${String.format(Locale.US, "%.2f", audit.diferencia)}",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = diffColor,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = diffMsg,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = diffColor,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Faltantes
                    item {
                        if (audit.faltantes.isEmpty()) {
                            Surface(
                                color = goColors.successBg,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, goColors.successBorder, RoundedCornerShape(14.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("✅ TODO ESCANEADO ESTÁ PAGADO", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = goColors.success)
                                    Text("Todas tus guías escaneadas aparecen en la planilla.", fontSize = 12.sp, color = goColors.success)
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, goColors.dangerBorder, RoundedCornerShape(14.dp))
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(goColors.dangerBg)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("⚠️ FALTAN EN EXCEL (${audit.faltantes.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = goColors.danger)
                                        Text(
                                            text = "COPIAR TODO",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            color = goColors.danger,
                                            modifier = Modifier
                                                .background(goColors.dangerBorder, RoundedCornerShape(8.dp))
                                                .clickable { onCopyAllMissing(audit.faltantes) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    audit.faltantes.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { missing ->
                                                Surface(
                                                    color = goColors.surfaceSec,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .iosPressScale(0.95f)
                                                        .border(1.dp, goColors.dangerBorder, RoundedCornerShape(10.dp))
                                                        .clickable { onCopyCode(missing.codigo, true) }
                                                ) {
                                                    Box(modifier = Modifier.padding(10.dp)) {
                                                        Column(modifier = Modifier.padding(end = 26.dp)) {
                                                            Text(missing.fechaFormatted.ifBlank { "S/F" }, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = goColors.textSec)
                                                            Text(missing.codigo, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = goColors.danger)
                                                        }
                                                        Surface(
                                                            color = goColors.dangerBg,
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.align(Alignment.BottomEnd)
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.ContentCopy,
                                                                contentDescription = "Copiar código",
                                                                tint = goColors.danger,
                                                                modifier = Modifier.padding(4.dp).size(13.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                        }
                    }

                    // Sobrantes
                    if (audit.sobrantes.isNotEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, goColors.infoBorder, RoundedCornerShape(14.dp))
                            ) {
                                Column {
                                    Text(
                                        text = "ℹ️ SOBRAN EN EXCEL (${audit.sobrantes.size})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = goColors.info,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(goColors.infoBg)
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                    Text(
                                        text = "Aparecen en la planilla pero no los escaneaste:",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = goColors.info,
                                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 2.dp)
                                    )
                                    audit.sobrantes.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { code ->
                                                Surface(
                                                    color = goColors.surfaceSec,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .iosPressScale(0.95f)
                                                        .border(1.dp, goColors.infoBorder, RoundedCornerShape(10.dp))
                                                        .clickable { onCopyCode(code, false) }
                                                ) {
                                                    Box(modifier = Modifier.padding(10.dp)) {
                                                        Column(modifier = Modifier.padding(end = 26.dp)) {
                                                            Text("Extra", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = goColors.textSec)
                                                            Text(code, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = goColors.info)
                                                        }
                                                        Surface(
                                                            color = goColors.infoBg,
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.align(Alignment.BottomEnd)
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.ContentCopy,
                                                                contentDescription = "Copiar código",
                                                                tint = goColors.info,
                                                                modifier = Modifier.padding(4.dp).size(13.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                }
                            }
                        }
                    }

                    // Search Excel rows
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            placeholder = { Text("Buscar registros...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    items(filteredRows) { row ->
                        val totalRow = row.basePrice + row.bonus + row.otherBonus
                        val isOtherUser = row.name != audit.nombre
                        Surface(
                            color = if (isOtherUser) goColors.surfaceSec else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, goColors.border, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.codigo.ifBlank { "BONO / MANUAL" },
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = buildString {
                                            append(row.dateStr.ifBlank { "S/F" })
                                            if (row.bonus > 0) append(" • Bono S/.${row.bonus}")
                                            if (row.otherBonus > 0) append(" • Otros S/.${row.otherBonus}")
                                        },
                                        fontSize = 11.sp,
                                        color = goColors.textSec
                                    )
                                    if (isOtherUser) {
                                        Text(
                                            text = "👤 ${row.name}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = goColors.textSec
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "S/.${String.format(Locale.US, "%.2f", totalRow)}",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = goColors.success,
                                        fontSize = 13.sp
                                    )
                                    if (row.codigo.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.background,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.clickable { onCopyCode(row.codigo, false) }
                                        ) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = "Copiar código",
                                                tint = goColors.info,
                                                modifier = Modifier
                                                    .padding(6.dp)
                                                    .size(16.dp)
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
