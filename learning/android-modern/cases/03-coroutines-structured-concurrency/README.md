> Android Modern · 案例 03 · 基础
>
> **内容状态：Guide + Sample 实现**。本课已有可运行的 ViewModel/Repository/Fragment 示例，并覆盖加载成功、失败与取消的 JVM 单元测试；商品详情并发加载仍作为独立练习。

# 案例 03：Coroutines 与结构化并发

## 0. 学习目标

开始本课前，先完成[Java → Kotlin 语言桥](../../study-guide.md#java--kotlin-语言桥进入-case-03-前完成)：数据类、空安全、密封类、扩展函数和集合操作。这样本课重点可以放在协程的执行与取消模型，而不是临时补语法。

从 Java Thread、Executor、Handler、Callback 的经验出发，理解 Kotlin 协程解决的是异步任务组织问题，而不是“创建一种更轻的线程”。完成后应能选择 Dispatcher、使用结构化并发、正确取消任务、传播异常，并用 runTest 编写确定性测试。

## 1. 协程、线程与 Dispatcher

- **线程**：操作系统调度执行指令的资源。
- **协程**：可挂起、可恢复的计算任务；挂起时不必阻塞线程。
- **Dispatcher**：决定协程代码在哪类执行上下文运行。
- **Job**：代表协程任务及其生命周期。

常用 Dispatcher：
- Dispatchers.Main：更新 Android UI。
- Dispatchers.IO：阻塞式 I/O 操作，例如传统文件/数据库 API。
- Dispatchers.Default：CPU 密集型计算。
- Dispatchers.Unconfined：特殊用途，不作为普通业务默认选择。

suspend 只表示函数可以挂起，不代表它自动切到 IO，也不代表它一定运行在后台线程。

## 2. 从回调嵌套到 suspend

传统 Java 常见形式：

~~~java
api.load(id, result -> {
    repository.save(result, saved -> {
        mainHandler.post(() -> render(saved));
    });
});
~~~

协程可把异步流程写成顺序代码：

~~~kotlin
viewModelScope.launch {
    val product = repository.load(id)
    _uiState.value = UiState.Success(product)
}
~~~

这并不意味着同步阻塞。挂起函数在等待时会挂起协程，底层线程可以执行其他任务。

## 3. Repository 的线程责任

推荐让 Repository 自己保证阻塞操作不会占用 Main：

~~~kotlin
class LegacyFileRepository(
    private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun readConfig(): String = withContext(ioDispatcher) {
        File("config.json").readText()
    }
}
~~~

如果 Retrofit suspend API、Room suspend DAO 已经是非阻塞挂起 API，不要机械地在每一层重复 withContext(Dispatchers.IO)。Dispatcher 应由实际阻塞边界决定，并可通过构造参数注入，方便测试。

## 4. 结构化并发：父子任务关系

~~~kotlin
class ProductViewModel(
    private val repository: ProductRepository
) : ViewModel() {

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state = _state.asStateFlow()

    fun load(id: String) {
        viewModelScope.launch {
            _state.value = UiState.Loading
            try {
                val product = repository.load(id)
                _state.value = UiState.Success(product)
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _state.value = UiState.Error("网络连接失败")
            } catch (e: Exception) {
                _state.value = UiState.Error("暂时无法加载")
            }
        }
    }
}
~~~

viewModelScope 的 Job 由 ViewModel 管理，ViewModel 清除时会取消其子协程。不要使用 GlobalScope 把页面任务变成无人管理的后台任务。

## 5. 并行任务与失败策略

~~~kotlin
suspend fun loadDashboard(): Dashboard = coroutineScope {
    val profile = async { repository.loadProfile() }
    val offers = async { repository.loadOffers() }
    Dashboard(profile = profile.await(), offers = offers.await())
}
~~~

coroutineScope 中一个子任务失败，默认会取消同一作用域中的兄弟任务；适合“两个结果缺一不可”的场景。

如果两个任务允许独立失败，应明确设计策略，例如分别捕获可恢复异常，或使用 supervisorScope。不要仅为了避免崩溃就吞掉所有异常；必须决定 UI 如何表达部分成功。

## 6. 取消是协程的正常控制流程

协程取消通过协作式检查传播。常见挂起函数会响应取消；长时间 CPU 循环应定期检查 isActive 或调用 ensureActive()。

~~~kotlin
suspend fun calculate(items: List<Item>): Result {
    var total = 0
    for (item in items) {
        currentCoroutineContext().ensureActive()
        total += expensiveCalculation(item)
    }
    return Result(total)
}
~~~

必须重新抛出 CancellationException。如果把它当普通异常转换为 Error，页面离开后取消的请求可能又把 UI 改成错误状态。

## 7. 常见错误

- 认为 suspend 自动运行在 IO 线程。
- 在协程中调用 Thread.sleep()，阻塞线程；应使用 delay()。
- 使用 GlobalScope 启动页面请求。
- 捕获 Exception 后不重新抛出 CancellationException。
- 用 async 却忘记 await()，异常和结果都无人处理。
- 把 CPU 密集任务放在 Main。
- 在多个层重复切 Dispatcher，造成线程策略分散。
- 把 Dispatchers.IO 当作所有任务的万能选择。

## 8. 测试：runTest 与 TestDispatcher

~~~kotlin
@Test
fun loadSuccess_updatesState() = runTest {
    val repository = FakeProductRepository(product = expected)
    val viewModel = ProductViewModel(repository)

    viewModel.load("p-1")
    advanceUntilIdle()

    assertEquals(UiState.Success(expected), viewModel.state.value)
}
~~~

测试中应统一使用 TestDispatcher/TestCoroutineScheduler 控制虚拟时间。对于 viewModelScope，需在测试规则中替换 Main dispatcher（项目需配置 kotlinx-coroutines-test）。避免真实网络和固定 Thread.sleep()。

## 9. 实操步骤

1. 将一个回调式数据加载封装为 suspend API。
2. 从 ViewModel 的 viewModelScope.launch 调用。
3. 对阻塞 I/O 在 Repository 边界使用注入的 IO Dispatcher。
4. 加载前发出 Loading，成功发出 Success。
5. 捕获可预期业务异常，取消异常继续抛出。
6. 添加 Fake Repository 测试成功、失败、取消。
7. 页面退出时触发取消，确认不会出现迟到的 UI 更新。

## 10. Java 经验如何迁移

| Java 旧方案 | Kotlin 协程思路 |
|---|---|
| Thread / Executor | CoroutineScope + Dispatcher |
| Handler.post(Main) | Main dispatcher |
| Callback | suspend 函数 |
| Future.get() | await()（不阻塞线程） |
| 手动取消任务 | Job.cancel() / 生命周期 Scope |
| try/catch 回调嵌套 | 顺序 try/catch + 结构化作用域 |

Java 项目仍可先通过 Kotlin facade 暴露 suspend API，或继续使用 Executor；不要为了“现代化”一次替换所有线程池。

## 11. 验收清单

- [ ] 能解释协程不是线程。
- [ ] 能说明 Main、IO、Default 的选择依据。
- [ ] 能解释 viewModelScope 的取消时机。
- [ ] 能用 coroutineScope/async 并行两个任务。
- [ ] 能说明 CancellationException 为什么必须重新抛出。
- [ ] 有 runTest 覆盖成功、失败和取消。
- [ ] 页面离开后不会发生过期 UI 更新。

## 12. 练习

基础：并行加载用户资料与推荐列表，两个任务都成功才展示 Dashboard。

进阶：改成“资料必须成功、推荐列表失败可降级为空列表”，明确采用何种监督/异常策略。

思考：如果两个 async 子任务中一个失败，默认 coroutineScope 会发生什么？为什么不能不加思考地把它换成 supervisorScope？

[上一案例](../02-viewmodel-savedstatehandle/README.md) · [下一案例](../04-flow-stateflow-udf/README.md)


## 可运行 Sample

本课对应的最小可运行实现位于 [Case 03 源码](https://github.com/hfcypm/Android/tree/main/samples/android-modern/app/src/main/java/com/example/androidmodernlab/case03)。请结合[案例实验室说明](../../sample-lab.md)运行和验收；Sample 是教学实现，不替代本课的独立练习。


---

# 深入讲解：把协程真正用进 Android 项目

本节把协程 API 放回 Android 应用的真实运行环境中理解。重点是回答四个问题：谁拥有任务、代码运行在哪里、子任务失败如何传播、页面离开后旧任务是否还能更新 UI。

## 13. suspend 函数到底意味着什么

suspend 是 Kotlin 协程的语言级标记，表示函数可以在协程执行过程中挂起，并在稍后恢复。它不是线程切换指令，也不是“自动异步”的同义词。

~~~kotlin
suspend fun loadName(): String {
    delay(1_000)
    return "Android"
}
~~~

delay 会挂起当前协程，不会像 Thread.sleep() 一样占住当前线程等待。挂起期间，底层线程可以执行其他任务。

但下面这个函数虽然标记了 suspend，仍然可能阻塞调用它的线程：

~~~kotlin
suspend fun readFile(): String {
    return java.io.File("config.json").readText()
}
~~~

原因是 File.readText() 是阻塞式 API。suspend 不会自动把它移动到 IO 线程。

正确的边界写法是：

~~~kotlin
class ConfigRepository(
    private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun readFile(): String =
        withContext(ioDispatcher) {
            java.io.File("config.json").readText()
        }
}
~~~

由 Repository 负责保护调用方：无论 ViewModel 从哪个 Dispatcher 调用，阻塞式文件读取都在注入的 IO Dispatcher 中执行。

**判断原则：**不要看到 suspend 就认为线程安全；要检查函数内部调用的 API 是否阻塞，以及哪一层负责切换 Dispatcher。

## 14. CoroutineContext、Dispatcher、Job 与 Scope

| 概念 | 负责什么 | 可以怎样理解 |
|---|---|---|
| CoroutineContext | 协程运行所需的上下文元素集合 | 一组运行配置 |
| Dispatcher | 决定协程代码如何被分派执行 | 执行调度策略 |
| Job | 表示任务生命周期，可取消、可等待 | 任务句柄 |
| CoroutineScope | 提供启动协程的上下文和生命周期边界 | 任务归属地 |

Scope 不是线程池。Dispatcher 也不负责决定业务任务何时结束。Job 的取消会沿着结构化并发关系传播，而 Dispatcher 负责执行调度。

常见 Android 作用域：

- viewModelScope：任务归属于 ViewModel。ViewModel 被清除时，其 Scope 中的协程会被取消。
- viewLifecycleOwner.lifecycleScope：任务归属于当前 Fragment View 的 Lifecycle。View 生命周期结束后会取消。
- lifecycleScope：任务归属于 Activity 或 Fragment 自身的 Lifecycle。对于需要跟随 Fragment View 的 UI 收集任务，通常应使用 viewLifecycleOwner.lifecycleScope。

不要因为某个 Scope 容易访问，就把所有任务都放进去。先确定任务真正应该活多久，再选择 Scope。

### Android 页面任务的归属

- 加载页面数据并由 ViewModel 持有：通常使用 viewModelScope。
- 只在当前 View 可见期间收集 Flow 并更新控件：使用 viewLifecycleOwner.lifecycleScope 配合 repeatOnLifecycle。
- 用户明确触发、且应跨越页面旋转继续存在的工作：通常由 ViewModel 管理。
- 需要在应用离开进程后仍可靠执行的持久工作：不能依赖 ViewModel 协程，应评估 WorkManager 等持久任务方案。

## 15. launch 与 async：不要把两者混为一谈

### launch：启动一个不直接返回业务结果的子任务

~~~kotlin
viewModelScope.launch {
    repository.refresh()
    _uiState.value = UiState.Success
}
~~~

launch 返回 Job。调用方可以取消它或观察其完成状态，但不能通过它取得一个业务结果值。适合刷新数据、提交操作、更新状态等“启动任务并处理副作用”的场景。

### async：启动一个需要结果值的并发任务

~~~kotlin
suspend fun loadDashboard(): Dashboard = coroutineScope {
    val profileDeferred = async { repository.loadProfile() }
    val offersDeferred = async { repository.loadOffers() }

    Dashboard(
        profile = profileDeferred.await(),
        offers = offersDeferred.await()
    )
}
~~~

async 返回 Deferred，调用 await() 才能取得结果。它适合确实需要并发执行、并且需要收集结果的场景。

不要为了让代码看起来异步，就把每一个 launch 改成 async。若没有结果需要 await，使用 async 只会增加不必要的复杂度。

**并发不等于并行。**两个协程可以交替执行，也可能在多核 CPU 上并行执行。是否并行取决于 Dispatcher、底层资源和任务类型。协程本身不保证一定使用多个线程。

## 16. 结构化并发：任务树和取消传播

结构化并发要求子任务有明确的父级作用域，任务生命周期不能随意脱离其拥有者。

~~~kotlin
suspend fun loadPage(): PageData = coroutineScope {
    val header = async { repository.loadHeader() }
    val content = async { repository.loadContent() }
    PageData(header.await(), content.await())
}
~~~

这里两个 async 都是 coroutineScope 的子任务：

- coroutineScope 正常返回前会等待子任务完成。
- 作用域中的子任务失败时，普通 coroutineScope 会取消作用域及其兄弟任务。
- 外层任务被取消时，子任务也会收到取消。
- 不会遗留一个没人管理的子任务继续运行。

这适合两个结果缺一不可的业务，例如订单详情必须同时拿到订单主体和支付状态才能展示完整页面。

### coroutineScope 与 supervisorScope

coroutineScope 的默认规则是子任务失败会影响父级作用域，并取消兄弟任务。

supervisorScope 则隔离直接子任务之间的失败传播。它不会自动帮你处理异常，也不会自动把失败转换成空数据。

例如“用户资料必须成功，推荐列表失败可以降级”：

~~~kotlin
suspend fun loadHome(): HomeData = supervisorScope {
    val profile = async { repository.loadProfile() }
    val recommendations = async {
        try {
            repository.loadRecommendations()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: IOException) {
            emptyList()
        }
    }

    HomeData(
        profile = profile.await(),
        recommendations = recommendations.await()
    )
}
~~~

这里推荐列表的 IO 失败被明确降级为空列表，但取消异常仍会继续传播。用户资料失败时，profile.await() 会抛出异常，整个函数仍然失败。

**不要为了“避免崩溃”就把 coroutineScope 全部换成 supervisorScope。**先定义业务上的失败策略：哪些结果必需、哪些允许降级、失败如何呈现给用户。

## 17. 取消是协作式的，不是强制杀线程

调用 Job.cancel() 是发出取消请求。协程需要在挂起点或显式检查点响应取消。

常见可取消挂起操作包括 delay、挂起式网络请求以及其他遵循协程取消协议的 API。

CPU 密集型循环如果没有挂起点，就应该主动检查：

~~~kotlin
suspend fun calculate(items: List<Int>): Long {
    var total = 0L
    for (item in items) {
        currentCoroutineContext().ensureActive()
        total += item.toLong() * item
    }
    return total
}
~~~

不要用 Thread.interrupt 或直接杀线程来管理协程。协程取消的目标是让任务沿着自己的清理路径安全退出。

### CancellationException 必须重新抛出

推荐模式：

~~~kotlin
try {
    val result = repository.load()
    _uiState.value = UiState.Success(result)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: IOException) {
    _uiState.value = UiState.Error("Network unavailable")
}
~~~

错误模式：

~~~kotlin
try {
    repository.load()
} catch (error: Exception) {
    _uiState.value = UiState.Error("Failed")
}
~~~

第二种写法把取消也当作普通失败。用户离开页面、主动取消请求时，代码可能错误地继续写入失败状态，甚至执行后续工作。

如果使用 finally 释放资源，应确保清理逻辑本身不会吞掉取消异常。

## 18. Dispatcher 选择与线程边界

| Dispatcher | 典型用途 | 不适合 |
|---|---|---|
| Main | Android UI 操作、轻量状态更新 | 大量计算、阻塞式文件读取 |
| IO | 阻塞式文件/Socket/旧式数据库 API | CPU 密集型计算 |
| Default | 图片像素处理、排序、压缩前计算等 CPU 密集任务 | 直接更新 View |
| Unconfined | 少数需要理解其特殊调度语义的场景 | 普通业务代码的默认选择 |

需要记住：

1. Retrofit 的 suspend 网络调用和 Room 的 suspend DAO 通常已经以非阻塞方式工作，不要机械地在每一层套 withContext(Dispatchers.IO)。
2. 如果 Repository 内部调用阻塞 API，应由 Repository 在阻塞边界切换 Dispatcher。
3. Dispatcher 应尽量通过构造函数注入，测试时才能替换成 TestDispatcher。
4. 从后台线程回到 Main 更新 UI，应通过 ViewModel 状态和 Lifecycle-aware Flow 收集，而不是让 Repository 持有 View 或 Fragment。

## 19. 本仓库 Case 03 Sample 逐段理解

源码入口：

- Case03Fragment.kt：UI 事件和生命周期内的状态收集。
- Case03ViewModel.kt：启动任务、发布 UI 状态、处理取消。
- GreetingRepository.kt：定义 suspend 数据接口，并用 delay 模拟可取消的异步操作。
- Case03ViewModelFactory.kt：把 Repository 传给 ViewModel。
- Case03ViewModelTest.kt：用虚拟时间验证成功、失败和取消。

### 19.1 Repository 不知道 UI 的存在

~~~kotlin
interface GreetingRepository {
    suspend fun loadGreeting(): String
}
~~~

Repository 只描述数据操作，不接收 TextView、Fragment 或 Binding。这样它可以被真实网络实现、Fake 实现和测试实现替换。

Sample 中的 DemoGreetingRepository 使用 delay 模拟异步等待。delay 不会阻塞线程，并且支持协程取消。它不是网络请求的真实实现。

### 19.2 ViewModel 负责任务归属与状态转换

~~~kotlin
fun load() {
    loadJob?.cancel()
    loadJob = viewModelScope.launch {
        _uiState.value = GreetingUiState.Loading
        try {
            val message = repository.loadGreeting()
            _uiState.value = GreetingUiState.Success(message)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _uiState.value = GreetingUiState.Error(
                error.message ?: "Something went wrong"
            )
        }
    }
}
~~~

逐步理解：

1. loadJob?.cancel()：新请求开始前取消上一次请求，避免重复点击造成多个旧请求同时更新状态。
2. viewModelScope.launch：把任务放进 ViewModel 的生命周期范围。
3. Loading：任务开始时立即更新 UI 状态。
4. Repository 调用：通过 suspend API 获取结果，不需要回调嵌套。
5. Success：成功结果成为不可变 UI 状态。
6. CancellationException：明确重新抛出，不伪装成普通错误。
7. 普通异常：教学 Sample 将异常信息展示出来；生产项目应把技术异常映射为稳定、可理解的业务错误文案，不要直接把底层异常消息展示给用户。

### 19.3 Fragment 只收集状态，不拥有请求任务

~~~kotlin
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.uiState.collect { state ->
            // Render the current state.
        }
    }
}
~~~

