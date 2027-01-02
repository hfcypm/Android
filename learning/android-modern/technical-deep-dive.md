# Android Modern 24 个课程案例：技术深度讲解与代码审查手册

> 本文是 24 个课程案例的第二层讲义：解释为什么这样设计、代码实际经过哪些层、最容易误解的边界，以及当前 Sample 能证明什么。以 `samples/android-modern` 的可运行代码为准；若某一功能仍是 Fake 或手工验收，会明确标出，不把课程蓝图说成已实现产品。
>
> 建议顺序：先读对应 Case README，再按本手册中的源码路径逐个打开文件，最后完成每章练习。

## 全局阅读方法：每个案例都沿着同一条链路

1. **入口**：MainActivity / NavHost 如何把用户带进案例。
2. **输入**：按钮、Intent、系统回调或网络响应从哪里来。
3. **状态所有者**：ViewModel、Repository、Room、DataStore 或 Compose State 谁拥有状态。
4. **异步边界**：协程、Flow、WorkManager 或系统 Activity Result 在哪里切换执行时机。
5. **输出**：UI 如何观察状态；用户退出时哪些资源/观察者会释放。
6. **失败路径**：取消、异常、空数据、重建、断网、权限撤销时会发生什么。
7. **证据**：对应测试文件是否存在、CI 是否实际执行，设备验证是否另有要求。

不要只记 API 名称。学习目标是能从一次点击追踪到最终 UI 更新，并能解释取消、重建、失败时状态为什么仍然正确。

---

## Case 01 — View Binding 与 Fragment View 生命周期

**源码阅读**：`case01/Case01Fragment.kt`、`Case01JavaFragment.java`、`Case01ProductAdapter.java`。

**核心机制**：Fragment 实例的生命周期长于它的 View。进入返回栈后，Fragment 可能保留，但旧 View 树已经销毁。Binding 持有 View 引用，所以它必须与 View 生命周期同寿命，而不是与 Fragment 实例同寿命。

**执行链**：`onCreateView` inflate Binding → 返回 root → `onViewCreated` 设置 Adapter/监听器 → 使用 `viewLifecycleOwner` 收集 UI 数据 → `onDestroyView` 清空 Binding。RecyclerView 的 ViewHolder 负责复用 item View；`onCreateViewHolder` 创建，`onBindViewHolder` 将当前 position 的数据绑定到复用 View。

**常见错误**：把 Binding 声明为永久非空属性并在 `onDestroyView` 后继续访问；或在 Fragment 生命周期而非 View 生命周期中收集 Flow，导致旧 View 被闭包持有。

**修复原则**：`private var _binding: XBinding? = null`，仅在 View 创建后访问；销毁时置 null；UI collect 放在 `viewLifecycleOwner.repeatOnLifecycle(STARTED)` 内。不要把 Adapter position 长期缓存，点击时优先读取 `bindingAdapterPosition` 并检查 `NO_POSITION`。

**尚需验证**：反复进入/退出、旋转、快速滚动和列表更新的设备/FragmentScenario 测试。View Binding 生成类本身并不提供生命周期安全。

**练习**：故意删除 `onDestroyView` 中的置空，观察 LeakCanary/测试行为；再恢复并解释为什么 Fragment 本身没有销毁也必须清空 Binding。

## Case 02 — ViewModel 与 SavedStateHandle

**源码阅读**：`case02/QueryViewModel.kt`、`Case02Fragment.kt`、`QueryViewModelTest.kt`。

**核心机制**：ViewModel 由 ViewModelStore 管理，在配置变化时通常保留；SavedStateHandle 是可参与系统保存/恢复的轻量状态容器。二者不是永久数据库，也不保证所有进程/任务场景都能恢复。

**必须区分四种情形**：
- 屏幕旋转：Activity/Fragment 重建，ViewModel 通常仍在同一个 ViewModelStore。
- 系统杀进程后恢复任务：ViewModel 对象消失，SavedStateHandle 中已保存的支持类型状态可重新提供。
- 用户主动结束任务/清除数据：不能把 SavedStateHandle 当作必须恢复的持久化保证。
- 业务长期数据：应进入 Room/DataStore/服务端，而不是塞进 SavedStateHandle。

**常见错误**：把大型列表、Bitmap、Repository 或敏感 Token 放入 SavedStateHandle；把 ViewModel 当作跨进程单例。

