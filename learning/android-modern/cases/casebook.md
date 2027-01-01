# Android 现代化开发：19 个完整实战案例

本案例集按从 View Binding 时代到 Compose-first Android 的技术依赖关系排序。每个案例都包含业务问题、原理、核心代码、实操、练习和验收。代码片段展示关键结构，外围依赖和完整工程实现由综合 Lab 分阶段承载。

<a id="case-01"></a>
## 案例 01：View Binding 与 Fragment 生命周期

### 要解决的问题
findViewById/ButterKnife 到类型安全绑定；Fragment 的 View 生命周期独立于 Fragment 实例。

### 核心知识
Activity binding 通常随 Activity；Fragment binding 必须随 View 销毁。

### 关键代码
```kotlin
private var _binding: FragmentDetailBinding? = null
private val binding get() = requireNotNull(_binding)
override fun onDestroyView() { super.onDestroyView(); _binding = null }
```

### 实操步骤
启用 viewBinding；替换 View 查找；把 binding 限定在 onCreateView 到 onDestroyView；验证旋转和返回栈。

### 练习任务
增加收藏按钮，验证重复进入、快速点击和 View 重建。

### 验收标准
- [ ] 无旧 binding 泄漏；销毁后置空；监听器不重复；业务状态不放 binding。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-02"></a>
## 案例 02：ViewModel 与 SavedStateHandle

### 要解决的问题
ViewModel 跨配置变更保留内存状态；SavedStateHandle 用于进程重建时恢复轻量状态。

### 核心知识
ViewModel 不是永久数据库，SavedStateHandle 也不是安全存储。

### 关键代码
```kotlin
class SearchViewModel(private val state: SavedStateHandle) : ViewModel() {
 val query = state.getStateFlow("query", "")
 fun update(value: String) { state["query"] = value }
}
```

### 实操步骤
拆分 UI 状态；将状态放入 ViewModel；轻量筛选条件用 SavedStateHandle；网络数据重新从 Repository 加载。

### 练习任务
实现筛选页，旋转与模拟进程回收后恢复关键字、排序和 tab。

### 验收标准
- [ ] ViewModel 不引用 View；不保存大对象、密码或 token；区分旋转和进程死亡。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-03"></a>
## 案例 03：Coroutines 与结构化并发

### 要解决的问题
把回调异步改为可取消、可组合的协程；理解 Dispatcher、Job、异常和取消。

### 核心知识
suspend 不自动切线程；取消是协作式的；异常传播取决于 Scope。

### 关键代码
```kotlin
suspend fun load(id: String) = coroutineScope {
 val item = async { api.item(id) }
 val stock = async { api.stock(id) }
 Detail(item.await(), stock.await())
}
```

### 实操步骤
封装 suspend API；使用 viewModelScope；区分 launch/async；明确 IO/CPU 调度；保留 CancellationException。

### 练习任务
并行加载详情和库存，加入超时、取消及单个子任务失败策略。

### 验收标准
- [ ] 无 GlobalScope；不阻塞主线程；页面退出可取消；测试不靠真实 sleep。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-04"></a>
## 案例 04：Flow、StateFlow 与 UDF

### 要解决的问题
用单一不可变 UiState 表达加载、数据、空态和错误；UI Action 向上、状态向下。

### 核心知识
StateFlow 是状态容器，不是所有一次性事件的通用总线。

### 关键代码
```kotlin
val results = query.debounce(300).distinctUntilChanged()
 .flatMapLatest(repository::search)
 .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
```

### 实操步骤
定义 UiState；输入变更作为 Action；用 debounce/flatMapLatest；repeatOnLifecycle 收集；Compose 使用 collectAsStateWithLifecycle。

### 练习任务
搜索页支持快速输入、空结果、错误和重试，过期请求不得覆盖新结果。

### 验收标准
- [ ] 只暴露只读 StateFlow；停止可见时停止收集；状态不会互相矛盾。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-05"></a>
## 案例 05：Retrofit、OkHttp 与 Repository

### 要解决的问题
隔离 HTTP DTO 和业务模型；统一错误映射、鉴权、超时和日志脱敏。

### 核心知识
不要把所有异常吞成空列表；重试要考虑幂等性。

### 关键代码
```kotlin
sealed interface Result<out T> {
 data class Ok<T>(val value: T): Result<T>
 data class Fail(val reason: Failure): Result<Nothing>
}
interface ProductRepository { suspend fun products(): Result<List<Product>> }
```

### 实操步骤
定义 DTO/Model；封装 API；Repository 映射异常；处理 401/超时/解析失败；UI 只依赖接口。