Fragment View 进入 STARTED 时开始收集，离开 STARTED 时停止收集。再次进入 STARTED 会重新开始收集。

请求本身由 ViewModel 的 viewModelScope 管理。两者生命周期不同：停止 UI 收集不等于取消 ViewModel 请求；ViewModel 被清除时，viewModelScope 才会取消其子任务。

### 19.4 为什么 Sample 有 Cancel 按钮

点击 Cancel 后，ViewModel 调用 Job.cancel()，并把 UI 状态恢复到 Idle。Repository 的 delay 收到取消后退出，CancellationException 被重新抛出，不会被转换成 Error。

运行实验时，先点 Load，观察 Loading，再点 Cancel。你应该看到状态恢复为 Ready，而不是出现普通失败提示。

## 20. Java 线程与回调代码如何迁移

Java 旧代码可能类似：

~~~java
ExecutorService executor = Executors.newSingleThreadExecutor();

executor.execute(() -> {
    try {
        String result = repository.loadBlocking();
        mainHandler.post(() -> render(result));
    } catch (Exception error) {
        mainHandler.post(() -> showError(error));
    }
});
~~~

Kotlin 协程版本：

~~~kotlin
viewModelScope.launch {
    try {
        val result = repository.load()
        _uiState.value = UiState.Success(result)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: IOException) {
        _uiState.value = UiState.Error("Network unavailable")
    }
}
~~~