**修复原则**：只保存恢复 UI 所需的最小 key/filter/scroll state；大数据通过 ID 从 Repository 重新加载。测试 SavedStateHandle 的初始值、更新值和默认值，并单独说明测试不能模拟真实系统进程回收的全部行为。

**练习**：保存筛选条件 ID，不保存完整商品对象；解释进程重建后如何重新从 Repository 查询。

## Case 03 — Coroutines 与结构化并发

**源码阅读**：`case03/Case03ViewModel.kt`、`GreetingRepository.kt`、`Case03ViewModelTest.kt`。

**核心机制**：协程不是线程。CoroutineScope 定义任务生命周期；Job 构成父子关系；取消沿父子结构传播。ViewModel 的 `viewModelScope` 在 ViewModel 清除时取消其子任务。

**要理解的边界**：
- `launch` 适合启动不直接返回值的任务；`async` 返回 Deferred。
- `withContext` 切换执行上下文并等待结果，不是创建任意生命周期的新 scope。
- Dispatcher 决定任务在哪类执行器调度，不等同业务线程安全。
- `CancellationException` 是协作式取消信号，不应被通用 `catch(Exception)` 吞掉。
- `coroutineScope` 的子任务失败通常会使作用域失败；`supervisorScope` 改变子任务失败传播策略，但仍要处理异常。

**常见错误**：在 ViewModel 中使用 `GlobalScope`；在 catch 中把取消包装成普通错误；阻塞主线程。

**修复原则**：让任务挂在正确 owner scope；阻塞 I/O 使用合适 Dispatcher；捕获普通异常前重新抛出 CancellationException；为并发子任务明确失败策略。

**练习**：启动两个子任务，让一个失败；分别用 coroutineScope 和 supervisorScope 观察兄弟任务行为。

## Case 04 — Flow、StateFlow 与单向数据流

**源码阅读**：`case04/ProductSearchViewModel.kt`、`ProductSearchRepository.kt`、`ProductSearchViewModelTest.kt`。

**核心机制**：普通 Flow 通常是冷流，收集时才执行上游；StateFlow 是热状态流，始终有当前值并向新订阅者重放最新值。UI State 是状态快照，不是一次性事件队列。

**必须讲清**：
- `map`、`filter`、`combine` 转换数据流。
- `flatMapLatest` 在新输入到来时取消旧内层流，适合搜索请求；这不是服务器端撤销已经执行操作的保证。
- `stateIn` 将 Flow 转为 StateFlow；`SharingStarted.WhileSubscribed` 的停止/重启行为受订阅者影响。
- UI 使用 `repeatOnLifecycle` 收集，避免不可见页面持续工作。
- 一次性导航/Toast 事件不应随意塞入会重放的 StateFlow，否则新订阅者可能重复消费。

**常见错误**：多个 UI 层重复收集同一冷流导致重复请求；使用 `collect` 而不考虑生命周期；将一次性事件当持久状态。

**练习**：快速输入三个关键词，观察旧请求取消；解释客户端取消和服务端请求已处理之间的区别。

## Case 05 — Retrofit、OkHttp 与 Repository

**源码阅读**：`case05/PostsApi.kt`、`PostsServiceFactory.kt`、`PostsRepository.kt`、`Case05ViewModel.kt`、`PostsRepositoryTest.kt`。

**实际实现注意**：Sample 使用 Gson converter（`converter-gson`），不要把讲义中的 Moshi 片段误认为当前 Sample 配置。当前 Repository 的基本路径是 Retrofit DTO → `toDomain()` → Domain Post；若教学展示 Result/DataResult 错误映射，必须标为进阶层，而不能暗示当前代码已经这样做。

**核心机制**：Retrofit 根据接口注解构造 HTTP 请求；OkHttp 执行连接、拦截器、超时和底层 I/O；Converter 负责响应体解析。HTTP 4xx/5xx、网络 IOException、JSON 解析失败、协程取消是不同失败类别。

**生产设计**：Repository 应把 DTO 与 Domain 隔离；错误模型可区分网络不可用、HTTP 错误、解析错误和业务错误。不要把原始 ResponseBody 或 Retrofit 类型泄漏到 UI。重试要考虑幂等性；POST 不应无条件重放。Token 刷新要避免并发刷新风暴。

