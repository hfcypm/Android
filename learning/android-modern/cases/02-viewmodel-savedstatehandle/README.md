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


---

## 12. 从 Activity 字段到 ViewModel：真正发生了什么

先把一个容易混淆的问题说清楚：**ViewModel 不是“旋转屏幕时帮你保存数据的对象”这么简单。** 它是一个由 ViewModelStoreOwner 管理、与 UI 控制器生命周期解耦的状态持有者。配置变化时，新的 Activity/Fragment 可以从同一个 ViewModelStore 中取得原来的 ViewModel。

### 12.1 传统 Activity 字段为什么会丢

```java
public class SearchActivity extends AppCompatActivity {
    private String query = "android";
}
```

当系统因配置变化销毁旧 Activity 并创建新 Activity 时，新的 Activity 是一个新对象。普通字段自然重新初始化。除非你主动通过 savedInstanceState 等机制保存并恢复，否则字段值不会自动迁移到新对象。

### 12.2 ViewModel 的复用关系

```text
Activity 实例 A
  └── ViewModelStoreOwner
        └── ViewModelStore
              └── SearchViewModel（持有 query）

配置变化：Activity A 销毁，Activity B 创建
Activity 实例 B
  └── 同一逻辑宿主的 ViewModelStore
        └── 取得原来的 SearchViewModel
```

这张图描述的是典型配置变化场景。不要理解为 ViewModel 永远不销毁：当对应 ViewModelStoreOwner 真正结束时（例如 Activity 被 finish，或 Fragment 从导航栈永久移除），ViewModel 会收到 onCleared()，随后不再被复用。

## 13. ViewModelStoreOwner：Activity、Fragment 与 Navigation 的作用域

ViewModel 的“归属者”决定它什么时候复用、什么时候清理。

| 获取方式 | ViewModel 作用域 | 常见用途 |
|---|---|---|
| Activity 的 viewModels() | Activity | Activity 内多个 Fragment 共享状态 |
| Fragment 的 viewModels() | 当前 Fragment | 单个 Fragment 独立页面状态 |
| Fragment 的 activityViewModels() | 宿主 Activity | 多个 Fragment 共享同一份状态 |
| Navigation graph scoped ViewModel | 指定 NavBackStackEntry | 一个导航流程中的多个页面共享状态 |

例如：

```kotlin
class SearchFragment : Fragment() {
    // 当前 Fragment 独有的 ViewModel
    private val viewModel: SearchViewModel by viewModels()
}
```

如果两个 Fragment 都使用各自的 viewModels()，通常会得到两个不同实例。若它们需要共享同一份筛选条件，可以考虑 activityViewModels() 或 Navigation graph scope，但要明确共享范围，避免为了省事把所有页面状态都放进 Activity 级 ViewModel。

**判断原则：谁拥有这份状态，谁就应该决定 ViewModel 的作用域。** 不要因为“共享方便”就默认所有 ViewModel 都属于 Activity。

## 14. SavedStateHandle 的数据流与恢复机制

### 14.1 它不是一个数据库

SavedStateHandle 是与宿主 SavedStateRegistry 协作的状态容器。系统在合适的生命周期时机保存可保存的状态；宿主重建时，框架把恢复的状态交给新创建的 ViewModel。

它适合保存可以重新打开页面时恢复 UI 所需的小参数，而不是保存整个业务世界。

### 14.2 从输入框到恢复的完整链路

```text
用户输入 "kotlin"
   ↓
TextWatcher / doAfterTextChanged
   ↓
viewModel.onQueryChanged("kotlin")
   ↓
savedStateHandle["query"] = "kotlin"
   ↓
getStateFlow("query", "") 发出 "kotlin"
   ↓
Fragment 收集 StateFlow
   ↓
更新当前页面的 TextView / EditText

系统保存宿主状态后发生进程回收
   ↓
宿主被系统按保存状态流程重新创建
   ↓
SavedStateHandle 恢复可保存的 query
   ↓
新 ViewModel 暴露恢复后的 StateFlow
   ↓
新 Fragment View 收集并渲染
```