### 练习任务
模拟 401、超时、空列表和错误 JSON，UI 展示可恢复错误。

### 验收标准
- [ ] UI 不依赖 Retrofit；DTO 不泄漏到 UI；日志不包含 token/密码。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-06"></a>
## 案例 06：Room、SQL 与 Migration

### 要解决的问题
实现离线收藏，掌握 Entity、DAO、索引、事务和数据库版本迁移。

### 核心知识
避免生产环境 destructive migration；Room 是 SQLite 抽象而非数据库本身。

### 关键代码
```kotlin
@Entity(tableName="favorites") data class Favorite(
 @PrimaryKey val productId: String, val title: String
)
@Dao interface FavoriteDao {
 @Query("SELECT * FROM favorites") fun observe(): Flow<List<Favorite>>
}
```

### 实操步骤
设计主键/索引；DAO 返回 Flow；Repository 映射实体；新增字段写 Migration；用内存数据库测试。

### 练习任务
从 v1 增加备注字段升级 v2，验证旧收藏不丢失。

### 验收标准
- [ ] 迁移测试通过；无主线程数据库；事务边界明确；数据变更自动更新 UI。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-07"></a>
## 案例 07：DataStore 与缓存策略

### 要解决的问题
轻量设置用 DataStore；结构化业务数据用 Room；明确缓存 freshness 和失效策略。

### 核心知识
DataStore 不是 Room 的替代品；不要每个 Activity 创建实例。

### 关键代码
```kotlin
val theme = dataStore.data.map { it[THEME_KEY] ?: "system" }
suspend fun setTheme(value: String) {
 dataStore.edit { it[THEME_KEY] = value }
}
```

### 实操步骤
盘点 SharedPreferences；创建单例 DataStore；封装 SettingsRepository；定义缓存优先/网络优先/过期刷新策略。

### 练习任务
主题切换立即生效；商品页先展示缓存，再后台刷新。

### 验收标准
- [ ] UI 不直接读写 DataStore；不把大列表塞入偏好设置；缓存规则可测试。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-08"></a>
## 案例 08：Navigation、深链与返回栈

### 要解决的问题
用类型安全参数组织页面流；外部链接可安全打开详情；登录后续接原操作。

### 核心知识
导航参数不是业务数据总线；目标页应从 Repository 加载数据。

### 关键代码
```kotlin
@Serializable data class ProductRoute(val productId: String)
// composable<ProductRoute> { entry ->
//   ProductScreen(entry.toRoute<ProductRoute>().productId)
// }
```

### 实操步骤
画目的地流程；route 只传稳定 ID；实现登录拦截；配置 App Links；验证返回栈与冷启动深链。

### 练习任务
分享商品链接，冷启动/热启动均可打开；登录后回到原详情。

### 验收标准
- [ ] 参数校验；不传大型对象；防止重复导航。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-09"></a>
## 案例 09：依赖注入与 Hilt

### 要解决的问题
理解构造器注入、对象图和作用域；测试时可替换 Fake 实现。

### 核心知识
不要为了 Hilt 把所有对象设为 Singleton。

### 关键代码
```kotlin
@Module @InstallIn(SingletonComponent::class)
abstract class RepoModule {
 @Binds abstract fun bind(impl: DefaultRepo): ProductRepository
}
```

### 实操步骤
先画手工依赖图；区分 Inject/Provides/Binds；理解 Scope；为测试替换 Fake；检查循环依赖。

### 练习任务
把网络、数据库、Repository 注入 ViewModel，单测中替换 Fake。

### 验收标准
- [ ] 无 service locator；Scope 与生命周期匹配；测试不访问真实网络。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-10"></a>
## 案例 10：Paging 3

### 要解决的问题
实现可刷新、可重试、加载状态清晰的大列表；进阶使用 RemoteMediator 同步网络和 Room。

### 核心知识
不要把 PagingData 转成完整 List 再缓存。

### 关键代码
```kotlin
val products = Pager(PagingConfig(pageSize = 20)) {
 ProductPagingSource(api)
}.flow.cachedIn(viewModelScope)
```

### 实操步骤
确认分页协议；实现 PagingSource；暴露 Flow<PagingData>；实现刷新/追加/重试；进阶加 RemoteMediator。

### 练习任务
覆盖最后一页、空页、重复数据、游标失效和加载失败。

### 验收标准
- [ ] 不一次性加载全部列表；刷新和追加状态分离；key 不跳页不重复。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-11"></a>
## 案例 11：WorkManager 与后台任务