**常见错误**：把所有异常映射成“网络错误”；吞 CancellationException；在 UI 层直接调用 Retrofit；将错误响应当成功数据。

**练习**：使用 MockWebServer 覆盖 200、404、500、延迟超时、无效 JSON 和取消。每个测试说明它验证的是 API 层还是 Repository 层。

## Case 06 — Room、DAO 与数据库迁移

**源码阅读**：`case06/CatalogDatabase.kt`、`CatalogMigrations.kt`、`ProductEntity.kt`、`CatalogProductDao.kt`、`CatalogRepository.kt`、`CatalogDatabaseTest.kt`。

**核心机制**：Entity 是表结构映射；DAO 是 SQL 访问边界；Room 编译器生成实现并在编译期检查查询；Room Flow 查询会在相关表变更后重新发出结果。数据库版本升级必须覆盖从已发布旧版本到新版本的迁移路径。

**迁移要点**：修改 Entity 不会自动安全迁移用户数据库。Migration 描述 SQL 变更；迁移应保持数据、索引、默认值和约束一致。Schema JSON 应版本化提交，测试应从真实历史 schema 创建旧库再迁移。不要用 destructive fallback 掩盖生产迁移错误。

**本仓库测试说明**：当前 Case 06 的迁移测试使用 Robolectric 创建旧版本数据库并执行迁移验证；这与 MigrationTestHelper 不是同一测试实现。文档应按实际测试写法描述，若未来迁移到 MigrationTestHelper，再同步改代码与测试说明。

**案例隔离**：Case 06 使用自己的数据库文件。Case 18 可以复用 Entity/DAO 类型，但必须使用独立数据库文件，不能共享持久化数据。

**练习**：新增非空字段、索引和默认值；写出从 v1 到 v2 的 SQL；验证旧行内容和新约束。

## Case 07 — Preferences DataStore

**源码阅读**：`case07/SettingsRepository.kt`、`Case07ViewModel.kt`、`Case07Fragment.kt`、`SettingsRepositoryTest.kt`。

**核心机制**：DataStore 提供异步、基于 Flow 的持久化读写；`edit` 是事务式更新，不应在主线程同步读取文件。Preferences DataStore 使用类型化 Key，但不像 Proto DataStore 那样有 schema/强类型数据类。

**单例约束**：同一文件应使用一个 DataStore 实例。不要在多个对象中对同一文件重复创建 DataStore。默认值来自读取映射，不一定真实写进磁盘。重置应清除偏好值，再由读取映射返回默认值。

**Preferences vs Proto**：偏好键少、结构简单时 Preferences 轻便；需要稳定 schema、类型化对象和演进规则时考虑 Proto。迁移 SharedPreferences 时使用 DataStore migration，不要一边双写两套存储长期维持不一致。

**实验**：Sample 已提供 System/Light/Dark 和 Reset preference；Reset 是清空 DataStore key 后回到 system 默认值，不是删除整个应用数据。

**练习**：加入一个 Boolean 通知偏好；验证重启后持久化、Reset 后回默认值。

## Case 08 — Navigation、Deep Link 与 Back Stack

**源码阅读**：`case08_nav_graph.xml`、`Case08Activity.kt`、`Case08ListFragment.kt`、`Case08DetailFragment.kt`、`ProductRouteParser.kt`。

**核心机制**：NavController 管理 NavDestination back stack；参数通过 Safe Args/Arguments 或显式 route 传递。Deep Link 是外部输入，不能因为 Navigation 能解析就认为参数可信。

**必须区分**：显式 App 内导航、隐式 Intent、Deep Link intent filter、Android App Links 域名验证。示例域名 `example.com` 只是演示，不代表已完成 Digital Asset Links 验证。

**安全**：检查 ID 格式、业务对象是否存在、当前用户是否有权限。Deep Link 不应直接触发付款、删除、授权等敏感动作。

**练习**：从冷启动与已有任务两种状态打开链接；检查返回键与任务栈。构造超长、非法字符和不存在的商品 ID。

## Case 09 — Hilt 依赖注入

**源码阅读**：`case09/NetworkModule.kt`、`Case09ViewModel.kt`、`Case09Fragment.kt`、`InjectionModuleContractTest.kt`。

