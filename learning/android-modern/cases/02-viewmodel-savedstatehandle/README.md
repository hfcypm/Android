> Android Modern · 案例 02 · 基础
>
> **内容状态：Guide（详细讲义）**。代码为教学实现；请在目标工程中完成实操后再记录完成状态。

# 案例 02：ViewModel 与 SavedStateHandle

## 0. 本课目标

本课解决一个常见问题：Activity/Fragment 因旋转、窗口变化或进程回收重建后，页面状态应该放在哪里？

完成后能够：
- 区分 View、Fragment、ViewModel、SavedStateHandle、数据库的生命周期。
- 用 ViewModel 保存页面业务状态，而不是把状态放进 Activity 字段或全局单例。
- 用 SavedStateHandle 保存少量可恢复参数。
- 理解 ViewModel 不等于永久存储，也不负责保存大型业务数据。
- 为现有 Java/XML 页面逐步引入 ViewModel。

## 1. 先区分四种生命周期

| 所在位置 | 生命周期 | 适合保存 | 不适合保存 |
|---|---|---|---|
| View / Binding | 当前 View 创建到销毁 | 控件、Adapter、临时动画 | 跨重建业务状态 |
| ViewModel | 对应 ViewModelStoreOwner，通常跨配置变化 | 页面状态、请求协调、筛选条件 | Activity、View、Binding |
| SavedStateHandle | 与 SavedStateRegistry/宿主状态恢复协作 | 搜索词、选中 ID、筛选条件等小数据 | 大列表、图片、数据库 |
| Room / 文件 / 服务端 | 按持久化策略长期存在 | 业务记录、离线数据 | 临时控件状态 |

旋转屏幕时，Activity 通常重建；同一个 ViewModelStoreOwner 下的 ViewModel 通常保留，因此 UI 可以重新观察原来的状态。进程被系统杀死后，内存中的 ViewModel 不存在；SavedStateHandle 可以在系统保存并恢复状态的前提下恢复少量值，但它不是任意崩溃后的数据库备份。

## 2. 传统写法为什么容易出问题

传统 Activity 字段：

~~~java
public class SearchActivity extends AppCompatActivity {
    private String query = "";
    private List<Product> products = new ArrayList<>();
}
~~~

配置变化导致 Activity 重建时，普通字段不会自动保留。把数据放进静态变量或单例虽然可能暂时跨 Activity 保留，却引入全局可变状态、测试困难和内存泄漏风险。

正确方向是：页面状态交给 ViewModel；需要系统状态恢复的小参数放 SavedStateHandle；业务数据放 Repository/数据库。

## 3. 创建 ViewModel

~~~kotlin
class SearchViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: ProductRepository
) : ViewModel() {

    val query: StateFlow<String> =
        savedStateHandle.getStateFlow("query", "")

    fun updateQuery(value: String) {
        savedStateHandle["query"] = value
    }
}
~~~

逐段理解：
- ViewModel 由 ViewModelProvider、Navigation 或 DI 容器创建并管理，不要在 Activity 中随意直接构造。
- SavedStateHandle 是框架提供的键值状态容器，默认值用于首次创建。
- getStateFlow(key, initialValue) 读取该 key 的 StateFlow；更新 handle 后，观察者收到新值。
- updateQuery 是事件入口。UI 不直接修改内部状态对象。

如果项目没有 DI，需提供 ViewModelProvider.Factory；若使用 Hilt，则由 Hilt 提供 SavedStateHandle 和构造依赖。不要把两种创建方式混在一个示例中。

## 4. 将状态与 Repository 组合

下面以搜索词和列表为例。Repository 的具体实现会在案例 05 展开：

~~~kotlin
data class SearchUiState(
    val query: String = "",
    val products: List<Product> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class SearchViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: ProductRepository
) : ViewModel() {

    private val query = savedStateHandle.getStateFlow("query", "")
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            query.collectLatest { keyword ->
                _uiState.update {
                    it.copy(query = keyword, isLoading = true, errorMessage = null)
                }
                try {
                    val result = repository.search(keyword)
                    _uiState.update { it.copy(products = result, isLoading = false) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "加载失败，请重试")
                    }
                }
            }
        }
    }

    fun onQueryChanged(value: String) {
        savedStateHandle["query"] = value
    }
}
~~~