### 要解决的问题
按任务语义选择 WorkManager、Foreground Service 或 AlarmManager；实现约束、重试、唯一性和幂等。

### 核心知识
WorkManager 不保证精确执行时刻；前台服务受系统版本与权限限制。

### 关键代码
```kotlin
val request = OneTimeWorkRequestBuilder<SyncWorker>()
 .setConstraints(Constraints.Builder()
  .setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
WorkManager.getInstance(context).enqueueUniqueWork("sync", ExistingWorkPolicy.KEEP, request)
```

### 实操步骤
定义输入输出；设置约束；选择唯一策略；处理退避、取消和进度；验证断网和重复 enqueue。

### 练习任务
离线收藏恢复网络后同步，同一商品多次修改只提交最终状态。

### 验收标准
- [ ] 任务可恢复、幂等、重试有退避；不把 WorkManager 当秒级定时器。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-12"></a>
## 案例 12：Compose 声明式 UI

### 要解决的问题
理解 Composable、Modifier、重组、Preview 和 Material 3；UI 由状态驱动。

### 核心知识
重组不等于整页无条件重绘；副作用不要直接写在组合体中。

### 关键代码
```kotlin
@Composable fun ProductCard(item: Product, onClick: () -> Unit) {
 Card(onClick = onClick) {
  Column(Modifier.padding(16.dp)) { Text(item.title); Text(item.price) }
 }
}
```

### 实操步骤
创建 Compose Activity/Theme；用 LazyColumn；理解 Modifier 顺序；用 Preview 覆盖状态；事件通过参数向上。

### 练习任务
构建商品列表卡片，支持深色主题、长标题、空态和无障碍语义。

### 验收标准
- [ ] 列表有稳定 key；Composable 不直接请求网络；Preview 覆盖关键状态。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-13"></a>
## 案例 13：Compose 状态提升、Effect 与导航

### 要解决的问题
区分 remember、rememberSaveable、ViewModel 状态；掌握 Effect 生命周期和导航事件。

### 核心知识
LaunchedEffect 不是通用事件总线；不要每次重组重复触发请求。

### 关键代码
```kotlin
@Composable fun LoginRoute(vm: LoginViewModel = hiltViewModel()) {
 val state by vm.uiState.collectAsStateWithLifecycle()
 LoginScreen(state, onSubmit = vm::submit)
}
```

### 实操步骤
状态提升到合适所有者；选择 LaunchedEffect/DisposableEffect；处理表单校验、导航和重复事件。

### 练习任务
登录表单旋转后状态恢复，成功只导航一次，不重复提交。

### 验收标准
- [ ] Effect key 正确；状态不放全局单例；页面可 Preview 和测试。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-14"></a>
## 案例 14：View 与 Compose 渐进互操作

### 要解决的问题
通过 ComposeView/AndroidView 在旧工程逐页迁移，处理 Composition 生命周期。

### 核心知识
混合迁移比全量重写风险低；注意 Fragment View 生命周期。

### 关键代码
```kotlin
composeView.setViewCompositionStrategy(
 ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
)
composeView.setContent { ProductCard(product, onClick) }
```

### 实操步骤
选择低风险组件；嵌入 ComposeView；必要时 AndroidView 包装旧控件；对齐 Theme/insets/无障碍；逐页回归。

### 练习任务
只把旧详情页的价格卡片迁移为 Compose，保留 Fragment 与 ViewModel。

### 验收标准
- [ ] 销毁 View 时 Composition 释放；旋转/返回正确；状态来源唯一。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-15"></a>
## 案例 15：单元、Flow 与 UI 测试

### 要解决的问题
建立测试金字塔：业务逻辑、ViewModel/Flow、数据库集成和用户可见 UI 行为。

### 核心知识
大量 mock 内部实现会让测试脆弱；优先 Fake 边界依赖。

### 关键代码
```kotlin
@Test fun load_success() = runTest {
 val vm = ProductViewModel(FakeRepository())
 vm.load(); advanceUntilIdle()
 assertEquals(expected, vm.uiState.value.products)
}
```

### 实操步骤
测试 mapper/use case；Fake Repository 测 ViewModel；runTest 控制时间；测试 Flow 状态序列；Espresso/Compose Test 验证 UI。

### 练习任务
搜索功能覆盖成功、空态、失败、重试和过期请求取消。

### 验收标准
- [ ] 不依赖真实网络和 sleep；测试确定性强；关键业务分支有覆盖。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-16"></a>
## 案例 16：R8、Release、Baseline Profiles 与性能