**核心机制**：Hilt 基于 Dagger 在编译期生成依赖图。Module 提供绑定；`@Provides` 适合通过方法创建对象，`@Binds` 适合把接口绑定到已有实现；Qualifier 用于区分同类型多实例。

**Scope 是生命周期契约**：SingletonComponent 的对象活到 Application 进程生命周期；ActivityRetained/ViewModel/Activity/Fragment 等 Component 有各自边界。Scope 不是“缓存越多越好”，生命周期不匹配会造成泄漏或共享状态污染。

**当前测试边界**：现有测试手动把 Fake PostsRepository 传给 ViewModel，验证的是依赖可替换和 ViewModel 行为，不是 Hilt 生成依赖图的集成测试。不要把它命名/描述为 Hilt graph test。

**练习**：为同类型两个 OkHttpClient 添加 Qualifier；画出 NetworkModule 的依赖图；说明哪个对象可以 Singleton、哪个不应 Singleton。

## Case 10 — Paging 3

**源码阅读**：`DemoProductsPagingSource.kt`、`PagingProductsRepository.kt`、`Case10ViewModel.kt`、`PagingProductAdapter.kt`、`PagingProductsRepositoryTest.kt`。

**核心机制**：PagingSource 定义如何从数据源加载一页；PagingConfig 决定 pageSize、prefetchDistance、初始加载大小和缓存；Pager 将加载过程变为 Flow<PagingData>；PagingDataAdapter 通过 DiffUtil 更新可见列表。

**Key 语义**：nextKey 必须代表下一页位置；末页返回 null。Offset 分页需要稳定排序；数据插入/删除可能导致 offset 漂移。Cursor 分页应使用服务端返回 cursor，而不是客户端猜测。真实数据库+网络缓存常用 RemoteMediator，RemoteMediator 负责协调远端页与本地库，UI 仍观察本地 PagingSource。

**常见错误**：永远返回同一个 nextKey 导致重复页；末页仍返回 key；忽略 LoadState；错误地把刷新和追加当同一种状态。

**练习**：让 Fake Source 第三页失败，显示 Retry；再模拟空页和重复 ID。

## Case 11 — WorkManager

**源码阅读**：`CatalogSyncWorker.kt`、`Case11ViewModel.kt`、`CatalogSyncWorkerTest.kt`。

**核心机制**：WorkManager 管理可延迟、可持久化的后台工作；它不是精确定时器。系统可能因 Doze、约束、配额和电量推迟执行。Worker 通过 Result.success/retry/failure 表达工作结果。

**唯一任务**：当前 ViewModel 使用 `enqueueUniqueWork(..., ExistingWorkPolicy.KEEP, ...)`，含义是已有同名任务未结束时保留旧任务，不再重复排入新任务。KEEP 不等于服务端幂等；服务端仍应使用 operationId 防止重复业务提交。

**失败分类**：可恢复错误返回 retry；不可恢复输入/业务错误返回 failure；取消应尊重 Worker 的停止信号。退避策略、约束和输入 Data 都应有边界。

**当前 Sample**：Worker 是延迟后返回成功的确定性演示，不是真实网络同步。测试证明给定输入会返回结果，不证明 Android 系统调度时间或服务端同步。

**练习**：补充缺少 syncId 的 failure 测试；增加可控 retry 测试；比较 KEEP、REPLACE、APPEND 的行为。

## Case 12 — Jetpack Compose 基础

**源码阅读**：`case12/Case12Activity.kt`、`Case12ComposeTest.kt`。

**核心机制**：Composable 是描述 UI 的函数，不应被当成普通一次性函数调用。状态读取触发相关范围重组；重组可能跳过、重复执行或以不同顺序执行，不能在 Composable 函数体直接做网络请求、写数据库或发导航副作用。

**State Hoisting**：把状态放到需要共享/保留的上层，子组件接收 state 与 event callback；让 UI 尽量成为 state → UI 的纯映射。

**稳定性与性能**：LazyColumn 使用稳定 key；昂贵计算使用 remember/derivedStateOf 时要基于真实成本；不要为了消除重组盲目加 remember。Modifier 顺序会影响布局、点击区域、绘制和 Insets。

**测试边界**：Compose UI 测试文件存在且 CI 编译测试源码；若 workflow 没有运行 connectedDebugAndroidTest，就不能宣称 UI 测试已执行。

