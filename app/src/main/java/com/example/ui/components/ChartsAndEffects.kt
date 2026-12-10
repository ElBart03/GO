package com.example.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.DayStatPoint
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.IosEase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalGoColors
import java.util.Locale
import kotlin.math.sin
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

    val revealAnim = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        revealAnim.snapTo(0f)
        revealAnim.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = IosEase))
    }
    val progress = revealAnim.value

    Column(modifier = modifier.fillMaxWidth()) {
        val gridColor = goColors.border
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            val maxCount = (points.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
            val width = size.width
            val height = size.height

            // Dashed horizontal grid lines (Chart.js parity)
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
                    val y = height - (normY * height * 0.80f) - (height * 0.10f)
                    Offset(x, y)
                }
            }

            clipRect(right = (width * progress).coerceAtLeast(1f)) {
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
                            colors = listOf(CyanAccent.copy(alpha = 0.40f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = strokePath,
                        color = CyanAccent,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEach { pt ->
                    drawCircle(color = CyanAccent, radius = 4.5.dp.toPx(), center = pt)
                    drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = pt)
                }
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
                    fontWeight = FontWeight.SemiBold,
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

    val revealAnim = remember(points) { Animatable(0f) }
    LaunchedEffect(points) {
        revealAnim.snapTo(0f)
        revealAnim.animateTo(1f, animationSpec = tween(durationMillis = 1050, easing = IosEase))
    }
    val progress = revealAnim.value

    val surfaceColor = MaterialTheme.colorScheme.surface
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(92.dp)
                .graphicsLayer {
                    val s = 0.85f + 0.15f * progress
                    scaleX = s
                    scaleY = s
                }
        ) {
            var startAngle = -90f
            val strokePx = 11.dp.toPx()
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

            points.forEachIndexed { idx, pt ->
                val fullSweep = ((pt.totalEarnings / totalSum) * 360.0).toFloat()
                val animatedSweep = fullSweep * progress
                if (animatedSweep > 0.5f) {
                    drawArc(
                        color = ChartPalette[idx % ChartPalette.size],
                        startAngle = startAngle,
                        sweepAngle = (animatedSweep - 2.2f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += animatedSweep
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
    val enterScale = remember { Animatable(0.9f) }
    LaunchedEffect(Unit) {
        enterScale.animateTo(1f, animationSpec = tween(durationMillis = 320, easing = IosEase))
    }
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.graphicsLayer {
                scaleX = enterScale.value
                scaleY = enterScale.value
            }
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
                // Gradient progress bar matching HTML .ep-bar-fill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(goColors.border)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(CyanAccent, EmeraldBright)
                                )
                            )
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "${(progress.coerceIn(0f, 1f) * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Black,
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
    val swayAmplitude: Float,
    val color: Color
)

@Composable
fun ConfettiCelebrationOverlay(modifier: Modifier = Modifier) {
    val particles = remember {
        List(44) {
            ConfettiParticle(
                xFraction = Random.nextFloat(),
                radiusDp = Random.nextFloat() * 5f + 3.5f,
                speedFactor = Random.nextFloat() * 0.6f + 0.7f,
                phaseOffset = Random.nextFloat(),
                swayAmplitude = Random.nextFloat() * 14f + 6f,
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
            val sway = sin((progress * 6.283f) + p.phaseOffset * 6.283f) * p.swayAmplitude.dp.toPx()
            val x = (p.xFraction * size.width + sway).coerceIn(0f, size.width)
            val y = yFrac * size.height
            drawCircle(
                color = p.color,
                radius = p.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }
}
