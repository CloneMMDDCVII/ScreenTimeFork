package com.atharok.screentime.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.atharok.screentime.domain.entities.DefaultCategories
import com.atharok.screentime.domain.usecases.CategoryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoryViewModel(private val useCase: CategoryUseCase) : ViewModel() {

    val categoryByPackage: StateFlow<Map<String, String>> = useCase.getCategoryByPackage()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    val availableCategories: StateFlow<List<String>> = useCase.getAvailableCategories()
        .stateIn(viewModelScope, SharingStarted.Lazily, DefaultCategories.all)

    fun setCategory(packageName: String, category: String) {
        viewModelScope.launch { useCase.setCategory(packageName, category) }
    }

    fun addCustomCategory(name: String) {
        viewModelScope.launch { useCase.addCustomCategory(name) }
    }
}
