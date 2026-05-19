package com.atharok.screentime.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atharok.screentime.R
import com.atharok.screentime.common.utils.CategoryColorPalette
import com.atharok.screentime.common.utils.DateTimeUtils
import com.atharok.screentime.common.utils.NUMBER_OF_DAYS
import com.atharok.screentime.domain.entities.Period
import com.atharok.screentime.domain.entities.UNCATEGORISED_LABEL
import com.atharok.screentime.domain.entities.usage.DeviceUsage
import com.atharok.screentime.domain.entities.usage.StackedChartData
import com.atharok.screentime.domain.resources.Resource
import com.atharok.screentime.presentation.viewmodel.CategoryViewModel
import com.atharok.screentime.presentation.viewmodel.DeviceUsageViewModel
import com.atharok.screentime.ui.components.AppScaffold
import com.atharok.screentime.ui.components.ApplicationIcon
import com.atharok.screentime.ui.components.LoadingDialog
import com.atharok.screentime.ui.components.RefreshAction
import com.atharok.screentime.ui.components.SettingsAction
import com.atharok.screentime.ui.components.TextLarge
import com.atharok.screentime.ui.components.TextNormal
import com.atharok.screentime.ui.components.TextNormalSecondary
import com.atharok.screentime.ui.components.TextSmall
import com.atharok.screentime.ui.views.PeriodSelector
import com.atharok.screentime.ui.views.TotalUsageView
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer

@Composable
fun DeviceUsageScreen(
    viewModel: DeviceUsageViewModel,
    categoryViewModel: CategoryViewModel,
    openApplicationUsageScreen: (appPackageName: String) -> Unit,
    openSettingsScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deviceUsageResource: Resource<DeviceUsage<*>> by viewModel.getDeviceUsageFlow().collectAsStateWithLifecycle()
    val categoryByPackage: Map<String, String> by categoryViewModel.categoryByPackage.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel.periodState.value, viewModel.dayIndexState.intValue) {
        when (viewModel.periodState.value) {
            Period.WEEK -> viewModel.calculateWeekDeviceUsage(true)
            Period.DAY -> viewModel.calculateDayDeviceUsage(true)
        }
    }

    val stackedData: StackedChartData? = if (deviceUsageResource is Resource.Success) {
        (deviceUsageResource as Resource.Success<DeviceUsage<*>>).data.getStackedChartData(categoryByPackage)
    } else null

    StatelessDeviceUsageScreen(
        period = viewModel.periodState.value,
        onPeriodChange = {
            viewModel.periodState.value = it
        },
        dayIndex = viewModel.dayIndexState.intValue,
        onDayIndexChange = {
            viewModel.dayIndexState.intValue = it
        },
        deviceUsageResource = deviceUsageResource,
        categoryByPackage = categoryByPackage,
        stackedData = stackedData,
        openApplicationUsageScreen = openApplicationUsageScreen,
        openSettingsScreen = openSettingsScreen,
        refresh = {
            when (it) {
                Period.WEEK -> viewModel.calculateWeekDeviceUsage(false)
                Period.DAY -> viewModel.calculateDayDeviceUsage(false)
            }
        },
        onWeekBarTapped = { barIndex ->
            viewModel.periodState.value = Period.DAY
            viewModel.dayIndexState.intValue = barIndex + (NUMBER_OF_DAYS - 8)
        },
        modifier = modifier
    )
}

