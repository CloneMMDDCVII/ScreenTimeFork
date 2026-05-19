package com.atharok.screentime.domain.entities.usage

import com.atharok.screentime.common.extensions.safeDivideBy
import com.atharok.screentime.common.utils.DateTimeUtils
import com.atharok.screentime.domain.entities.OTHERS_THRESHOLD_DEFAULT
import com.atharok.screentime.domain.entities.UNCATEGORISED_LABEL
import kotlin.math.roundToLong

class DailyDeviceUsage(
    usages: Map<String, DailyAppUsage>,
    timeInterval: Pair<Long, Long>,
    dateOfLastRefresh: String,
    private val totalDeviceUsageByHour: Array<Long>
) : DeviceUsage<DailyAppUsage>(usages, timeInterval, dateOfLastRefresh) {

    private val _totalTimeUsed: Long = totalDeviceUsageByHour.sum()

    private val _averageTimeUsed: Long =
        _totalTimeUsed.safeDivideBy(totalDeviceUsageByHour.size).roundToLong()

    private val _chartValues: Map<String, Float> = totalDeviceUsageByHour
        .mapIndexed { index, hourTimestamp ->
            DateTimeUtils.formatToHour(index) to DateTimeUtils.convertToHourFloat(hourTimestamp)
        }.toMap()

    override fun getTotalTimeUsed(): Long = _totalTimeUsed
    override fun getAverageTimeUsed(): Long = _averageTimeUsed
    override fun getChartValues(): Map<String, Float> = _chartValues

    override fun getStackedChartData(
        categoryByPackage: Map<String, String>,
        othersThreshold: Float
    ): StackedChartData {
        val labels = totalDeviceUsageByHour.indices.map { DateTimeUtils.formatToHour(it) }

        val slotCategoryValues: List<MutableMap<String, Float>> = List(totalDeviceUsageByHour.size) { mutableMapOf() }

        totalDeviceUsageByHour.indices.forEach { hourIdx ->
            usages.forEach { (packageName, appUsage) ->
                val appHourMs = appUsage.durations.getOrNull(hourIdx) ?: 0L
                if (appHourMs > 0L) {
                    val cat = categoryByPackage[packageName] ?: UNCATEGORISED_LABEL
                    val hours = DateTimeUtils.convertToHourFloat(appHourMs)
                    slotCategoryValues[hourIdx][cat] = (slotCategoryValues[hourIdx][cat] ?: 0f) + hours
                }
            }
        }

        return buildStackedChartData(labels, slotCategoryValues, othersThreshold)
    }
}
