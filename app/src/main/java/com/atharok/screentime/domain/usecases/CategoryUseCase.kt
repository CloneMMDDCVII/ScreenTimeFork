package com.atharok.screentime.domain.usecases

import com.atharok.screentime.domain.repositories.CategoryRepository
import kotlinx.coroutines.flow.Flow

class CategoryUseCase(private val repository: CategoryRepository) {
    fun getCategoryByPackage(): Flow<Map<String, String>> = repository.getCategoryByPackage()
    fun getAvailableCategories(): Flow<List<String>> = repository.getAvailableCategories()
    suspend fun setCategory(packageName: String, category: String) = repository.setCategory(packageName, category)
    suspend fun addCustomCategory(name: String) = repository.addCustomCategory(name)
}