@Composable
private fun StatelessDeviceUsageScreen(
    period: Period,
    onPeriodChange: (Period) -> Unit,
    dayIndex: Int,
    onDayIndexChange: (Int) -> Unit,
    deviceUsageResource: Resource<DeviceUsage<*>>,
    categoryByPackage: Map<String, String>,
    stackedData: StackedChartData?,
    openApplicationUsageScreen: (appPackageName: String) -> Unit,
    openSettingsScreen: () -> Unit,
    refresh: (Period) -> Unit,
    onWeekBarTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
    modelProducer: CartesianChartModelProducer = remember { CartesianChartModelProducer() }
) {
    AppScaffold(
        title = stringResource(id = R.string.app_name),
        modifier = modifier,
        topBarActions = {
            RefreshAction(refresh = { refresh(period) })
            SettingsAction(openSettingsScreen = openSettingsScreen)
        }
    ) { innerPadding ->
        PortraitDeviceUsageScreen(
            period = period,
            onPeriodChange = onPeriodChange,
            dayIndex = dayIndex,
            onDayIndexChange = onDayIndexChange,
            deviceUsageResource = deviceUsageResource,
            categoryByPackage = categoryByPackage,
            stackedData = stackedData,
            openApplicationUsageScreen = openApplicationUsageScreen,
            innerPadding = innerPadding,
            modelProducer = modelProducer,
            onWeekBarTapped = onWeekBarTapped
        )
    }
}

@Composable
private fun PortraitDeviceUsageScreen(
    period: Period,
    onPeriodChange: (Period) -> Unit,
    dayIndex: Int,
    onDayIndexChange: (Int) -> Unit,
    deviceUsageResource: Resource<DeviceUsage<*>>,
    categoryByPackage: Map<String, String>,
    stackedData: StackedChartData?,
    openApplicationUsageScreen: (appPackageName: String) -> Unit,
    innerPadding: PaddingValues,
    modelProducer: CartesianChartModelProducer,
    onWeekBarTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var tappedBarIndex by remember { mutableStateOf<Int?>(null) }
    var showLegendPopup by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier,
        contentPadding = innerPadding
    ) {

        item {
            PeriodSelector(
                period = period,
                onPeriodChange = onPeriodChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(dimensionResource(id = R.dimen.padding_medium))
            )
        }

        when (deviceUsageResource) {
            is Resource.Failure -> {
                item {
                    FailureView(deviceUsageResource.throwable.toString())
                }
            }
            is Resource.Progress -> {
                item {
                    LoadingDialog(
                        title = stringResource(id = R.string.calculating),
                        message = stringResource(id = R.string.calculating_message)
                    )
                }
            }
            is Resource.Success -> {
                val deviceUsage: DeviceUsage<*> = deviceUsageResource.data

                item {
                    TotalUsageView(
                        period = period,
                        dayIndex = dayIndex,
                        onDayIndexChange = onDayIndexChange,
                        deviceUsage = deviceUsage,
                        stackedData = stackedData,
                        modelProducer = modelProducer,
                        onWeekBarTapped = onWeekBarTapped,
                        onDayBarTapped = { barIndex ->
                            tappedBarIndex = barIndex
                            showLegendPopup = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = dimensionResource(id = R.dimen.padding_medium))
                    )
                }

                items(deviceUsage.appUsageList) { appUsage ->
                    ApplicationUsageItem(
                        packageName = appUsage.packageName,
                        appName = appUsage.appName,
                        appIcon = appUsage.appIcon,
                        timeUsed = appUsage.getTotalTimeUsed(),
                        percentUsed = appUsage.getPercentUsed(deviceUsage.getTotalTimeUsed()),
                        categoryByPackage = categoryByPackage,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable {
                                openApplicationUsageScreen(appUsage.packageName)
                            }
                            .padding(dimensionResource(id = R.dimen.padding_large))
                    )
                }
            }
        }
    }

    if (showLegendPopup && tappedBarIndex != null && stackedData != null) {
        val barIdx = tappedBarIndex!!
        val barLabel = stackedData.labels.getOrElse(barIdx) { "$barIdx" }
        val entries = stackedData.series.entries.mapNotNull { (cat, values) ->
            val v = values.getOrElse(barIdx) { 0f }
            if (v > 0f) cat to v else null
        }
        val total = entries.sumOf { it.second.toDouble() }.toFloat()

        CategoryBreakdownDialog(
            title = barLabel,
            entries = entries,
            total = total,
            onDismiss = { showLegendPopup = false }
        )
    }
}