| Java 经验 | 协程对应概念 | 注意事项 |
|---|---|---|
| ExecutorService | CoroutineDispatcher + Scope | Dispatcher 不等于 Scope |
| Future | Deferred | await 是挂起等待，不是阻塞 get |
| Handler(Looper.getMainLooper()) | Dispatchers.Main | 只在需要 UI 调度时使用 |
| Callback | suspend API | 不是所有回调都要立即改写 |
| Future.cancel | Job.cancel | 取消是协作式的 |
| 手动管理线程池任务生命周期 | Scope/Job 结构化管理 | 必须选对 Scope 生命周期 |

存量 Java 项目可以先保留已有 ExecutorService，在 Repository 边界逐步提供 suspend facade。不要为了“全面协程化”一次性重写稳定的线程池和回调模块。

## 21. 单元测试：虚拟时间、成功、失败与取消

本案例测试使用 kotlinx-coroutines-test：

- StandardTestDispatcher：让测试显式控制协程何时运行。
- Dispatchers.setMain：把 ViewModel 使用的 Main Dispatcher 替换为测试 Dispatcher。
- runTest：提供测试协程作用域和虚拟时间调度器。
- runCurrent：执行当前调度队列中的任务。
- advanceUntilIdle：推进虚拟时间，直到当前测试调度器没有待执行任务。

