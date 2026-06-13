package com.appfitness.presentation.screens.tracking

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.appfitness.domain.model.TrackingEntry

/**
 * Sprint 3: gráfica de evolución del peso (línea + puntos) dibujada con Canvas,
 * sin librerías externas. Equivalente a la mini-gráfica "Peso" de la app de referencia.
 */
@Composable
fun WeightChart(entries: List<TrackingEntry>, modifier: Modifier = Modifier) {
    if (entries.size < 2) return

    val points = entries.sortedBy { it.date }.map { it.weightKg }
    val minW = points.min()
    val maxW = points.max()
    val range = (maxW - minW).takeIf { it > 0.1f } ?: 1f

    val lineColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.secondary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        val w = size.width
        val h = size.height
        val padY = h * 0.12f
        val stepX = if (points.size > 1) w / (points.size - 1) else w

        fun toOffset(i: Int): Offset {
            val norm = (points[i] - minW) / range
            return Offset(i * stepX, h - padY - norm * (h - 2 * padY))
        }

        val path = Path()
        points.indices.forEach { i ->
            val p = toOffset(i)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 5f))
        points.indices.forEach { i ->
            drawCircle(color = dotColor, radius = 8f, center = toOffset(i))
        }
    }
}
