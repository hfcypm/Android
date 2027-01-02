> Android Modern · 案例 24 · Compose 进阶
>
> **内容状态：Guide（生产 UI 讲义）**。本案例是机制讲解与练习设计，没有新增 Sample 实现或性能基准结果。

# 案例 24：Compose 性能稳定性与 Material 3 自适应骨架

## 0. 学习目标

从“能写 Composable”走向能维护复杂生产 UI：理解稳定性推断与 Strong Skipping，正确使用 Lazy key/contentType、derivedStateOf 和副作用 key；学会用 Material 3 Adaptive 组织导航、列表详情与 Supporting pane；建立性能、可访问性和视觉回归的验收闭环。

## 1. 先诊断，不把重组次数当性能指标

重组是 Compose 正常更新机制。目标不是让所有 Composable 永远不重组，而是避免昂贵工作被不必要地重复执行。先使用 Layout Inspector 的 recomposition/skip 观察、Compose compiler reports、System Trace 和 Macrobenchmark 确认热点。单看 recomposition count 不能说明帧时间变好；跳过也有参数比较和 slot table 成本。

## 2. 稳定性推断与 Strong Skipping

Compose 对参数稳定性影响跳过判断：
- Stable 参数通常按 equals 比较。
- Unstable 参数在 Strong Skipping 下按实例身份（===）比较。
- Kotlin 2.0.20 起 Strong Skipping 默认启用；restartable Composable 即使含 unstable 参数也可能被标记为 skippable。
- 如果每次父级重组都创建新的 List / data wrapper，引用身份变化仍会导致子树重新执行。
- @Stable / @Immutable 是开发者对类型行为作出的契约承诺，不是性能注解。只有实际满足可观察性/不可变性规则才可使用。

优先选择不可变 UI state、稳定业务 ID、合理的状态所有权；先用工具定位不稳定参数，再决定是否需要 immutable collections、模块稳定性配置或 API 调整。不要盲目给所有模型加注解。

## 3. Lazy Layout：key 与 contentType

key 表达 item 身份，contentType 表达视觉结构类别，两者不是同一概念。

~~~kotlin
LazyColumn {
    items(
        items = feedItems,
        key = { item -> item.stableId },
        contentType = { item -> item.layoutKind }
    ) { item ->
        when (item.layoutKind) {
            FeedLayout.Product -> ProductRow(item)
            FeedLayout.Promotion -> PromotionRow(item)
        }
    }
}
~~~

规则：
- key 唯一、稳定、确定，并适合保存到 Bundle；不要用会随排序变化的 index 或 hashCode。
- 异构列表提供 contentType，让 Lazy Layout 只在结构相似的 item 间复用 slot。
- 小型、有限且结构简单的列表不必强制使用 LazyColumn；Row/Column 可能更简单。
- 避免在 items block 内调用 list.indexOf(item)，这会引入重复线性扫描。

## 4. derivedStateOf、延迟读取与重组范围

derivedStateOf 适合输入变化频繁、派生结果变化较少的场景，例如滚动列表时只在首个可见 item index 从 0 变为非 0 时显示“回到顶部”。

~~~kotlin
val listState = rememberLazyListState()
val showScrollToTop by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 0 }
}
~~~

不要把 firstVisibleItemIndex 再放入 remember 的 key；否则每次 index 变化都会重建 derived state。简单 getter 或每次输入变化都导致输出变化时，直接读取通常更合适。

高频状态可以尽量延迟读取到实际使用位置，例如使用 lambda modifier：

~~~kotlin
Modifier.offset {
    IntOffset(x = 0, y = scrollOffsetPx)
}
~~~

状态读取越接近实际使用点，越有机会缩小需要重新执行的代码范围；但应以 trace/benchmark 为依据，不能机械套用。

## 5. Effect 的 key 是生命周期契约

- LaunchedEffect(key) 在进入组合或 key 改变时启动；key 改变/离开组合时取消。
- DisposableEffect(key) 在 key 改变时清理旧资源并重新注册。
- rememberCoroutineScope 适合点击回调中启动组合范围协程。
- SideEffect 只在成功提交重组后同步外部状态，不应做阻塞 IO。
- rememberUpdatedState 用于 effect 生命周期不需要重启、但回调值需要更新的场景。

key 必须表达副作用真正依赖的输入。不要用随机对象或每次重组新建的 lambda 作为随意 key；也不要把 key 设得过宽导致旧请求继续作用于新页面。

## 6. Material 3 Adaptive：用标准骨架，而不是页面散落 width if

Material 3 Adaptive 提供一组响应窗口和设备形态的标准组件：

| API | 解决的问题 | 适用场景 |
|---|---|---|
| NavigationSuiteScaffold | 顶级导航在 NavigationBar / NavigationRail 等形态间适配 | 多个顶级目的地 |
| ListDetailPaneScaffold | 列表与详情 pane 组合 | 商品、邮件、文件目录 |
| SupportingPaneScaffold | 主内容与辅助 pane 组合 | 编辑器属性栏、详情相关内容、筛选工具 |
| NavigableListDetailPaneScaffold / NavigableSupportingPaneScaffold | pane 导航、窄屏切换与返回行为集成 | 需要 scaffold 内导航与 predictive back 的页面 |

