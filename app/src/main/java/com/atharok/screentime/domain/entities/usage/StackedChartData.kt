package com.atharok.screentime.domain.entities.usage

import com.atharok.screentime.domain.entities.OTHERS_LABEL

data class StackedChartData(
    val labels: List<String>,
    val series: Map<String, List<Float>>  // ordered: named categories first, Others last; each list has one Float per label slot
)

internal fun buildStackedChartData(
    labels: List<String>,
    slotCategoryValues: List<MutableMap<String, Float>>,
    othersThreshold: Float
): StackedChartData {
    // Apply threshold per slot: merge small categories into Others
    val thresholded: List<Map<String, Float>> = slotCategoryValues.map { catMap ->
        val slotTotal = catMap.values.sum()
        val result = mutableMapOf<String, Float>()
        catMap.forEach { (cat, hours) ->
            val target = if (slotTotal > 0f && hours / slotTotal < othersThreshold) OTHERS_LABEL else cat
            result[target] = (result[target] ?: 0f) + hours
        }
        result
    }

    // Collect all category names, sorted by total usage descending; Others always last
    val allCategories = thresholded
        .flatMap { it.keys }
        .filter { it != OTHERS_LABEL }
        .toSet()
        .sortedByDescending { cat -> thresholded.sumOf { it[cat]?.toDouble() ?: 0.0 } }

    val hasOthers = thresholded.any { OTHERS_LABEL in it }
    val orderedCategories = if (hasOthers) allCategories + OTHERS_LABEL else allCategories

    val series: Map<String, List<Float>> = orderedCategories.associateWith { cat ->
        thresholded.map { slotMap -> slotMap[cat] ?: 0f }
    }

    return StackedChartData(labels, series)
}
