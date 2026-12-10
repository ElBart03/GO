package com.example.ui.screens

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.EntryType
import com.example.data.model.ManualCandidate
import com.example.data.model.PastWeekSummary
import com.example.data.model.RouteEntry
import com.example.data.model.SundayArchiveItem
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IosEase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGoColors
import com.example.ui.theme.iosPressScale
import com.example.util.SoundAndBackupHelper
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryDrawerContent(
    sortedDates: List<String>,
    groupedRoutes: Map<String, List<RouteEntry>>,
    selectedDate: String,
    checkedDates: Set<String>,
    isDarkMode: Boolean,
    onSelectAll: () -> Unit,
    onOpenSelectedSummary: () -> Unit,
    onSelectDay: (String) -> Unit,
    onLongPressDay: (String) -> Unit,
    onToggleDayChecked: (String) -> Unit,
    onDeleteDay: (String) -> Unit,
    onOpenBackup: () -> Unit,
    onOpenArchived: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onExportTxt: () -> Unit,
    onClearAllHistory: () -> Unit,
    onSignOut: () -> Unit
) {
    val goColors = LocalGoColors.current
    ModalDrawerSheet(
        modifier = Modifier.width(300.dp),
        drawerContainerColor = goColors.surfaceSec
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Historial",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = "Cerrar sesión",
                        tint = goColors.textSec
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSelectAll,
                    modifier = Modifier
                        .weight(1f)
                        .iosPressScale(0.95f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Todo", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                }
                Button(
                    onClick = onOpenSelectedSummary,
                    modifier = Modifier
                        .weight(1f)
                        .iosPressScale(0.95f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Total", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(sortedDates, key = { it }) { fecha ->
                    val count = groupedRoutes[fecha]?.size ?: 0
                    val isActive = fecha == selectedDate
                    val isChecked = checkedDates.contains(fecha)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) goColors.infoBg else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressScale(0.97f)
                            .border(
                                width = 1.dp,
                                color = if (isActive) goColors.infoBorder else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .combinedClickable(
                                onClick = { onSelectDay(fecha) },
                                onLongClick = { onLongPressDay(fecha) }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { onToggleDayChecked(fecha) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = SoundAndBackupHelper.formatFechaShort(fecha),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$count registros",
                                    fontSize = 11.sp,
                                    color = goColors.textSec
                                )
                            }
                            IconButton(onClick = { onDeleteDay(fecha) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Borrar día",
                                    tint = goColors.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenBackup,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .iosPressScale(0.95f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, goColors.infoBorder),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = goColors.info, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Backup", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenArchived,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .iosPressScale(0.95f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, goColors.border),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, tint = goColors.textSec, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Archivados", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onToggleDarkMode,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .iosPressScale(0.92f)
                        .testTag("theme_toggle_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, goColors.border),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkMode) "Cambiar a modo claro" else "Cambiar a modo oscuro",
                        tint = if (isDarkMode) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedButton(
                onClick = onExportTxt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .iosPressScale(0.96f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, goColors.successBorder)
            ) {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = goColors.success, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Descargar TXT", color = goColors.success, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedButton(
                onClick = onClearAllHistory,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .iosPressScale(0.96f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, goColors.dangerBorder)
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = goColors.danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Borrar Historial", color = goColors.danger, fontWeight = FontWeight.Bold)
            }

            Text(
                text = "ElBartO v8.3 Plus",
                fontSize = 11.sp,
                color = goColors.textSec,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualEntrySheet(
    onDismiss: () -> Unit,
    onProcessText: (String) -> Unit,
    onPickManualGallery: () -> Unit,
    onTakeManualPhoto: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Ingreso Manual",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Pega los códigos aquí (ej: 10485732 o 10485732c para CASO)...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .testTag("manual_codes_input"),
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTakeManualPhoto,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cámara OCR")
                }
                OutlinedButton(
                    onClick = onPickManualGallery,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Galería OCR")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onProcessText(inputText) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("review_manual_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Revisar y Agregar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualReviewSheet(
    candidates: List<ManualCandidate>,
    onCodeChange: (String, String) -> Unit,
    onToggleType: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirmImport: () -> Unit
) {
    val goColors = LocalGoColors.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Revisión (${candidates.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onDismiss) {
                    Text("Cerrar", fontWeight = FontWeight.Bold)
                }
            }
            HorizontalDivider(color = goColors.border)
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(candidates, key = { it.id }) { item ->
                    val isCaso = item.type == EntryType.CASO
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, goColors.border, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = item.code,
                                onValueChange = { onCodeChange(item.id, it) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Switch(
                                    checked = isCaso,
                                    onCheckedChange = { onToggleType(item.id) },
                                    colors = SwitchDefaults.colors(
                                        checkedTrackColor = CyanAccent
                                    )
                                )
                                Text(
                                    text = if (isCaso) "CASO" else "PED",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCaso) CyanAccent else goColors.textSec
                                )
                            }
                            IconButton(onClick = { onRemove(item.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Eliminar candidato",
                                    tint = goColors.danger
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onConfirmImport,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_manual_import_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = goColors.success)
            ) {
                Text("Importar a la Lista", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiary)
            }
        }
    }
}

@Composable
fun EditRouteDialog(
    entry: RouteEntry,
    onDismiss: () -> Unit,
    onSave: (String, EntryType, Double?, String?) -> Unit
) {
    val goColors = LocalGoColors.current
    var codigo by remember(entry) { mutableStateOf(entry.numero) }
    var tipo by remember(entry) { mutableStateOf(EntryType.fromRaw(entry.tipo)) }
    var precio by remember(entry) { mutableStateOf(entry.precioEspecial?.toString().orEmpty()) }
    var nota by remember(entry) { mutableStateOf(entry.nota.orEmpty()) }
    val scaleAnim = remember { Animatable(0.86f) }
    LaunchedEffect(Unit) { scaleAnim.animateTo(1f, animationSpec = tween(360, easing = IosEase)) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.graphicsLayer { scaleX = scaleAnim.value; scaleY = scaleAnim.value }
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Editar Registro", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar edición")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it },
                    label = { Text("Código") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 20.sp),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isPedido = tipo == EntryType.PEDIDO
                    Button(
                        onClick = { tipo = EntryType.PEDIDO },
                        modifier = Modifier
                            .weight(1f)
                            .iosPressScale(0.95f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPedido) MaterialTheme.colorScheme.primary else goColors.surfaceSec,
                            contentColor = if (isPedido) MaterialTheme.colorScheme.onPrimary else goColors.textSec
                        )
                    ) {
                        Text("PEDIDO", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { tipo = EntryType.CASO },
                        modifier = Modifier
                            .weight(1f)
                            .iosPressScale(0.95f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (!isPedido) CyanAccent else goColors.surfaceSec,
                            contentColor = if (!isPedido) Color.White else goColors.textSec
                        )
                    ) {
                        Text("CASO", fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = precio,
                    onValueChange = { precio = it },
                    label = { Text("Precio Personalizado (S/.)") },
                    placeholder = { Text("Dejar vacío para base") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = goColors.successBg,
                        unfocusedContainerColor = goColors.successBg,
                        focusedBorderColor = goColors.success,
                        unfocusedBorderColor = goColors.successBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = nota,
                    onValueChange = { nota = it },
                    label = { Text("Nota / Observación") },
                    placeholder = { Text("Ej. Dirección...") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        val parsedPrice = precio.trim().toDoubleOrNull()
                        onSave(codigo, tipo, parsedPrice, nota.trim().ifEmpty { null })
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .iosPressScale(0.96f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Guardar Cambios", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun DayMassEditDialog(
    fecha: String,
    canUndo: Boolean,
    onDismiss: () -> Unit,
    onApply: (Double?, String?) -> Unit,
    onUndo: () -> Unit
) {
    val goColors = LocalGoColors.current
    var precio by remember { mutableStateOf("") }
    var notaMasiva by remember { mutableStateOf("") }
    val scaleAnim = remember { Animatable(0.86f) }
    LaunchedEffect(Unit) { scaleAnim.animateTo(1f, animationSpec = tween(360, easing = IosEase)) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.graphicsLayer { scaleX = scaleAnim.value; scaleY = scaleAnim.value }
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Editar ${SoundAndBackupHelper.formatFechaShort(fecha)}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cerrar")
                    }
                }
                Surface(
                    color = goColors.infoBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, goColors.infoBorder, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "⚠️ Atención: Los valores que ingreses aquí reemplazarán el precio o la nota de todos los registros de este día.",
                        fontSize = 12.sp,
                        color = goColors.info,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = precio,
                    onValueChange = { precio = it },
                    label = { Text("Nuevo Precio Masivo (S/.)") },
                    placeholder = { Text("Ej. 6.50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = notaMasiva,
                    onValueChange = { notaMasiva = it },
                    label = { Text("Nueva Nota Masiva") },
                    placeholder = { Text("Ej. Miraflores") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        onApply(precio.trim().toDoubleOrNull(), notaMasiva.trim().ifEmpty { null })
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .iosPressScale(0.96f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Aplicar a Todos", fontWeight = FontWeight.Bold)
                }
                if (canUndo) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onUndo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressScale(0.96f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, goColors.dangerBorder)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, tint = goColors.danger)
                        Spacer(Modifier.width(6.dp))
                        Text("Deshacer último cambio", color = goColors.danger, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun NumberInputDialog(
    title: String,
    message: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                value.trim().toDoubleOrNull()?.let { onSave(it) }
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun SuffixDistrictDialog(
    currentSuffix: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var suffix by remember { mutableStateOf(currentSuffix) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Distrito para Manuales", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Este distrito se añadirá automáticamente al copiar códigos manuales (Ej: 12345678 - Miraflores).",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = suffix,
                    onValueChange = { suffix = it },
                    placeholder = { Text("Ej. Miraflores") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(suffix) }) { Text("Guardar Distrito") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
fun BackupAndPastWeeksDialog(
    pastWeeks: List<PastWeekSummary>,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onDismiss: () -> Unit
) {
    val goColors = LocalGoColors.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(
                    text = "Backup Local",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Exporta o restaura tus rutas en JSON, o revisa tus semanas cerradas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = goColors.textSec,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onExportJson,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = goColors.success)
                ) {
                    Text("💾 Guardar Archivo Backup", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiary)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("📂 Importar Archivo Backup", color = goColors.danger, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
                Text("Semanas Anteriores", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = goColors.surfaceSec,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp)
                        .border(1.dp, goColors.border, RoundedCornerShape(12.dp))
                ) {
                    if (pastWeeks.isEmpty()) {
                        Text(
                            text = "No hay semanas cerradas aún.",
                            fontSize = 12.sp,
                            color = goColors.textSec,
                            modifier = Modifier.padding(14.dp),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        LazyColumn(modifier = Modifier.padding(8.dp)) {
                            items(pastWeeks) { w ->
                                val isGoalMet = w.total >= w.meta
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        val isoDate = w.closedAtIso.take(10)
                                        val parts = isoDate.split("-")
                                        val formattedDate = if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else isoDate
                                        Text(
                                            text = formattedDate,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "${w.count} registros",
                                            fontSize = 11.sp,
                                            color = goColors.textSec
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "S/. ${String.format(Locale.US, "%.2f", w.total)}",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = if (isGoalMet) goColors.success else goColors.danger
                                        )
                                        Text(
                                            text = "Meta: S/. ${w.meta.toInt()}",
                                            fontSize = 10.sp,
                                            color = goColors.textSec
                                        )
                                    }
                                }
                                HorizontalDivider(color = goColors.border)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cerrar Panel")
                }
            }
        }
    }
}

@Composable
fun SundayArchiveDialog(
    items: List<SundayArchiveItem>,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val goColors = LocalGoColors.current
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Domingos (48h)", style = MaterialTheme.typography.titleLarge)
                    Row {
                        if (items.isNotEmpty()) {
                            TextButton(onClick = onClear) {
                                Text("Vaciar", color = goColors.danger, fontWeight = FontWeight.Bold)
                            }
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Cerrar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (items.isEmpty()) {
                    Text(
                        text = "No hay códigos de domingos archivados.",
                        color = goColors.textSec,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp)
                    )
                } else {
                    Text(
                        text = "Evitan repetir escaneos el lunes durante 48h sin sumar a tu semana actual.",
                        fontSize = 12.sp,
                        color = goColors.textSec,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(items, key = { it.id }) { arch ->
                            val isCaso = arch.tipo == EntryType.CASO.name
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = arch.codigo,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    if (arch.manual) {
                                        Text(" ✏️", fontSize = 12.sp)
                                    }
                                }
                                Surface(
                                    color = if (isCaso) goColors.infoBg else goColors.successBg,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = arch.tipo,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isCaso) goColors.info else goColors.success,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = goColors.border)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeekClosureResultDialog(
    metGoal: Boolean,
    totalAmount: Double,
    onDismiss: () -> Unit
) {
    val goColors = LocalGoColors.current
    val enterScale = remember { Animatable(0.80f) }
    LaunchedEffect(Unit) { enterScale.animateTo(1f, animationSpec = tween(420, easing = IosEase)) }

    val infiniteTransition = rememberInfiniteTransition(label = "goalSuccess")
    val trophyOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (metGoal) -8f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = IosEase),
            repeatMode = RepeatMode.Reverse
        ),
        label = "trophyBounce"
    )
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (metGoal) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = IosEase),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowScale"
    )
    val glowColor by infiniteTransition.animateColor(
        initialValue = if (metGoal) EmeraldSuccess else goColors.danger,
        targetValue = if (metGoal) EmeraldBright else goColors.danger,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = IosEase),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowColor"
    )

    Dialog(onDismissRequest = onDismiss) {
        Box(contentAlignment = Alignment.Center) {
            if (metGoal) {
                ConfettiCelebrationOverlay(modifier = Modifier.height(420.dp))
            }
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.graphicsLayer {
                    scaleX = enterScale.value
                    scaleY = enterScale.value
                }
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (metGoal) "🏆" else "💪",
                        fontSize = 52.sp,
                        modifier = Modifier.graphicsLayer { translationY = trophyOffset.dp.toPx() }
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (metGoal) "¡META SUPERADA!" else "Sigue adelante",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (metGoal) goColors.success else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (metGoal) "¡Increíble trabajo! Lograste:" else "Esta semana lograste:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = goColors.textSec
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "S/. ${String.format(Locale.US, "%.2f", totalAmount)}",
                        style = MaterialTheme.typography.displaySmall,
                        color = if (metGoal) glowColor else goColors.danger,
                        modifier = Modifier.graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (metGoal) "Superando tu meta semanal. ¡A celebrarlo!" else "¡Para la próxima semana te irá mucho mejor, no te rindas!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = goColors.textSec,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .iosPressScale(0.96f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (metGoal) goColors.success else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = if (metGoal) "Continuar e Iniciar Semana" else "Cerrar y Limpiar Semana",
                            fontWeight = FontWeight.Bold,
                            color = if (metGoal) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}