不要把 Window Size Class 理解为“手机/平板”设备判断。窗口会因分屏、自由窗口、折叠姿态和桌面 resize 改变。布局决策要看当前 window size class 与信息架构。

### App shell 与 feature 的责任

- App shell 管理顶级 destination 与 NavigationSuiteScaffold。
- Case 08 的 Navigation route 负责 app-level 页面、深链、登录门禁和 back stack。
- Pane scaffold 负责 feature 内列表/详情/辅助 pane 的呈现和 pane 导航。
- selected ID 应由稳定状态所有者管理；不要在 NavController、pane navigator、ViewModel 各自复制同一份当前详情状态。
- Compact 窗口只显示一个 pane 时，返回行为通常先关闭详情 pane，再退出 feature；必须测试这个层级关系。

## 7. 设计系统与可访问性贯穿自适应 UI

core:designsystem（小型项目可先按 package 组织）集中维护：
- MaterialTheme 的 ColorScheme、动态颜色策略、Typography、Shapes。
- spacing / elevation / motion 等设计 token。
- Button、Card、Empty/Error state 等通用组件与必要 slot API。
- 不同 window size 下导航组件的视觉规范。

Feature 只消费设计系统公开 API；DesignSystem 不反向依赖 feature。不要为每个页面复制主题常量，也不要把业务专属大组件全部塞进设计系统。

可访问性要求：
- 使用标准 Material/Foundation 组件的默认 semantics；自定义控件补充 role、stateDescription、contentDescription 和 traversal order。
- 图标按钮提供准确描述，纯装饰图像明确不暴露冗余语义。
- 触控目标至少 48dp；布局能承受大字体与 Display size 放大，不用固定高度裁切文字。
- 检查 TalkBack、Switch Access、键盘焦点、RTL、颜色对比度与窗口 resize。

## 8. 测量与测试闭环

1. Layout Inspector：观察重组与 skip，定位异常频繁的子树。
2. Compose compiler reports：确认 restartable/skippable 与参数稳定性推断。
3. Macrobenchmark：测量启动、滚动、导航等用户旅程；固定设备、variant 和测试数据。
4. Compose UI tests：验证状态、交互、导航和 semantics tree。
5. Screenshot/golden tests：验证字体、颜色、间距、主题、RTL 与不同窗口宽度的视觉回归。
6. 手工可访问性测试：TalkBack/Switch Access 与大字体仍需设备验收。

不要把截图测试当成行为测试，也不要把语义树断言当成完整 TalkBack 体验。

## 9. Minimum / Complete / Wrong → Fixed

### Minimum
对一个异构 LazyColumn 增加稳定 key/contentType；解释其中一个参数为何 stable/unstable；为滚动阈值增加合适的派生状态；用 NavigationSuiteScaffold 和 ListDetailPaneScaffold 画出 App shell / feature 的职责图。

### Complete
用 Layout Inspector/compiler report 找到实际重组热点；对关键滚动/导航旅程做 Macrobenchmark；补语义树断言、截图基线、大字体、RTL、Compact/Expanded 窗口和 pane 返回行为测试。

### Wrong → Fixed：为了跳过重组给所有类加 @Stable

**触发：** 列表滚动时多个 item 重组，于是给所有 DTO 标注 @Stable。**错误：** 注解承诺与真实可变性不一致，Compose 可能基于错误契约跳过 UI 更新。**根因：** 未理解稳定性规则，也未先定位真正的性能瓶颈。**修复：** 先用 compiler report/Inspector 诊断；优先不可变状态和稳定 key；只有满足契约时才标注稳定性。**防回归：** 单元/UI 测试验证状态变化可见，Macrobenchmark 验证实际帧时间，而不是只数重组次数。

## 10. 测试与实验

本案例为 Guide，没有新增 Sample Lab 实现或已测得的性能数据。请在 Case 12/13/17 的现有 Sample 上完成独立练习；对 Adaptive API 按当前 Compose BOM 与 Material3 Adaptive release notes 核对依赖和 opt-in。不能把讲义存在或文档 CI 通过写成 Compose 性能已优化。

## 11. 官方资料

- [Compose stability](https://developer.android.com/develop/ui/compose/performance/stability)
- [Strong skipping](https://developer.android.com/develop/ui/compose/performance/stability/strongskipping)
- [Compose performance best practices](https://developer.android.com/develop/ui/compose/performance/bestpractices)
- [Diagnose stability issues](https://developer.android.com/develop/ui/compose/performance/stability/diagnose)
- [Get started with adaptive apps](https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps)
- [Canonical layouts](https://developer.android.com/develop/adaptive-apps/guides/canonical-layouts)
- [NavigationSuiteScaffold](https://developer.android.com/develop/adaptive-apps/guides/build-adaptive-navigation)
