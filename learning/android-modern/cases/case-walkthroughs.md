# Android 现代化开发：19 个案例逐步实战讲义

> 本文深化原案例集。请按编号学习，每课都要动手实现、验证和复盘。代码是核心教学骨架，具体工程需补充 imports、Gradle 依赖、错误映射与业务类型；不宣称它们已组成完整且已设备验证的 App。

## 学习方法
1. 先理解问题和心智模型，再看 API。
2. 对照旧 Java/XML 写法，明确迁移收益。
3. 按步骤逐条实现，每完成一步就编译或运行。
4. 阅读代码时回答：谁创建、谁持有、何时销毁、在哪执行、失败如何传播？
5. 完成练习与验收后再进入下一课；先完成 01–18 主线，19 为选修。

## 工程约定
统一通过 Version Catalog 管理 AGP/Kotlin/Jetpack 版本；UI → ViewModel → Repository → DataSource；状态不可变且单向流动；UI 收集绑定 Lifecycle；日志脱敏；存量项目小步迁移；测试优先覆盖业务边界。

---

## 案例 01：View Binding 与 Fragment 生命周期

### 1. 要解决的问题
Fragment 的 View 会销毁重建，Fragment 实例可能仍留在返回栈。

### 2. 核心心智模型
Binding 只在 onCreateView 到 onDestroyView 有效；ViewModel 不持有 View。

### 3. 分步实施
1. 启用 viewBinding
2. inflate binding
3. onViewCreated 绑定事件
4. onDestroyView 清空
5. 旋转和返回栈反复验证。

### 4. 核心代码
```kotlin
private var _binding: FragmentProductBinding? = null
private val binding get() = checkNotNull(_binding)
override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
 _binding = FragmentProductBinding.inflate(i, c, false); return binding.root
}
override fun onDestroyView() { _binding = null; super.onDestroyView() }
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
增加 loading/empty/error 状态；反复进出页面。

### 6. 运行与测试验证
旋转、返回、快速切换；检查旧 View 引用和重复监听。

### 7. 常见错误
不要在 onCreate 访问 binding；不要将 binding 放 ViewModel。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
View 销毁但 Fragment 仍存在时为什么不能用 binding？

---

## 案例 02：ViewModel 与 SavedStateHandle

### 1. 要解决的问题
Activity 字段旋转后丢失，全局单例又造成页面状态耦合。

### 2. 核心心智模型
ViewModel 跨配置变更保留，不保证跨进程；SavedStateHandle 保存轻量状态；Room 保存长期业务数据。

### 3. 分步实施
1. 创建 ViewModel
2. query/filter 写入 SavedStateHandle
3. Repository 加载列表
4. UI 按生命周期收集
5. 测试旋转与进程恢复。

### 4. 核心代码
```kotlin
class SearchVM(private val saved: SavedStateHandle): ViewModel() {
 val query = saved.getStateFlow("query", "")
 fun update(v: String) { saved["query"] = v }
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
增加筛选项，旋转后保留筛选，重建后恢复关键词。

### 6. 运行与测试验证
模拟旋转、后台杀进程、任务结束后重启。

### 7. 常见错误
ViewModel 不持有 Activity/View；SavedStateHandle 不是数据库。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
ViewModel 与 SavedStateHandle 各负责什么？

---

## 案例 03：Coroutines 与结构化并发

### 1. 要解决的问题
Thread/Handler 和回调嵌套使取消与错误传播复杂。

### 2. 核心心智模型
协程是任务不是线程；Dispatcher 决定执行上下文；父子 Job 构成结构化并发。

### 3. 分步实施
1. Repository 暴露 suspend
2. ViewModel 用 viewModelScope
3. IO 切换上下文
4. 并行任务用 coroutineScope
5. runTest 验证取消。

### 4. 核心代码
```kotlin
fun load() = viewModelScope.launch {
 try { _state.value = UiState.Success(withContext(Dispatchers.IO) { repo.load() }) }
 catch (e: CancellationException) { throw e }
 catch (e: Exception) { _state.value = UiState.Error(e) }
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
并行加载用户资料和推荐列表，定义部分失败策略。

### 6. 运行与测试验证
模拟延迟、异常、离开页面时取消。

### 7. 常见错误
不要 GlobalScope；不要吞 CancellationException；不要 Thread.sleep。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
Dispatcher.IO 是否意味着协程就是线程？

---

## 案例 04：Flow、StateFlow 与 UDF

### 1. 要解决的问题
多个 LiveData/回调互相改状态，页面容易不一致。

### 2. 核心心智模型
Flow 是异步流；StateFlow 有当前值；UDF 是状态向下、事件向上。

### 3. 分步实施
1. 定义不可变 UiState
2. Repository 暴露 Flow
3. ViewModel map/combine/stateIn
4. UI 生命周期收集
5. 事件回传 ViewModel。

### 4. 核心代码
```kotlin
data class SearchState(val items: List<Product> = emptyList())
val state = repo.observe().map(::SearchState)
 .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchState())
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
实现 300ms 防抖搜索，旧请求不能覆盖新结果。