@Composable
private fun CategoryBreakdownDialog(
    title: String,
    entries: List<Pair<String, Float>>,
    total: Float,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            TextLarge(
                text = title,
                maxLines = Int.MAX_VALUE
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.padding_normal))
            ) {
                if (entries.isEmpty()) {
                    TextNormal(text = stringResource(id = R.string.uncategorised))
                } else {
                    entries.forEach { (cat, value) ->
                        val pct = if (total > 0f) (value / total * 100f).toInt() else 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.padding_small))
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(
                                        color = CategoryColorPalette.colorForCategory(cat),
                                        shape = CircleShape
                                    )
                            )
                            TextNormal(
                                text = "$cat: ${DateTimeUtils.formatToHoursMinutes(value)} ($pct%)",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                TextNormal(text = stringResource(id = R.string.close))
            }
        }
    )
}

@Composable
private fun FailureView(exceptionMessage: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = dimensionResource(id = R.dimen.padding_medium))
    ) {
        TextNormal(text = stringResource(id = R.string.error_failed_to_retrieve_usage_data))
        TextSmall(text = exceptionMessage)
    }
}

@Composable
private fun TotalUsageView(
    period: Period,
    dayIndex: Int,
    onDayIndexChange: (Int) -> Unit,
    deviceUsage: DeviceUsage<*>,
    stackedData: StackedChartData?,
    modelProducer: CartesianChartModelProducer,
    onWeekBarTapped: (Int) -> Unit,
    onDayBarTapped: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (period == Period.WEEK) {
        TotalUsageView(
            period = period,
            totalTime = deviceUsage.getTotalTimeUsed(),
            averageTime = deviceUsage.getAverageTimeUsed(),
            timeIntervalStart = deviceUsage.timeIntervalStart,
            timeIntervalEnd = deviceUsage.timeIntervalEnd,
            modelProducer = modelProducer,
            chartValues = deviceUsage.getChartValues(),
            stackedData = stackedData,
            dateOfLastRefresh = deviceUsage.dateOfLastRefresh,
            onBarTapped = onWeekBarTapped,
            modifier = modifier
        )
    } else {
        TotalUsageView(
            dayIndex = dayIndex,
            onDayIndexChange = onDayIndexChange,
            period = period,
            totalTime = deviceUsage.getTotalTimeUsed(),
            averageTime = deviceUsage.getAverageTimeUsed(),
            timestamp = deviceUsage.timeIntervalStart,
            modelProducer = modelProducer,
            chartValues = deviceUsage.getChartValues(),
            stackedData = stackedData,
            dateOfLastRefresh = deviceUsage.dateOfLastRefresh,
            onBarTapped = onDayBarTapped,
            modifier = modifier
        )
    }
}

@Composable
private fun ApplicationUsageItem(
    packageName: String,
    appName: String,
    appIcon: Drawable?,
    timeUsed: Long,
    percentUsed: Float,
    categoryByPackage: Map<String, String>,
    modifier: Modifier = Modifier
) {
    if (timeUsed > 0) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.padding_medium))
        ) {
            val categoryName = categoryByPackage[packageName] ?: UNCATEGORISED_LABEL
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(
                        color = CategoryColorPalette.colorForCategory(categoryName),
                        shape = CircleShape
                    )
            )

            ApplicationIcon(
                drawable = appIcon,
                contentDescription = appName,
                modifier = Modifier.size(dimensionResource(id = R.dimen.icon_large_size))
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextNormal(
                        text = appName,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    TextNormal(
                        text = DateTimeUtils.formatToDuration(timeUsed),
                        maxLines = 1
                    )
                }

                TextNormalSecondary(
                    text = packageName,
                    maxLines = 1
                )

                LinearProgressIndicator(
                    progress = { percentUsed },
                    modifier = Modifier
                        .padding(top = dimensionResource(id = R.dimen.linear_progress_indicator_height))
                        .fillMaxWidth()
                        .height(dimensionResource(id = R.dimen.linear_progress_indicator_height))
                        .clip(CircleShape),
                    drawStopIndicator = {}
                )
            }
        }
    }
}