测试成功路径时，先执行当前任务并断言 Loading，再推进虚拟时间并断言 Success。失败测试使用 Fake Repository 抛出异常。取消测试让 Fake Repository 挂起等待，触发 cancel 后验证它确实观察到取消，而且 UI 没有收到 Error。

测试中不要使用 Thread.sleep()。它会真实等待、拖慢测试，而且无法由 TestCoroutineScheduler 控制。

如果一个测试涉及多个 TestDispatcher，应让它们共享同一个 TestCoroutineScheduler，否则虚拟时间可能无法按预期同步推进。

## 22. 常见问题排查清单

| 现象 | 常见原因 | 排查方向 |
|---|---|---|
| suspend 函数仍然卡住主线程 | 内部调用阻塞 API | 检查文件、数据库或旧 SDK 调用，必要时 withContext(IO) |
| 页面退出后任务仍在运行 | 使用了 GlobalScope 或错误的 Scope | 检查任务所有者和取消时机 |
| 取消后显示失败 | 捕获 Exception 后吞掉 CancellationException | 先捕获并重新抛出 CancellationException |
| async 的异常没有被处理 | 没有 await 或没有明确监督策略 | 明确结果消费和异常策略 |
| CPU 计算仍卡顿 | 任务放在 Main | 使用 Default，并检查是否有取消检查点 |
| 测试偶发失败 | 混用真实时间与虚拟时间 | 使用 TestDispatcher 和统一 scheduler |
| UI 更新时出现旧 Binding | View 生命周期外持有 View 引用 | 在 Fragment View 生命周期内收集状态 |