**练习**：把网络调用从 Composable 移到 ViewModel；用状态参数和回调构建可预览、可测试的组件。

## Case 13 — Compose State、Effects 与 Navigation

**源码阅读**：`case13/Case13Activity.kt`、`Case13ComposeTest.kt`。

**Effect 选择**：
- LaunchedEffect(key)：进入组合时启动协程；key 改变时取消旧协程并启动新协程；离开组合时取消。
- DisposableEffect(key)：注册监听器/回调等需要成对清理的副作用。
- SideEffect：每次成功重组后向非 Compose 世界同步已提交状态；不要启动异步工作。
- rememberCoroutineScope：响应用户事件时启动协程，scope 随调用位置离开组合而取消。
- derivedStateOf：当输入状态变化频率高、派生值变化频率较低且确有优化收益时使用。

**常见错误**：把不稳定对象作为 Effect key 导致反复重启；遗漏 key 导致使用旧闭包；把一次性导航放进会重复重放的状态收集；在 Effect 中执行不可取消的阻塞工作。

**练习**：记录 LaunchedEffect 的启动/取消日志；改变 key；离开页面；解释每次回调为什么发生。

## Case 14 — View / Compose 互操作

**源码阅读**：`case14/Case14Activity.kt`、`activity_case14_interop.xml`。

**核心机制**：ComposeView 把 Compose Composition 放进传统 View 树；AndroidView 把传统 View 放入 Compose。互操作不是把两个 UI 系统简单混在一起，而是必须明确 View 生命周期、Composition 生命周期和状态所有权。

**关键 API**：ComposeView 的 ViewCompositionStrategy 决定何时释放 Composition；RecyclerView/Fragment 中应特别考虑 View 被 detach/re-attach 和 View 生命周期结束。AndroidView 的 factory 用于创建 View，update 用于把最新 Compose state 同步给 View。

**常见错误**：在每次 update 中重复创建 Listener；View 持有旧 Activity；Composition 在 Fragment View 销毁后仍存活；同一状态被 View 和 Compose 两边独立修改。

**练习**：旋转、进入返回栈、复用列表 item，观察 Composition dispose 与 Listener 清理。

## Case 15 — Android 测试策略

**源码阅读**：`Case15ViewModel.kt`、`Case15ViewModelTest.kt`、`Case15Fragment.kt`。

**测试层次**：纯函数/JVM 测试成本低；ViewModel/Repository 测试使用 Fake 与协程测试调度器；Robolectric 验证部分 Android framework 行为；Instrumented UI 测试运行在设备/模拟器；端到端测试覆盖真实用户流程但维护成本最高。

**可靠性原则**：测试必须隔离时钟、Dispatcher、网络、数据库与共享状态；不要依赖真实网络或固定 sleep；用 runTest、TestDispatcher、advanceUntilIdle 和 Flow 测试工具控制时序。测试名称应描述行为，不要将 Fake 测试叫作 Integration Test。

**练习**：构造一个会失败的 Fake Repository；验证 Loading → Error；用虚拟时间测试 debounce；说明测试运行于 JVM 还是设备。

## Case 16 — R8、Release 与 Baseline Profiles

**源码阅读**：`Case16ReleaseFragment.kt`、`app/build.gradle.kts`、`proguard-rules.pro`。

**R8**：Release 构建可做代码压缩、优化和混淆；资源压缩与代码压缩是相关但不同的步骤。Keep rule 应按反射、JNI、序列化或框架动态访问的真实需求添加，不能用全局 keep-all 逃避定位。

**排障**：线上堆栈要用匹配版本的 mapping.txt 还原；mapping 必须和对应发布制品一起归档，不能拿新版本 mapping 还原旧崩溃。

**Baseline Profile**：描述关键用户路径的预编译优化信息；必须用 Macrobenchmark/真实测量证明启动或滚动收益。Release APK 构建成功不等于性能已优化。

**练习**：故意移除一个确实需要反射访问的 keep rule，复现 Release-only 问题，再加最小规则并用 Release smoke test 验证。

## Case 17 — Adaptive UI 与大屏

**源码阅读**：`Case17Activity.kt`。

**核心机制**：自适应布局依据可用窗口空间决定导航/列表/详情结构，而不是仅判断设备品牌或“是不是平板”。窗口可能因分屏、桌面模式、折叠姿态和自由窗口变化而改变。