collectLatest 会在新搜索词到达时取消前一次收集块。真正网络请求能否被取消，还取决于 Repository 和底层 API 是否遵守协程取消协议。

## 5. UI 如何观察

Fragment + View Binding 示例：

~~~kotlin
override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.uiState.collect { state ->
                binding.progress.isVisible = state.isLoading
                binding.error.isVisible = state.errorMessage != null
                binding.error.text = state.errorMessage.orEmpty()
                adapter.submitList(state.products)
            }
        }
    }

    binding.searchInput.doAfterTextChanged {
        viewModel.onQueryChanged(it?.toString().orEmpty())
    }
}
~~~

这里使用 viewLifecycleOwner，因为收集任务只服务当前 View。页面停止时收集暂停，重新 STARTED 时重新收集当前状态。若程序化更新输入框文本，也要避免重复触发 TextWatcher。

## 6. SavedStateHandle 的边界

适合：搜索关键词、排序方式、选中的商品 ID、筛选条件等轻量恢复参数。

不适合：几千条商品记录、Bitmap、完整网络响应、文件字节、密码或访问令牌。大型数据应通过 ID 从 Room/Repository 重新加载。

判断口诀：
- 旋转后仍需存在？优先考虑 ViewModel。
- 系统进程重建后也要恢复一个小参数？考虑 SavedStateHandle。
- 应用退出后仍是业务事实？持久化到 Room、文件或服务端。

## 7. 实操步骤

1. 为搜索页面创建 SearchViewModel。
2. 将 query 从 Fragment 字段迁移到 SavedStateHandle。
3. UI 通过 StateFlow 观察状态。
4. 旋转设备，检查关键词是否保留。
5. 将应用放后台，使用开发者选项模拟进程回收，再恢复任务。
6. 强制停止应用后重新打开：不要把强制停止等同于系统保存状态恢复；验证持久数据仍来自数据库/服务端。

## 8. 常见错误

- 在 Activity 每次创建时直接构造 ViewModel：绕过 ViewModelProvider，无法获得预期复用与恢复行为。
- ViewModel 持有 Activity/Fragment/View：可能泄漏旧界面。
- 把完整列表塞入 SavedStateHandle：状态包过大，可能触发 TransactionTooLargeException。
- 认为 ViewModel 能跨进程永久存在：错误，进程死亡会丢失内存。
- 用 SavedStateHandle 保存密码/token：不应把敏感凭据当普通 UI 状态保存。
- UI 直接修改 Repository 内部可变集合：破坏状态边界。

## 9. Java/XML 项目渐进迁移

可以继续使用 Java Activity/Fragment。先引入 Lifecycle ViewModel，用 ViewModelProvider 获取 ViewModel，再用 LiveData 暴露状态；不必一次性改成 Compose 或 Flow。之后再按页面逐步迁移到 Kotlin、StateFlow。架构原则与语言无关。

## 10. 测试与验收

- 单元测试：更新 query 后 SavedStateHandle 中的值变化。
- ViewModel 测试：Fake Repository 返回成功、空列表和异常。
- 手工验证：旋转后 query 保留；View 重建后新 View 能显示状态。
- 边界：空 query、快速修改 query、恢复时无默认值 key。
- 验收：能解释 ViewModel 与 SavedStateHandle 不同职责；能说清进程死亡后哪些数据仍然可靠。

## 11. 练习与思考

基础：增加 category 筛选条件，并让关键词和筛选在旋转后保留。

进阶：页面只保存 selectedProductId，重新创建后从 Repository 加载商品详情；不要保存完整 Product 对象。

思考：
1. 为什么 ViewModel 跨旋转保留，却不能保证跨进程存在？
2. SavedStateHandle 和 Room 的边界是什么？
3. 为什么 ViewModel 不应持有 Binding？
4. 如果恢复的 productId 已经被服务端删除，UI 应如何展示？

[上一案例](../01-view-binding-fragment-lifecycle/README.md) · [下一案例](../03-coroutines-structured-concurrency/README.md)


## 可运行 Sample

本课对应的最小可运行实现位于 [Case 02 源码](https://github.com/hfcypm/Android/tree/main/samples/android-modern/app/src/main/java/com/example/androidmodernlab/case02)。请结合[案例实验室说明](../../sample-lab.md)运行和验收；Sample 是教学实现，不替代本课的独立练习。