注意：这不是“任何进程死亡都保证恢复”。如果用户强制停止应用、清除任务、清除数据，或者系统没有保存到可恢复状态，就不能依赖 SavedStateHandle 保留数据。重要业务数据必须由数据库或服务端提供。

### 14.3 SavedStateHandle 支持什么类型

SavedStateHandle 依赖 Android saved state / Bundle 可保存类型及其支持机制。常见可用类型包括基本类型、字符串、可 Parcelable/Serializable 的数据等，但不建议把复杂大对象直接塞进去。对自定义类型还要考虑版本兼容和序列化成本。

工程建议：优先保存 String、Long、Boolean 等小型页面参数；对象复杂时保存 ID，再通过 Repository 重新查询。

## 15. 逐段理解 Sample：QueryViewModel

对应源码：`samples/android-modern/app/src/main/java/com/example/androidmodernlab/case02/QueryViewModel.kt`

```kotlin
class QueryViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val query: StateFlow<String> =
        savedStateHandle.getStateFlow(KEY_QUERY, "")

    fun onQueryChanged(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    private companion object {
        const val KEY_QUERY = "query"
    }
}
```

逐段解释：

1. 构造函数接收 SavedStateHandle。这里由 Fragment 的 `by viewModels()` 委托及默认 Factory 创建 ViewModel，并提供 SavedStateHandle。
2. `getStateFlow(KEY_QUERY, "")` 创建/取得指定 key 的 StateFlow。首次没有值时使用空字符串作为初始值。
3. `query` 对外暴露只读 StateFlow，UI 可以 collect，但不能通过这个属性直接赋值。
4. `onQueryChanged()` 是唯一写入口，内部把新值写入 SavedStateHandle。
5. key 用常量集中管理，避免读写时手写字符串导致拼写不一致。

这个 Sample 刻意保持最小：它只演示轻量输入状态保存。它还没有 Repository、搜索结果、加载状态和错误状态；这些属于后续案例逐步增加的复杂度，不要把本案例误认为完整搜索业务架构。

## 16. 逐段理解 Sample：Case02Fragment

对应源码：`samples/android-modern/app/src/main/java/com/example/androidmodernlab/case02/Case02Fragment.kt`

核心代码：

```kotlin
private val viewModel: QueryViewModel by viewModels()

override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)

    binding.queryInput.doAfterTextChanged {
        viewModel.onQueryChanged(it?.toString().orEmpty())
    }

    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.query.collect { value ->
                if (binding.queryInput.text.toString() != value) {
                    binding.queryInput.setText(value)
                    binding.queryInput.setSelection(value.length)
                }
                binding.queryOutput.text = "Current query: $value"
            }
        }
    }
}
```

### 16.1 为什么 ViewModel 属性不在 onCreateView() 里创建

`by viewModels()` 是属性委托，它在需要时从当前 Fragment 的 ViewModelStore 获取或创建 ViewModel。View 重建时，Fragment 仍可能是同一个实例，ViewModel 不需要跟着 Binding 一起重新创建。

### 16.2 为什么监听器和状态收集都在 onViewCreated()

这两个操作都依赖当前 View 的控件。onViewCreated() 表示 View 已创建，可以访问 Binding。每次 View 重建，都会重新注册监听器和启动新的收集任务。

### 16.3 为什么使用 viewLifecycleOwner

Fragment 对象可能仍存在，但它的 View 已经销毁。收集 UI 状态应绑定到 viewLifecycleOwner，而不是 Fragment 本身的 lifecycle，否则在返回栈等场景可能继续持有已经销毁的 View。

### 16.4 为什么要比较文本后再 setText()

如果每次 StateFlow 发射都无条件 setText()，程序化设置文本也会触发 TextWatcher，继而再次调用 onQueryChanged()。比较当前文本和新值可以避免不必要的重复更新，也避免光标频繁跳动。

这里仍然要留意：真实搜索页面还需要处理 IME、光标、输入法组合文本、去抖和请求取消；这些不属于这个最小演示的目标。

## 17. Java 项目如何使用 ViewModel 与 LiveData

如果你维护的是 Java/XML 老项目，可以先不引入 Kotlin Flow。ViewModel 与 LiveData 已经足以建立清晰的 UI 状态边界。

