package com.atharok.screentime.domain.entities.usage

import com.atharok.screentime.common.extensions.safeDivideBy
import com.atharok.screentime.common.utils.DateTimeUtils
import com.atharok.screentime.domain.entities.OTHERS_THRESHOLD_DEFAULT
import com.atharok.screentime.domain.entities.UNCATEGORISED_LABEL
import kotlin.math.roundToLong

class WeeklyDeviceUsage(
    usages: Map<String, WeeklyAppUsage>,
    timeInterval: Pair<Long, Long>,
    dateOfLastRefresh: String,
    private val totalDeviceUsageByDayAndHour: Map<Long, Array<Long>>
) : DeviceUsage<WeeklyAppUsage>(usages, timeInterval, dateOfLastRefresh) {

    private val _totalTimeUsed: Long = totalDeviceUsageByDayAndHour.values.sumOf { it.sum() }

    private val _averageTimeUsed: Long =
        _totalTimeUsed.safeDivideBy(totalDeviceUsageByDayAndHour.size).roundToLong()

    private val _chartValues: Map<String, Float> = totalDeviceUsageByDayAndHour
        .map { (dayTimestamp, hourTimestamps) ->
            DateTimeUtils.formatToDayOfTheWeek(dayTimestamp) to DateTimeUtils.convertToHourFloat(hourTimestamps.sum())
        }.toMap()

    override fun getTotalTimeUsed(): Long = _totalTimeUsed
    override fun getAverageTimeUsed(): Long = _averageTimeUsed
    override fun getChartValues(): Map<String, Float> = _chartValues

    override fun getStackedChartData(
        categoryByPackage: Map<String, String>,
        othersThreshold: Float
    ): StackedChartData {
        val dayTimestamps = totalDeviceUsageByDayAndHour.keys.sorted()
        val labels = dayTimestamps.map { DateTimeUtils.formatToDayOfTheWeek(it) }

        // For each day slot, accumulate usage per category
        val slotCategoryValues: List<MutableMap<String, Float>> = List(dayTimestamps.size) { mutableMapOf() }

        dayTimestamps.forEachIndexed { slotIdx, dayTs ->
            usages.forEach { (packageName, appUsage) ->
                val appDayMs = appUsage.durations[dayTs]?.sum() ?: 0L
                if (appDayMs > 0L) {
                    val cat = categoryByPackage[packageName] ?: UNCATEGORISED_LABEL
                    val hours = DateTimeUtils.convertToHourFloat(appDayMs)
                    slotCategoryValues[slotIdx][cat] = (slotCategoryValues[slotIdx][cat] ?: 0f) + hours
                }
            }
        }

        return buildStackedChartData(labels, slotCategoryValues, othersThreshold)
    }
}
