package ir.behpay.ui.screens.growth.chart

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.behpay.core.datetime.toPersianDigits
import ir.behpay.ui.screens.growth.GrowthChartMetric
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun GrowthCanvasPlot(
    points: List<GrowthChartPoint>,
    metric: GrowthChartMetric,
    accentColor: Color,
    healthyRange: Pair<Float, Float>? = null,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
    selectedIndex: Int? = null,
    onSelectIndex: (Int?) -> Unit = {}
) {
    val textMeasurer = rememberTextMeasurer()
    val progressAnim = remember { Animatable(0f) }

    LaunchedEffect(points, metric) {
        progressAnim.snapTo(0f)
        progressAnim.animateTo(1f, animationSpec = tween(durationMillis = 650))
    }

    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val healthyZoneColor = Color(0xFF2E7D32).copy(alpha = 0.10f)
    val healthyLineColor = Color(0xFF2E7D32).copy(alpha = 0.40f)

    val labelTextStyle = remember(onSurfaceVariantColor) {
        TextStyle(
            color = onSurfaceVariantColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }

    val tooltipTitleStyle = remember(accentColor) {
        TextStyle(
            color = accentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }

    val tooltipSubStyle = remember(onSurfaceVariantColor) {
        TextStyle(
            color = onSurfaceVariantColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Normal
        )
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(vertical = 8.dp)
                .pointerInput(points, selectedIndex) {
                    detectTapGestures(
                        onTap = { offset ->
                            val leftPadding = 50.dp.toPx()
                            val rightPadding = 24.dp.toPx()
                            val chartWidth = size.width - leftPadding - rightPadding
                            val tapThreshold = 28.dp.toPx()

                            if (points.size >= 2) {
                                val stepX = chartWidth / (points.size - 1)
                                val closestIdx = points.indices.minByOrNull { i ->
                                    val px = leftPadding + i * stepX
                                    abs(px - offset.x)
                                }
                                if (closestIdx != null) {
                                    val px = leftPadding + closestIdx * stepX
                                    if (abs(px - offset.x) <= tapThreshold) {
                                        // Tapped on or near point -> toggle selection
                                        onSelectIndex(if (closestIdx == selectedIndex) null else closestIdx)
                                    } else {
                                        // Tapped away from any point -> dismiss tooltip
                                        onSelectIndex(null)
                                    }
                                } else {
                                    onSelectIndex(null)
                                }
                            } else if (points.size == 1) {
                                val centerX = size.width / 2f
                                if (abs(centerX - offset.x) <= tapThreshold) {
                                    onSelectIndex(if (selectedIndex == 0) null else 0)
                                } else {
                                    onSelectIndex(null)
                                }
                            }
                        }
                    )
                }
        ) {
            if (points.isEmpty()) return@Canvas

            val leftPadding = 50.dp.toPx()
            val rightPadding = 24.dp.toPx()
            val topPadding = 32.dp.toPx()
            val bottomPadding = 42.dp.toPx()

            val chartWidth = size.width - leftPadding - rightPadding
            val chartHeight = size.height - topPadding - bottomPadding

            if (points.size == 1) {
                drawSinglePointPlot(
                    point = points.first(),
                    metric = metric,
                    centerX = size.width / 2f,
                    centerY = size.height / 2f,
                    accentColor = accentColor,
                    surfaceColor = surfaceColor,
                    textMeasurer = textMeasurer,
                    tooltipTitleStyle = tooltipTitleStyle,
                    tooltipSubStyle = tooltipSubStyle,
                    isPersian = isPersian
                )
                return@Canvas
            }

            // Calculate min and max bounds for Y axis, incorporating both recorded values and age-specific healthy ranges
            val pointValues = points.map { it.value }
            var minY = pointValues.minOrNull() ?: 0f
            var maxY = pointValues.maxOrNull() ?: 100f

            for (pt in points) {
                pt.healthyRange?.let { (hMin, hMax) ->
                    if (hMin > 0f) minY = min(minY, hMin)
                    if (hMax > 0f) maxY = max(maxY, hMax)
                }
            }

            if (healthyRange != null) {
                minY = min(minY, healthyRange.first)
                maxY = max(maxY, healthyRange.second)
            }

            val yPadding = max((maxY - minY) * 0.18f, 1f)
            val effectiveMinY = minY - yPadding
            val effectiveMaxY = maxY + yPadding
            val ySpan = max(effectiveMaxY - effectiveMinY, 0.001f)

            fun valueToY(v: Float): Float {
                val ratio = (v - effectiveMinY) / ySpan
                return topPadding + (1f - ratio) * chartHeight
            }

            // 1. Draw Healthy Zone Band (Dynamic age-specific standard curve, or fallback static range)
            val hasPointRanges = points.any { it.healthyRange != null && it.healthyRange.first > 0f }
            val stepX = chartWidth / (points.size - 1)
            val animatedPoints = points.indices.map { i ->
                val px = leftPadding + i * stepX
                val targetPy = valueToY(points[i].value)
                val baseY = topPadding + chartHeight
                val currentPy = baseY - (baseY - targetPy) * progressAnim.value
                Offset(px, currentPy)
            }

            if (hasPointRanges) {
                val validIndices = points.indices.filter { points[it].healthyRange != null && points[it].healthyRange!!.first > 0 }
                if (validIndices.size >= 2) {
                    val zoneFillPath = Path()
                    val upperLinePath = Path()
                    val lowerLinePath = Path()

                    val firstIdx = validIndices.first()
                    val firstR = points[firstIdx].healthyRange!!
                    val firstPos = animatedPoints[firstIdx]
                    val firstTopY = valueToY(firstR.second)
                    val firstBotY = valueToY(firstR.first)

                    zoneFillPath.moveTo(firstPos.x, firstTopY)
                    upperLinePath.moveTo(firstPos.x, firstTopY)
                    lowerLinePath.moveTo(firstPos.x, firstBotY)

                    // Forward pass: Upper boundary curve
                    for (k in 0 until validIndices.size - 1) {
                        val i0 = validIndices[k]
                        val i1 = validIndices[k + 1]
                        val pos0 = animatedPoints[i0]
                        val pos1 = animatedPoints[i1]
                        val r0 = points[i0].healthyRange!!
                        val r1 = points[i1].healthyRange!!
                        val yTop0 = valueToY(r0.second)
                        val yTop1 = valueToY(r1.second)
                        val midX = (pos0.x + pos1.x) / 2f

                        zoneFillPath.cubicTo(midX, yTop0, midX, yTop1, pos1.x, yTop1)
                        upperLinePath.cubicTo(midX, yTop0, midX, yTop1, pos1.x, yTop1)
                    }

                    // Line to bottom of last point
                    val lastIdx = validIndices.last()
                    val lastR = points[lastIdx].healthyRange!!
                    val lastPos = animatedPoints[lastIdx]
                    val lastBotY = valueToY(lastR.first)
                    zoneFillPath.lineTo(lastPos.x, lastBotY)

                    // Backward pass: Lower boundary curve
                    for (k in validIndices.size - 1 downTo 1) {
                        val i1 = validIndices[k]
                        val i0 = validIndices[k - 1]
                        val pos1 = animatedPoints[i1]
                        val pos0 = animatedPoints[i0]
                        val r1 = points[i1].healthyRange!!
                        val r0 = points[i0].healthyRange!!
                        val yBot1 = valueToY(r1.first)
                        val yBot0 = valueToY(r0.first)
                        val midX = (pos1.x + pos0.x) / 2f

                        zoneFillPath.cubicTo(midX, yBot1, midX, yBot0, pos0.x, yBot0)
                    }
                    zoneFillPath.close()

                    // Lower line path from first to last
                    for (k in 0 until validIndices.size - 1) {
                        val i0 = validIndices[k]
                        val i1 = validIndices[k + 1]
                        val pos0 = animatedPoints[i0]
                        val pos1 = animatedPoints[i1]
                        val r0 = points[i0].healthyRange!!
                        val r1 = points[i1].healthyRange!!
                        val yBot0 = valueToY(r0.first)
                        val yBot1 = valueToY(r1.first)
                        val midX = (pos0.x + pos1.x) / 2f

                        lowerLinePath.cubicTo(midX, yBot0, midX, yBot1, pos1.x, yBot1)
                    }

                    drawPath(zoneFillPath, healthyZoneColor)

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    drawPath(upperLinePath, healthyLineColor, style = Stroke(width = 1.dp.toPx(), pathEffect = dashEffect))
                    drawPath(lowerLinePath, healthyLineColor, style = Stroke(width = 1.dp.toPx(), pathEffect = dashEffect))
                }
            } else if (healthyRange != null && healthyRange.first > 0 && healthyRange.second > 0) {
                // Fallback static band across chart
                val bandTopY = valueToY(healthyRange.second)
                val bandBottomY = valueToY(healthyRange.first)
                val bandHeight = bandBottomY - bandTopY
                if (bandHeight > 0) {
                    drawRoundRect(
                        color = healthyZoneColor,
                        topLeft = Offset(leftPadding, bandTopY),
                        size = Size(chartWidth, bandHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    val dashPathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    drawLine(
                        color = healthyLineColor,
                        start = Offset(leftPadding, bandTopY),
                        end = Offset(leftPadding + chartWidth, bandTopY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashPathEffect
                    )
                    drawLine(
                        color = healthyLineColor,
                        start = Offset(leftPadding, bandBottomY),
                        end = Offset(leftPadding + chartWidth, bandBottomY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = dashPathEffect
                    )
                }
            }

            // 2. Draw 4 Horizontal Grid Lines & Y-Axis Labels
            val gridCount = 4
            for (g in 0 until gridCount) {
                val ratio = g.toFloat() / (gridCount - 1)
                val gridVal = effectiveMinY + ratio * (effectiveMaxY - effectiveMinY)
                val gy = topPadding + (1f - ratio) * chartHeight

                drawLine(
                    color = outlineColor,
                    start = Offset(leftPadding, gy),
                    end = Offset(leftPadding + chartWidth, gy),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )

                val labelNum = ((gridVal * 10f).roundToInt() / 10f).toString()
                val labelStr = if (isPersian) labelNum.toPersianDigits() else labelNum
                val measured = textMeasurer.measure(text = labelStr, style = labelTextStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(leftPadding - measured.size.width - 6.dp.toPx(), gy - measured.size.height / 2f)
                )
            }

            // 3. Draw Smooth Spline (Cubic Bézier)
            val strokePath = Path()
            val fillPath = Path()

            strokePath.moveTo(animatedPoints.first().x, animatedPoints.first().y)
            fillPath.moveTo(animatedPoints.first().x, topPadding + chartHeight)
            fillPath.lineTo(animatedPoints.first().x, animatedPoints.first().y)

            for (i in 0 until animatedPoints.size - 1) {
                val p0 = animatedPoints[i]
                val p1 = animatedPoints[i + 1]
                val midX = (p0.x + p1.x) / 2f

                strokePath.cubicTo(
                    midX, p0.y,
                    midX, p1.y,
                    p1.x, p1.y
                )
                fillPath.cubicTo(
                    midX, p0.y,
                    midX, p1.y,
                    p1.x, p1.y
                )
            }

            fillPath.lineTo(animatedPoints.last().x, topPadding + chartHeight)
            fillPath.close()

            // Draw Area Gradient
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.28f),
                        accentColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = topPadding,
                    endY = topPadding + chartHeight
                )
            )

            // Draw Curve Stroke
            drawPath(
                path = strokePath,
                color = accentColor,
                style = Stroke(
                    width = 2.8.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // 4. Draw X-Axis Date Labels & Measurement Dots (with intelligent thinning to prevent collisions)
            val minDateLabelSpacingPx = 76.dp.toPx()
            val maxVisibleLabels = max(2, (chartWidth / minDateLabelSpacingPx).toInt())
            val visibleLabelIndices = mutableSetOf<Int>()
            visibleLabelIndices.add(0)
            visibleLabelIndices.add(points.size - 1)
            val totalSpan = points.size - 1
            if (totalSpan > 1 && points.size > maxVisibleLabels) {
                val stride = totalSpan.toDouble() / (maxVisibleLabels - 1)
                for (step in 1 until maxVisibleLabels - 1) {
                    val idx = (step * stride).roundToInt().coerceIn(1, points.size - 2)
                    visibleLabelIndices.add(idx)
                }
            } else {
                visibleLabelIndices.addAll(points.indices)
            }

            val dotRadius = when {
                points.size > 20 -> 2.5.dp.toPx()
                points.size > 10 -> 3.5.dp.toPx()
                else -> 4.5.dp.toPx()
            }
            val innerDotRadius = when {
                points.size > 20 -> 1.2.dp.toPx()
                points.size > 10 -> 1.6.dp.toPx()
                else -> 2.0.dp.toPx()
            }
            val dotStrokeWidth = when {
                points.size > 20 -> 1.2.dp.toPx()
                else -> 2.dp.toPx()
            }

            var lastDrawnLabelRightX = -Float.MAX_VALUE

            for (i in points.indices) {
                val pos = animatedPoints[i]

                // Subtle X-axis tick mark for each measurement point
                drawLine(
                    color = outlineColor,
                    start = Offset(pos.x, topPadding + chartHeight),
                    end = Offset(pos.x, topPadding + chartHeight + 4.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )

                // Date Label (thinned to avoid collisions when many points are recorded)
                if (i in visibleLabelIndices) {
                    val dateLabel = points[i].dateFormatted
                    val measuredDate = textMeasurer.measure(text = dateLabel, style = labelTextStyle)
                    val labelWidth = measuredDate.size.width.toFloat()

                    val rawLabelX = pos.x - labelWidth / 2f
                    val labelX = when (i) {
                        0 -> max(leftPadding - 8.dp.toPx(), rawLabelX)
                        points.size - 1 -> min(size.width - labelWidth - 4.dp.toPx(), rawLabelX)
                        else -> rawLabelX
                    }

                    if (labelX >= lastDrawnLabelRightX + 4.dp.toPx() || i == points.size - 1) {
                        drawText(
                            textLayoutResult = measuredDate,
                            topLeft = Offset(
                                labelX,
                                topPadding + chartHeight + 8.dp.toPx()
                            )
                        )
                        lastDrawnLabelRightX = labelX + labelWidth
                    }
                }

                // Measurement Dot on Curve
                // Outer circle ring
                drawCircle(
                    color = surfaceColor,
                    radius = dotRadius,
                    center = pos,
                    style = Fill
                )
                drawCircle(
                    color = accentColor,
                    radius = dotRadius,
                    center = pos,
                    style = Stroke(width = dotStrokeWidth)
                )
                // Inner center dot
                drawCircle(
                    color = accentColor,
                    radius = innerDotRadius,
                    center = pos,
                    style = Fill
                )
            }

            // 5. Interactive Scrubber & Floating Tooltip with Age-Specific Interval (shown only when a point is selected)
            val activeIdx = selectedIndex
            if (activeIdx != null && activeIdx in points.indices) {
                val activePoint = points[activeIdx]
                val activePos = animatedPoints[activeIdx]

                // Vertical dashed scrubber line
                drawLine(
                    color = accentColor.copy(alpha = 0.6f),
                    start = Offset(activePos.x, topPadding),
                    end = Offset(activePos.x, topPadding + chartHeight),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )

                // Highlight circle ring
                drawCircle(
                    color = accentColor.copy(alpha = 0.22f),
                    radius = 11.dp.toPx(),
                    center = activePos
                )
                drawCircle(
                    color = accentColor,
                    radius = 5.5.dp.toPx(),
                    center = activePos
                )
                drawCircle(
                    color = surfaceColor,
                    radius = 2.5.dp.toPx(),
                    center = activePos
                )

                // Render Floating Tooltip
                drawTooltip(
                    point = activePoint,
                    metric = metric,
                    anchor = activePos,
                    chartWidth = size.width,
                    chartHeight = size.height,
                    surfaceColor = surfaceColor,
                    accentColor = accentColor,
                    textMeasurer = textMeasurer,
                    tooltipTitleStyle = tooltipTitleStyle,
                    tooltipSubStyle = tooltipSubStyle,
                    isPersian = isPersian
                )
            }
        }
    }
}

private fun DrawScope.drawSinglePointPlot(
    point: GrowthChartPoint,
    metric: GrowthChartMetric,
    centerX: Float,
    centerY: Float,
    accentColor: Color,
    surfaceColor: Color,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    tooltipTitleStyle: TextStyle,
    tooltipSubStyle: TextStyle,
    isPersian: Boolean
) {
    // Large pulsating marker
    drawCircle(
        color = accentColor.copy(alpha = 0.18f),
        radius = 26.dp.toPx(),
        center = Offset(centerX, centerY)
    )
    drawCircle(
        color = surfaceColor,
        radius = 9.dp.toPx(),
        center = Offset(centerX, centerY)
    )
    drawCircle(
        color = accentColor,
        radius = 9.dp.toPx(),
        center = Offset(centerX, centerY),
        style = Stroke(width = 3.dp.toPx())
    )
    drawCircle(
        color = accentColor,
        radius = 4.dp.toPx(),
        center = Offset(centerX, centerY)
    )

    val dateAndAge = if (!point.ageText.isNullOrBlank()) "${point.dateFormatted} • ${point.ageText}" else point.dateFormatted
    val titleMeas = textMeasurer.measure(text = point.displayValue, style = tooltipTitleStyle)
    val subMeas = textMeasurer.measure(text = dateAndAge, style = tooltipSubStyle)

    val textY = centerY + 32.dp.toPx()
    drawText(
        textLayoutResult = titleMeas,
        topLeft = Offset(centerX - titleMeas.size.width / 2f, textY)
    )
    drawText(
        textLayoutResult = subMeas,
        topLeft = Offset(centerX - subMeas.size.width / 2f, textY + titleMeas.size.height + 2.dp.toPx())
    )

    if (point.healthyRange != null) {
        val (minH, maxH) = point.healthyRange
        val unit = if (isPersian) metric.unitFa() else metric.unitEn()
        val minStr = if (isPersian) minH.toString().toPersianDigits() else minH.toString()
        val maxStr = if (isPersian) maxH.toString().toPersianDigits() else maxH.toString()
        val intervalText = if (isPersian) "محدوده استاندارد این سن: $minStr تا $maxStr $unit" else "Standard for age: $minStr - $maxStr $unit"
        val rangeStyle = TextStyle(
            color = Color(0xFF2E7D32),
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium
        )
        val rangeMeas = textMeasurer.measure(text = intervalText, style = rangeStyle)
        drawText(
            textLayoutResult = rangeMeas,
            topLeft = Offset(centerX - rangeMeas.size.width / 2f, textY + titleMeas.size.height + subMeas.size.height + 4.dp.toPx())
        )
    }
}

private fun DrawScope.drawTooltip(
    point: GrowthChartPoint,
    metric: GrowthChartMetric,
    anchor: Offset,
    chartWidth: Float,
    chartHeight: Float,
    surfaceColor: Color,
    accentColor: Color,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    tooltipTitleStyle: TextStyle,
    tooltipSubStyle: TextStyle,
    isPersian: Boolean
) {
    val dateAndAge = if (!point.ageText.isNullOrBlank()) "${point.dateFormatted} • ${point.ageText}" else point.dateFormatted
    val titleMeas = textMeasurer.measure(text = point.displayValue, style = tooltipTitleStyle)
    val subMeas = textMeasurer.measure(text = dateAndAge, style = tooltipSubStyle)

    val rangeText: String? = point.healthyRange?.let { (minH, maxH) ->
        val unit = if (isPersian) metric.unitFa() else metric.unitEn()
        val minStr = if (isPersian) minH.toString().toPersianDigits() else minH.toString()
        val maxStr = if (isPersian) maxH.toString().toPersianDigits() else maxH.toString()
        if (isPersian) "محدوده مناسب این سن: $minStr تا $maxStr $unit" else "Healthy for age: $minStr - $maxStr $unit"
    }

    val rangeStyle = TextStyle(
        color = Color(0xFF2E7D32),
        fontSize = 8.5.sp,
        fontWeight = FontWeight.SemiBold
    )
    val rangeMeas = rangeText?.let { textMeasurer.measure(text = it, style = rangeStyle) }

    var contentW = max(titleMeas.size.width, subMeas.size.width).toFloat()
    if (rangeMeas != null) {
        contentW = max(contentW, rangeMeas.size.width.toFloat())
    }

    val boxPaddingX = 10.dp.toPx()
    val boxPaddingY = 6.dp.toPx()
    val boxWidth = contentW + boxPaddingX * 2
    var boxHeight = titleMeas.size.height + subMeas.size.height + boxPaddingY * 2 + 2.dp.toPx()
    if (rangeMeas != null) {
        boxHeight += rangeMeas.size.height + 2.dp.toPx()
    }

    // Determine X placement (prevent overflow left/right)
    var boxLeft = anchor.x - boxWidth / 2f
    if (boxLeft < 12.dp.toPx()) boxLeft = 12.dp.toPx()
    if (boxLeft + boxWidth > chartWidth - 12.dp.toPx()) {
        boxLeft = chartWidth - 12.dp.toPx() - boxWidth
    }

    // Determine Y placement (above point, or below if too close to top)
    var boxTop = anchor.y - boxHeight - 12.dp.toPx()
    if (boxTop < 6.dp.toPx()) {
        boxTop = anchor.y + 14.dp.toPx()
    }

    // Tooltip Container Background & Shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.08f),
        topLeft = Offset(boxLeft + 1.dp.toPx(), boxTop + 2.dp.toPx()),
        size = Size(boxWidth, boxHeight),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    )
    drawRoundRect(
        color = surfaceColor,
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxWidth, boxHeight),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
    )
    drawRoundRect(
        color = accentColor.copy(alpha = 0.35f),
        topLeft = Offset(boxLeft, boxTop),
        size = Size(boxWidth, boxHeight),
        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )

    // Draw Tooltip Text
    val titleX = boxLeft + (boxWidth - titleMeas.size.width) / 2f
    val titleY = boxTop + boxPaddingY
    drawText(
        textLayoutResult = titleMeas,
        topLeft = Offset(titleX, titleY)
    )

    val subX = boxLeft + (boxWidth - subMeas.size.width) / 2f
    val subY = titleY + titleMeas.size.height + 2.dp.toPx()
    drawText(
        textLayoutResult = subMeas,
        topLeft = Offset(subX, subY)
    )

    if (rangeMeas != null) {
        val rangeX = boxLeft + (boxWidth - rangeMeas.size.width) / 2f
        val rangeY = subY + subMeas.size.height + 2.dp.toPx()
        drawText(
            textLayoutResult = rangeMeas,
            topLeft = Offset(rangeX, rangeY)
        )
    }
}