## 23. 独立实战：商品详情页的并发加载

请不要直接复制 Greeting Sample。独立实现一个 ProductDetailViewModel：

**需求一：全部必需**
- 同时加载商品基本信息和库存。
- 两项都成功才展示完整详情。
- 任意一项失败，页面展示失败状态。
- 使用 coroutineScope + async/await。

**需求二：允许降级**
- 商品基本信息必须成功。
- 推荐商品列表失败时展示空列表和“暂无推荐”状态。
- 使用 supervisorScope，并明确处理推荐列表异常。
- CancellationException 必须继续抛出。

**需求三：生命周期**
- 页面请求由 viewModelScope 管理。
- UI 通过 viewLifecycleOwner.repeatOnLifecycle 收集 StateFlow。
- 页面 View 销毁后不能再通过旧 Binding 更新界面。

**需求四：测试**
- 成功：所有必需数据成功。
- 失败：商品主体加载失败。
- 并发：两个请求确实在同一轮调度中启动。
- 降级：推荐请求失败但商品主体仍成功。
- 取消：取消父任务后，子任务都能收到取消。

### 本课最终验收

- [ ] 能解释 suspend 不等于切线程。
- [ ] 能区分 Scope、Job、Dispatcher 和 CoroutineContext。
- [ ] 能说明 launch 与 async 的返回值和适用场景。
- [ ] 能解释 coroutineScope 的失败传播。
- [ ] 能说明 supervisorScope 为什么不等于自动吞异常。
- [ ] 能正确处理 CancellationException。
- [ ] 能区分 Main、IO、Default 的使用边界。
- [ ] 能解释 viewModelScope 与 viewLifecycleOwner.lifecycleScope 的生命周期差异。
- [ ] 能使用 runTest 验证成功、失败和取消。
- [ ] 能独立完成商品详情并发加载练习。

