> Android Modern · 案例 04 · 基础
>
> **内容状态：Guide（详细讲义）**。本课是 UI 状态架构核心课程，按页面数据流逐步实现。

# 案例 04：Flow、StateFlow 与 UDF

## 0. 本课目标

理解现代 Android UI 的核心闭环：**UI 发送用户意图，ViewModel 处理意图并产生新的 UiState，UI 观察状态并渲染。** 这就是单向数据流（Unidirectional Data Flow，UDF）。

完成后能够：
- 区分 Flow、StateFlow、SharedFlow。
- 用不可变 UiState 描述页面，而不是散落多个互相矛盾的 Boolean。
- 区分 User Action、UiState 与一次性 Effect。
- 用 stateIn 将冷流转换为页面状态。
- 使用 repeatOnLifecycle 安全收集状态。
- 测试状态转移、快速输入和取消行为。

## 1. 为什么需要 UiState

传统页面可能同时维护 isLoading、hasError、isEmpty、items、errorText。多个 Boolean 可能出现不合理组合：加载中同时显示错误、空态与列表同时出现。UiState 的目标是把页面当前可见事实集中表达，减少非法组合。

简单组合模型：

~~~kotlin
data class ProductListUiState(
    val query: String = "",
    val items: List<Product> = emptyList(),
    val isLoading: Boolean = false,
    val message: String? = null
)
~~~

互斥状态可用 sealed interface：

~~~kotlin
sealed interface LoadState {
    data object Loading : LoadState
    data class Success(val items: List<Product>) : LoadState
    data class Error(val message: String) : LoadState
}
~~~

选择原则：
- 页面需要同时显示 query、筛选、列表和加载标记时，组合式 data class 更方便。
- 状态严格互斥且每种状态携带不同数据时，sealed 类型表达更清楚。
- 复杂页面可以将页面整体 UiState 与局部子状态组合；不要为了“纯粹”制造几十层嵌套类型。

## 2. UDF 的完整闭环

~~~mermaid
flowchart TD
  A["用户点击 / 输入：Action"] --> B["UI 调用 ViewModel 方法"]
  B --> C["ViewModel 处理业务意图"]
  C --> D["Repository / UseCase"]
  D --> E["新的 UiState"]
  E --> F["UI 收集状态"]
  F --> G["重新渲染页面"]
  G --> A
~~~

State 向下流动，事件向上流动。UI 不直接修改 ViewModel 内部变量；ViewModel 不直接操作 TextView。Repository 不应该知道 Android View。

## 3. Flow、StateFlow、SharedFlow 的区别

| 类型 | 特征 | 常见用途 |
|---|---|---|
| Flow | 通常是冷流；收集时执行上游 | Repository 查询、数据转换 |
| StateFlow | 热流，始终有当前值，新订阅者立即拿到最新值 | 当前页面 UiState |
| SharedFlow | 热流，可配置 replay/buffer | 多订阅者广播或特定事件流 |

不要把三者当成可互换类型。StateFlow 要求初始值，适合表达“现在页面是什么状态”；Flow 适合表达“订阅后持续产生的数据”。

## 4. Repository 暴露 Flow，ViewModel 生成 UiState

~~~kotlin
data class ProductListUiState(
    val query: String = "",
    val items: List<Product> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class ProductListViewModel(
    private val repository: ProductRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val retryVersion = MutableStateFlow(0)

    private val searchInput = combine(query, retryVersion) { q, version -> q to version }

    val uiState: StateFlow<ProductListUiState> =
        searchInput
            .debounce(300)
            .distinctUntilChanged()
            .flatMapLatest { (keyword, _) ->
                flow {
                    emit(ProductListUiState(query = keyword, isLoading = true))
                    val items = repository.search(keyword)
                    emit(ProductListUiState(query = keyword, items = items))
                }.catch { error ->
                    if (error is CancellationException) throw error
                    emit(ProductListUiState(query = keyword, errorMessage = "搜索失败，请重试"))
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ProductListUiState()
            )

    fun onQueryChanged(value: String) {
        query.value = value
    }

    fun onRetry() {
        retryVersion.update { it + 1 }
    }
}
~~~

代码理解：
- debounce 合并快速输入。
- distinctUntilChanged 忽略连续相同值。
- flatMapLatest 在新查询到来时取消旧查询流，防止旧结果覆盖新结果。
- catch 把可恢复失败映射为 UI 可展示状态；取消异常必须继续传播。
- stateIn 将上游 Flow 转为有当前值的 StateFlow。
- retryVersion 让相同 query 也能触发新请求；单纯给 StateFlow 赋相同值不会发出新值。

真实项目通常还要保留上一批 items，避免加载时列表闪空；这属于产品交互决策，不是 Flow 自动决定的。

## 5. 为什么使用 WhileSubscribed(5_000)

stateIn 需要定义上游何时启动和停止。WhileSubscribed(5_000) 表示最后一个订阅者离开后，等待 5 秒再停止上游；短暂的配置变化/页面重建期间可能复用上游，避免立即断开重连。

它不是万能默认值：
- 对昂贵、只需可见时运行的数据流很合适。
- 若状态必须持续监控，需评估更长生命周期的 scope。
- 若上游应一直运行，使用 Eagerly 需谨慎，避免不必要的资源消耗。

## 6. UI 收集状态

Fragment：

~~~kotlin
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.uiState.collect { state ->
            binding.progress.isVisible = state.isLoading
            binding.empty.isVisible =
                !state.isLoading && state.errorMessage == null && state.items.isEmpty()
            binding.error.isVisible = state.errorMessage != null
            adapter.submitList(state.items)
        }
    }
}
~~~

