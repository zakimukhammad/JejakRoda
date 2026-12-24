package com.ezlab.jejakroda.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ezlab.jejakroda.core.designsystem.theme.JejakRodaTheme

data class ChartPoint(
    val label: String,
    val value: Double
)

@Composable
fun OdometerLineChart(
    points: List<ChartPoint>,
    minLabel: String,
    maxLabel: String,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) {
        Text(
            text = "Catat minimal 2 titik odometer untuk menampilkan grafik perkembangan kilometer.",
            style = MaterialTheme.typography.bodySmall,
            color = JejakRodaTheme.colors.textSecondary,
            modifier = modifier
        )
        return
    }

    val lineColor = JejakRodaTheme.colors.brandAccent
    val gridColor = JejakRodaTheme.colors.borderSubtle
    val pointCenterColor = MaterialTheme.colorScheme.surface

    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Maks: $maxLabel",
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
            Text(
                text = "Min: $minLabel",
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val padHorizontal = 12.dp.toPx()
            val padVertical = 12.dp.toPx()
            val chartWidth = (size.width - padHorizontal * 2).coerceAtLeast(1f)
            val chartHeight = (size.height - padVertical * 2).coerceAtLeast(1f)

            // 3 garis grid horizontal tipis
            for (i in 0..2) {
                val y = padVertical + (chartHeight / 2f) * i
                drawLine(
                    color = gridColor,
                    start = Offset(padHorizontal, y),
                    end = Offset(size.width - padHorizontal, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val stepX = chartWidth / (points.size - 1).coerceAtLeast(1)
            val coords = points.mapIndexed { idx, pt ->
                val x = padHorizontal + stepX * idx
                val normalizedY = ((pt.value - minVal) / range).toFloat()
                val y = padVertical + chartHeight * (1f - normalizedY)
                Offset(x, y)
            }

            val linePath = Path().apply {
                coords.forEachIndexed { i, offset ->
                    if (i == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, padVertical + chartHeight)
                lineTo(coords.first().x, padVertical + chartHeight)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.25f),
                        lineColor.copy(alpha = 0.0f)
                    ),
                    startY = padVertical,
                    endY = padVertical + chartHeight
                )
            )

            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(
                    width = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Gambar titik (batasi kepadatan jika sangat banyak)
            val stride = (coords.size / 12).coerceAtLeast(1)
            coords.forEachIndexed { idx, offset ->
                if (idx % stride == 0 || idx == coords.lastIndex) {
                    drawCircle(
                        color = lineColor,
                        radius = 4.5.dp.toPx(),
                        center = offset
                    )
                    drawCircle(
                        color = pointCenterColor,
                        radius = 2.dp.toPx(),
                        center = offset
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
            Text(
                text = points.last().label,
                style = MaterialTheme.typography.labelSmall,
                color = JejakRodaTheme.colors.textSecondary
            )
        }
    }
}
