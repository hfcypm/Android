> Android Modern · 案例 10 · 基础
>
> **内容状态：Guide（详细讲义）**。本课先掌握网络分页，再理解本地缓存与 RemoteMediator。

# 案例 10：Paging 3

## 0. 学习目标

解决列表一次性加载全部数据带来的内存、耗时和分页边界问题。掌握 PagingSource、Pager、PagingData、PagingConfig、LoadState 与 RemoteMediator 的职责，能处理刷新、追加、重试和空列表。

## 1. 手写分页的问题

旧实现通常在 RecyclerView.OnScrollListener 中判断是否接近底部，再拼接下一页。容易出现：
- 快速滚动重复请求同一页。
- 旋转后重复加载或页码丢失。
- 列表更新与加载状态耦合。
- 空页、最后一页、重复数据和请求失败处理分散。

Paging 将加载状态、请求调度和列表呈现标准化，但仍需要正确实现后端分页协议。

## 2. 分页协议先确认

常见协议：
- Page number：page=1、2、3。
- Offset/limit：offset=0、20、40。
- Cursor：nextCursor 由服务端返回。

不要假设所有 API 的页码从 0 或 1 开始。Cursor 通常更适合数据持续变化的列表，因为 offset 在插入/删除时可能导致重复或漏项。

## 3. PagingSource

