> Android Modern · 案例 15 · 基础
>
> **内容状态：Guide（详细讲义）**。测试依赖、runner 和 Compose/Espresso 配置按项目实际版本设置。

# 案例 15：单元、Flow 与 UI 测试

## 0. 学习目标

从“手工点一遍”升级为可重复的自动化验证。理解单元测试、集成测试、端到端/UI 测试的边界，学会 Fake Repository、协程虚拟时间、Flow 状态测试、Room 内存数据库测试和 Compose/Espresso UI 测试。

## 1. 测试金字塔与测试边界

| 测试类型 | 验证对象 | 速度/范围 |
|---|---|---|
| Unit | mapper、UseCase、ViewModel 规则 | 快、范围小 |
| Integration | Repository + Room/API adapter 等协作 | 中等 |
| UI | 用户看到的文本、按钮、导航和关键流程 | 较慢、范围大 |
| End-to-end | 真实后端与完整安装环境 | 最慢、依赖最多 |

大部分业务规则应在单元测试验证；少量关键用户路径用 UI 测试覆盖。不要把所有逻辑都塞进 Espresso 测试。

## 2. Fake 与 Mock 的取舍

Fake 是可运行的简化实现，例如内存商品仓库；Mock 是预设调用期望与返回值的替身。Fake 通常更适合验证业务行为和状态变化；Mock 适合验证重要交互边界，但不要过度断言内部方法调用顺序。

~~~kotlin
class FakeProductRepository(
    var products: List<Product> = emptyList(),
    var failure: Throwable? = null
) : ProductRepository {
    override suspend fun search(query: String): List<Product> {
        failure?.let { throw it }
        return products.filter { it.name.contains(query, ignoreCase = true) }
    }
}
~~~

Fake 应实现接口契约，不要为了测试把生产逻辑复制一份造成两套行为。

## 3. ViewModel 单元测试

~~~kotlin
@Test
fun searchSuccess_emitsProducts() = runTest {
    val repository = FakeProductRepository(products = listOf(expected))
    val viewModel = ProductViewModel(repository)

    viewModel.onQueryChanged("phone")
    advanceUntilIdle()

    assertEquals(listOf(expected), viewModel.uiState.value.items)
}
~~~

如果被测代码使用 debounce，需要用 TestCoroutineScheduler 推进虚拟时间，例如 advanceTimeBy(300)，不要真实等待 300ms。ViewModel 使用 viewModelScope 时，应配置 Main dispatcher 测试规则。

## 4. Flow 测试

StateFlow 是热流，测试时必须明确收集器何时启动。可用 Turbine（如果项目引入）断言连续状态，也可以启动 backgroundScope 收集并检查 value。测试 WhileSubscribed 时要先建立订阅，否则上游可能根本没有启动。

## 5. Room 测试

使用内存数据库验证 DAO：
- 插入后查询。
- 更新收藏状态后 Flow 发出新值。
- 事务失败后数据回滚。
- 索引/约束与 SQL 语义正确。
Migration 不能只靠内存库当前 schema 测试，需使用导出历史 schema 的 MigrationTestHelper。

## 6. UI 测试验证用户行为

Compose 测试使用语义树定位文本、按钮和可访问标签；Espresso 测试传统 View。重点测试用户可观察行为，而不是私有实现细节。

典型路径：
1. 打开商品列表。
2. 搜索关键字。
3. 等待结果显示。
4. 点击商品进入详情。
5. 点击收藏。
6. 返回列表，确认收藏状态一致。

网络请求尽量使用 Fake/MockWebServer，不依赖真实网络。

## 7. 测试稳定性

避免：
- Thread.sleep() 固定等待。
- 真实网络、真实账号和不稳定外部服务。
- 依赖测试执行顺序。
- 使用共享数据库导致用例互相污染。
- 断言私有方法调用次数而非结果。
- 忽略协程取消与后台任务清理。

使用 IdlingResource、Compose test synchronization 或虚拟时间控制异步过程。

## 7.1 UI 截图回归与语义树测试

点击测试只能证明某条交互路径可执行，不能证明布局视觉没有回归，也不能证明 TalkBack 能理解控件。建议组合三类证据：

| 测试 | 验证什么 | 工具/方式 | 不证明什么 |
|---|---|---|---|
| Compose UI interaction | 点击、输入、状态变化、导航 | Compose UI Test | 不保证像素布局一致 |
| Semantics assertions | role、text、contentDescription、stateDescription、可访问动作 | onNodeWithContentDescription、assertIsSelected 等 | 不保证真实 TalkBack 体验完整 |
| Screenshot/golden | 字体、间距、颜色、布局、主题和窗口尺寸视觉回归 | Compose Preview Screenshot Testing、Roborazzi 等 | 不验证业务交互/系统辅助服务 |

