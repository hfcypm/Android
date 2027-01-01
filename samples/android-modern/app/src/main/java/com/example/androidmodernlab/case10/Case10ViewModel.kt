package com.example.androidmodernlab.case10

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn

class Case10ViewModel(
    repository: PagingProductsRepository
) : ViewModel() {
    val products = repository.products().cachedIn(viewModelScope)
}
