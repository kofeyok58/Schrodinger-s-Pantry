package com.example.schrdingerspantry.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.schrdingerspantry.data.ProductRepository
import com.example.schrdingerspantry.data.local.relation.ProductWithDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: ProductRepository,
) : ViewModel() {
    private val _products = MutableStateFlow<List<ProductWithDetails>>(emptyList())
    val products: StateFlow<List<ProductWithDetails>> = _products.asStateFlow()

    init {
        // Подписываемся на Flow из БД. Как только данные изменятся — обновится UI.
        viewModelScope.launch {
            repository.allProducts.collect { list ->
                _products.value = list
            }
        }
    }

    // Фабрика нужна, чтобы передать репозиторий в ViewModel
    class Factory(
        private val repository: ProductRepository,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return MainViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
