> Android Modern · 案例 17 · 进阶
>
> **内容状态：Guide（详细讲义）**。Window Size Class 与 Material adaptive API 随 AndroidX 版本演进，请核对当前版本。

# 案例 17：大屏、折叠屏与自适应 UI

## 0. 学习目标

从“按手机型号/横竖屏写布局”转向“根据当前可用窗口空间决定信息布局”。掌握 Window Size Class、列表-详情双栏、状态提升、分屏/自由窗口和折叠姿态对 UI 的影响。

## 1. 为什么不能只判断设备型号

同一台平板可以分屏成窄窗口；同一台折叠屏展开后也可能有不同可用空间；桌面窗口可自由调整尺寸。设备类别并不等于当前窗口大小。

布局决策应基于当前 window width/height class 和应用的信息架构，而不是简单判断“是不是平板”。

## 2. 信息架构先于断点

商品目录页面：
- Compact：列表与详情分开导航。
- Medium：根据宽度决定是否展示双栏。
- Expanded：列表在左、详情在右，保留选择上下文。

不要为了填满宽屏而机械地把所有控件拉宽。先决定哪些信息适合并列展示。

## 3. 核心状态是 selectedId

~~~kotlin
data class CatalogUiState(
    val products: List<Product>,
    val selectedProductId: String?
)
~~~

选择状态由 ViewModel/页面状态所有者管理。窗口从 Compact 变为 Expanded 时，布局结构变化，但 selectedProductId 不应丢失。

## 4. 布局分支示意

~~~kotlin
when (windowSizeClass.windowWidthSizeClass) {
    WindowWidthSizeClass.COMPACT -> {
        CatalogListScreen(
            onProductClick = { id -> onNavigateToDetail(id) }
        )
    }
    WindowWidthSizeClass.MEDIUM,
    WindowWidthSizeClass.EXPANDED -> {
        CatalogListDetailScreen(
            selectedProductId = state.selectedProductId,
            onSelectProduct = viewModel::selectProduct
        )
    }
}
~~~

API 名称与分类阈值以所用 Material3 Adaptive/WindowSizeClass 版本为准。这里强调的是根据窗口环境选择信息布局，而不是提供跨版本固定代码。

## 4.1 Material 3 Adaptive：优先采用标准骨架

Material 3 Adaptive 不只是提供断点常量，还提供经过设计的导航和多 Pane scaffold。新 Compose 大屏功能优先评估这些标准骨架，而不是每个 feature 自己写 if (width > 600.dp)：

- NavigationSuiteScaffold：按窗口尺寸/设备形态在 NavigationBar 与 NavigationRail 等导航呈现间切换。适合有多个顶级目的地的应用。
- ListDetailPaneScaffold：列表与详情的 canonical layout；Compact/Medium 通常单 pane，Expanded 可并排展示。
- SupportingPaneScaffold：主内容 + 辅助上下文 pane，例如详情旁边的筛选、相关内容或工具。
- NavigableListDetailPaneScaffold / NavigableSupportingPaneScaffold：在 scaffold 上整合 pane navigation 与 predictive back 能力；具体 API 与依赖版本应核对当前稳定版。

导航边界：
1. Case 08 负责 app-level destination、route 参数、deep link、登录门禁和多返回栈。
2. Case 17/24 负责窗口内 pane 如何呈现，以及 pane 间选择/展开状态。
3. 不要让 pane selection 与全局 NavController 各自维护一套互相冲突的“当前详情 ID”。
4. 窗口缩小时，详情 pane 可能成为独立导航目的地；返回应先关闭详情，再离开 feature，行为需明确测试。

~~~kotlin
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun CatalogAdaptiveLayout(
    selectedProductId: String?,
    onProductSelected: (String) -> Unit
) {
    val navigator = rememberListDetailPaneScaffoldNavigator()
    ListDetailPaneScaffold(
        directive = navigator.scaffoldDirective,
        value = navigator.scaffoldValue,
        listPane = { CatalogListPane(onProductSelected) },
        detailPane = {
            selectedProductId?.let { CatalogDetailPane(it) }
        }
    )
}
~~~

这是 scaffold 布局接线示意，不是完整 pane navigation 实现：实际项目还要调用 navigator 的 pane navigation API，并把 selected ID 与导航状态统一到一个状态所有者。依赖拆分、实验性 opt-in 和具体 navigator API 随 Material 3 Adaptive 版本演进，实施前核对 release notes。

## 5. 折叠姿态与铰链

折叠设备可能报告折叠特征（折痕/铰链位置、遮挡或分隔区域）和姿态。不要把铰链区域当成普通可绘制区域；双栏布局可将内容放在两个显示区域，但应根据实际设备能力与 WindowManager 信息决定。

## 6. 关键设计原则