Compose：

~~~kotlin
@Composable
fun ProductRoute(viewModel: ProductListViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProductScreen(
        state = state,
        onQueryChanged = viewModel::onQueryChanged,
        onRetry = viewModel::onRetry
    )
}
~~~

repeatOnLifecycle 在生命周期低于 STARTED 时取消收集块，重新达到 STARTED 时再次启动。不要用普通 launch { flow.collect {} } 长期更新已经不可见的 View。

## 7. Action、State 与 Effect 的边界

- **Action**：用户做了什么，例如 onQueryChanged("phone")、onRetry()。
- **UiState**：页面当前应该展示什么，例如 Loading、列表、错误提示。
- **Effect**：一次性副作用意图，例如打开外部链接、显示 Snackbar、导航。

优先把可重放、可恢复的页面事实建模为 State。一次性 Effect 的实现方式需结合导航/生命周期设计，避免旋转后重复导航，也避免事件在无订阅者时丢失。不要把“事件一定只消费一次”当成 SharedFlow 默认保证；replay=0 的 SharedFlow 在无人订阅时可能丢失事件。

## 8. 常见错误

- ViewModel 暴露 MutableStateFlow，让 UI 可随意写入；应暴露 asStateFlow()。
- UiState 使用多个互相矛盾的 Boolean。
- flatMapLatest 之外继续允许旧请求覆盖新结果。
- 把所有异常一律吞掉，连取消异常也转成错误。
- stateIn 没有合理初始值或生命周期策略。
- 用 SharedFlow 当作可靠持久事件队列。
- UI 直接调用 Repository，绕开 ViewModel。
- Composable/Fragment 直接修改业务数据对象。

## 9. 测试策略

- 测试 ViewModel：输入 query 后产生 Loading、Success。
- 快速输入 c、ca、cat：验证旧搜索取消，最终只显示最新结果。
- Fake Repository：覆盖空列表、网络失败、重试。
- 测试 StateFlow 时注意收集器和虚拟时间；使用 Turbine（若项目已引入）可简化断言。
- UI 测试：确认 Loading/Empty/Error/Success 展示互斥且点击回调正确。

## 10. Java / LiveData 迁移路线

先把多个 LiveData 合并为一个 ProductListUiState，保留 Java/XML UI；然后 ViewModel 暴露 LiveData 或 StateFlow；最后逐步替换数据流。UDF 不依赖 Compose，传统 View 一样可以采用。

## 11. 验收与练习

- [ ] 能画出 Action → ViewModel → Repository → UiState → UI 的闭环。
- [ ] 能解释 Flow 与 StateFlow 的冷/热差异。
- [ ] UI 只能读取对外不可变状态。
- [ ] 能正确处理 Loading、Empty、Success、Error、Retry。
- [ ] 能解释 flatMapLatest 如何避免过期查询结果。
- [ ] 能使用生命周期感知收集。
- [ ] 有成功、失败、快速输入和重试测试。

练习：给商品列表增加分类筛选、排序和收藏状态。要求 UiState 是不可变快照；点击收藏作为 Action；页面重新收集时能显示最新状态。

思考：为什么 UDF 不是“所有数据都只能有一个 StateFlow”？在多模块页面中如何划分状态所有权？

[上一案例](../03-coroutines-structured-concurrency/README.md) · [下一案例](../05-retrofit-okhttp-repository/README.md)


## 可运行 Sample