完成代码阅读和 Sample 实验不等于完成独立实战。只有自己实现并通过验收后，才记录为个人学习完成。


## 12. 统一实验交付：基础版、完整实现与 Wrong → Fixed

### 12.1 基础实现（Minimum）

通过 ViewModel 的 `viewModelScope` 启动 suspend Repository 请求，用 StateFlow 表达 Idle、Loading、Success、Error 四种互斥状态。Sample 对应 `case03/Case03ViewModel.kt`。

~~~kotlin
fun load() {
    loadJob?.cancel()
    loadJob = viewModelScope.launch {
        _uiState.value = GreetingUiState.Loading
        try {
            _uiState.value = GreetingUiState.Success(repository.loadGreeting())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            _uiState.value = GreetingUiState.Error(
                error.message ?: "Something went wrong"
            )
        }
    }
}
~~~

### 12.2 完整实现（Complete）

在基础版上补齐：
- 新请求启动前取消旧 Job，避免重复请求同时更新状态。
- 普通异常映射到 Error；协程取消继续向上传播，不伪装成业务失败。
- 提供明确的取消入口，取消后回到 Idle。
- Repository 使用 suspend API；Sample 的 delay 仅模拟可取消异步工作，不代表真实网络实现。

### 12.3 错误演示：吞掉 CancellationException