- 断点由可用窗口宽度决定，不由品牌或型号决定。
- 高度也重要：横屏手机可能宽但高度很短。
- 分屏与窗口 resize 要支持连续变化。
- selected ID、筛选、滚动位置等 UI 状态在布局切换时保持。
- 避免固定宽度导致大字体/辅助功能下溢出。
- 触控目标、键盘、Insets 与鼠标/键盘输入也需验证。

## 7. 常见错误

- 只在平板上启用双栏，不看窗口真实宽度。
- 认为横屏一定是 Expanded。
- resize 时重新创建业务状态，丢失选中项。
- 双栏详情使用列表对象直接传递，未按 ID 加载最新数据。
- 忽略铰链/折痕遮挡。
- 只在一个模拟器尺寸下验收。

## 8. 实操步骤

1. 设计 Compact 列表→详情流程。
2. 定义 selectedProductId 与列表状态。
3. 添加 Medium/Expanded 列表-详情布局。
4. 在窗口 resize 时保持选择。
5. 测试分屏、自由窗口、横竖屏和折叠/展开。
6. 检查字体缩放、键盘、Insets 和无障碍。

## 9. 测试矩阵

| 环境 | 重点 |
|---|---|
| 小窗口手机 | 单栏导航、返回栈 |
| 大屏平板 | 双栏比例、空详情占位 |
| 分屏窗口 | 断点随窗口变化 |
| 横屏手机 | 高度不足时避免拥挤 |
| 折叠/展开 | 状态保留、铰链区域 |
| 大字体 | 文本换行、控件可达 |

## 10. Java/XML 渐进迁移

可以继续用 ConstraintLayout、资源限定符和 Fragment；重点是将布局选择依据从设备型号转向窗口尺寸，并把选中项状态提升到稳定状态所有者。Compose 不是实现自适应 UI 的前置条件。

## 10.1 自适应导航与设计系统协作

core:designsystem 应提供统一 MaterialTheme、动态颜色策略、Typography、Shapes、spacing 与可复用导航组件外观；Feature 负责目的地和业务行为；App shell 负责 NavigationSuiteScaffold 与顶级目的地。不要在每个 feature 内复制 BottomBar/Rail，也不要让 DesignSystem 依赖 feature。

## 11. 验收与练习

- [ ] 能解释设备尺寸与窗口尺寸差异。
- [ ] Compact/Medium/Expanded 有清晰的信息布局策略。
- [ ] 窗口变化时选中项和筛选状态保留。
- [ ] 在分屏/resize/大字体下可用。
- [ ] 折叠屏铰链区域不会遮挡重要内容。

练习：手机点击商品进入详情；平板右侧显示详情；拖动分屏宽度时在单栏/双栏之间切换但保留 selectedProductId。

思考：为什么 Window Size Class 比 isTablet 判断更可靠？一个 Expanded 页面是否一定应该使用双栏？

[上一案例](../16-r8-release-baseline-profiles/README.md) · [下一案例](../18-offline-first-catalog-app/README.md) · [Compose 稳定性与自适应进阶 Case 24](../24-compose-performance-adaptive/README.md)


## 官方资料

- [Get started with adaptive apps](https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps)
- [Canonical layouts](https://developer.android.com/develop/adaptive-apps/guides/canonical-layouts)
- [List-detail layout](https://developer.android.com/develop/adaptive-apps/guides/list-detail)
- [Supporting pane layout](https://developer.android.com/develop/adaptive-apps/guides/build-a-supporting-pane-layout)

## 12. Sample Lab：自适应大屏布局实战

首页点击 `17 Adaptive`。Compose 页面使用 BoxWithConstraints 判断可用宽度：宽屏展示列表与详情双栏，窄屏展示紧凑单栏。示例用阈值演示布局决策；生产项目应结合 Window Size Classes、窗口尺寸变化和折叠状态做更完整适配。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
根据当前可用窗口宽度选择 Compact 单栏或宽屏列表-详情布局；将 selectedProductId 放在稳定状态所有者中。

### Complete
补齐窗口连续 resize、分屏、横竖屏、大字体、键盘、Insets 与折叠姿态矩阵；布局变化不得重置选中项。

### Wrong → Fixed：按设备型号判断平板布局
**触发：** 平板进入分屏或自由窗口后可用宽度变窄。**错误：** 仍强制双栏，导致内容拥挤或溢出。**根因：** 使用设备类别代替当前窗口尺寸。**修复：** 根据 Window Size Class/当前可用窗口空间选择布局，并在布局切换时保留 selectedProductId。**防回归：** 覆盖窄/宽窗口尺寸下的布局选择与状态保留；真机/模拟器分屏仍需手工验收。

### 测试与实验
入口：Sample Lab「17 Adaptive」。当前示例以 BoxWithConstraints 阈值演示布局；生产 Window Size Class 适配需进一步接入。若没有专属自动化测试，记录为手工矩阵，不声称已自动覆盖。手工拖动窗口宽度并检查详情选择状态、横屏与大字体。
