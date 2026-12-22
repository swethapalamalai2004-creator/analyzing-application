package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OpportunityTier
import com.example.data.model.PeriodPoint
import com.example.data.model.SegmentInsight
import com.example.ui.theme.ForesightTheme
import com.example.ui.theme.MonoFontFamily
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun HealthGaugeRing(
    score: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    val ext = ForesightTheme.extendedColors
    val ringColor = when {
        score >= 72 -> ext.positive
        score >= 48 -> ext.warning
        else -> ext.negative
    }
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val sweepAnim = remember(score) { Animatable(0f) }

    LaunchedEffect(score) {
        sweepAnim.animateTo(
            targetValue = (score.coerceIn(0, 100) / 100f) * 270f,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier.size(104.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val stroke = 10.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            drawArc(
                color = trackColor.copy(alpha = 0.35f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = 135f,
                sweepAngle = sweepAnim.value,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}

@Composable
fun TrendForecastChart(
    points: List<PeriodPoint>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    val actualColor = MaterialTheme.colorScheme.primary
    val forecastColor = ForesightTheme.extendedColors.forecastLine
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val surfaceColor = MaterialTheme.colorScheme.surface

    var selectedIndex by remember(points) { mutableStateOf<Int?>(points.lastIndex) }
    val selected = selectedIndex?.let { points.getOrNull(it) }

    Column(modifier = modifier.fillMaxWidth()) {
        // Selected point readout chip
        if (selected != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (selected.isForecast) forecastColor else actualColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selected.isForecast) "${selected.label} · Projected" else "${selected.label} · Actual",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.compactNumber(selected.value, currencySymbol),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = if (selected.isForecast) forecastColor else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        val minVal = points.minOf { minOf(it.value, it.lowBound) }
        val maxVal = points.maxOf { maxOf(it.value, it.highBound) }
        val span = max(maxVal - minVal, abs(maxVal) * 0.25).coerceAtLeast(1.0)
        val paddedMin = (minVal - span * 0.15).coerceAtLeast(0.0)
        val paddedMax = maxVal + span * 0.12
        val range = (paddedMax - paddedMin).coerceAtLeast(1.0)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width.toFloat()) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.lastIndex)
                            selectedIndex = idx
                        }
                    }
                    .pointerInput(points) {
                        detectHorizontalDragGestures { change, _ ->
                            val idx = ((change.position.x / size.width.toFloat()) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.lastIndex)
                            selectedIndex = idx
                        }
                    }
            ) {
                val padLeft = 8.dp.toPx()
                val padRight = 8.dp.toPx()
                val padTop = 12.dp.toPx()
                val padBottom = 16.dp.toPx()
                val w = size.width - padLeft - padRight
                val h = size.height - padTop - padBottom

                fun xFor(index: Int): Float {
                    return if (points.size == 1) padLeft + w / 2f
                    else padLeft + (index.toFloat() / (points.size - 1)) * w
                }

                fun yFor(v: Double): Float {
                    return padTop + (1f - ((v - paddedMin) / range).toFloat()) * h
                }

                // Horizontal grid lines
                repeat(4) { i ->
                    val y = padTop + (h / 3f) * i
                    drawLine(
                        color = gridColor,
                        start = Offset(padLeft, y),
                        end = Offset(padLeft + w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val firstForecastIdx = points.indexOfFirst { it.isForecast }
                val actualEnd = if (firstForecastIdx > 0) firstForecastIdx - 1 else points.lastIndex

                // Shaded confidence band for forecast region
                if (firstForecastIdx >= 0 && points.size > firstForecastIdx) {
                    val startIdx = (firstForecastIdx - 1).coerceAtLeast(0)
                    val bandPath = Path().apply {
                        moveTo(xFor(startIdx), yFor(points[startIdx].highBound))
                        for (i in startIdx + 1..points.lastIndex) {
                            lineTo(xFor(i), yFor(points[i].highBound))
                        }
                        for (i in points.lastIndex downTo startIdx) {
                            lineTo(xFor(i), yFor(points[i].lowBound))
                        }
                        close()
                    }
                    drawPath(
                        path = bandPath,
                        color = forecastColor.copy(alpha = 0.14f)
                    )
                }

                // Actual line & area fill
                if (actualEnd >= 0) {
                    val actualPath = Path().apply {
                        moveTo(xFor(0), yFor(points[0].value))
                        for (i in 1..actualEnd) {
                            lineTo(xFor(i), yFor(points[i].value))
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(actualPath)
                        lineTo(xFor(actualEnd), padTop + h)
                        lineTo(xFor(0), padTop + h)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(actualColor.copy(alpha = 0.20f), Color.Transparent),
                            startY = padTop,
                            endY = padTop + h
                        )
                    )
                    drawPath(
                        path = actualPath,
                        color = actualColor,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Forecast dashed line
                if (firstForecastIdx > 0) {
                    val forecastPath = Path().apply {
                        moveTo(xFor(firstForecastIdx - 1), yFor(points[firstForecastIdx - 1].value))
                        for (i in firstForecastIdx..points.lastIndex) {
                            lineTo(xFor(i), yFor(points[i].value))
                        }
                    }
                    drawPath(
                        path = forecastPath,
                        color = forecastColor,
                        style = Stroke(
                            width = 2.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )
                }

                // Selected indicator guide line
                selectedIndex?.let { sel ->
                    val sx = xFor(sel)
                    drawLine(
                        color = gridColor,
                        start = Offset(sx, padTop),
                        end = Offset(sx, padTop + h),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                }

                // Points
                points.forEachIndexed { idx, p ->
                    val c = if (p.isForecast) forecastColor else actualColor
                    val isSel = idx == selectedIndex
                    val center = Offset(xFor(idx), yFor(p.value))
                    if (isSel) {
                        drawCircle(color = c.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = center)
                        drawCircle(color = surfaceColor, radius = 5.5.dp.toPx(), center = center)
                        drawCircle(color = c, radius = 4.dp.toPx(), center = center)
                    } else {
                        drawCircle(color = c, radius = 3.dp.toPx(), center = center)
                    }
                }
            }
        }

        // X-axis edge labels
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (points.size >= 3) {
                Text(
                    text = points[points.size / 2].label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = points.last().label,
                style = MaterialTheme.typography.labelSmall,
                color = if (points.last().isForecast) forecastColor else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (points.last().isForecast) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun SegmentDonutChart(
    segments: List<SegmentInsight>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val palette = ForesightTheme.extendedColors.chartSeries
    val display = segments.take(5)
    val total = display.sumOf { it.totalValue }.coerceAtLeast(1.0)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(126.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                val stroke = 20.dp.toPx()
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(stroke / 2f, stroke / 2f)
                var startAngle = -90f
                display.forEachIndexed { idx, seg ->
                    val sweep = ((seg.totalValue / total) * 360f).toFloat().coerceAtLeast(4f)
                    drawArc(
                        color = palette[idx % palette.size],
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2.5f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = Formatters.compactNumber(total, currencySymbol),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            display.forEachIndexed { idx, seg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(palette[idx % palette.size])
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = seg.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = String.format("%.0f%%", seg.sharePercent),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun OpportunityBarChart(
    segments: List<SegmentInsight>,
    modifier: Modifier = Modifier
) {
    val ext = ForesightTheme.extendedColors
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        segments.take(6).forEach { seg ->
            val barColor = when (seg.tier) {
                OpportunityTier.STAR -> ext.positive
                OpportunityTier.RISING_BET -> MaterialTheme.colorScheme.tertiary
                OpportunityTier.CASH_COW -> MaterialTheme.colorScheme.primary
                OpportunityTier.WATCH -> ext.warning
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = seg.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${seg.opportunityScore}/100 · ${Formatters.signedPercent(seg.growthPercent)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = barColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(trackColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((seg.opportunityScore / 100f).coerceIn(0.06f, 1f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

@Composable
fun GrowthShareMatrix(
    segments: List<SegmentInsight>,
    modifier: Modifier = Modifier
) {
    val ext = ForesightTheme.extendedColors
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(12.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = size.width / 2f
                val midY = size.height / 2f

                // Quadrant soft tint
                drawRoundRect(
                    color = ext.positive.copy(alpha = 0.08f),
                    topLeft = Offset(midX, 0f),
                    size = Size(midX, midY),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = tertiaryColor.copy(alpha = 0.06f),
                    topLeft = Offset.Zero,
                    size = Size(midX, midY),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = ext.warning.copy(alpha = 0.06f),
                    topLeft = Offset(0f, midY),
                    size = Size(midX, midY),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                // Center axes
                drawLine(
                    color = borderColor,
                    start = Offset(midX, 0f),
                    end = Offset(midX, size.height),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
                drawLine(
                    color = borderColor,
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                val maxShare = (segments.maxOfOrNull { it.sharePercent } ?: 40.0).coerceAtLeast(30.0)
                val maxGrowth = (segments.maxOfOrNull { it.growthPercent } ?: 40.0).coerceAtLeast(30.0)
                val minGrowth = (segments.minOfOrNull { it.growthPercent } ?: -10.0).coerceAtMost(-15.0)
                val growthSpan = (maxGrowth - minGrowth).coerceAtLeast(20.0)

                segments.take(18).forEach { seg ->
                    val nx = (seg.sharePercent / maxShare).toFloat().coerceIn(0.08f, 0.92f)
                    val ny = (1f - ((seg.growthPercent - minGrowth) / growthSpan).toFloat()).coerceIn(0.08f, 0.92f)
                    val color = when (seg.tier) {
                        OpportunityTier.STAR -> ext.positive
                        OpportunityTier.RISING_BET -> tertiaryColor
                        OpportunityTier.CASH_COW -> primaryColor
                        OpportunityTier.WATCH -> ext.warning
                    }
                    val radius = (6.dp.toPx() + (seg.opportunityScore / 100f) * 6.dp.toPx())
                    val center = Offset(nx * size.width, ny * size.height)
                    drawCircle(color = color.copy(alpha = 0.25f), radius = radius + 4.dp.toPx(), center = center)
                    drawCircle(color = color, radius = radius, center = center)
                }
            }

            // Corner quadrant labels
            Text(
                text = "RISING BETS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = tertiaryColor,
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
            )
            Text(
                text = "STARS · SCALE",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = ext.positive,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
            )
            Text(
                text = "WATCH / PIVOT",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = ext.warning,
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
            )
            Text(
                text = "CASH COWS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = primaryColor,
                modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "← Lower Share",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Bubble size = Score",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Higher Share →",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SparklineChart(
    points: List<Double>,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isPositive) ForesightTheme.extendedColors.positive else ForesightTheme.extendedColors.negative
    if (points.size < 2) {
        Box(modifier = modifier.height(28.dp).width(64.dp))
        return
    }
    Canvas(modifier = modifier.height(28.dp).width(68.dp)) {
        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 1.0
        val span = (maxVal - minVal).coerceAtLeast(1.0)
        val path = Path().apply {
            points.forEachIndexed { idx, v ->
                val x = (idx.toFloat() / (points.size - 1)) * size.width
                val y = (1f - ((v - minVal) / span).toFloat()) * (size.height - 4f) + 2f
                if (idx == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
