> Android Modern · 案例 03 · 基础
>
> **内容状态：Guide（详细讲义）**。Dispatcher、网络客户端与测试依赖需按项目版本配置。

# 案例 03：Coroutines 与结构化并发

## 0. 学习目标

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
