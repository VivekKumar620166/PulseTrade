package com.vivek.pulsetrade.features.chart.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.vivek.pulsetrade.core.utils.constants.AppConstants
import com.vivek.pulsetrade.core.utils.theme.AppThemeTokens
import com.vivek.pulsetrade.domain.model.CandlePoint
import kotlinx.collections.immutable.ImmutableList

@Composable
fun PulsePriceChartCanvas(
    points: ImmutableList<CandlePoint>,
    isPositiveTrend: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = AppThemeTokens.colors
    val dimens = AppThemeTokens.dimens
    val lineColor = if (isPositiveTrend) colors.bullGreen else colors.bearRed
    val gridColor = colors.border.copy(alpha = AppConstants.Chart.GRID_ALPHA)
    val linePath = remember { Path() }
    val fillPath = remember { Path() }
    val dashEffect = remember {
        PathEffect.dashPathEffect(
            floatArrayOf(AppConstants.Chart.DASH_ON_PX, AppConstants.Chart.DASH_OFF_PX),
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(dimens.chartHeight),
    ) {
        if (points.size < AppConstants.Chart.MIN_RENDER_POINTS) return@Canvas

        var minPrice = Double.MAX_VALUE
        var maxPrice = Double.MIN_VALUE
        for (point in points) {
            if (point.low < minPrice) minPrice = point.low
            if (point.high > maxPrice) maxPrice = point.high
        }
        val range = (maxPrice - minPrice).coerceAtLeast(AppConstants.Database.QUANTITY_EPSILON)
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        linePath.reset()
        fillPath.reset()

        val verticalPad = dimens.spaceMd.toPx()
        val drawableHeight = (size.height - verticalPad * 2f).coerceAtLeast(1f)

        for (division in 1 until AppConstants.Chart.GRID_LINE_DIVISIONS) {
            val y = verticalPad + drawableHeight * (division.toFloat() / AppConstants.Chart.GRID_LINE_DIVISIONS)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = dimens.borderStroke.toPx(),
                pathEffect = dashEffect,
            )
        }

        points.forEachIndexed { index, point ->
            val x = index * stepX
            val normalizedY = ((point.close - minPrice) / range).toFloat()
            val y = verticalPad + drawableHeight * (1f - normalizedY)

            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (index == points.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
                drawCircle(
                    color = lineColor,
                    radius = dimens.chartDotRadius.toPx(),
                    center = Offset(x, y),
                )
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = AppConstants.Chart.FILL_TOP_ALPHA),
                    Color.Transparent,
                ),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = dimens.chartStrokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}