**状态与布局分离**：选中商品应保存稳定 ID；布局模式改变时，选择状态不应丢失。配置变化后要区分 remember 与 rememberSaveable；复杂业务状态可由 ViewModel 管理。列表到详情在窄屏是导航，在宽屏可能是双栏。

**当前 Sample 改进**：选择状态使用 rememberSaveable 的 stable ID；窄屏有列表/详情切换；宽屏显示列表+详情。600dp 仅是本演示断点，不等同官方 Window Size Class 完整方案。

**练习**：在 599dp/600dp 附近 resize；选中商品后旋转；窄屏打开详情再返回；验证 ID 不变。

## Case 18 — Offline First 综合案例

**源码阅读**：`case18/Case18Database.kt`、`OfflineCatalogRepository.kt`、`Case18ViewModel.kt`、`Case18Fragment.kt`、`OfflineCatalogRepositoryTest.kt`。

**核心机制**：Room 是 UI 的 Source of Truth；网络请求拿到数据后先写入本地库，UI 只观察本地 Flow。这样网络失败时，页面仍然可以展示旧缓存。读取路径与刷新路径分离，UI 不直接同时消费网络与数据库两份数据。

**原子刷新**：完整快照应先取回数据，再在数据库事务中替换本地快照；若 fetch 失败，不应先清库。增量 API 则需要按版本/时间戳 upsert 并明确删除语义，不能把增量响应当全量快照覆盖。

**本轮代码修复**：Case 18 使用独立数据库文件，避免和 Case 06 共享同一持久化数据；刷新失败通过 UiState 呈现并保留旧缓存；提供 Reset；快照替换在 Room transaction 中完成并检查重复 ID。

**明确限制**：当前远程数据源仍是 deterministic Fake，不是 Retrofit 服务端；当前案例没有生产 outbox、账号隔离、operationId 幂等协议、冲突解决和 WorkManager 同步闭环。课程蓝图中这些仍属于下一阶段，不得标为已实现。

**练习**：把 fetchSnapshot 替换为 MockWebServer；模拟断网、空快照、重复 ID、服务端删除商品；验证失败不清空缓存。

## Case 19 — Kotlin Multiplatform

**源码阅读**：`shared-kmp/build.gradle.kts`、`shared-kmp/src/commonMain/.../GreetingService.kt`、`shared-kmp/src/commonTest/.../GreetingServiceTest.kt`。

**核心机制**：commonMain 只能依赖所有目标都支持的 API；androidMain/iosMain 放平台实现；commonTest 放可跨平台运行的共享逻辑测试。不要把 Android Context、Activity、Room 或 Android-only SDK 放入 commonMain。

**expect/actual**：只有确实需要平台差异实现时才引入；不要为了“展示 KMP”把纯 Kotlin 逻辑强行抽象成 expect/actual。共享业务逻辑不意味着 UI、存储和平台生命周期都共享。

**构建边界**：Android/Linux CI 可以执行适用的 JVM/Android target 测试；iOS framework 与 iOS Simulator 测试需要 macOS/Xcode 环境。不能因为 KMP Gradle 配置声明了 iOS target 就声称 iOS framework 已成功构建。

**练习**：在 commonMain 加一个纯 Kotlin formatter，并写 commonTest；确认 Android app 不需要复制同一逻辑。

## Case 20 — Edge-to-edge、Insets 与 Predictive Back

**源码阅读**：`case20/Case20Activity.kt`。

**核心机制**：Edge-to-edge 允许应用内容绘制到系统栏后方；Insets 描述系统栏、IME、Cutout 等遮挡/安全区域。Insets 是几何信息，不是简单固定 padding。不同导航模式、横竖屏、键盘弹出都会改变值。

**消费规则**：同一 Insets 不应被父子层重复消费或重复叠加 padding；需要明确哪个布局层负责安全区域。safeDrawing 与 IME 的语义不同，键盘弹出时仅处理 safeDrawing 不一定能让输入框可见。

**Predictive Back**：真正的预测返回需要处理手势进度、取消和完成的动画/状态；一个 BackHandler 关闭 Dialog 只演示返回优先级，不等于完整预测返回动画支持。

**练习**：键盘弹出、手势导航/三键导航切换、状态栏透明、Dialog 返回；对比 safeDrawing 与 imePadding。