~~~kotlin
// WRONG：把取消当成普通错误处理
try {
    val message = repository.loadGreeting()
    _uiState.value = GreetingUiState.Success(message)
} catch (error: Exception) {
    _uiState.value = GreetingUiState.Error(error.message ?: "failed")
}
~~~

**触发条件：** 用户点击 Cancel，或 ViewModel 作用域因生命周期结束而取消任务。

**表现与根因：** 取消异常被转换成 Error 状态，取消控制流被错误地当成业务失败；上层无法正确区分主动取消与真实故障。

**修复：** 先捕获并重新抛出 `CancellationException`，再处理普通异常。修复实现见 `Case03ViewModel.load()`。

**防回归验证：** `Case03ViewModelTest.cancelLoadCancelsRepositoryAndDoesNotPublishError` 验证 Repository 收到取消、UI 不进入 Error 且回到 Idle。

### 12.4 测试与实验入口

- 自动化：`Case03ViewModelTest`（JVM 单元测试），执行 `gradle :app:testDebugUnitTest`。
- 覆盖：Loading → Success、普通异常 → Error、取消传播与不显示 Error。
- 手工：Case 03 点击 Load；再点击 Cancel；确认状态回到 Ready/Idle。也可切换页面观察生命周期作用域。
- 重置：重新进入 Case 03，ViewModel 与页面状态重新初始化。
- 代码路径：`case03/Case03ViewModel.kt`、`case03/Case03ViewModelTest.kt`。

