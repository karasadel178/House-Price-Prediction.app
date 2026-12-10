package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlumAccent
import com.example.ui.theme.SteelBlue

data class BarDatum(
    val label: String,
    val value: Double,
    val isBest: Boolean = false,
    val isBaseline: Boolean = false
)

@Composable
fun HorizontalBarChart(
    data: List<BarDatum>,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurface
    val subColor = MaterialTheme.colorScheme.onSurfaceVariant
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val maxVal = (data.maxOfOrNull { it.value } ?: 1.0).coerceAtLeast(0.01)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        data.forEach { item ->
            val barColor = when {
                item.isBaseline -> subColor.copy(alpha = 0.55f)
                item.isBest -> CrimsonAccent
                else -> SteelBlue
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (item.isBest) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (item.isBest) CrimsonAccent else labelColor
                    )
                    Text(
                        text = formatDecimal(item.value, 4),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = if (item.isBest) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = labelColor
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                ) {
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                    val w = (item.value / maxVal).toFloat().coerceIn(0f, 1f) * size.width
                    drawRoundRect(
                        color = barColor,
                        size = Size(w, size.height),
                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    )
                }
            }
        }
        // Keep textMeasurer used cleanly if needed in future or silence unused warning
        @Suppress("UNUSED_EXPRESSION")
        textMeasurer
    }
}

data class LineChartPoint(
    val xLabel: String,
    val yValue: Double,
    val highlight: Boolean = false
)

@Composable
fun MetricLineChartCard(
    title: String,
    points: List<LineChartPoint>,
    lineColor: androidx.compose.ui.graphics.Color = SteelBlue,
    valueFormatter: (Double) -> String,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val highlightColor = CrimsonAccent
    val surfaceColor = MaterialTheme.colorScheme.surface

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = surfaceColor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (points.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp)
                ) {
                    val leftPad = 56.dp.toPx()
                    val rightPad = 14.dp.toPx()
                    val topPad = 14.dp.toPx()
                    val bottomPad = 24.dp.toPx()
                    val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val rawMin = points.minOf { it.yValue }
                    val rawMax = points.maxOf { it.yValue }
                    val pad = ((rawMax - rawMin) * 0.14).coerceAtLeast(0.005)
                    val yMin = rawMin - pad
                    val yMax = rawMax + pad

                    val labelStyle = TextStyle(
                        fontSize = 10.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = labelColor
                    )

                    // 3 horizontal gridlines
                    for (step in 0..2) {
                        val frac = step / 2f
                        val y = topPad + plotH * (1f - frac)
                        val v = yMin + (yMax - yMin) * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + plotW, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        )
                        val measured = textMeasurer.measure(valueFormatter(v), labelStyle)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                                y - measured.size.height / 2f
                            )
                        )
                    }

                    val coords = points.mapIndexed { idx, pt ->
                        val xFrac = if (points.size == 1) 0.5f else idx.toFloat() / (points.size - 1)
                        val yFrac = ((pt.yValue - yMin) / (yMax - yMin)).toFloat().coerceIn(0f, 1f)
                        Offset(leftPad + xFrac * plotW, topPad + plotH * (1f - yFrac))
                    }

                    val path = Path().apply {
                        coords.forEachIndexed { idx, pt ->
                            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    coords.forEachIndexed { idx, pt ->
                        val isHi = points[idx].highlight
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isHi) 6.5.dp.toPx() else 4.5.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = if (isHi) highlightColor else lineColor,
                            radius = if (isHi) 4.8.dp.toPx() else 3.2.dp.toPx(),
                            center = pt
                        )
                        val xMeasured = textMeasurer.measure(points[idx].xLabel, labelStyle)
                        drawText(
                            textLayoutResult = xMeasured,
                            topLeft = Offset(
                                pt.x - xMeasured.size.width / 2f,
                                topPad + plotH + 6.dp.toPx()
                            )
                        )
                    }
                }
            }
        }
    }
}

val DefaultClusterColor = PlumAccent