## Case 21 — Credential Manager 与 Passkeys

**源码阅读**：`PasskeyRequestValidator.kt`、`Case21Activity.kt`、`PasskeyRequestValidatorTest.kt`。

**核心机制**：Credential Manager 是 Android 侧凭据选择 API；Passkey 是 WebAuthn/FIDO 公钥凭据。服务端生成 challenge 与 request options；客户端交给系统凭据提供方；返回 assertion 后发送给服务端；服务端验证 challenge、签名、RP ID、origin、credential 与用户关系，再签发应用会话。

**本轮代码修复**：客户端输入校验不再只判断非空，而是要求合法 JSON object、string challenge 与 string rpId；仍然只是请求结构校验，不是密码学验证或服务端认证。

**安全边界**：不要日志记录 credential JSON、challenge 或 Token；不要客户端自行宣布 SignedIn；challenge 要短时、一次性并绑定会话；真实项目使用成熟 WebAuthn 服务端库。

**练习**：用 Fake Server 测试过期 challenge、重复 challenge、错误 origin、签名无效；设备端测试用户取消和无可用凭据。

## Case 22 — Photo Picker 与最小权限

**源码阅读**：`Case22Activity.kt`、`activity_case22.xml`。

**核心机制**：Photo Picker 返回的是 Content URI，不是文件系统路径。URI 代表由 ContentProvider 提供的资源引用；通过 ContentResolver 打开 InputStream/AssetFileDescriptor。不能把 URI 字符串当绝对路径，也不应为了选一张照片请求整个媒体库读取权限。

**生命周期**：用户取消时回调为 null/空列表；提供方 URI 的读取授权可能是临时的。若后台任务需要稍后读取，应根据契约申请持久授权或把内容复制到应用私有存储，并处理授权失败/文件不存在。

**当前 Sample**：通过 ContentResolver.openInputStream 在 IO Dispatcher 打开选中 URI，并仅读取前 16 bytes 演示流访问；这不是完整图片解码/上传实现。**生产上传**：读取流时检查 MIME、大小、方向和压缩策略；不要一次性把大文件全部读进内存；上传使用可取消任务并处理重试与临时文件清理。URI 不等于文件内容已上传。

**练习**：用 ContentResolver 获取 MIME 与流；取消选择；选多张；模拟 URI 不可访问；验证应用没有申请不必要的广泛媒体权限。

---

## 本轮代码与证据审计清单

| Case | 需要重点核对的实现/证据 | 当前必须保留的准确边界 |
|---|---|---|
| 01 | Binding 清理、ViewLifecycleOwner、RecyclerView 复用 | 需要 Fragment 生命周期自动化/设备验证 |
| 02 | SavedStateHandle 的最小状态恢复 | JVM 测试不等于真实系统杀进程验证 |
| 03 | Job 父子关系、取消、异常传播 | 测试覆盖的只是指定调度路径 |
| 04 | Flow 冷热、latest、生命周期收集 | StateFlow 不等于一次性事件总线 |
| 05 | Gson converter、DTO mapper、错误映射 | Sample 当前不是完整生产错误模型 |
| 06 | v1→v2 migration、schema、Room Flow | 当前是 Robolectric 迁移测试，不要误称 MigrationTestHelper |
| 07 | 单 DataStore 实例、事务、Reset | Preferences DataStore 不等于 Proto schema |
| 08 | route parser、外部输入校验、back stack | example.com 不是已验证 App Link |
| 09 | Hilt Module 与 Scope | Fake ViewModel 测试不等于 Hilt 图集成测试 |
| 10 | Paging key、末页、LoadState | Fake Source 不等于真实 cursor/RemoteMediator |
| 11 | Worker Result、唯一任务 KEEP | Worker 假任务不等于真实同步和精确调度 |
| 12 | Composable 副作用边界 | 测试源码编译不等于 UI 测试执行 |
| 13 | Effect key 与取消/清理 | 测试源码编译不等于 UI 测试执行 |
| 14 | Composition / View 生命周期 | 需设备/生命周期验证 |
| 15 | Fake、TestDispatcher、测试隔离 | ViewModel 测试不等于 E2E |
| 16 | R8 keep、mapping、Release smoke | 未做 Macrobenchmark 不宣称性能收益 |
| 17 | stable ID、rememberSaveable、窗口断点 | 600dp 是 Demo 断点，不等于完整 Window Size Class |
| 18 | 独立 DB、事务快照、错误状态、Reset | Fake remote；无生产 outbox/冲突/账号隔离 |
| 19 | commonMain/commonTest source set | iOS target 声明不等于 iOS 构建通过 |
| 20 | Insets 消费与 Back 优先级 | Dialog BackHandler 不等于完整 Predictive Back |
| 21 | JSON 结构校验与服务端认证边界 | 客户端 validator 不做 WebAuthn 验签 |
| 22 | URI、ContentResolver、最小权限 | 需要系统 Picker 真机/模拟器验证 |

