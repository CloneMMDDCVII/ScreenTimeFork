package com.atharok.screentime.domain.repositories

import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun getCategoryByPackage(): Flow<Map<String, String>>
    fun getAvailableCategories(): Flow<List<String>>
    suspend fun setCategory(packageName: String, category: String)
    suspend fun addCustomCategory(name: String)
}
