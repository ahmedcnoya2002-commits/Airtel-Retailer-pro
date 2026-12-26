package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import kotlin.math.abs
import kotlin.math.roundToInt

data class DonutSegment(
    val label: String,
    val count: Int,
    val color: Color,
)

@Composable
fun InteractiveTrendAreaChart(
    points: List<Pair<String, Float>>,
    unit: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val semantic = LocalSemanticColors.current
    val gridColor = semantic.chartGrid
    val surfaceColor = MaterialTheme.colorScheme.surface

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val progress = remember(points) { Animatable(0f) }

    LaunchedEffect(points) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        )
    }

    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selected = points[safeIndex]
    val minVal = (points.minOf { it.second } * 0.72f).coerceAtLeast(0f)
    val maxVal = (points.maxOf { it.second } * 1.15f).coerceAtLeast(minVal + 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Selected: ${selected.first}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${selected.second.roundToInt()} $unit",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                ),
                color = accentColor,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        val hPad = 18.dp.toPx()
                        val usableWidth = (size.width - hPad * 2).coerceAtLeast(1f)
                        val step = if (points.size > 1) usableWidth / (points.size - 1) else usableWidth
                        var nearest = 0
                        var bestDist = Float.MAX_VALUE
                        points.indices.forEach { idx ->
                            val x = hPad + idx * step
                            val d = abs(tapOffset.x - x)
                            if (d < bestDist) {
                                bestDist = d
                                nearest = idx
                            }
                        }
                        selectedIndex = nearest
                    }
                },
        ) {
            val hPad = 18.dp.toPx()
            val vTop = 14.dp.toPx()
            val vBottom = 16.dp.toPx()
            val chartW = (size.width - hPad * 2).coerceAtLeast(1f)
            val chartH = (size.height - vTop - vBottom).coerceAtLeast(1f)
            val stepX = if (points.size > 1) chartW / (points.size - 1) else chartW

            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            repeat(4) { i ->
                val y = vTop + (chartH / 3f) * i
                drawLine(
                    color = gridColor,
                    start = Offset(hPad, y),
                    end = Offset(size.width - hPad, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash,
                )
            }

            val coords = points.mapIndexed { idx, (_, value) ->
                val x = hPad + idx * stepX
                val norm = ((value - minVal) / (maxVal - minVal)).coerceIn(0f, 1f) * progress.value
                Offset(x, vTop + chartH * (1f - norm))
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 0 until coords.lastIndex) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val cpX = (p0.x + p1.x) / 2f
                    cubicTo(cpX, p0.y, cpX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, vTop + chartH)
                lineTo(coords.first().x, vTop + chartH)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.25f), accentColor.copy(alpha = 0.01f)),
                    startY = vTop,
                    endY = vTop + chartH,
                ),
            )

            drawPath(
                path = linePath,
                color = accentColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )

            val active = coords[safeIndex]
            drawLine(
                color = accentColor.copy(alpha = 0.35f),
                start = Offset(active.x, vTop),
                end = Offset(active.x, vTop + chartH),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dash,
            )

            coords.forEachIndexed { idx, pt ->
                if (idx == safeIndex) {
                    drawCircle(color = accentColor.copy(alpha = 0.22f), radius = 11.dp.toPx(), center = pt)
                    drawCircle(color = accentColor, radius = 5.5.dp.toPx(), center = pt)
                    drawCircle(color = surfaceColor, radius = 2.5.dp.toPx(), center = pt)
                } else {
                    drawCircle(color = surfaceColor, radius = 4.dp.toPx(), center = pt)
                    drawCircle(color = accentColor, radius = 4.dp.toPx(), center = pt, style = Stroke(width = 2.dp.toPx()))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEachIndexed { idx, (label, _) ->
                val isSel = idx == safeIndex
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedIndex = idx }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSel) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun StatusDonutChart(
    segments: List<DonutSegment>,
    centerValue: String,
    centerLabel: String,
    modifier: Modifier = Modifier,
) {
    val total = segments.sumOf { it.count }.coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val sweepAnim = remember(segments) { Animatable(0f) }

    LaunchedEffect(segments) {
        sweepAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(modifier = Modifier.size(128.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(128.dp)) {
                val strokeWidth = 17.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                var startAngle = -90f
                val gap = if (segments.count { it.count > 0 } > 1) 4f else 0f
                segments.filter { it.count > 0 }.forEach { seg ->
                    val rawSweep = (seg.count.toFloat() / total.toFloat()) * 360f
                    val drawSweep = ((rawSweep - gap).coerceAtLeast(1f)) * sweepAnim.value
                    drawArc(
                        color = seg.color,
                        startAngle = startAngle,
                        sweepAngle = drawSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                    startAngle += rawSweep
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = centerValue,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            segments.forEach { seg ->
                val pct = ((seg.count.toFloat() / total) * 100).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(seg.color),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = seg.label,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = "${seg.count} ($pct%)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun PipelineProgressRow(
    stageLabel: String,
    count: Int,
    total: Int,
    barColor: Color,
    modifier: Modifier = Modifier,
) {
    val safeTotal = total.coerceAtLeast(1)
    val fraction = (count.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val pct = (fraction * 100).roundToInt()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stageLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$count · $pct%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(if (count > 0) 0.05f else 0f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor),
            )
        }
    }
}

data class GroupedBarPoint(
    val label: String,
    val primaryValue: Int,
    val secondaryValue: Int,
    val fullLabel: String = label,
)

@Composable
fun GroupedBarComparisonChart(
    points: List<GroupedBarPoint>,
    primaryLabel: String,
    secondaryLabel: String,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) return
    val semantic = LocalSemanticColors.current
    val gridColor = semantic.chartGrid

    var selectedIndex by remember(points) { mutableIntStateOf(points.lastIndex) }
    val progress = remember(points) { Animatable(0f) }

    LaunchedEffect(points) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        )
    }

    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selected = points[safeIndex]
    val maxVal = points.maxOf { maxOf(it.primaryValue, it.secondaryValue) }.coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend + Selected day readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = selected.fullLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(primaryColor))
                    Text(
                        text = "${selected.primaryValue}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = primaryColor,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(secondaryColor))
                    Text(
                        text = "${selected.secondaryValue}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = secondaryColor,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegendItem(label = primaryLabel, color = primaryColor)
            ChartLegendItem(label = secondaryLabel, color = secondaryColor)
        }

        Spacer(modifier = Modifier.height(12.dp))

        val labelStride = when {
            points.size <= 7 -> 1
            points.size <= 14 -> 2
            else -> 5
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .pointerInput(points) {
                    detectTapGestures { tapOffset ->
                        val hPad = 8.dp.toPx()
                        val usableWidth = (size.width - hPad * 2).coerceAtLeast(1f)
                        val groupW = usableWidth / points.size
                        val tapped = ((tapOffset.x - hPad) / groupW).toInt().coerceIn(0, points.lastIndex)
                        selectedIndex = tapped
                    }
                },
        ) {
            val hPad = 8.dp.toPx()
            val vTop = 10.dp.toPx()
            val vBottom = 8.dp.toPx()
            val chartW = (size.width - hPad * 2).coerceAtLeast(1f)
            val chartH = (size.height - vTop - vBottom).coerceAtLeast(1f)
            val baseY = vTop + chartH

            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            repeat(4) { i ->
                val y = vTop + (chartH / 3f) * i
                drawLine(
                    color = gridColor,
                    start = Offset(hPad, y),
                    end = Offset(size.width - hPad, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash,
                )
            }

            val groupW = chartW / points.size
            val innerGap = if (points.size > 14) 1.5.dp.toPx() else 3.dp.toPx()
            val barW = ((groupW * 0.66f - innerGap) / 2f).coerceIn(2.dp.toPx(), 16.dp.toPx())
            val cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f)

            points.forEachIndexed { idx, pt ->
                val centerX = hPad + idx * groupW + groupW / 2f

                if (idx == safeIndex) {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = 0.08f),
                        topLeft = Offset(hPad + idx * groupW + 1.dp.toPx(), vTop - 4.dp.toPx()),
                        size = Size((groupW - 2.dp.toPx()).coerceAtLeast(1f), chartH + 8.dp.toPx()),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                }

                val h1 = ((pt.primaryValue.toFloat() / maxVal) * chartH * progress.value)
                    .coerceAtLeast(if (pt.primaryValue > 0) 4.dp.toPx() else 2.dp.toPx())
                val h2 = ((pt.secondaryValue.toFloat() / maxVal) * chartH * progress.value)
                    .coerceAtLeast(if (pt.secondaryValue > 0) 4.dp.toPx() else 2.dp.toPx())

                val alpha = if (idx == safeIndex) 1f else 0.72f

                drawRoundRect(
                    color = if (pt.primaryValue > 0) primaryColor.copy(alpha = alpha) else gridColor,
                    topLeft = Offset(centerX - innerGap / 2f - barW, baseY - h1),
                    size = Size(barW, h1),
                    cornerRadius = cornerRadius,
                )
                drawRoundRect(
                    color = if (pt.secondaryValue > 0) secondaryColor.copy(alpha = alpha) else gridColor,
                    topLeft = Offset(centerX + innerGap / 2f, baseY - h2),
                    size = Size(barW, h2),
                    cornerRadius = cornerRadius,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEachIndexed { idx, pt ->
                val showLabel = idx % labelStride == 0 || idx == points.lastIndex
                val isSel = idx == safeIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedIndex = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (showLabel || isSel) pt.label else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (isSel) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