## CI 证据的解释

当前 workflow 中：
- `gradle :app:testDebugUnitTest`：执行 JVM 单元测试。
- `gradle :app:compileDebugAndroidTestKotlin`：只编译 instrumented/Compose UI 测试源码。
- `gradle :app:assembleDebug :app:assembleRelease`：构建两个变体。
- `gradle :app:lintDebug :app:lintRelease`：执行 Lint。

除非另行运行 `connectedDebugAndroidTest` 并有模拟器测试报告，否则不能说 Android UI 测试已执行。Linux CI 不构成 iOS framework 构建证据；真实 Passkey 需要 RP 服务端与设备凭据提供方；Photo Picker、Insets 和多窗口仍需设备矩阵。

## 学习者最终挑战

从 Case 05 到 Case 22 任选一个功能，要求你能：
1. 从首页入口追踪到数据层与 UI 状态；
2. 解释每个关键类的职责以及为什么不放到其他层；
3. 故意制造一次失败/取消/重建；
4. 用自动化测试复现并验证修复；
5. 说明当前 Demo 与生产系统还差哪些服务端、平台或运维条件。

完成这五步，才算真正掌握一个案例，而不是仅仅把代码跑起来。


## Case 23 — 通知、前台服务与精确闹钟（Android 12–16）

**核心机制**：WorkManager 适合可延迟、持久且可约束工作；FGS 只适合用户可感知的持续工作，必须匹配 service type、权限、启动条件和通知；AlarmManager exact alarm 只用于核心功能依赖精确时刻的场景。Android 12 限制后台启动 FGS，Android 13 引入 POST_NOTIFICATIONS，Android 14 对 target 34+ 强制 FGS type/permission，Android 15 对 dataSync/mediaProcessing 等类型增加时限并限制部分 BOOT_COMPLETED 启动，Android 16 从 FGS 启动的后台 Job 仍遵守 runtime quota。

**设计边界**：FGS 不是绕过后台限制的通用工具；通知权限拒绝时仍要有应用内任务状态；普通同步应使用 WorkManager，而不是 dataSync FGS；普通提醒优先 inexact alarm。上线前按 targetSdk、OS、FGS type、权限与 Play 政策逐项核对。

**练习**：为文件上传、用户导航、每天同步、闹钟提醒分别画出 API 决策树，并说明取消、超时、通知拒绝和进程终止时的行为。

## Case 24 — Compose 性能稳定性与 Material 3 自适应骨架

**核心机制**：Strong Skipping 在 Kotlin 2.0.20 起默认启用；restartable Composable 可以跳过，stable 参数按 equals 比较、unstable 参数按引用身份比较。Lazy key 表达条目身份，contentType 表达视觉结构类别。derivedStateOf 适用于高频输入但低频派生变化；Effect key 定义副作用的取消/重启契约。性能必须先诊断再优化，不能只看 recomposition count。

**自适应 UI**：NavigationSuiteScaffold 处理顶级导航在不同窗口形态间的切换；ListDetailPaneScaffold 和 SupportingPaneScaffold 提供标准 pane 布局。Case 08 的 app-level route/back stack 与 Case 17/24 的 pane navigation 要有清晰责任边界，selected ID 不能被多个状态所有者重复维护。

**质量闭环**：Layout Inspector/compiler reports 定位稳定性问题；Macrobenchmark 测量真实用户旅程；Semantics 断言、截图回归和 TalkBack 手工验收分别覆盖语义、视觉与辅助服务体验。

**练习**：为异构 LazyColumn 增加 key/contentType；诊断一个不稳定参数；构建 compact/expanded 列表详情；验证 pane 返回、RTL、大字体、语义树与性能基线。

