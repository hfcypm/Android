package com.example.androidmodernlab.case10

import androidx.paging.PagingSource
import androidx.paging.PagingState

class DemoProductsPagingSource : PagingSource<Int, PagingProduct>() {
    private val products = (1..57).map { PagingProduct(it, "Product $it") }

    override fun getRefreshKey(state: PagingState<Int, PagingProduct>): Int? =
        state.anchorPosition?.let { anchor ->
            state.closestPageToPosition(anchor)?.let { page ->
                page.prevKey?.plus(1) ?: page.nextKey?.minus(1)
            }
        }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, PagingProduct> {
        val page = params.key ?: 0
        val from = page * params.loadSize
        if (from >= products.size) return LoadResult.Page(emptyList(), if (page == 0) null else page - 1, null)
        val to = (from + params.loadSize).coerceAtMost(products.size)
        return LoadResult.Page(
            data = products.subList(from, to),
            prevKey = if (page == 0) null else page - 1,
            nextKey = if (to < products.size) page + 1 else null
        )
    }
}
