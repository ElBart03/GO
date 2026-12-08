package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.model.EntryType
import com.example.data.model.RouteEntry
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class FeedbackSound { SUCCESS, ERROR, CLICK, DELETE }

object SoundAndBackupHelper {

    fun playFeedback(context: Context, sound: FeedbackSound) {
        runCatching {
            val tone = when (sound) {
                FeedbackSound.SUCCESS -> ToneGenerator.TONE_PROP_ACK
                FeedbackSound.ERROR -> ToneGenerator.TONE_PROP_NACK
                FeedbackSound.CLICK -> ToneGenerator.TONE_PROP_BEEP
                FeedbackSound.DELETE -> ToneGenerator.TONE_PROP_PROMPT
            }
            val duration = when (sound) {
                FeedbackSound.SUCCESS -> 90
                FeedbackSound.ERROR -> 220
                FeedbackSound.CLICK -> 40
                FeedbackSound.DELETE -> 130
            }
            val gen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            gen.startTone(tone, duration)
        }

        if (sound == FeedbackSound.ERROR || sound == FeedbackSound.CLICK) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    vm?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val ms = if (sound == FeedbackSound.ERROR) 120L else 18L
                    vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(if (sound == FeedbackSound.ERROR) 120L else 18L)
                }
            }
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun formatFechaShort(fechaIso: String): String {
        if (fechaIso.length != 10) return fechaIso
        return runCatching {
            val parts = fechaIso.split("-")
            val y = parts[0].toInt()
            val m = parts[1].toInt()
            val d = parts[2].toInt()
            val cal = java.util.Calendar.getInstance().apply {
                set(y, m - 1, d)
            }
            val dias = arrayOf("DOM", "LUN", "MAR", "MIE", "JUE", "VIE", "SAB")
            val dayName = dias[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1]
            "$dayName ${d.toString().padStart(2, '0')}/${m.toString().padStart(2, '0')}"
        }.getOrDefault(fechaIso)
    }

    fun exportRoutesToJson(groupedRoutes: Map<String, List<RouteEntry>>): String {
        val root = JSONObject()
        groupedRoutes.forEach { (fecha, entries) ->
            val arr = JSONArray()
            entries.forEach { entry ->
                val obj = JSONObject().apply {
                    put("id", entry.id)
                    put("numero", entry.numero)
                    put("tipo", entry.tipo)
                    put("esRepetido", entry.repetido)
                    put("esManual", entry.manual)
                    if (entry.precioEspecial != null) put("precioEspecial", entry.precioEspecial)
                    if (!entry.nota.isNullOrBlank()) put("nota", entry.nota)
                    if (!entry.notaMasiva.isNullOrBlank()) put("notaMasiva", entry.notaMasiva)
                }
                arr.put(obj)
            }
            root.put(fecha, arr)
        }
        return root.toString(2)
    }

    fun importRoutesFromJson(jsonString: String, userId: String): List<RouteEntry> {
        val root = JSONObject(jsonString)
        val result = mutableListOf<RouteEntry>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val fecha = keys.next()
            if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(fecha)) continue
            val arr = root.optJSONArray(fecha) ?: continue
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val numero = obj.optString("numero", "").trim()
                if (numero.isEmpty()) continue
                val tipo = EntryType.fromRaw(obj.optString("tipo", "PEDIDO")).name
                val repetido = obj.optBoolean("esRepetido", obj.optBoolean("repetido", false))
                val manual = obj.optBoolean("esManual", obj.optBoolean("manual", false))
                val precioEspecial = if (obj.has("precioEspecial") && !obj.isNull("precioEspecial")) {
                    obj.optDouble("precioEspecial").takeIf { !it.isNaN() }
                } else null
                val nota = if (obj.has("nota") && !obj.isNull("nota")) obj.optString("nota").takeIf { it.isNotBlank() } else null
                val notaMasiva = if (obj.has("notaMasiva") && !obj.isNull("notaMasiva")) obj.optString("notaMasiva").takeIf { it.isNotBlank() } else null

                result.add(
                    RouteEntry(
                        userId = userId,
                        fecha = fecha,
                        numero = numero,
                        tipo = tipo,
                        repetido = repetido,
                        manual = manual,
                        precioEspecial = precioEspecial,
                        nota = nota,
                        notaMasiva = notaMasiva
                    )
                )
            }
        }
        return result
    }

    fun generateProfessionalTxt(
        fechas: List<String>,
        groupedRoutes: Map<String, List<RouteEntry>>,
        precioPorPedido: Double
    ): String? {
        val sb = StringBuilder()
        val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("es", "PE")).format(Date())
        sb.append("========================================\n")
        sb.append("          REPORTE DE ENTREGAS GO!       \n")
        sb.append("========================================\n")
        sb.append("Generado: $nowStr\n")
        sb.append("Precio Base: S/. ${String.format(Locale.US, "%.2f", precioPorPedido)}\n\n")

        var granTotalDinero = 0.0
        var granTotalItems = 0
        var hayDatos = false

        fechas.sorted().forEach { fecha ->
            val clean = groupedRoutes[fecha]?.filter { !it.repetido }.orEmpty()
            if (clean.isEmpty()) return@forEach
            hayDatos = true

            val pedidos = clean.filter { it.tipo != EntryType.CASO.name }
            val casos = clean.filter { it.tipo == EntryType.CASO.name }
            var totalDia = 0.0

            sb.append("----------------------------------------\n")
            sb.append(" FECHA: ${formatFechaShort(fecha).uppercase()} (${clean.size} Items)\n")
            sb.append("----------------------------------------\n")

            if (pedidos.isNotEmpty()) {
                sb.append(" >> PEDIDOS (${pedidos.size}):\n")
                pedidos.forEachIndexed { idx, r ->
                    val p = r.precioEspecial ?: precioPorPedido
                    totalDia += p
                    val tag = if (r.manual) " [MANUAL]" else ""
                    sb.append("    ${(idx + 1).toString().padStart(2, '0')}. ${r.numero} - S/.${String.format(Locale.US, "%.2f", p)}$tag\n")
                }
                sb.append("\n")
            }

            if (casos.isNotEmpty()) {
                sb.append(" >> CASOS (${casos.size}):\n")
                casos.forEachIndexed { idx, r ->
                    val p = r.precioEspecial ?: precioPorPedido
                    totalDia += p
                    val tag = if (r.manual) " [MANUAL]" else ""
                    sb.append("    ${(idx + 1).toString().padStart(2, '0')}. ${r.numero} - S/.${String.format(Locale.US, "%.2f", p)}$tag\n")
                }
                sb.append("\n")
            }

            sb.append(" SUBTOTAL DIA: S/. ${String.format(Locale.US, "%.2f", totalDia)}\n\n")
            granTotalDinero += totalDia
            granTotalItems += clean.size
        }

        if (!hayDatos) return null

        sb.append("========================================\n")
        sb.append(" RESUMEN FINAL\n")
        sb.append("========================================\n")
        sb.append(" TOTAL REGISTROS: $granTotalItems\n")
        sb.append(" MONTO TOTAL:     S/. ${String.format(Locale.US, "%.2f", granTotalDinero)}\n")
        sb.append("========================================")
        return sb.toString()
    }
}
