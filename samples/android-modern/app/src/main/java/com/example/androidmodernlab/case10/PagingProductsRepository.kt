package com.example.androidmodernlab.case10

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

class PagingProductsRepository {
    fun products(): Flow<PagingData<PagingProduct>> =
        Pager(
            config = PagingConfig(pageSize = 10, enablePlaceholders = false),
            pagingSourceFactory = { DemoProductsPagingSource() }
        ).flow
}
