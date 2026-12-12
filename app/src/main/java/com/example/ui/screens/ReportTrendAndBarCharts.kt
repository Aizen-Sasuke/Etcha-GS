package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DayOfWeekStat
import com.example.ui.MonthlyTrendPoint
import com.example.ui.ThemeStyles
import com.example.ui.components.LocalEtchaPalette
import com.example.ui.components.LocalReducedMotion
import java.util.Locale
import kotlin.math.roundToInt

private val GRID_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
private val AVG_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)

@OptIn(ExperimentalTextApi::class)
@Composable
fun InteractiveMonthlyTrendChart(
    appFont: FontFamily,
    dataPoints: List<MonthlyTrendPoint>,
    lineColor: Color,
    textColor: Color,
    secondaryTextColor: Color,
    gridColor: Color,
    cardBgColor: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val textMeasurer = rememberTextMeasurer()
    val animatedProgress = remember(dataPoints) { Animatable(if (reducedMotion) 1f else 0f) }
    var selectedIndex by remember(dataPoints) { mutableStateOf<Int?>(null) }

    LaunchedEffect(dataPoints, reducedMotion) {
        if (reducedMotion) {
            animatedProgress.snapTo(1f)
        } else {
            animatedProgress.snapTo(0f)
            animatedProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }
    }

    val avgCount = remember(dataPoints) {
        if (dataPoints.isEmpty()) 0.0 else dataPoints.map { it.count }.average()
    }
    val inspectedPoint = selectedIndex?.let { dataPoints.getOrNull(it) }
    val palette = LocalEtchaPalette.current
    val headerAccent = remember(lineColor, cardBgColor, palette) {
        ThemeStyles.accentOnSurface(lineColor, palette.modalSurface, fallbackInk = textColor)
    }

    val axisStyle = remember(secondaryTextColor, appFont) {
        TextStyle(
            color = secondaryTextColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = appFont
        )
    }
    val reusableLinePath = remember { Path() }
    val reusableFillPath = remember { Path() }
    val coordinatesBuffer = remember(dataPoints.size) { Array(dataPoints.size) { Offset.Zero } }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val headerText = if (inspectedPoint != null) {
                "${inspectedPoint.fullMonthLabel} · ${inspectedPoint.count} logs"
            } else {
                "Tap or drag along curve to inspect · Avg ${String.format(Locale.US, "%.1f", avgCount)}/mo"
            }
            Text(
                text = headerText,
                fontFamily = appFont,
                fontSize = 11.5.sp,
                fontWeight = if (inspectedPoint != null) FontWeight.Bold else FontWeight.Normal,
                color = if (inspectedPoint != null) headerAccent else secondaryTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (inspectedPoint != null) {
                Text(
                    text = "Reset",
                    fontFamily = appFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryTextColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { selectedIndex = null }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .testTag("monthly_trend_chart")
                .pointerInput(dataPoints) {
                    if (dataPoints.isEmpty()) return@pointerInput
                    val leftMargin = 60f
                    val chartWidth = (size.width - leftMargin).coerceAtLeast(1f)
                    detectTapGestures { offset ->
                        val relX = ((offset.x - leftMargin) / chartWidth).coerceIn(0f, 1f)
                        val idx = (relX * (dataPoints.size - 1)).roundToInt().coerceIn(0, dataPoints.size - 1)
                        selectedIndex = if (selectedIndex == idx) null else idx
                    }
                }
                .pointerInput(dataPoints) {
                    if (dataPoints.isEmpty()) return@pointerInput
                    val leftMargin = 60f
                    val chartWidth = (size.width - leftMargin).coerceAtLeast(1f)
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val relX = ((change.position.x - leftMargin) / chartWidth).coerceIn(0f, 1f)
                        val idx = (relX * (dataPoints.size - 1)).roundToInt().coerceIn(0, dataPoints.size - 1)
                        selectedIndex = idx
                    }
                }
        ) {
            if (dataPoints.isEmpty()) return@Canvas

            val w = size.width
            val h = size.height
            val leftMargin = 60f
            val rightMargin = 18f
            val topMargin = 14f
            val bottomMargin = 44f
            val chartWidth = (w - leftMargin - rightMargin).coerceAtLeast(1f)
            val chartHeight = (h - topMargin - bottomMargin).coerceAtLeast(1f)

            val maxCountVal = (dataPoints.maxOfOrNull { it.count } ?: 5).coerceAtLeast(1)
            val yMaxVal = (((maxCountVal + 4) / 5) * 5).coerceAtLeast(5)
            val gridLinesCount = 4

            for (i in 0..gridLinesCount) {
                val yFactor = i.toFloat() / gridLinesCount.toFloat()
                val gridY = topMargin + chartHeight * yFactor
                drawLine(
                    color = gridColor.copy(alpha = 0.62f),
                    start = Offset(leftMargin, gridY),
                    end = Offset(w - rightMargin, gridY),
                    strokeWidth = 1.5f,
                    pathEffect = GRID_DASH_EFFECT
                )
                val yValText = (yMaxVal - (yMaxVal * yFactor).roundToInt()).toString()
                drawText(
                    textMeasurer = textMeasurer,
                    text = yValText,
                    style = axisStyle,
                    topLeft = Offset(4f, gridY - 14f)
                )
            }

            if (avgCount > 0.0) {
                val avgY = topMargin + chartHeight - (chartHeight * (avgCount.toFloat() / yMaxVal.toFloat())).coerceIn(0f, chartHeight)
                drawLine(
                    color = lineColor.copy(alpha = 0.55f),
                    start = Offset(leftMargin, avgY),
                    end = Offset(w - rightMargin, avgY),
                    strokeWidth = 2f,
                    pathEffect = AVG_DASH_EFFECT
                )
                val avgLayout = textMeasurer.measure("avg", axisStyle.copy(color = headerAccent, fontWeight = FontWeight.SemiBold))
                drawText(
                    textMeasurer = textMeasurer,
                    text = "avg",
                    style = axisStyle.copy(color = headerAccent, fontWeight = FontWeight.SemiBold),
                    topLeft = Offset(
                        (w - rightMargin - avgLayout.size.width).coerceAtLeast(leftMargin),
                        (avgY - avgLayout.size.height - 2f).coerceAtLeast(0f)
                    )
                )
            }

            val stepsX = chartWidth / (dataPoints.size - 1).coerceAtLeast(1)
            val baselineY = topMargin + chartHeight
            val progressVal = animatedProgress.value
            for (index in dataPoints.indices) {
                val dp = dataPoints[index]
                val scaleVal = dp.count.toFloat() / yMaxVal.toFloat()
                val targetY = baselineY - (chartHeight * scaleVal)
                val pointY = baselineY - (baselineY - targetY) * progressVal
                val pointX = leftMargin + (index * stepsX)
                coordinatesBuffer[index] = Offset(pointX, pointY)
            }

            val labelStride = (dataPoints.size / 6).coerceAtLeast(1)
            for (idx in coordinatesBuffer.indices) {
                val shouldDraw = dataPoints.size <= 7 || idx % labelStride == 0
                if (shouldDraw) {
                    val mText = dataPoints[idx].monthLabel
                    val layout = textMeasurer.measure(mText, axisStyle)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = mText,
                        style = axisStyle,
                        topLeft = Offset((coordinatesBuffer[idx].x - layout.size.width / 2f).coerceIn(leftMargin, w - layout.size.width), baselineY + 10f)
                    )
                }
            }

            reusableLinePath.reset()
            reusableFillPath.reset()
            for (idx in coordinatesBuffer.indices) {
                val p = coordinatesBuffer[idx]
                if (idx == 0) {
                    reusableLinePath.moveTo(p.x, p.y)
                    reusableFillPath.moveTo(p.x, baselineY)
                    reusableFillPath.lineTo(p.x, p.y)
                } else {
                    val prev = coordinatesBuffer[idx - 1]
                    val midX = (prev.x + p.x) / 2f
                    reusableLinePath.cubicTo(midX, prev.y, midX, p.y, p.x, p.y)
                    reusableFillPath.cubicTo(midX, prev.y, midX, p.y, p.x, p.y)
                }
                if (idx == coordinatesBuffer.lastIndex) {
                    reusableFillPath.lineTo(p.x, baselineY)
                    reusableFillPath.close()
                }
            }

            drawPath(
                path = reusableFillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = topMargin,
                    endY = baselineY
                )
            )

            drawPath(
                path = reusableLinePath,
                color = lineColor,
                style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            selectedIndex?.let { selIdx ->
                coordinatesBuffer.getOrNull(selIdx)?.let { selPt ->
                    drawLine(
                        color = lineColor.copy(alpha = 0.5f),
                        start = Offset(selPt.x, topMargin),
                        end = Offset(selPt.x, baselineY),
                        strokeWidth = 2f
                    )
                    drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 16f, center = selPt)
                }
            }

            for (idx in coordinatesBuffer.indices) {
                val point = coordinatesBuffer[idx]
                val isSelected = selectedIndex == idx
                drawCircle(color = lineColor, radius = if (isSelected) 9f else 6f, center = point)
                drawCircle(color = palette.modalSurface, radius = if (isSelected) 4.5f else 3f, center = point)
            }
        }
    }
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun InteractiveDayOfWeekBarChart(
    appFont: FontFamily,
    dataPoints: List<DayOfWeekStat>,
    primaryColor: Color,
    secondaryTextColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier,
    cardBgColor: Color = Color.Unspecified
) {
    val reducedMotion = LocalReducedMotion.current
    val palette = LocalEtchaPalette.current
    val textMeasurer = rememberTextMeasurer()
    val animatedProgress = remember(dataPoints) { Animatable(if (reducedMotion) 1f else 0f) }
    var selectedBarIndex by remember(dataPoints) { mutableStateOf<Int?>(null) }

    val summaryAccent = remember(primaryColor, cardBgColor, palette) {
        if (cardBgColor != Color.Unspecified) {
            ThemeStyles.accentOnSurface(primaryColor, cardBgColor.copy(alpha = 1f))
        } else {
            palette.accentOnSurface
        }
    }

    LaunchedEffect(dataPoints, reducedMotion) {
        if (reducedMotion) {
            animatedProgress.snapTo(1f)
        } else {
            animatedProgress.snapTo(0f)
            animatedProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
            )
        }
    }

    val peakIndex = remember(dataPoints) {
        dataPoints.indices.maxByOrNull { dataPoints[it].count } ?: -1
    }
    val inspectedIndex = selectedBarIndex ?: peakIndex.takeIf { it >= 0 && (dataPoints.getOrNull(it)?.count ?: 0) > 0 }
    val inspectedStat = inspectedIndex?.let { dataPoints.getOrNull(it) }
    val axisStyle = remember(secondaryTextColor, appFont) {
        TextStyle(
            color = secondaryTextColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = appFont
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val summary = if (inspectedStat != null) {
                if (selectedBarIndex != null) {
                    "${inspectedStat.dayName}: ${inspectedStat.count} logs"
                } else {
                    "Peak Day: ${inspectedStat.dayName} (${inspectedStat.count} logs)"
                }
            } else {
                "Tap any day bar to inspect"
            }
            Text(
                text = summary,
                fontFamily = appFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (inspectedStat != null) summaryAccent else secondaryTextColor
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(198.dp)
                .testTag("day_of_week_bar_chart")
                .pointerInput(dataPoints) {
                    if (dataPoints.isEmpty()) return@pointerInput
                    val leftMargin = 60f
                    val rightMargin = 12f
                    val chartWidth = (size.width - leftMargin - rightMargin).coerceAtLeast(1f)
                    detectTapGestures { offset ->
                        val stepX = chartWidth / dataPoints.size
                        val idx = ((offset.x - leftMargin) / stepX).toInt().coerceIn(0, dataPoints.lastIndex)
                        selectedBarIndex = if (selectedBarIndex == idx) null else idx
                    }
                }
        ) {
            if (dataPoints.isEmpty()) return@Canvas

            val w = size.width
            val h = size.height
            val leftMargin = 60f
            val rightMargin = 12f
            val topMargin = 28f
            val bottomMargin = 44f
            val chartWidth = (w - leftMargin - rightMargin).coerceAtLeast(1f)
            val chartHeight = (h - topMargin - bottomMargin).coerceAtLeast(1f)

            val maxCountVal = (dataPoints.maxOfOrNull { it.count } ?: 10).coerceAtLeast(1)
            val yMaxVal = (((maxCountVal + 4) / 5) * 5).coerceAtLeast(5)

            for (i in 0..4) {
                val yFactor = i.toFloat() / 4f
                val gridY = topMargin + chartHeight * yFactor
                drawLine(
                    color = gridColor.copy(alpha = 0.62f),
                    start = Offset(leftMargin, gridY),
                    end = Offset(w - rightMargin, gridY),
                    strokeWidth = 1.5f,
                    pathEffect = GRID_DASH_EFFECT
                )
                val yValText = (yMaxVal - (yMaxVal * yFactor).roundToInt()).toString()
                drawText(
                    textMeasurer = textMeasurer,
                    text = yValText,
                    style = axisStyle,
                    topLeft = Offset(4f, gridY - 14f)
                )
            }

            val stepX = chartWidth / dataPoints.size
            val barSpacingFactor = 0.34f
            val barWidth = stepX * (1f - barSpacingFactor)
            val baselineY = topMargin + chartHeight
            val progressVal = animatedProgress.value

            for (index in dataPoints.indices) {
                val dp = dataPoints[index]
                val barHeight = (dp.count.toFloat() / yMaxVal.toFloat() * chartHeight * progressVal).coerceAtLeast(0f)
                val barLeft = leftMargin + (index * stepX) + (stepX * barSpacingFactor / 2f)
                val barTop = baselineY - barHeight

                val isHighlighted = index == inspectedIndex
                val barColor = if (isHighlighted) primaryColor else primaryColor.copy(alpha = 0.48f)

                drawRoundRect(
                    color = gridColor.copy(alpha = 0.16f),
                    topLeft = Offset(barLeft, topMargin),
                    size = Size(barWidth, chartHeight),
                    cornerRadius = CornerRadius(10f, 10f)
                )

                if (barHeight > 0f) {
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(barLeft, barTop),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }

                if (dp.count > 0) {
                    val countStyle = axisStyle.copy(
                        color = if (isHighlighted) summaryAccent else secondaryTextColor,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 10.sp
                    )
                    val countLayout = textMeasurer.measure(dp.count.toString(), countStyle)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = dp.count.toString(),
                        style = countStyle,
                        topLeft = Offset(
                            barLeft + (barWidth - countLayout.size.width) / 2f,
                            (barTop - countLayout.size.height - 4f).coerceAtLeast(2f)
                        )
                    )
                }

                val dayLabelStyle = if (isHighlighted) {
                    axisStyle.copy(color = summaryAccent, fontWeight = FontWeight.Bold)
                } else {
                    axisStyle
                }
                val layout = textMeasurer.measure(dp.dayName, dayLabelStyle)
                drawText(
                    textMeasurer = textMeasurer,
                    text = dp.dayName,
                    style = dayLabelStyle,
                    topLeft = Offset(barLeft + (barWidth - layout.size.width) / 2f, baselineY + 10f)
                )
            }
        }
    }
}