~~~kotlin
class ProductPagingSource(
    private val api: ProductApi
) : PagingSource<Int, Product>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Product> {
        val page = params.key ?: 1
        return try {
            val response = api.getProducts(page = page, pageSize = params.loadSize)
            LoadResult.Page(
                data = response.items.map(ProductDto::toDomain),
                prevKey = if (page == 1) null else page - 1,
                nextKey = if (response.items.isEmpty() || !response.hasMore) null else page + 1
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    override fun getRefreshKey(state: PagingState<Int, Product>): Int? {
        val anchor = state.anchorPosition ?: return null
        return state.closestPageToPosition(anchor)?.prevKey?.plus(1)
            ?: state.closestPageToPosition(anchor)?.nextKey?.minus(1)
    }
}
~~~

示例假设后端使用从 1 开始的页码并返回 hasMore。实际 key 算法必须根据接口契约调整。getRefreshKey 的目标是刷新后尽量回到用户当前阅读位置附近。

## 4. Pager 与 ViewModel

~~~kotlin
val products: Flow<PagingData<Product>> =
    Pager(
        config = PagingConfig(
            pageSize = 20,
            initialLoadSize = 40,
            prefetchDistance = 5,
            enablePlaceholders = false
        ),
        pagingSourceFactory = { ProductPagingSource(api) }
    ).flow.cachedIn(viewModelScope)
~~~

- pageSize：每次常规加载的数量。
- initialLoadSize：首次加载建议数量，不保证服务端一定按此返回。
- prefetchDistance：距离已加载边缘多远时提前请求。
- enablePlaceholders：是否显示未加载位置占位，取决于数据源是否支持总数和占位。

cachedIn(viewModelScope) 让同一 ViewModel 生命周期内的分页流可共享，配置变化时避免无谓重新开始。

## 5. RecyclerView UI

使用 PagingDataAdapter，提交数据流并观察 loadState。Compose 使用 collectAsLazyPagingItems()。

UI 至少区分：
- Refresh Loading：首次加载或下拉刷新。
- Append Loading：追加下一页。
- Refresh Error：首屏失败，展示整页重试。
- Append Error：保留已有列表，在底部展示重试。
- Empty：刷新完成且列表为空。

不要在每次滚动回调中自己再发一次网络请求；让 Paging 管理追加加载。

## 6. RemoteMediator：本地缓存 + 远端

当 Room 是页面数据源、网络负责刷新缓存时，RemoteMediator 协调两者：
1. Pager 从 Room PagingSource 读取页面。
2. RemoteMediator 请求网络。
3. 网络结果写入 Room。
4. Room 发出变化，PagingSource 更新 UI。

需要 remote_keys 表保存 cursor/page 等远端位置。写入商品和 remote key 应在同一数据库事务中，避免数据与分页位置不一致。

## 7. 常见错误

- 把 PagingData 收集后转成完整 List，失去分页价值。
- nextKey 在最后一页仍返回，造成无限空请求。
- key 起始页和后端协议不一致。
- 不处理重复项或服务端数据变化。
- RemoteMediator 更新数据与 remote key 不在同一事务。
- 刷新错误时把旧列表清空，导致用户失去可用内容。
- 不区分 Refresh 与 Append 错误。

## 8. 测试

使用 PagingSource 的测试工具验证：
- 首屏 key 与请求参数。
- 中间页 nextKey/prevKey。
- 最后一页 nextKey 为 null。
- 空响应和异常响应。
- getRefreshKey 在 anchorPosition 附近恢复。
- RemoteMediator 离线缓存、刷新、追加和数据库事务。

## 9. 实操步骤

1. 与后端确认分页协议。
2. 实现 ProductPagingSource。
3. 配置 Pager 与 cachedIn。
4. UI 展示 PagingDataAdapter 或 LazyPagingItems。
5. 分别实现 Refresh/Append Loading、Error、Retry 和 Empty。
6. 验证最后一页与快速滚动。
7. 进阶：加入 Room + RemoteMediator。

## 10. Java 项目迁移

Paging 3 支持 RecyclerView 传统 View 项目，不要求迁移 Compose。可先替换一个长列表，保留现有 Adapter item layout，再逐步把数据源改为 PagingData。

## 11. 验收与练习

- [ ] 能解释 PagingSource、Pager、PagingData 的关系。
- [ ] 能按接口协议计算 nextKey。
- [ ] 能处理最后一页、空页和失败重试。
- [ ] 能解释 RemoteMediator 为什么不是 PagingSource 的替代品。
- [ ] 不将 PagingData 全量转成 List。

练习：实现商品列表 cursor 分页，覆盖游标过期、重复商品、刷新和追加失败。思考：如果用户在翻页过程中后台新增商品，offset 与 cursor 分页分别可能出现什么问题？

[上一案例](../09-dependency-injection-hilt/README.md) · [下一案例](../11-workmanager/README.md)


## 12. Sample Lab：Paging 3 分页列表实战

首页点击 `10 Paging`，进入由 Paging 3 驱动的 RecyclerView 列表。数据源是确定性 Fake PagingSource，提供 57 条记录，避免示例依赖真实服务端。

源码阅读顺序：
1. `DemoProductsPagingSource.kt`：根据 offset 和 loadSize 返回 Page、prevKey、nextKey。
2. `PagingProductsRepository.kt`：用 Pager + PagingConfig 创建 Flow<PagingData>。
3. `Case10ViewModel.kt`：通过 cachedIn(viewModelScope) 在 ViewModel 生命周期内缓存分页流。
4. `PagingProductAdapter.kt`：使用 PagingDataAdapter 和 DiffUtil。
5. `Case10Fragment.kt`：在 STARTED 生命周期内 collectLatest 并提交分页数据。

### 12.1 运行验收

- 点击 `10 Paging`。
- 向下滚动列表，观察后续数据按需加载。
- 滚动到列表末尾，应能看到 Product 57。
- 切换其他案例再返回，分页流由 ViewModel scope 缓存。
- 执行 `gradle :app:testDebugUnitTest`，验证测试滚动到分页尾部并取得最后一条数据。

### 12.2 分页边界

本示例 PagingSource 使用 offset 作为 key，而不是假设每一页都使用相同 loadSize；首次刷新可能使用 initialLoadSize，后续 append 使用 pageSize。生产项目应结合后端 page token/offset、总数、刷新键和数据去重规则实现真实分页。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
实现 PagingSource，根据后端协议计算 key；用 Pager 暴露 PagingData，并由 PagingDataAdapter 按需呈现。

### Complete
补齐首屏/追加 Loading、Error、Retry、Empty、最后一页、刷新锚点与稳定去重策略。RemoteMediator 场景下，数据与 remote key 应在同一事务写入。

### Wrong → Fixed：最后一页仍返回 nextKey
**触发：** 数据源已无更多记录，但 PagingSource 仍返回下一页 key。**错误：** 列表持续请求空页或产生无意义追加。**根因：** 没有依据服务端 hasMore/游标结束条件计算 nextKey。**修复：** 根据明确分页协议在最后一页返回 null；不要硬编码固定页数。**防回归：** 测试首屏、中间页、空页、最后一页和异常，并断言最后一页 nextKey 为 null。

### 测试与实验
入口：Sample Lab「10 Paging」。自动化：执行 gradle :app:testDebugUnitTest，验证 Fake PagingSource 的分页尾部（57 条数据，末项 Product 57）。手工滚动至底部并切换页面返回。重置：重新进入页面。当前 Fake 数据源测试不证明真实后端 cursor 协议或 RemoteMediator 事务正确。