### 6. 运行与测试验证
验证初始、加载、成功、错误及快速输入。

### 7. 常见错误
StateFlow 会重放当前值；一次性事件不要误当状态。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
StateFlow 和普通 Flow 的关键区别？

---

## 案例 05：Retrofit、OkHttp 与 Repository

### 1. 要解决的问题
Activity 直接请求和解析 JSON，网络细节与 UI 耦合。

### 2. 核心心智模型
Retrofit 描述 API；OkHttp 负责请求执行；DTO 贴近协议，Domain Model 面向业务。

### 3. 分步实施
1. 定义 DTO/API
2. 配置超时和脱敏日志
3. 创建 Retrofit
4. Repository 转换模型
5. 映射错误
6. MockWebServer 测试。

### 4. 核心代码
```kotlin
interface ProductApi {
 @GET("products/{id}") suspend fun get(@Path("id") id: String): ProductDto
}
class ProductRepo(private val api: ProductApi) {
 suspend fun get(id: String) = api.get(id).toDomain()
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
实现列表、详情、搜索和统一错误类型。

### 6. 运行与测试验证
MockWebServer 返回 200/401/500/超时/非法 JSON。

### 7. 常见错误
日志不打印 Token；DTO/Response 不直接泄漏给 UI。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
为什么 DTO 与业务 Model 分离？

---

## 案例 06：Room、SQL 与 Migration

### 1. 要解决的问题
手写 SQLite 容易遗漏资源；业务数据不适合放偏好设置。

### 2. 核心心智模型
Entity 是表；DAO 是查询边界；Migration 保证升级不丢数据。

### 3. 分步实施
1. 设计 Entity/索引
2. DAO 用 suspend 写、Flow 查
3. 复用 Database
4. schema 入库
5. 版本升级写 Migration
6. MigrationTestHelper 验证。

### 4. 核心代码
```kotlin
@Entity data class ProductEntity(@PrimaryKey val id: String, val title: String)
@Dao interface ProductDao {
 @Query("SELECT * FROM ProductEntity") fun observe(): Flow<List<ProductEntity>>
 @Upsert suspend fun upsert(items: List<ProductEntity>)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
v1 升 v2 增加 favorite 字段并保留旧数据。

### 6. 运行与测试验证
测试空库、升级、重复写入、事务回滚。

### 7. 常见错误
生产环境不要用 destructiveMigration 掩盖问题。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
Migration 为什么需要版本化和测试？

---

## 案例 07：DataStore 与缓存策略

### 1. 要解决的问题
SharedPreferences 模型弱；结构化列表不应塞偏好设置。

### 2. 核心心智模型
Preferences 存小型键值；Proto 存 schema 设置；Room 存业务数据。

### 3. 分步实施
1. 创建单一 DataStore
2. 封装 SettingsRepository
3. edit 原子写
4. Room 缓存业务数据
5. 定义 TTL 和缓存策略。

### 4. 核心代码
```kotlin
val theme = dataStore.data.map { it[THEME_KEY] ?: "system" }
suspend fun setTheme(v: String) { dataStore.edit { it[THEME_KEY] = v } }
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
主题即时生效；商品先展示 Room 缓存再刷新网络。

### 6. 运行与测试验证
断网启动、缓存过期、并发写入、重启验证。

### 7. 常见错误
UI 不直接访问 DataStore；缓存必须有失效规则。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
主题偏好与商品列表分别放哪里？

---

## 案例 08：Navigation、深链与返回栈

### 1. 要解决的问题
Bundle 传大对象会膨胀；深链和返回栈处理易错。

### 2. 核心心智模型
导航只传稳定 ID；目标页从 Repository 加载；Deep Link 参数是不可信输入。

### 3. 分步实施
1. 画页面流程
2. 定义类型安全 Route
3. 详情按 ID 加载
4. 配置 App Links
5. 登录后续接操作
6. 测试冷/热启动。

### 4. 核心代码
```kotlin
@Serializable data class ProductRoute(val productId: String)
composable<ProductRoute> { entry ->
 ProductScreen(entry.toRoute<ProductRoute>().productId)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
分享商品链接；登录后返回详情并继续收藏。

### 6. 运行与测试验证
adb 打开深链；测试未知 ID、非法参数和返回栈。

### 7. 常见错误
不传大型对象；不要相信外部 URI。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
深链为什么传 ID 而不是整个对象？

---

## 案例 09：依赖注入与 Hilt

### 1. 要解决的问题
手动 new 导致依赖图隐藏、测试难替换。

### 2. 核心心智模型
构造器注入表达依赖；@Binds 绑定接口；@Provides 创建第三方对象；Scope 控制生命周期。

### 3. 分步实施
1. 画依赖图
2. 配置 Hilt Application
3. 区分 Inject/Binds/Provides
4. 选 Scope
5. 测试替换 Fake。

### 4. 核心代码
```kotlin
@Module @InstallIn(SingletonComponent::class)
abstract class RepoModule {
 @Binds abstract fun bind(impl: DefaultRepo): ProductRepository
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
将 API/DAO/Repository 注入 ViewModel，测试替换 Fake。

### 6. 运行与测试验证
检查循环依赖、Scope 和 Context 类型。

### 7. 常见错误
不要全部 Singleton；Hilt 不是 Service Locator。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
@Binds 和 @Provides 适用场景？

---

## 案例 10：Paging 3

### 1. 要解决的问题
手写滚动监听或全量加载造成内存和分页边界问题。

### 2. 核心心智模型
PagingSource 加载页；Pager 生成 PagingData；RemoteMediator 协调远端与本地；LoadState 驱动 UI。

### 3. 分步实施
1. 确认分页协议
2. 实现 load/nextKey
3. Repository 返回 Pager.flow
4. cachedIn
5. UI 展示刷新/追加/重试
6. 进阶 RemoteMediator。

### 4. 核心代码
```kotlin
val flow = Pager(PagingConfig(pageSize = 20)) {
 ProductPagingSource(api)
}.flow.cachedIn(viewModelScope)
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
覆盖空页、最后一页、重复数据、游标失效。

### 6. 运行与测试验证
测试 nextKey、刷新和追加错误。

### 7. 常见错误
不要把 PagingData 转完整 List。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
PagingSource 与 RemoteMediator 分别负责什么？

---

## 案例 11：WorkManager 与后台任务

### 1. 要解决的问题
用 Service/定时器做所有任务，进程死亡后工作丢失。

### 2. 核心心智模型
WorkManager 用于可延迟可靠任务；前台服务用于用户可感知持续任务；AlarmManager 用于精确时刻。

### 3. 分步实施
1. 定义 Worker 输入和幂等键
2. 设约束
3. 选唯一策略
4. 重试退避
5. 调用 Repository
6. 测试断网与重复入队。

### 4. 核心代码
```kotlin
val req = OneTimeWorkRequestBuilder<SyncWorker>()
 .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
 .build()
WorkManager.getInstance(context).enqueueUniqueWork("sync", ExistingWorkPolicy.KEEP, req)
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
离线收藏恢复网络后同步，服务端用 operationId 去重。

### 6. 运行与测试验证
断网入队、恢复网络、重复 enqueue、重启和取消。

### 7. 常见错误
不保证精确执行时刻；Worker 可能重试，写操作必须幂等。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
为什么同步操作必须幂等？

---

## 案例 12：Compose 声明式 UI

### 1. 要解决的问题
命令式 UI 手动同步文字、进度、可见性，容易不一致。

### 2. 核心心智模型
Composable 描述 UI；状态变化触发重组；重组不是整页无条件重绘。

### 3. 分步实施
1. 创建 Compose Activity/Theme
2. 拆 Screen/组件
3. 状态和回调参数化
4. LazyColumn 稳定 key
5. Preview 覆盖状态。

### 4. 核心代码
```kotlin
@Composable fun ProductCard(item: Product, onClick: () -> Unit) {
 Card(onClick = onClick) { Column(Modifier.padding(16.dp)) { Text(item.title); Text(item.price) } }
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
构建商品列表卡片，支持长标题、深色主题、空态和无障碍。

### 6. 运行与测试验证
Compose UI Test 验证文本和点击；Preview 检查状态。

### 7. 常见错误
Composable 内不要直接请求网络；注意 Modifier 顺序。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
重组与 View invalidate 有何不同？

---

## 案例 13：Compose 状态提升、Effect 与导航

### 1. 要解决的问题
状态放在 Composable 内会丢失；副作用可能因重组重复执行。

### 2. 核心心智模型
remember 是组合期状态；rememberSaveable 保存轻量 UI 状态；ViewModel 管业务状态；Effect 绑定副作用生命周期。

### 3. 分步实施
1. 拆 stateless UI
2. Route 连接 ViewModel
3. 选状态所有者
4. 选择 Effect
5. 处理一次性导航事件。

### 4. 核心代码
```kotlin
@Composable fun LoginRoute(vm: LoginViewModel = hiltViewModel()) {
 val state by vm.uiState.collectAsStateWithLifecycle()
 LoginScreen(state, onSubmit = vm::submit)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
登录表单旋转保留输入；重复点击只提交一次；成功只导航一次。

### 6. 运行与测试验证
验证重组不重复请求、Effect key 和恢复状态。

### 7. 常见错误
LaunchedEffect 不是通用事件总线；避免随机 key。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
rememberSaveable 与 ViewModel 保存什么？

---

## 案例 14：View 与 Compose 渐进互操作

### 1. 要解决的问题
旧项目担心 Compose 必须整体重写。

### 2. 核心心智模型
ComposeView 把 Compose 放进 View；AndroidView 把 View 放进 Compose；Composition 与宿主生命周期对齐。

### 3. 分步实施
1. 选低风险组件
2. 嵌入 ComposeView
3. 设置销毁策略
4. 注入状态和回调
5. 必要时 AndroidView 包装旧控件
6. 回归主题/insets。

### 4. 核心代码
```kotlin
composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
composeView.setContent { ProductPriceCard(price, onClick) }
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
只迁移详情页价格卡片，保留 Fragment 与 ViewModel。

### 6. 运行与测试验证
旋转、返回、重复创建销毁 Fragment，检查释放。

### 7. 常见错误
View 与 Compose 不要同时维护同一业务状态。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
为什么 ComposeView 要跟随 View 生命周期？

---

## 案例 15：单元、Flow 与 UI 测试

### 1. 要解决的问题
手工点测和真实网络/sleep 导致慢且不稳定。

### 2. 核心心智模型
单元测试验证规则；集成测试验证组件协作；UI 测试验证用户行为；优先 Fake 边界依赖。

### 3. 分步实施
1. 测 mapper/use case
2. Fake Repository 测 ViewModel
3. runTest 控时
4. 测试 Flow
5. Room 内存库测 DAO
6. Compose/Espresso 测关键路径。

### 4. 核心代码
```kotlin
@Test fun loadSuccess() = runTest {
 val vm = ProductViewModel(FakeRepository())
 vm.load(); advanceUntilIdle()
 assertEquals(expected, vm.uiState.value.products)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
搜索覆盖成功、空态、失败、重试和旧请求取消。

### 6. 运行与测试验证
CI 连续运行稳定；不依赖真实网络和固定 sleep。

### 7. 常见错误
避免 Thread.sleep；不要只验证私有方法调用次数。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
Fake Repository 为什么比大量 Mock 更稳定？

---

## 案例 16：R8、Release、Baseline Profiles 与性能

### 1. 要解决的问题
只打 Debug 或关闭 minify 无法证明发布包可用。

### 2. 核心心智模型
R8 做收缩/优化/混淆；mapping 还原堆栈；Macrobenchmark 测量；Baseline Profile 优化常用路径。

### 3. 分步实施
1. 建立 Release 变体
2. 记录基线
3. 启用 minify/shrink
4. 精确 keep
5. 归档 mapping
6. 安装 Release 回归
7. 测启动与滚动。

### 4. 核心代码
```kotlin
release {
 isMinifyEnabled = true
 isShrinkResources = true
 proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
增加 Release smoke test；记录包体积与启动 P50/P90。

### 6. 运行与测试验证
assembleRelease、安装、核心流程回归、mapping 归档、性能对比。

### 7. 常见错误
不要全局 keep **；不要只测 Debug；mapping 不可丢。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
mapping 为什么必须与发布版本一一对应？

---

## 案例 17：大屏、折叠屏与自适应 UI

### 1. 要解决的问题
按型号或横竖屏硬编码，resize 后布局挤压或留白。

### 2. 核心心智模型
WindowSizeClass 描述当前窗口；信息架构决定单栏/双栏；折叠姿态影响布局。

### 3. 分步实施
1. 按窗口宽度分类
2. Compact 单栏
3. Medium/Expanded 双栏
4. 选中 ID 提升到状态层
5. 处理分屏/resize/Insets。

### 4. 核心代码
```kotlin
when (widthClass) {
 COMPACT -> SinglePane(selectedId)
 MEDIUM -> ListDetailPane(selectedId)
 EXPANDED -> ExpandedCatalog(selectedId)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
手机点商品跳页；平板右侧显示详情；resize 后保留选择。

### 6. 运行与测试验证
多窗口宽度、横竖屏、分屏和连续 resize。

### 7. 常见错误
不要按设备型号决定布局；横屏不等于大屏。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
窗口尺寸为何比设备型号更适合布局判断？

---

## 案例 18：综合项目：离线优先目录 App

### 1. 要解决的问题
单体页面混合网络、数据库和 UI；断网无法展示或编辑。

### 2. 核心心智模型
feature/core 分层；Repository 统一本地/远程；Room 是本地读模型；WorkManager 同步待办。

### 3. 分步实施
1. 写需求
2. 建最小模块
3. 先做 Room 本地列表
4. 接 Retrofit
5. 定义离线操作和幂等键
6. 接 ViewModel/Compose/Hilt/Paging/WorkManager
7. 补测试/R8。

### 4. 核心代码
```kotlin
app/
core:model/ core:network/ core:database/ core:datastore/
data:repository/
feature:home/ feature:detail/ feature:favorites/
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
实现离线收藏、恢复同步和冲突策略；明确版本号或 last-write-wins。

### 6. 运行与测试验证
首次联网、断网重启、离线编辑、恢复网络、重复同步和 Release 安装。

### 7. 常见错误
不要拆过多模块；feature 不依赖其他 feature 内部实现；Worker 不是数据源。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
离线优先为什么通常让 UI 观察 Room？

---

## 案例 19：Kotlin Multiplatform 跨平台边界（选修）

### 1. 要解决的问题
重复规则导致 Android/iOS 行为差异；过度共享 UI 又牺牲平台体验。

### 2. 核心心智模型
commonMain 放平台无关逻辑；androidMain/iosMain 实现平台能力；共享业务不要求共享 UI。

### 3. 分步实施
1. 挑纯模型/计算
2. 抽象时钟等平台能力
3. commonMain 实现规则
4. 平台 source set 实现接口
5. commonTest 验证。

### 4. 核心代码
```kotlin
// commonMain
interface Clock { fun nowMillis(): Long }
class CouponRule(private val clock: Clock) {
 fun isValid(expireAt: Long) = clock.nowMillis() < expireAt
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
共享商品模型、价格和优惠券规则；两端各自提供 Clock，UI 保持原生。

### 6. 运行与测试验证
commonTest 覆盖边界时间，并在 Android/iOS target 运行。

### 7. 常见错误
commonMain 不依赖 android.*；先验证依赖平台支持。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
哪些逻辑适合 commonMain，哪些留在平台层？

---

## 阶段毕业标准
| 阶段 | 案例 | 通过标准 |
|---|---|---|
| UI 与状态基础 | 01–04 | 生命周期正确、状态有所有者、协程可取消、Flow 单向流动 |
| 数据与工程组织 | 05–09 | 网络/数据库/设置边界清晰，导航安全，依赖可替换 |
| 大列表与新 UI | 10–14 | 分页状态完整、后台任务可靠、Compose 与 View 共存 |
| 质量与系统适配 | 15–17 | 测试稳定、Release 可用、性能有数据、大屏自适应 |
| 综合实战 | 18 | 离线读写、同步幂等、模块依赖清晰、Release 可安装 |
| 选修扩展 | 19 | 能判断共享边界并运行公共测试 |

**交付边界：** 课程文档、代码骨架和可运行 Android 工程是不同交付物。Lab 需逐步实现、编译、测试和设备验证；只有验证通过后才能宣称工程可构建。
