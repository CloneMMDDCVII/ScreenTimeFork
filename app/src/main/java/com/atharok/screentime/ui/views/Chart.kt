package com.atharok.screentime.ui.views

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.atharok.screentime.common.utils.CategoryColorPalette
import com.atharok.screentime.common.utils.DateTimeUtils
import com.atharok.screentime.domain.entities.Period
import com.atharok.screentime.domain.entities.usage.StackedChartData
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisGuidelineComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLabelComponent
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberAxisLineComponent
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.vicoTheme
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import com.patrykandpatrick.vico.compose.cartesian.axis.Axis
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.columnSeries
import com.patrykandpatrick.vico.compose.cartesian.decoration.HorizontalLine
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.component.TextComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import kotlin.math.floor

private const val Y_AXIS_WIDTH_DP = 56f

@Composable
fun Chart(
    period: Period,
    data: Map<String, Float>,
    modelProducer: CartesianChartModelProducer,
    modifier: Modifier = Modifier,
    stackedData: StackedChartData? = null,
    onBarTapped: ((Int) -> Unit)? = null
) {
    val bottomAxisLabelListKey = remember { ExtraStore.Key<List<String>>() }

    LaunchedEffect(data, stackedData) {
        modelProducer.runTransaction {
            if (stackedData != null) {
                columnSeries {
                    stackedData.series.values.forEach { series(it) }
                }
                extras { it[bottomAxisLabelListKey] = stackedData.labels }
            } else {
                columnSeries { series(data.values) }
                extras { it[bottomAxisLabelListKey] = data.keys.toList() }
            }
        }
    }

    val numBars = stackedData?.labels?.size ?: data.size
    val density = LocalDensity.current

    val tapModifier = if (onBarTapped != null) {
        Modifier.pointerInput(numBars) {
            detectTapGestures { offset ->
                val yAxisWidthPx = with(density) { Y_AXIS_WIDTH_DP.dp.toPx() }
                val effectiveWidth = size.width - yAxisWidthPx
                val effectiveX = offset.x - yAxisWidthPx
                if (effectiveX >= 0f && effectiveWidth > 0f) {
                    val index = (effectiveX / effectiveWidth * numBars).toInt().coerceIn(0, numBars - 1)
                    onBarTapped(index)
                }
            }
        }
    } else Modifier

    val bottomAxis = when (period) {
        Period.WEEK -> rememberBottomAxisDefault(
            valueFormatter = remember {
                { cartesianMeasuringContext, x, _ ->
                    val xInt = x.toInt()
                    cartesianMeasuringContext.model.extraStore.getOrNull(bottomAxisLabelListKey)?.getOrNull(xInt) ?: "$xInt"
                }
            },
            itemPlacer = HorizontalAxis.ItemPlacer.aligned(addExtremeLabelPadding = true)
        )
        Period.DAY -> rememberBottomAxisDefault(
            valueFormatter = remember {
                { cartesianMeasuringContext, x, _ ->
                    val xInt = x.toInt()
                    if (xInt % 4 == 0) cartesianMeasuringContext.model.extraStore.getOrNull(bottomAxisLabelListKey)?.getOrNull(xInt) ?: "$xInt" else ""
                }
            },
            itemPlacer = HorizontalAxis.ItemPlacer.aligned(spacing = { 4 }, addExtremeLabelPadding = true)
        )
    }

    Box(modifier = modifier.then(tapModifier)) {
        StatelessChart(
            data = data,
            stackedData = stackedData,
            bottomAxis = bottomAxis,
            modelProducer = modelProducer
        )
    }
}

@Composable
private fun StatelessChart(
    data: Map<String, Float>,
    stackedData: StackedChartData?,
    bottomAxis: Axis<Axis.Position.Horizontal.Bottom>,
    modelProducer: CartesianChartModelProducer
) {
    ProvideVicoTheme(theme = rememberM3VicoTheme()) {
        val columnLayer = if (stackedData != null) {
            rememberColumnCartesianLayer(
                columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                    stackedData.series.keys.map { cat ->
                        rememberLineComponent(
                            fill = Fill(CategoryColorPalette.colorForCategory(cat)),
                            thickness = 16.dp,
                            shape = RectangleShape
                        )
                    }
                ),
                mergeMode = { ColumnCartesianLayer.MergeMode.Stack }
            )
        } else {
            rememberColumnCartesianLayer(
                columnProvider = ColumnCartesianLayer.ColumnProvider.series(
                    vicoTheme.columnCartesianLayerColors.map { color ->
                        rememberLineComponent(
                            fill = Fill(color),
                            thickness = 4.dp,
                            shape = CircleShape
                        )
                    }
                )
            )
        }

        val decorations = if (stackedData == null) {
            listOf(
                HorizontalLine(
                    y = { (data.values.sum() / data.values.size.coerceAtLeast(1)).toDouble() },
                    line = LineComponent(
                        fill = Fill(MaterialTheme.colorScheme.tertiary),
                        shape = CircleShape
                    )
                )
            )
        } else emptyList()

        CartesianChartHost(
            chart = rememberCartesianChart(
                columnLayer,
                startAxis = VerticalAxis.rememberStart(
                    line = rememberAxisLineComponentDefault(),
                    label = rememberAxisLabelComponentDefault(),
                    tick = rememberAxisTickGuidelineComponentDefault(),
                    guideline = rememberAxisGuidelineComponentDefault(),
                    valueFormatter = remember {
                        { _, y: Double, _ -> DateTimeUtils.formatToHoursMinutes(y.toFloat()) }
                    },
                    itemPlacer = VerticalAxis.ItemPlacer.step(
                        step = {
                            val max = data.values.maxOrNull() ?: 0f
                            (if (max >= 1f) 0.25f + floor(max) * 0.25f else 1f / 60f).toDouble()
                        }
                    )
                ),
                bottomAxis = bottomAxis,
                decorations = decorations
            ),
            modelProducer = modelProducer,
            scrollState = rememberVicoScrollState(false),
        )
    }
}

// ---- Axis helpers ----

@Composable
private fun rememberBottomAxisDefault(
    valueFormatter: CartesianValueFormatter = remember { CartesianValueFormatter.decimal() },
    itemPlacer: HorizontalAxis.ItemPlacer = remember { HorizontalAxis.ItemPlacer.aligned() },
): HorizontalAxis<Axis.Position.Horizontal.Bottom> = HorizontalAxis.rememberBottom(
    line = rememberAxisLineComponentDefault(),
    label = rememberAxisLabelComponentDefault(),
    tick = rememberAxisTickGuidelineComponentDefault(),
    guideline = rememberAxisGuidelineComponentDefault(),
    valueFormatter = valueFormatter,
    itemPlacer = itemPlacer
)

@Composable
private fun rememberAxisLabelComponentDefault(): TextComponent = rememberAxisLabelComponent(
    style = TextStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
)

@Composable
private fun rememberAxisLineComponentDefault(): LineComponent = rememberAxisLineComponent(
    fill = Fill(MaterialTheme.colorScheme.outline)
)

@Composable
private fun rememberAxisTickGuidelineComponentDefault(): LineComponent = rememberAxisGuidelineComponent(
    fill = Fill(MaterialTheme.colorScheme.outline)
)

@Composable
private fun rememberAxisGuidelineComponentDefault(): LineComponent = rememberAxisGuidelineComponent(
    fill = Fill(MaterialTheme.colorScheme.outlineVariant)
)
