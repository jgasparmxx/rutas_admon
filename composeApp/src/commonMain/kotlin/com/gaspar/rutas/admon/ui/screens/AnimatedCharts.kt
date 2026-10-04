package com.gaspar.rutas.admon.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

import androidx.compose.foundation.border
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun AnimatedHorizontalBarChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    // Colores de alto contraste calibrados para tinta electrónica a color: Verde bosque a esmeralda
    barColorStart: Color = Color(0xFF1B5E20),
    barColorEnd: Color = Color(0xFF43A047)
) {
    if (data.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("No hay datos", color = Color.Gray)
        }
        return
    }

    val maxVal = data.maxOf { it.second }.coerceAtLeast(1.0)
    val total = data.sumOf { it.second }

    val animationProgress = remember { Animatable(0f) }

    LaunchedEffect(data) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(data.size) { index ->
                val pair = data[index]
                val progress = (pair.second / maxVal).toFloat() * animationProgress.value

                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(pair.first, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("${String.format("%.1f", pair.second)} km", style = MaterialTheme.typography.bodySmall, color = Color(0xFF388E3C), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    // Fondo de barra con pista definida y borde nítido para tinta electrónica
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(18.dp)
                            .background(Color(0xFF263228), RoundedCornerShape(9.dp))
                            .border(1.dp, Color(0xFF3E4F40), RoundedCornerShape(9.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val barWidth = size.width * progress
                            if (barWidth > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(listOf(barColorStart, barColorEnd)),
                                    size = Size(width = barWidth, height = size.height),
                                    cornerRadius = CornerRadius(x = 9.dp.toPx(), y = 9.dp.toPx())
                                )
                                // Borde nítido para evitar difuminado en tinta electrónica
                                drawRoundRect(
                                    color = Color.Black.copy(alpha = 0.5f),
                                    size = Size(width = barWidth, height = size.height),
                                    cornerRadius = CornerRadius(x = 9.dp.toPx(), y = 9.dp.toPx()),
                                    style = Stroke(width = 1.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
        
        // Footer con el total
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Total Kilómetros", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text("${String.format("%.1f", total)} km", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
fun AnimatedVerticalBarChart(
    data: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
    // Colores de alto contraste calibrados para tinta electrónica a color: Azul cobalto a azul real vivo
    barColorStart: Color = Color(0xFF0D47A1),
    barColorEnd: Color = Color(0xFF1E88E5)
) {
    if (data.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("No hay datos", color = Color.Gray)
        }
        return
    }

    val maxVal = data.maxOf { it.second }.coerceAtLeast(1)
    val animationProgress = remember { Animatable(0f) }

    LaunchedEffect(data) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEach { pair ->
            val progress = (pair.second.toFloat() / maxVal.toFloat()) * animationProgress.value
            
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f).fillMaxHeight()
            ) {
                // Value text on top of bar con color azul nítido
                if (progress > 0.05f) {
                    Text(
                        text = pair.second.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1565C0)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                
                // Bar
                Box(
                    modifier = Modifier.fillMaxWidth(0.6f).weight(1f, fill = false),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val barHeight = size.height * progress
                        if (barHeight > 0f) {
                            val topLeft = Offset(0f, size.height - barHeight)
                            val barSize = Size(width = size.width, height = barHeight)
                            val corner = CornerRadius(x = 4.dp.toPx(), y = 4.dp.toPx())
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(barColorEnd, barColorStart)),
                                topLeft = topLeft,
                                size = barSize,
                                cornerRadius = corner
                            )
                            // Borde delimitador para contraste óptimo en tinta electrónica
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.5f),
                                topLeft = topLeft,
                                size = barSize,
                                cornerRadius = corner,
                                style = Stroke(width = 1.5f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Month Label
                Text(
                    text = pair.first,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AnimatedPieChart(
    data: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val total = data.sumOf { it.second }.toFloat()
    if (total == 0f) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("No hay datos", color = Color.Gray)
        }
        return
    }

    // Paleta de alta saturación y contraste calibrada para pantallas de tinta electrónica a color (E-ink)
    val colors = listOf(
        Color(0xFF2E7D32), // Fácil / 1er lugar - Verde esmeralda intenso
        Color(0xFFF57F17), // Moderada / 2do lugar - Ámbar dorado intenso
        Color(0xFFC62828), // Difícil / 3er lugar - Rojo carmesí intenso
        Color(0xFF1565C0), // 4to lugar - Azul cobalto profundo
        Color(0xFF6A1B9A), // 5to lugar - Púrpura intenso
        Color(0xFF00695C), // 6to lugar - Teal profundo
        Color(0xFFE65100), // 7mo lugar - Naranja vivo
        Color(0xFFAD1457)  // 8vo lugar - Magenta profundo
    )

    val animationProgress = remember { Animatable(0f) }

    LaunchedEffect(data) {
        animationProgress.snapTo(0f)
        animationProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
        )
    }

    Row(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(180.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                var startAngle = -90f
                data.forEachIndexed { index, pair ->
                    val sweepAngle = (pair.second / total) * 360f * animationProgress.value
                    if (sweepAngle > 0) {
                        // Sector coloreado
                        drawArc(
                            color = colors[index % colors.size],
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = true,
                            size = Size(size.width, size.height)
                        )
                        // Borde separador nítido para evitar difuminado (color bleed) en tinta electrónica
                        drawArc(
                            color = Color.Black,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = true,
                            size = Size(size.width, size.height),
                            style = Stroke(width = 2f)
                        )
                    }
                    startAngle += sweepAngle
                }
            }
        }
        
        Spacer(modifier = Modifier.width(32.dp))
        
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            data.forEachIndexed { index, pair ->
                if (pair.second > 0) {
                    val percentage = (pair.second / total) * 100
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(colors[index % colors.size], RoundedCornerShape(4.dp))
                                .border(1.dp, Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${pair.first}: ${pair.second} (${String.format("%.1f", percentage)}%)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
