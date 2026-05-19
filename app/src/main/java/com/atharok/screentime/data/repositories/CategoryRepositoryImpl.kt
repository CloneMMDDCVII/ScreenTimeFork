package com.atharok.screentime.data.repositories

import com.atharok.screentime.data.dataStore.CategoryDataStore
import com.atharok.screentime.domain.entities.DefaultCategories
import com.atharok.screentime.domain.repositories.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

class CategoryRepositoryImpl(
    private val dataStore: CategoryDataStore
) : CategoryRepository {

    override fun getCategoryByPackage(): Flow<Map<String, String>> = dataStore.categoryByPackageFlow

    override fun getAvailableCategories(): Flow<List<String>> =
        combine(flowOf(DefaultCategories.all), dataStore.customCategoriesFlow) { defaults, customs ->
            (defaults + customs).distinct()
        }

    override suspend fun setCategory(packageName: String, category: String) {
        dataStore.saveCategoryForPackage(packageName, category)
    }

    override suspend fun addCustomCategory(name: String) {
        dataStore.addCustomCategory(name)
    }
}
