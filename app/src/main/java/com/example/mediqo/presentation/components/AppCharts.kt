package com.example.mediqo.presentation.components

import androidx.compose.material3.MaterialTheme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mediqo.theme.AppColors
import com.example.mediqo.theme.AppDimensions
import com.example.mediqo.theme.AppTypography
import kotlin.math.max

data class ChartDataPoint(
    val label: String,
    val value: Double,
    val color: Color = AppColors.PrimaryPurple
)

@Composable
fun AppLineChart(
    dataPoints: List<ChartDataPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 170.dp,
    lineColor: Color = AppColors.PrimaryPurple
) {
    if (dataPoints.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text("No chart data yet", style = AppTypography.BodySmall, color = AppColors.TextMuted)
        }
        return
    }

    val maxVal = max(dataPoints.maxOf { it.value }, 1.0)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val padX = 18.dp.toPx()
            val padTop = 16.dp.toPx()
            val padBottom = 16.dp.toPx()
            val chartW = (size.width - padX * 2).coerceAtLeast(1f)
            val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)

            // Horizontal guide lines
            for (i in 0..3) {
                val y = padTop + chartH * (i / 3f)
                drawLine(
                    color = AppColors.Divider,
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val stepX = if (dataPoints.size == 1) 0f else chartW / (dataPoints.size - 1)
            val points = dataPoints.mapIndexed { idx, pt ->
                val x = if (dataPoints.size == 1) size.width / 2f else padX + idx * stepX
                val ratio = (pt.value / maxVal).toFloat().coerceIn(0f, 1f)
                val y = padTop + chartH * (1f - ratio)
                Offset(x, y)
            }

            if (points.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(points.first().x, padTop + chartH)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, padTop + chartH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent),
                        startY = padTop,
                        endY = padTop + chartH
                    )
                )

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            points.forEach { p ->
                drawCircle(color = AppColors.Surface, radius = 6.dp.toPx(), center = p)
                drawCircle(color = lineColor, radius = 4.dp.toPx(), center = p)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dataPoints.forEach { point ->
                Text(
                    text = point.label,
                    style = AppTypography.LabelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun AppBarChart(
    dataPoints: List<ChartDataPoint>,
    modifier: Modifier = Modifier,
    height: Dp = 170.dp
) {
    if (dataPoints.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text("No bar data yet", style = AppTypography.BodySmall, color = AppColors.TextMuted)
        }
        return
    }
    val maxVal = max(dataPoints.maxOf { it.value }, 1.0)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val padBottom = 10.dp.toPx()
            val padTop = 10.dp.toPx()
            val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val slotW = size.width / dataPoints.size
            val barW = (slotW * 0.56f).coerceAtMost(38.dp.toPx())

            for (i in 0..3) {
                val y = padTop + usableH * (i / 3f)
                drawLine(
                    color = AppColors.Divider,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            dataPoints.forEachIndexed { idx, point ->
                val ratio = (point.value / maxVal).toFloat().coerceIn(0f, 1f)
                val barH = (usableH * ratio).coerceAtLeast(4.dp.toPx())
                val x = idx * slotW + (slotW - barW) / 2f
                val y = padTop + usableH - barH
                drawRoundRect(
                    color = point.color,
                    topLeft = Offset(x, y),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dataPoints.forEach { pt ->
                Text(
                    text = pt.label,
                    style = AppTypography.LabelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun AppDonutChart(
    slices: List<ChartDataPoint>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier,
    chartSize: Dp = 144.dp
) {
    val total = slices.sumOf { it.value }.coerceAtLeast(0.001)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppDimensions.SpaceMD)
    ) {
        Box(
            modifier = Modifier.size(chartSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(chartSize)) {
                val strokeWidth = 22.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                var startAngle = -90f
                if (slices.isEmpty() || slices.all { it.value <= 0 }) {
                    drawArc(
                        color = AppColors.LightLavender,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )
                } else {
                    slices.forEach { slice ->
                        val sweep = (slice.value / total * 360.0).toFloat()
                        if (sweep > 0.5f) {
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle,
                                sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                            )
                        }
                        startAngle += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerValue,
                    style = AppTypography.TitleLarge,
                    color = AppColors.DeepPurple
                )
                Text(
                    text = centerLabel,
                    style = AppTypography.LabelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEach { slice ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(slice.color)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = slice.label,
                        style = AppTypography.BodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${((slice.value / total) * 100).toInt()}%",
                        style = AppTypography.LabelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun AppHorizontalRatioBar(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color = AppColors.PrimaryPurple,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = AppTypography.BodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                style = AppTypography.LabelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(AppDimensions.RadiusPill))
                .background(AppColors.LightLavender)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(AppDimensions.RadiusPill))
                    .background(color)
            )
        }
    }
}
