> Android Modern · 案例 13 · 基础
>
> **内容状态：Guide（详细讲义）**。本课重点是状态所有权与副作用生命周期。

# 案例 13：Compose 状态提升、Effect 与导航

## 0. 学习目标

掌握 Compose 状态放在哪里、如何向上提升、如何保存、何时使用 ViewModel，以及 LaunchedEffect、DisposableEffect、SideEffect 的区别。最终能避免重组时重复执行副作用。

## 1. 状态所有权

- remember：在当前 Composition 中记忆对象；离开组合后通常丢失。
- rememberSaveable：通过 SavedStateRegistry 保存可保存的轻量 UI 状态。
- ViewModel：保存页面/业务状态，跨配置变化保留。
- Room/DataStore：持久化业务数据和偏好。

不要把 rememberSaveable 当数据库，也不要把所有输入框状态都强行放进 ViewModel。状态应放在“所有需要读取和修改它的 UI 的最低共同祖先”。

## 2. 状态提升（State Hoisting）

~~~kotlin
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text("搜索商品") }
    )
}
~~~

SearchField 不持有自己的 query；调用方提供当前值和更新回调。这样组件可预测、可测试，也能被多个页面复用。

## 3. Route 与 Screen 分离

~~~kotlin
@Composable
fun ProductRoute(viewModel: ProductViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProductScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onProductClick = viewModel::selectProduct
    )
}

@Composable
fun ProductScreen(
    state: ProductUiState,
    onRefresh: () -> Unit,
    onProductClick: (String) -> Unit
) {
    // 纯 UI：根据 state 绘制页面，回调向上报告用户动作
}
~~~

Route 连接 ViewModel、导航和生命周期；Screen 尽量只接受状态和回调，方便 Preview 和测试。

## 4. Effect API 选择

| API | 何时使用 | 典型场景 |
|---|---|---|
| LaunchedEffect(key) | 进入组合或 key 变化时启动协程，离开/换 key 时取消 | 根据参数加载一次 UI 相关数据、动画 |
| rememberCoroutineScope | 在点击等回调中启动组合范围协程 | Snackbar、滚动动画 |
| DisposableEffect(key) | 注册资源并在离开/换 key 时清理 | 生命周期观察者、监听器 |
| SideEffect | 成功提交重组后同步非 Compose 对象 | 更新分析 SDK 的轻量属性 |
| produceState | 将外部异步来源转为 Compose State | callback API 适配 |
| derivedStateOf | 派生状态变化频率低于输入时减少无用更新 | 滚动阈值判断 |

不要因为 API 名称相似就互换使用；先明确副作用的启动条件、取消条件和清理动作。

## 5. LaunchedEffect 示例

~~~kotlin
@Composable
fun ProductDetail(productId: String, viewModel: ProductViewModel) {
    LaunchedEffect(productId) {
        viewModel.load(productId)
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProductDetailScreen(state)
}
~~~

key 是 productId：ID 改变时旧协程取消并启动新任务。不要使用每次重组都会变化的随机 key。若数据加载本来由 ViewModel 根据 route 参数驱动，应避免 Route 和 ViewModel 两边重复发起同一请求。

## 6. 导航与一次性事件

导航属于副作用，不应在普通 Composable 每次执行时直接调用。可以由用户点击回调触发 NavController.navigate；若 ViewModel 产生导航意图，需要考虑重组、生命周期、重复消费与进程恢复。

不要把 replay=0 的 SharedFlow 当作必达队列。更稳妥的设计通常是：
- 由 UI 用户动作直接调用导航回调；或
- 将需要恢复的目标表达为可观察状态，并在导航完成后显式更新状态。
具体方案取决于产品要求，避免“一次性事件”抽象过度复杂。

## 7. 常见错误

- 把所有状态都放在 ViewModel，导致简单输入框也过度耦合。
- 把业务状态放在 remember，旋转后丢失。
- 在 Composable 函数体直接执行导航或请求。
- LaunchedEffect 使用不稳定 key。
- DisposableEffect 注册监听却忘记 onDispose。
- SideEffect 中执行耗时操作。
- Route 和 ViewModel 重复加载同一数据。
- 事件在无订阅者时丢失，却误以为 SharedFlow 一定送达。

## 7.1 Compose 性能：先诊断，再优化

Compose 的性能不是尽可能减少重组次数。重组是正常机制，应该先用 Layout Inspector、Compose compiler reports 和 Macrobenchmark 确认真正的热点，再优化有成本的路径。

- **Strong skipping**：Kotlin 2.0.20 起默认启用。restartable Composable 即使有 unstable 参数也可能可跳过；stable 参数按 equals 比较，unstable 参数按实例身份 === 比较。若每次重组都创建新 List/对象，仍可能触发子树更新。
- **稳定性推断**：优先不可变模型、只读接口和明确状态边界；不要为骗过编译器随意加 @Stable/@Immutable，标注必须满足契约。
- **Lazy key/contentType**：key 必须唯一、稳定、Bundle-saveable；异构列表提供 contentType，避免不同结构复用同一 slot。
- **重组范围**：把高频变化状态的读取尽量推迟到实际使用位置；使用 lambda modifier（如 offset lambda）让读取落在合适阶段。
- **derivedStateOf**：当高频输入变化而派生结果变化频率较低时使用；简单表达式或每次输入都改变输出时，通常不需要。
- **副作用 key**：LaunchedEffect/DisposableEffect 的 key 必须表达副作用依赖；key 变化意味着取消/清理并重新启动，避免随机值、临时对象和过度宽泛 key。
- **Strong skipping 不是免测性能开关**：跳过也有参数比较成本；不要以 recomposition count 单一指标代表帧时间或用户体验。

### LazyColumn 的 key + contentType

~~~kotlin
LazyColumn {
    items(
        items = rows,
        key = { row -> row.stableId },
        contentType = { row -> row.visualType }
    ) { row ->
        when (row.visualType) {
            RowType.Product -> ProductRow(row)
            RowType.Ad -> SponsoredRow(row)
        }
    }
}
~~~

### derivedStateOf 的正确使用

~~~kotlin
val listState = rememberLazyListState()
val showScrollToTop by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 0 }
}
~~~