### 要解决的问题
从 Debug 能跑提升到 Release 可发布；用基准测量启动/滚动并验证混淆。

### 核心知识
不要全局 keep 掩盖问题；Debug 成功不代表 Release 成功。

### 关键代码
```kotlin
release {
 isMinifyEnabled = true
 isShrinkResources = true
 proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
}
```

### 实操步骤
建立启动基线；启用 R8；根据反射/序列化需求写精确 keep；归档 mapping；用 Macrobenchmark 和 Baseline Profile 测量。

### 练习任务
构建并安装 Release，验证核心流程；建立冷启动基准并对比优化前后。

### 验收标准
- [ ] Release 核心功能通过；Mapping 归档；性能结果记录设备和场景。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-17"></a>
## 案例 17：大屏、折叠屏与自适应 UI

### 要解决的问题
基于窗口可用尺寸组织信息架构，而非按设备型号或固定 dp 判断。

### 核心知识
不要只按设备型号判断；横屏不是简单拉伸手机布局。

### 关键代码
```kotlin
when (widthClass) {
 COMPACT -> SinglePane()
 MEDIUM -> ListDetailPane()
 EXPANDED -> ExpandedCatalog()
}
```

### 实操步骤
定义 compact/medium/expanded；实现列表详情双栏；处理 resize、分屏、折叠铰链和姿态变化；多尺寸测试。

### 练习任务
手机点详情跳页，宽屏右侧显示详情；窗口变化后保持选择项。

### 验收标准
- [ ] 窗口变化不崩溃；宽屏信息密度合理；布局切换后状态保留。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-18"></a>
## 案例 18：综合项目：离线优先目录 App

### 要解决的问题
把前 17 案例整合为可扩展多模块项目：登录、搜索、详情、收藏、离线、设置、同步和性能验证。

### 核心知识
不要一开始拆太多模块；UseCase 只在复杂规则或复用有价值时引入。

### 关键代码
```kotlin
app/  core:model/ core:network/ core:database/ core:datastore/
 data:repository/ feature:home/ feature:detail/
 feature:favorites/ feature:settings/ feature:login/
```

### 实操步骤
先做需求/数据模型；建立最小模块边界；完成网络+Room；用 ViewModel/StateFlow；引入 Hilt/Paging/WorkManager/Compose；补测试/R8/性能。

### 练习任务
设计离线收藏冲突合并策略，并实现断网编辑、恢复网络同步。

### 验收标准
- [ ] 核心流程可运行；模块无环；离线可读；测试覆盖关键逻辑；Release 可安装。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---

<a id="case-19"></a>
## 案例 19：Kotlin Multiplatform 跨平台边界

### 要解决的问题
判断哪些 Kotlin 逻辑值得共享；理解 commonMain/androidMain/iosMain，UI 不必强制共享。

### 核心知识
不要一开始共享 UI；不要把 KMP 当成所有 Android 库都可跨平台。

### 关键代码
```kotlin
// commonMain
interface Clock { fun nowMillis(): Long }
class CouponRule(private val clock: Clock) {
 fun valid(expireAt: Long) = clock.nowMillis() < expireAt
}
```

### 实操步骤
从纯 Kotlin 模型/校验开始；抽象平台能力；验证 iOS 调用与错误映射；评估共享收益和调试成本。

### 练习任务
共享商品模型、价格规则和优惠券校验，Android/iOS 分别提供 Clock。

### 验收标准
- [ ] commonMain 不依赖 android.*；有 commonTest；能解释共享收益和平台边界。
- [ ] 能解释技术边界、生命周期和失败场景。
- [ ] 至少完成一个自动化测试或可重复验证。
- [ ] 能对比旧实现与新实现，并说明迁移风险。

### 复盘问题
1. 这项技术解决了旧方案的什么痛点？
2. 关键状态和对象由谁持有？生命周期何时结束？
3. 出错、取消、进程重建或系统限制发生时会怎样？
4. 在存量 Java/XML 项目中应整体替换还是渐进迁移？

---


## 案例顺序与阶段验收

- 01–04：掌握 View 生命周期、状态持有、协程和 Flow。
- 05–09：掌握网络、数据持久化、导航和依赖注入。
- 10–14：掌握分页、后台任务、Compose 和混合迁移。
- 15–18：掌握测试、Release 质量、性能、大屏和综合工程。
- 19：选修跨平台能力。

完成 18 后，能够独立设计现代 Android 原生业务应用；19 是跨平台扩展，不是 Android 基础毕业门槛。