```java
public class SearchViewModel extends ViewModel {
    private final MutableLiveData<String> query =
            new MutableLiveData<>("");

    public LiveData<String> getQuery() {
        return query;
    }

    public void onQueryChanged(String value) {
        query.setValue(value == null ? "" : value);
    }
}
```

Activity 中：

```java
public class SearchActivity extends AppCompatActivity {
    private SearchViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        viewModel = new ViewModelProvider(this)
                .get(SearchViewModel.class);

        EditText input = findViewById(R.id.queryInput);
        TextView output = findViewById(R.id.queryOutput);

        viewModel.getQuery().observe(this, value -> {
            String safeValue = value == null ? "" : value;
            if (!input.getText().toString().equals(safeValue)) {
                input.setText(safeValue);
                input.setSelection(safeValue.length());
            }
            output.setText(safeValue);
        });

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                viewModel.onQueryChanged(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }
}
```

这段 Java 代码演示 ViewModel 与 LiveData 的基础分工。它没有包含 SavedStateHandle；如果要支持系统状态恢复，需要通过支持 SavedStateHandle 的 ViewModel 创建路径，并在 ViewModel 中读取/写入 handle。不要把 LiveData 本身误认为持久化机制。

Kotlin StateFlow 与 Java LiveData 不是简单的一一替换关系，但它们都可以作为 UI 可观察状态的承载方式。后续案例会继续讲 StateFlow 的组合、转换和 UDF。

## 18. SavedStateHandle + Factory：什么时候需要自己创建 Factory

Sample 使用 Fragment KTX 的默认 `by viewModels()`，ViewModel 只有 SavedStateHandle 依赖，因此框架可以处理创建。

当 ViewModel 同时需要自定义 Repository 等依赖时，普通构造函数不能由系统凭空提供 Repository。此时需要 Factory 或依赖注入框架。

一个简化的 Factory 结构：

```kotlin
val searchViewModelFactory = viewModelFactory {
    initializer {
        SearchViewModel(
            savedStateHandle = createSavedStateHandle(),
            repository = repository
        )
    }
}

// In a Fragment, the factory can be supplied to the ViewModel delegate:
// private val viewModel: SearchViewModel by viewModels {
//     searchViewModelFactory
// }
```

这里使用 Lifecycle 提供的 viewModelFactory / initializer API，需导入 androidx.lifecycle.viewmodel.initializer、viewModelFactory 及 createSavedStateHandle 对应扩展。repository 由当前 DI/组合根提供。若项目使用 Hilt，则优先按 Hilt 的 ViewModel 注入方式组织，不要同时再手工 new Factory。Factory 的职责是组装依赖，不是把 ViewModel 当作普通单例缓存。

## 19. 测试：验证状态读写，而不是只验证页面没崩溃

Sample 单元测试位于：

`samples/android-modern/app/src/test/java/com/example/androidmodernlab/case02/QueryViewModelTest.kt`

```kotlin
@Test
fun queryIsExposedAndUpdatedThroughSavedStateHandle() {
    val handle = SavedStateHandle(mapOf("query" to "android"))
    val viewModel = QueryViewModel(handle)

    assertEquals("android", viewModel.query.value)
    viewModel.onQueryChanged("kotlin")
    assertEquals("kotlin", viewModel.query.value)
    assertEquals("kotlin", handle.get<String>("query"))
}
```

这项测试验证三件事：

1. 创建 ViewModel 时，SavedStateHandle 中已有值能成为 StateFlow 初始值。
2. 调用 ViewModel 事件入口后，StateFlow 发出更新后的值。
3. SavedStateHandle 中保存的值也被同步更新。

它**没有**验证 Android 系统真的杀死并恢复了应用进程。单元测试里的 SavedStateHandle 是内存对象；进程恢复需要宿主、SavedStateRegistry 和系统任务恢复流程共同参与，应通过设备/模拟器测试。

建议补充的边界测试：

| 场景 | 验证点 |
|---|---|
| key 不存在 | 初始值为空字符串 |
| 初始值为 android | query.value 为 android |
| 更新为 kotlin | StateFlow 和 handle 都为 kotlin |
| 更新为空字符串 | 空输入被正常保存 |
| 连续更新多个值 | 最终状态为最后一次输入 |
| Fragment View 重建 | 新 View 能重新渲染 ViewModel 当前值 |

