package com.atharok.screentime.domain.entities

const val UNCATEGORISED_LABEL = "Uncategorised"
const val OTHERS_LABEL = "Others"
const val OTHERS_THRESHOLD_DEFAULT = 0.10f  // categories below 10% of a bar's total are lumped into Others

object DefaultCategories {
    val all: List<String> = listOf(
        "Entertainment",
        "Social",
        "Productivity",
        "Gaming",
        "Health & Fitness",
        "News & Magazines",
        "Shopping",
        "Utilities",
        "Education",
        "Travel",
        "Finance"
    )
}
