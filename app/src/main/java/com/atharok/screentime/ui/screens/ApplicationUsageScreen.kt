@file:OptIn(ExperimentalMaterial3Api::class)

package com.atharok.screentime.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.atharok.screentime.R
import com.atharok.screentime.domain.entities.Period
import com.atharok.screentime.domain.entities.UNCATEGORISED_LABEL
import com.atharok.screentime.domain.entities.usage.AppUsage
import com.atharok.screentime.domain.entities.usage.DeviceUsage
import com.atharok.screentime.domain.resources.Resource
import com.atharok.screentime.presentation.viewmodel.CategoryViewModel
import com.atharok.screentime.presentation.viewmodel.DeviceUsageViewModel
import com.atharok.screentime.ui.components.AppScaffold
import com.atharok.screentime.ui.components.LoadingDialog
import com.atharok.screentime.ui.components.NavigateUpAction
import com.atharok.screentime.ui.components.RefreshAction
import com.atharok.screentime.ui.components.SettingsAction
import com.atharok.screentime.ui.components.TemplateModalBottomSheet
import com.atharok.screentime.ui.components.TextNormal
import com.atharok.screentime.ui.components.TextSmall
import com.atharok.screentime.ui.views.PeriodSelector
import com.atharok.screentime.ui.views.TotalUsageView
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer

@Composable
fun ApplicationUsageScreen(
    viewModel: DeviceUsageViewModel,
    categoryViewModel: CategoryViewModel,
    appPackageName: String,
    navigateUp: () -> Unit,
    openSettingsScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deviceUsageResource: Resource<DeviceUsage<*>> by viewModel.getDeviceUsageFlow().collectAsStateWithLifecycle()
    val categoryByPackage: Map<String, String> by categoryViewModel.categoryByPackage.collectAsStateWithLifecycle()
    val availableCategories: List<String> by categoryViewModel.availableCategories.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel.periodState.value, viewModel.dayIndexState.intValue) {
        when (viewModel.periodState.value) {
            Period.WEEK -> viewModel.calculateWeekDeviceUsage(true)
            Period.DAY -> viewModel.calculateDayDeviceUsage(true)
        }
    }

    StatelessApplicationUsageScreen(
        period = viewModel.periodState.value,
        onPeriodChange = {
            viewModel.periodState.value = it
        },
        dayIndex = viewModel.dayIndexState.intValue,
        onDayIndexChange = {
            viewModel.dayIndexState.intValue = it
        },
        deviceUsageResource = deviceUsageResource,
        packageName = appPackageName,
        currentCategory = categoryByPackage[appPackageName] ?: UNCATEGORISED_LABEL,
        availableCategories = availableCategories,
        onCategorySelected = { category ->
            categoryViewModel.setCategory(appPackageName, category)
        },
        onAddCustomCategory = { name ->
            categoryViewModel.addCustomCategory(name)
        },
        navigateUp = navigateUp,
        openSettingsScreen = openSettingsScreen,
        refresh = {
            when (it) {
                Period.WEEK -> viewModel.calculateWeekDeviceUsage(false)
                Period.DAY -> viewModel.calculateDayDeviceUsage(false)
            }
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatelessApplicationUsageScreen(
    period: Period,
    onPeriodChange: (Period) -> Unit,
    dayIndex: Int,
    onDayIndexChange: (Int) -> Unit,
    packageName: String,
    currentCategory: String,
    availableCategories: List<String>,
    onCategorySelected: (String) -> Unit,
    onAddCustomCategory: (String) -> Unit,
    deviceUsageResource: Resource<DeviceUsage<*>>,
    navigateUp: () -> Unit,
    openSettingsScreen: () -> Unit,
    refresh: (Period) -> Unit,
    modifier: Modifier = Modifier,
    modelProducer: CartesianChartModelProducer = remember { CartesianChartModelProducer() }
) {
    var showCategoryPicker by remember { mutableStateOf(false) }
    var customCategoryInput by remember { mutableStateOf("") }

    ApplicationUsageScaffold(
        packageName = packageName,
        deviceUsageResource = deviceUsageResource,
        modifier = modifier,
        navigateUp = {
            NavigateUpAction(navigateUp)
        },
        topBarActions = {
            RefreshAction(refresh = { refresh(period) })
            SettingsAction(openSettingsScreen = openSettingsScreen)
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .fillMaxSize()
                .padding(innerPadding)
        ) {

            PeriodSelector(
                period = period,
                onPeriodChange = onPeriodChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(dimensionResource(id = R.dimen.padding_medium))
            )

            when (deviceUsageResource) {
                is Resource.Failure -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = dimensionResource(id = R.dimen.padding_medium))
                    ) {
                        TextSmall(text = stringResource(id = R.string.error_no_usage_data_was_found_for_this_application))
                    }
                }
                is Resource.Progress -> {
                    LoadingDialog(
                        title = stringResource(id = R.string.calculating),
                        message = stringResource(id = R.string.calculating_message)
                    )
                }
                is Resource.Success -> {
                    TotalUsageView(
                        period = period,
                        dayIndex = dayIndex,
                        onDayIndexChange = onDayIndexChange,
                        deviceUsage = deviceUsageResource.data,
                        appUsage = deviceUsageResource.data.getAppUsage(packageName),
                        modelProducer = modelProducer,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = dimensionResource(id = R.dimen.padding_medium))
                    )
                }
            }

            // Category section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = dimensionResource(id = R.dimen.padding_medium),
                        vertical = dimensionResource(id = R.dimen.padding_normal)
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.padding_normal))
            ) {
                TextNormal(
                    text = stringResource(id = R.string.category) + ":",
                    modifier = Modifier
                )
                FilterChip(
                    selected = true,
                    onClick = { showCategoryPicker = true },
                    label = {
                        TextNormal(text = currentCategory)
                    }
                )
            }
        }
    }

    if (showCategoryPicker) {
        TemplateModalBottomSheet(
            title = stringResource(id = R.string.select_category),
            icon = Icons.Outlined.Label,
            iconDescription = null,
            onDismissRequest = { showCategoryPicker = false }
        ) {
            availableCategories.forEach { cat ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onCategorySelected(cat)
                            showCategoryPicker = false
                        }
                        .padding(vertical = dimensionResource(id = R.dimen.padding_normal)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.padding_normal))
                ) {
                    RadioButton(
                        selected = cat == currentCategory,
                        onClick = {
                            onCategorySelected(cat)
                            showCategoryPicker = false
                        }
                    )
                    TextNormal(text = cat)
                }
            }

            // Add custom category row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(id = R.dimen.padding_medium)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimensionResource(id = R.dimen.padding_normal))
            ) {
                OutlinedTextField(
                    value = customCategoryInput,
                    onValueChange = { customCategoryInput = it },
                    label = { TextSmall(text = stringResource(id = R.string.custom_category_hint)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                TextButton(
                    onClick = {
                        val trimmed = customCategoryInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCustomCategory(trimmed)
                            onCategorySelected(trimmed)
                            customCategoryInput = ""
                            showCategoryPicker = false
                        }
                    }
                ) {
                    TextNormal(text = stringResource(id = R.string.add))
                }
            }
        }
    }
}