只有当输入频繁变化而布尔结果不会每次变化时，derivedStateOf 才能减少无意义的失效；不要把 firstVisibleItemIndex 放进 remember key，否则每次滚动都会重建 derived state。

## 8. 实操步骤

1. 实现无状态 SearchField。
2. 在 Screen 上层持有 query。
3. 把可恢复的输入状态改为 rememberSaveable。
4. 将商品列表业务状态放入 ViewModel。
5. 使用 Route 收集 StateFlow。
6. 为真正依赖 productId 的副作用选择 LaunchedEffect(key)。
7. 给监听器增加 DisposableEffect 清理。
8. 测试旋转、参数变化、快速导航和重复点击。

## 9. 测试与验收

- UI 测试：输入值、点击回调和状态渲染。
- 重组测试：父状态变化不重复提交请求。
- Effect 测试：key 变化时旧任务取消。
- 生命周期测试：页面离开时监听器释放。
- 验收：能解释 remember/rememberSaveable/ViewModel 的边界，并能为一个 Effect 说明其 key 与清理时机。

练习：登录表单旋转后保留输入；重复点击只提交一次；成功后只导航一次。思考：一个 Snackbar 显示失败后旋转屏幕，你希望它再次显示吗？这个产品决策如何影响状态建模？

[上一案例](../12-jetpack-compose/README.md) · [下一案例](../14-view-compose-interop/README.md) · [性能与自适应进阶 Case 24](../24-compose-performance-adaptive/README.md)


## 官方资料

- [Compose stability](https://developer.android.com/develop/ui/compose/performance/stability)
- [Strong skipping](https://developer.android.com/develop/ui/compose/performance/stability/strongskipping)
- [Compose performance best practices](https://developer.android.com/develop/ui/compose/performance/bestpractices)

## 12. Sample Lab：Compose 状态、Effect 与导航实战

首页点击 `13 Compose Nav`。首页使用 rememberSaveable 保存计数，LaunchedEffect 触发 Snackbar 一次性副作用，Navigation Compose 管理 Home 与 Detail route。

源码：`samples/android-modern/app/src/main/java/com/example/androidmodernlab/case13/Case13Activity.kt`。

运行验收：增加计数，进入 p-200 详情，再返回首页，确认计数仍为 1；进入页面时显示 Snackbar。Case13ComposeTest 覆盖状态保存和导航往返。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
将 Screen 写成只接收 state 与 callbacks 的无状态 Composable；Route 负责收集 ViewModel 状态，导航由明确用户动作或受控状态触发。

### Complete
补齐 remember/rememberSaveable/ViewModel 边界、Effect key、DisposableEffect 清理、导航重复消费与旋转恢复验证。

### Wrong → Fixed：使用不稳定 LaunchedEffect key
**触发：** key 每次重组都变化（例如临时对象或随机值）。**错误：** Effect 反复取消并重启，可能重复加载或重复显示 Snackbar。**根因：** key 没有表达副作用真正依赖的输入。**修复：** 使用稳定业务 ID；纯用户点击动作通过回调触发，不要用 Effect 模拟点击。**防回归：** Case13ComposeTest 验证状态保存与导航往返；额外检查参数变化时旧任务取消。若 CI 只编译 AndroidTest 源码，不得称 UI 测试已执行。

### 测试与实验
入口：Sample Lab「13 Compose Nav」。自动化源码：Case13ComposeTest；源码编译与模拟器执行是两种证据。模拟器执行命令：connectedDebugAndroidTest（需可用设备/模拟器）。手工检查计数保存、Snackbar 与 Home/Detail 返回。
