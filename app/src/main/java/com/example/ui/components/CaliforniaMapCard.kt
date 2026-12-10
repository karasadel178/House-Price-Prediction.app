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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ml.HousePricePredictor
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SteelBlue

// Coarse but geographically accurate California state border polygon (lat, lon)
private val CALIFORNIA_BORDER = listOf(
    42.00 to -124.21,
    42.00 to -120.00,
    39.00 to -120.00,
    35.00 to -114.63,
    34.29 to -114.13,
    32.72 to -114.72,
    32.53 to -117.12,
    33.40 to -117.60,
    33.74 to -118.41,
    34.03 to -118.80,
    34.45 to -120.47,
    35.15 to -120.67,
    36.60 to -121.90,
    37.78 to -122.51,
    38.30 to -123.07,
    39.44 to -123.82,
    40.44 to -124.41,
    41.75 to -124.20,
    42.00 to -124.21
)

@Composable
fun CaliforniaMapCard(
    latitude: Double,
    longitude: Double,
    nearestCityKm: Double,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val stateFill = SteelBlue.copy(alpha = 0.14f)
    val stateStroke = SteelBlue
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val cityLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val pinColor = CrimsonAccent

    val nearestCity = HousePricePredictor.CALIFORNIA_CITIES.minByOrNull { city ->
        val dlat = city.lat - latitude
        val dlon = city.lon - longitude
        dlat * dlat + dlon * dlon
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Block location in California",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${formatDecimal(latitude, 2)}, ${formatDecimal(longitude, 2)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            ) {
                val minLat = 32.1
                val maxLat = 42.3
                val minLon = -124.7
                val maxLon = -113.8

                // Keep aspect ratio reasonable inside canvas
                val lonSpan = maxLon - minLon
                val latSpan = maxLat - minLat
                val scale = minOf(size.width / lonSpan.toFloat(), size.height / latSpan.toFloat()) * 0.92f
                val drawW = lonSpan.toFloat() * scale
                val drawH = latSpan.toFloat() * scale
                val offsetX = (size.width - drawW) / 2f
                val offsetY = (size.height - drawH) / 2f

                fun toOffset(lat: Double, lon: Double): Offset {
                    val x = offsetX + ((lon - minLon) / lonSpan).toFloat() * drawW
                    val y = offsetY + ((maxLat - lat) / latSpan).toFloat() * drawH
                    return Offset(x, y)
                }

                // Subtle lat/lon reference grid
                listOf(34.0, 36.0, 38.0, 40.0).forEach { gLat ->
                    val y = toOffset(gLat, minLon).y
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }
                listOf(-122.0, -120.0, -118.0, -116.0).forEach { gLon ->
                    val x = toOffset(minLat, gLon).x
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 0.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }

                val borderPath = Path().apply {
                    CALIFORNIA_BORDER.forEachIndexed { idx, (lat, lon) ->
                        val p = toOffset(lat, lon)
                        if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                    }
                    close()
                }
                drawPath(path = borderPath, color = stateFill, style = Fill)
                drawPath(
                    path = borderPath,
                    color = stateStroke,
                    style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                )

                val cityStyle = TextStyle(
                    fontSize = 10.sp,
                    color = cityLabelColor,
                    fontWeight = FontWeight.Medium
                )
                HousePricePredictor.CALIFORNIA_CITIES.forEach { city ->
                    val cPt = toOffset(city.lat, city.lon)
                    drawCircle(
                        color = SteelBlue.copy(alpha = 0.75f),
                        radius = 3.2.dp.toPx(),
                        center = cPt
                    )
                    val label = when (city.name) {
                        "San Francisco" -> "SF"
                        "Los Angeles" -> "LA"
                        "San Diego" -> "SD"
                        "San Jose" -> "SJ"
                        else -> city.name
                    }
                    val layout = textMeasurer.measure(label, cityStyle)
                    val dx = if (city.name == "San Francisco") -layout.size.width - 5.dp.toPx() else 5.dp.toPx()
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(cPt.x + dx, cPt.y - layout.size.height / 2f)
                    )
                }

                val blockPt = toOffset(latitude, longitude)
                if (nearestCity != null) {
                    val cityPt = toOffset(nearestCity.lat, nearestCity.lon)
                    drawLine(
                        color = pinColor.copy(alpha = 0.55f),
                        start = blockPt,
                        end = cityPt,
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                    )
                }

                // Target marker halo + pin
                drawCircle(color = pinColor.copy(alpha = 0.22f), radius = 14.dp.toPx(), center = blockPt)
                drawCircle(color = Color.White, radius = 7.dp.toPx(), center = blockPt)
                drawCircle(color = pinColor, radius = 5.dp.toPx(), center = blockPt)
            }

            if (nearestCity != null) {
                Text(
                    text = "Nearest major city: ${nearestCity.name} (${formatDecimal(nearestCityKm, 1)} km)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