截图测试必须固定测试设备/密度/字体/主题/locale，并对 golden 更新做代码审查。动态时间、网络图片和动画应使用确定性 Fake 或关闭动画，避免不稳定快照。

Compose Preview Screenshot Testing 是官方支持方向；AGP/插件版本仍可能处于实验或快速演进阶段。Roborazzi 是第三方方案，适合需要本地 JVM screenshot pipeline 的团队，但需单独维护渲染环境与 golden。

### 语义树断言示意

~~~kotlin
composeTestRule
    .onNodeWithContentDescription("收藏商品")
    .assertExists()
    .assertHasClickAction()
~~~

### 可访问性自动与手工验收

- 使用 Semantics 断言关键控件可命名、角色/状态正确。
- 结合 Accessibility Test Framework（Compose 1.8+ 可用相关检查）发现部分问题。
- 手工开启 TalkBack、Switch Access，检查阅读顺序、焦点、状态播报和自定义动作。
- 测试字体缩放、Display size、RTL、键盘/鼠标、48dp 触控目标和高对比度。

## 8. 常见错误

- 测试只覆盖成功路径。
- 用真实网络导致 CI 偶发失败。
- 对 StateFlow 没有订阅，误判上游没运行。
- Migration 测试只验证新建数据库。
- 测试使用 Thread.sleep。
- UI 测试断言布局层级细节，重构后大量失效。
- Fake 与生产接口契约不一致。

## 9. 实操步骤

1. 为 ProductRepository 定义接口。
2. 创建 FakeProductRepository。
3. 测试 ViewModel 的 Loading、Success、Empty、Error、Retry。
4. 使用虚拟时间测试 debounce。
5. 使用内存 Room 测试 DAO。
6. 为历史版本编写 MigrationTestHelper。
7. 为商品收藏主路径编写 UI 测试。
8. 连续运行测试，确保没有依赖执行顺序。

## 10. CI 中如何使用

CI 至少运行 JVM 单元测试；有 Android SDK 环境时运行 instrumentation/UI tests；测试报告应作为构建产物保存。CI 通过只代表当前自动化用例通过，不代表没有覆盖到的功能也正确。

## 11. 验收与练习

- [ ] 能选择合适测试层级。
- [ ] 能用 Fake Repository 测 ViewModel。
- [ ] 能用虚拟时间测试 debounce 和 Flow。
- [ ] 能验证 Room DAO 与 Migration。
- [ ] UI 测试覆盖至少一条关键用户路径。
- [ ] CI 不依赖真实网络或固定 sleep。

练习：搜索功能覆盖成功、空态、失败、重试和旧请求取消。思考：什么时候应该验证 Repository 被调用，什么时候应该只验证 UI 最终呈现？

[上一案例](../14-view-compose-interop/README.md) · [下一案例](../16-r8-release-baseline-profiles/README.md)


## 官方资料

- [Screenshot testing](https://developer.android.com/training/testing/ui-tests/screenshot)
- [Compose semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics)
- [Compose accessibility testing](https://developer.android.com/develop/ui/compose/accessibility/testing)

## 12. Sample Lab：可测试架构实战

首页点击 `15 Testing`，使用 Fake Repository 驱动 ViewModel 状态。源码位于 `case15/`，测试位于 `src/test/.../case15/Case15ViewModelTest.kt`。测试覆盖成功数据与 Repository 失败，不依赖真实网络或 UI。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
为 ViewModel/Repository 建立 Fake，验证至少成功、空态和失败状态；使用虚拟时间控制协程，不依赖 Thread.sleep 或真实网络。

### Complete
按 Unit/Integration/UI 分层，隔离数据库和调度器，验证取消/重试/迁移；UI 测试聚焦用户可观察行为，CI 保存测试报告。

### Wrong → Fixed：测试共享可变状态且依赖执行顺序
**触发：** 多个测试复用同一 Fake/数据库实例并修改状态。**错误：** 单独运行通过、整套运行随机失败。**根因：** 测试没有独立初始化与清理。**修复：** 每个用例创建独立 Fake/数据库，使用规则恢复 Main dispatcher，并断言最终行为而非无关内部调用。**防回归：** 多次重复运行测试任务，并随机/并行执行可隔离用例。

### 测试与实验
入口：Sample Lab「15 Testing」。自动化：Case15ViewModelTest，执行 gradle :app:testDebugUnitTest。该测试覆盖 Fake Repository 的成功/失败状态，不等同 UI/E2E 测试。重置：每个测试创建新 Fake。CI 只编译 AndroidTest 源码时必须明确标记“未执行”。