## 20. 手工验证配置变化与进程恢复

### 20.1 旋转屏幕

1. 打开 Case 02。
2. 输入 `android lifecycle`。
3. 旋转设备。
4. 确认输入框和下方展示文本仍为 `android lifecycle`。
5. 继续输入，确认新 View 仍能正常更新。

旋转时通常是 Activity/Fragment View 重建，而 ViewModel 在同一 ViewModelStore 作用域内保留。这个实验主要验证 ViewModel 的配置变化复用，不等同于进程恢复。

### 20.2 模拟系统回收进程

1. 在模拟器开启开发者选项。
2. 输入一段关键词并让应用进入后台。
3. 使用开发者选项中的“不保留活动”或系统允许的进程回收方式进行实验。
4. 从最近任务返回应用，观察宿主是否通过系统保存状态流程重建。
5. 检查 query 是否恢复。

不同系统版本、厂商系统和操作路径可能影响实验结果。不要用强制停止（Force stop）代替系统进程回收测试；强制停止会改变任务和恢复语义。

### 20.3 真实业务数据怎么办

假设搜索结果有 500 条商品。不要把 500 条 Product 塞进 SavedStateHandle。只保存 query、categoryId、sortOrder 等参数；页面重新创建时，根据这些参数从 Repository/Room/服务端重新加载列表。

## 21. 常见问题深入分析

### Q1：ViewModel 是否等于屏幕旋转保存数据？

不是。它是由 ViewModelStore 管理的状态持有者。旋转只是它最常见的使用场景之一；它还可以承载请求协调、页面状态和业务事件处理。

### Q2：用户按返回键离开页面，ViewModel 还在吗？

如果对应 Fragment/Activity 的 ViewModelStoreOwner 被永久移除或结束，ViewModel 会被清理。不要依赖已经离开的页面 ViewModel 保存需要长期存在的数据。

### Q3：SavedStateHandle 是否保证所有数据都能恢复？

不保证。它依赖 Android 保存/恢复状态机制，适合小型 UI 参数，不是数据库，也不适合敏感凭据和大型数据。

### Q4：ViewModel 能否保存 Context？

不要保存 Activity Context。某些特殊场景可以通过 Application 级依赖，但应优先把平台依赖放到 Repository/UseCase 等层，避免 ViewModel 直接依赖界面对象。若确实需要 Android 应用级上下文，使用 AndroidViewModel 也要有明确理由。

### Q5：为什么不直接在 Fragment 中保存 query？

Fragment 字段可能在 Fragment 实例仍存在时保留，但 View/Fragment 重建和进程恢复有不同语义。把页面状态交给 ViewModel/SavedStateHandle，职责更清晰，也更容易测试。

### Q6：StateFlow 会不会自动保存状态？

不会。StateFlow 只是在内存中持有并广播当前值。Sample 之所以能在 SavedStateHandle 中保存 query，是因为 StateFlow 由 SavedStateHandle.getStateFlow() 提供。普通 MutableStateFlow 不会自动持久化。

## 22. 个人实战：订单列表筛选页

请独立完成一个订单列表筛选页，不直接复制 Sample。

### 需求

页面包含：
- 订单编号关键字输入框。
- 订单状态筛选（全部、待支付、已完成）。
- 当前筛选条件摘要。
- 一个“清空筛选”按钮。

### 状态设计

建议先定义：

```kotlin
data class OrderFilter(
    val keyword: String = "",
    val status: String = "all"
)
```

SavedStateHandle 分别保存 `keyword` 和 `status`，或者保存可支持状态恢复的轻量筛选参数。不要保存订单列表本身。

### 实现要求

1. 创建 OrderFilterViewModel。
2. 使用 SavedStateHandle 管理 keyword 与 status。
3. 暴露只读 StateFlow。
4. Fragment 使用 viewLifecycleOwner 收集状态。
5. 程序化更新控件时防止监听器反馈循环。
6. 点击清空筛选时，通过 ViewModel 事件入口更新状态。
7. 旋转设备后筛选条件保留。
8. 写单元测试覆盖初始值、修改值和清空操作。