本课对应的最小可运行实现位于 [Case 04 源码](https://github.com/hfcypm/Android/tree/main/samples/android-modern/app/src/main/java/com/example/androidmodernlab/case04)。请结合[案例实验室说明](../../sample-lab.md)运行和验收；Sample 是教学实现，不替代本课的独立练习。


## 12. Sample Lab 深入实践：把 UDF 跑起来

本课的 Sample 不再只是静态计数器，而是一个可以输入关键词的搜索页面。入口位于 `Case04Fragment`，状态逻辑位于 `ProductSearchViewModel`，数据访问由 `ProductSearchRepository` 抽象。

### 12.1 一次输入如何流动

1. 用户在 EditText 输入文字。
2. Fragment 通过 `doAfterTextChanged` 把字符串作为 Action 交给 `onQueryChanged()`。
3. ViewModel 更新私有的 `MutableStateFlow<String>`。
4. `distinctUntilChanged()` 忽略连续相同的查询。
5. `flatMapLatest` 启动新查询，并取消仍在执行的旧查询。
6. Repository 返回数据；ViewModel 将结果映射为 Success，普通异常映射为 Error。
7. Fragment 在 `repeatOnLifecycle(STARTED)` 中收集不可变状态并更新 View。

### 12.2 为什么用 sealed UiState

`Loading`、`Success` 和 `Error` 是互斥状态。相比 `isLoading + hasError + isEmpty` 多个 Boolean，不会出现同时处于加载和错误状态的矛盾组合。

### 12.3 如何运行

- 输入 `Kotlin`：应出现 Kotlin Coroutines Handbook。
- 输入 `Compose`：应出现 Jetpack Compose Cookbook。
- 输入一个不存在的关键词：应显示 No products found。
- 输入 `error`：Fake Repository 故意抛出异常，页面应显示错误状态。
- 快速切换关键词：旧查询应被 flatMapLatest 取消，最终只显示最新关键词的结果。

### 12.4 自动化测试

`ProductSearchViewModelTest` 覆盖：
- 成功查询只返回匹配结果。
- Repository 普通异常被映射为 Error。
- 新查询到来时，旧查询被取消，最终状态对应新查询。

测试使用 Fake Repository 和虚拟时间，不访问真实网络，也不依赖真实等待时间。该测试验证 ViewModel 数据流，不等同于 Espresso UI 测试。

### 12.5 代码阅读顺序

1. `Product.kt`：最小领域模型。
2. `ProductSearchRepository.kt`：数据访问抽象与确定性 Fake。
3. `ProductSearchViewModel.kt`：query Flow、flatMapLatest、异常映射和 stateIn。
4. `Case04Fragment.kt`：Action 上行、UiState 下行和生命周期收集。
5. `ProductSearchViewModelTest.kt`：成功、失败、过期请求取消验证。

**边界提醒：** 当前演示使用本地 Fake Repository，不含 debounce、分页、网络重试或缓存。不要把演示实现误认为生产级搜索架构；真实项目还需结合请求频率、错误模型、缓存策略和产品交互做设计。


## 12. 统一实验交付：基础版、完整实现与 Wrong → Fixed

### 12.1 基础实现（Minimum）

把查询字符串建模为 StateFlow 输入，用 `flatMapLatest` 把每次查询映射为一个 Repository 搜索 Flow，并通过 `stateIn` 暴露 UI 状态。Sample 对应 `case04/ProductSearchViewModel.kt`。

~~~kotlin
private val query = MutableStateFlow("")

val uiState = query
    .flatMapLatest { currentQuery ->
        flow<ProductSearchUiState> {
            emit(ProductSearchUiState.Loading)
            emit(
                ProductSearchUiState.Success(
                    currentQuery,
                    repository.search(currentQuery)
                )
            )
        }.catch { error ->
            if (error is CancellationException) throw error
            emit(ProductSearchUiState.Error(
                currentQuery,
                error.message ?: "Unknown error"
            ))
        }
    }
    .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ProductSearchUiState.Loading
    )
~~~

### 12.2 完整实现（Complete）

在基础版上补齐：
- UI Action 只调用 `onQueryChanged()`；ViewModel 持有输入状态并生成不可变 UiState。
- `flatMapLatest` 在新查询到来时取消旧查询，防止慢响应覆盖新结果。
- Repository 普通异常映射到 Error；取消异常继续传播。
- UI 在生命周期处于 STARTED 时收集状态；Sample 使用 Fake Repository，明确不包含真实网络、debounce 或缓存。

### 12.3 错误演示：并发查询没有 latest-wins 语义

~~~kotlin
// WRONG：每次输入都独立 launch，旧请求可能最后返回并覆盖新结果
fun onQueryChanged(value: String) {
    viewModelScope.launch {
        val result = repository.search(value)
        _uiState.value = ProductSearchUiState.Success(value, result)
    }
}
~~~

**触发条件：** 用户快速输入 old 再输入 new，old 请求比 new 更晚返回。

**表现与根因：** 最终页面可能显示旧关键词结果；每次输入都创建独立任务，没有取消过期查询的策略。

**修复：** 将 query 作为 StateFlow，并通过 `flatMapLatest` 转换为结果流。修复实现见 `ProductSearchViewModel.kt`。

**防回归验证：** `ProductSearchViewModelTest.latestQueryCancelsPreviousSearch` 验证快速切换查询后最终状态对应 new；另有成功与异常映射测试。

### 12.4 测试与实验入口

- 自动化：`ProductSearchViewModelTest`（JVM 单元测试），执行 `gradle :app:testDebugUnitTest`。
- 覆盖：匹配结果、Repository 失败、旧查询取消/最新查询结果胜出。
- 手工：Case 04 输入 Kotlin、Compose、error 和不存在的关键词；快速切换关键词，观察最终结果。
- 重置：重新进入 Case 04，查询输入状态重新初始化。
- 代码路径：`case04/ProductSearchViewModel.kt`、`case04/ProductSearchViewModelTest.kt`。

