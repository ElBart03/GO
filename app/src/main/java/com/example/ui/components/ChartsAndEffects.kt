package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DayStatPoint
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGoColors
import java.util.Locale
import kotlin.random.Random

private val ChartPalette = listOf(
    Color(0xFF0EA5E9),
    Color(0xFFF59E0B),
    Color(0xFF8B5CF6),
    Color(0xFFF43F5E),
    Color(0xFF10B981),
    Color(0xFF6366F1),
    Color(0xFFEC4899)
)

@Composable
fun WeeklyLineChart(
    points: List<DayStatPoint>,
    modifier: Modifier = Modifier
) {
    val goColors = LocalGoColors.current
    if (points.isEmpty()) {
        Box(modifier = modifier.height(90.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Sin datos semanales aún",
                style = MaterialTheme.typography.bodyMedium,
                color = goColors.textSec
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        val gridColor = goColors.border
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val maxCount = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
            val width = size.width
            val height = size.height

            // Dashed horizontal grid lines
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { ratio ->
                val y = height * ratio
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(width, y),
                    strokeWidth = 2f,
                    pathEffect = dashEffect
                )
            }

            val coords = if (points.size == 1) {
                listOf(Offset(width / 2f, height * (1f - points[0].count.toFloat() / maxCount.toFloat()) * 0.85f + height * 0.08f))
            } else {
                points.mapIndexed { idx, pt ->
                    val x = (idx.toFloat() / (points.size - 1).toFloat()) * width
                    val normY = pt.count.toFloat() / maxCount.toFloat()
                    val y = height - (normY * height * 0.82f) - (height * 0.08f)
                    Offset(x, y)
                }
            }

            if (coords.size > 1) {
                val strokePath = Path().apply {
                    moveTo(coords[0].x, coords[0].y)
                    for (i in 0 until coords.size - 1) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(coords.last().x, height)
                    lineTo(coords.first().x, height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(CyanAccent.copy(alpha = 0.35f), Color.Transparent)
                    )
                )
                drawPath(
                    path = strokePath,
                    color = CyanAccent,
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )
            }

            coords.forEach { pt ->
                drawCircle(color = CyanAccent, radius = 9f, center = pt)
                drawCircle(color = Color.White, radius = 4.5f, center = pt)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.dayLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = goColors.textSec
                )
            }
        }
    }
}

@Composable
fun EarningsDonutChart(
    points: List<DayStatPoint>,
    modifier: Modifier = Modifier
) {
    val goColors = LocalGoColors.current
    val totalSum = points.sumOf { it.totalEarnings }
    if (points.isEmpty() || totalSum <= 0.0) {
        Box(modifier = modifier.height(80.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "Registra pedidos para ver distribución",
                style = MaterialTheme.typography.bodyMedium,
                color = goColors.textSec
            )
        }
        return
    }

    val surfaceColor = MaterialTheme.colorScheme.surface
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Canvas(
            modifier = Modifier.size(92.dp)
        ) {
            var startAngle = -90f
            val strokePx = 22f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

            points.forEachIndexed { idx, pt ->
                val sweep = ((pt.totalEarnings / totalSum) * 360.0).toFloat()
                if (sweep > 0f) {
                    drawArc(
                        color = ChartPalette[idx % ChartPalette.size],
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            drawCircle(
                color = surfaceColor,
                radius = (size.minDimension - strokePx * 2) / 2f
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            points.forEachIndexed { idx, pt ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ChartPalette[idx % ChartPalette.size])
                        )
                        Text(
                            text = "${pt.dayLabel} (${pt.count})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "S/.${String.format(Locale.US, "%.0f", pt.totalEarnings)}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = goColors.success
                    )
                }
            }
        }
    }
}

@Composable
fun ExcelProcessingDialog(progress: Float) {
    val goColors = LocalGoColors.current
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .padding(28.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "📗", fontSize = 40.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Procesando Planilla",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Por favor, no cierres la aplicación...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = goColors.textSec,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = EmeraldBright,
                    trackColor = goColors.border
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val xFraction: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val phaseOffset: Float,
    val color: Color
)

@Composable
fun ConfettiCelebrationOverlay(modifier: Modifier = Modifier) {
    val particles = remember {
        List(36) {
            ConfettiParticle(
                xFraction = Random.nextFloat(),
                radiusDp = Random.nextFloat() * 5f + 4f,
                speedFactor = Random.nextFloat() * 0.6f + 0.7f,
                phaseOffset = Random.nextFloat(),
                color = ChartPalette[it % ChartPalette.size]
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiFall"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { p ->
            val yFrac = (p.phaseOffset + progress * p.speedFactor) % 1f
            val x = p.xFraction * size.width
            val y = yFrac * size.height
            drawCircle(
                color = p.color,
                radius = p.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
