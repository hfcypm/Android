package com.example.androidmodernlab.case10

import androidx.paging.PagingSource
import androidx.paging.PagingState

class DemoProductsPagingSource : PagingSource<Int, PagingProduct>() {
    private val products = (1..57).map { PagingProduct(it, "Product $it") }

    override fun getRefreshKey(state: PagingState<Int, PagingProduct>): Int? =
        state.anchorPosition?.let { anchor ->
            (anchor - state.config.initialLoadSize / 2).coerceAtLeast(0)
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PagingProduct> {
        val start = params.key ?: 0
        if (start >= products.size) {
            return LoadResult.Page(emptyList(), if (start == 0) null else (start - params.loadSize).coerceAtLeast(0), null)
        }
        val end = (start + params.loadSize).coerceAtMost(products.size)
        return LoadResult.Page(
            data = products.subList(start, end),
            prevKey = if (start == 0) null else (start - params.loadSize).coerceAtLeast(0),
            nextKey = if (end < products.size) end else null
        )
    }
}