### 自查问题

- 为什么 keyword/status 属于页面状态，而订单数据不应该塞入 SavedStateHandle？
- Activity 级 ViewModel 与 Fragment 级 ViewModel 有什么区别？
- StateFlow 与 SavedStateHandle 各自负责什么？
- 进程被系统回收后，为什么 ViewModel 本身不会继续存在？
- 如果用户选中的 status 已经不再被服务端支持，页面应如何处理？

## 23. 最终验收标准

| 验收项 | 通过条件 |
|---|---|
| 生命周期理解 | 能解释 ViewModelStoreOwner 与 ViewModel 的关系 |
| 状态职责 | 能区分 ViewModel、SavedStateHandle、Room |
| 代码实现 | 能独立实现 query 的读写和 StateFlow 暴露 |
| UI 收集 | 使用 viewLifecycleOwner 与 repeatOnLifecycle |
| 反馈环路 | 程序化更新 EditText 不产生无意义重复事件 |
| 单元测试 | 覆盖初始值、更新和空值 |
| 设备测试 | 旋转后页面参数恢复 |
| 进程恢复认知 | 能说明系统保存恢复的前提与限制 |
| Java 迁移 | 能用 ViewModelProvider + LiveData 改造旧页面 |
| 架构边界 | ViewModel 不持有 Binding、Activity 或 Fragment |

完成独立订单筛选练习并保留测试/设备验证证据后，再更新个人进度表。Sample 工程存在、CI 通过或文档写完，都不代表个人已经掌握本课。


## 12. 统一实验交付：基础版、完整实现与 Wrong → Fixed

### 12.1 基础实现（Minimum）

用一个 `SavedStateHandle` 保存单个查询字符串，并通过 `getStateFlow("query", "")` 暴露只读状态。Sample 对应 `case02/QueryViewModel.kt`。

~~~kotlin
class QueryViewModel(
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    val query = savedStateHandle.getStateFlow("query", "")
    fun onQueryChanged(value: String) {
        savedStateHandle["query"] = value
    }
}
~~~

### 12.2 完整实现（Complete）

在基础版上，UI 通过生命周期感知方式收集状态；ViewModel 不持有 View/Activity；输入变更写入 SavedStateHandle。SavedStateHandle 适合保存少量、可序列化的界面恢复状态，不是数据库，也不应存放大型对象或业务数据集合。

### 12.3 错误演示：只把查询保存在 ViewModel 普通字段

~~~kotlin
// WRONG：只在当前 ViewModel 实例内存活
class QueryViewModel : ViewModel() {
    var query: String = ""
        private set

    fun onQueryChanged(value: String) {
        query = value
    }
}
~~~

**触发条件：** Activity/进程重建导致 ViewModel 实例不再可用，而查询值没有写入可恢复的 SavedStateHandle。

**表现与根因：** 新 ViewModel 的普通字段回到默认值；普通 ViewModel 能跨配置变更保留实例，但不能单独保证系统进程死亡后的状态恢复。

**修复：** 将可恢复的轻量 UI 状态写入 SavedStateHandle，并从其 StateFlow 读取；修复实现见 `QueryViewModel.kt`。

**防回归验证：** `QueryViewModelTest.queryIsExposedAndUpdatedThroughSavedStateHandle` 验证初始值读取、更新和 handle 中的值同步。该单元测试不等同于真实系统进程回收/任务恢复测试；进程恢复仍需按 Sample Lab 手工场景验证。

### 12.4 测试与实验入口

- 自动化：`QueryViewModelTest`（JVM 单元测试），执行 `gradle :app:testDebugUnitTest`。
- 覆盖：SavedStateHandle 初始查询读取、更新后 StateFlow 值变化、handle 保存值同步。
- 手工：输入关键词并旋转设备；如需验证系统保存状态恢复，使用真实任务恢复场景，不要把普通旋转当作进程死亡。
- 重置：从首页重新进入 Case 02，输入框为空；每次测试创建独立 SavedStateHandle。
- 代码路径：`case02/QueryViewModel.kt` 与 `case02/QueryViewModelTest.kt`。