@Composable
private fun TotalUsageView(
    period: Period,
    dayIndex: Int,
    onDayIndexChange: (Int) -> Unit,
    deviceUsage: DeviceUsage<*>,
    appUsage: AppUsage,
    modelProducer: CartesianChartModelProducer,
    modifier: Modifier = Modifier
) {
    if (period == Period.WEEK) {
        TotalUsageView(
            period = period,
            totalTime = appUsage.getTotalTimeUsed(),
            averageTime = appUsage.getAverageTimeUsed(),
            timeIntervalStart = deviceUsage.timeIntervalStart,
            timeIntervalEnd = deviceUsage.timeIntervalEnd,
            modelProducer = modelProducer,
            chartValues = appUsage.getChartValues(),
            stackedData = null,
            dateOfLastRefresh = deviceUsage.dateOfLastRefresh,
            onBarTapped = null,
            modifier = modifier
        )
    } else {
        TotalUsageView(
            dayIndex = dayIndex,
            onDayIndexChange = onDayIndexChange,
            period = period,
            totalTime = appUsage.getTotalTimeUsed(),
            averageTime = appUsage.getAverageTimeUsed(),
            timestamp = deviceUsage.timeIntervalStart,
            modelProducer = modelProducer,
            chartValues = appUsage.getChartValues(),
            stackedData = null,
            dateOfLastRefresh = deviceUsage.dateOfLastRefresh,
            onBarTapped = null,
            modifier = modifier
        )
    }
}

@Composable
private fun ApplicationUsageScaffold(
    packageName: String,
    deviceUsageResource: Resource<DeviceUsage<*>>,
    modifier: Modifier = Modifier,
    navigateUp: @Composable () -> Unit = {},
    topBarActions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    if (deviceUsageResource is Resource.Success) {
        AppScaffold(
            title = deviceUsageResource.data.getAppUsage(packageName).appName,
            icon = deviceUsageResource.data.getAppUsage(packageName).appIcon,
            modifier = modifier,
            navigateUp = navigateUp,
            topBarActions = topBarActions,
            content = content
        )
    } else {
        AppScaffold(
            title = stringResource(id = R.string.app_name),
            modifier = modifier,
            navigateUp = navigateUp,
            topBarActions = topBarActions,
            content = content
        )
    }
}
