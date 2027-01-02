> Android Modern · 案例 12 · 基础
>
> **内容状态：Guide（详细讲义）**。Compose BOM、Material 3 与 Kotlin/Compiler 配置以项目版本矩阵为准。

# 案例 12：Compose 声明式 UI

## 0. 学习目标

从传统 XML + View 的命令式 UI 过渡到 Jetpack Compose。理解 Composable 描述 UI、状态变化触发重组、Modifier 顺序、稳定参数、LazyColumn 与 Preview。Compose 不是“把 XML 改写成 Kotlin”这么简单，它改变了 UI 的描述和更新方式。

## 1. 命令式与声明式

传统 View：
1. inflate 布局。
2. findViewById 找控件。
3. 设置文字、可见性、颜色。
4. 数据变化时手动修改多个 View。

Compose：
1. 根据当前 State 描述页面。
2. State 变化后，相关 Composable 重新执行。
3. Compose 比较并更新需要变化的 UI 节点。

重组（Recomposition）不是每次都销毁整页并重建，也不等于所有 View 无条件重绘。应把 Composable 写成轻量、可重复执行的 UI 描述。

## 2. 第一个 Composable

~~~kotlin
@Composable
fun ProductCard(
    product: Product,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(text = product.name, style = MaterialTheme.typography.titleMedium)
            Text(text = product.priceText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
~~~

关键点：
- @Composable 标记可参与 Compose 组合的函数。
- 输入参数描述数据和行为。
- onClick 由外部传入，组件不直接决定导航或网络请求。
- modifier 允许调用者控制尺寸、间距和点击区域。
- 组件尽量无状态，便于 Preview、复用和测试。

## 3. 状态驱动 UI

~~~kotlin
@Composable
fun FavoriteButton(
    isFavorite: Boolean,
    onToggle: () -> Unit
) {
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = if (isFavorite) "取消收藏" else "收藏"
        )
    }
}
~~~

组件不在内部偷偷保存业务收藏状态；状态来自上层，用户操作通过回调上报。这样列表、详情页和 ViewModel 不会各自维护一份冲突状态。

## 4. LazyColumn 与稳定 key

~~~kotlin
LazyColumn {
    items(
        items = products,
        key = { product -> product.id }
    ) { product ->
        ProductCard(product = product, onClick = { onProductClick(product.id) })
    }
}
~~~

稳定 key 能帮助 Compose 在插入、删除和移动时识别 item 身份。不要用列表 index 作为会变动数据的唯一身份标识，否则局部状态可能跟错条目。

## 5. Modifier 顺序

Modifier 是按顺序组合的修饰链，顺序会影响布局和点击区域。例如 padding 在 clickable 前后可能得到不同点击范围。不要只凭视觉猜测；通过 Preview 和 UI 测试验证实际边界。

## 6. Preview 与状态预览

为组件提供不同样本状态：
- 长标题与长价格。
- 空数据。
- 深色主题。
- 大字体/字体缩放。
- 无障碍 contentDescription。
- 小屏和宽屏。

Preview 用于快速设计检查，不代替真机、字体缩放和 UI 自动化测试。

## 7. Compose 的性能心智模型

- Composable 可能因父级状态变化而重新执行。
- 避免在 Composable 函数体中直接发网络请求、写数据库或创建不可控副作用。
- 使用稳定数据模型、key 和合理的状态拆分减少不必要工作。
- remember 只在组合期间记忆值，不是持久化。
- 对昂贵计算可评估 remember / derivedStateOf，但不要为每个变量机械添加。

## 7.1 设计系统基础：不要让每个页面发明自己的主题

建议在 core:designsystem（小型项目可先用独立 package）集中管理：
- ColorScheme：浅色/深色与动态颜色策略；品牌色与语义色分离。
- Typography：标题、正文、label 等字阶，不在 feature 内散落字号。
- Shapes / spacing：统一圆角和间距 token，避免 magic number。
- Theme entry point：统一 MaterialTheme 与系统 dark mode/动态颜色决策。
- Shared components：按钮、卡片、空态、错误态等可复用组件，公开必要的 slot API（如 leading/trailing/content），不暴露业务实现。

~~~kotlin
@Composable
fun AppTheme(
    darkTheme: Boolean,
    dynamicColor: Boolean,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= 31 ->
            if (darkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
~~~

动态颜色是产品选择，不是必须启用；品牌识别、可读性与用户个性化需求要一起考虑。DesignSystem 不应反向依赖 feature 模块。

## 7.2 可访问性不是最后补 contentDescription

- 优先使用 Material/Foundation 标准组件，利用其默认 semantics。
- 图标按钮提供准确 contentDescription；装饰图片可明确无语义。
- 自定义组合控件设置 role/stateDescription，并控制语义合并与 traversal order。
- 交互目标至少 48dp；不把文字写死在固定高度容器中。
- 验证 200% 字体缩放、RTL、TalkBack 阅读顺序、键盘焦点和颜色对比度。

## 8. 常见错误

- 在 Composable 函数体直接请求网络。
- 在列表中缺少稳定 key。
- 把业务状态藏在每个 Card 内，导致页面状态分裂。
- 把 Modifier 当成无序属性集合。
- 用 Preview 代替实际运行和测试。
- 为了减少重组而过度使用 remember，反而引入陈旧状态。
- 忽略 contentDescription、点击目标尺寸和字体缩放。

## 9. 实操步骤

1. 创建一个 Compose Activity 或在现有页面嵌入 Compose。
2. 建立 ProductCard 无状态组件。
3. 用 LazyColumn 展示商品列表并提供稳定 key。
4. 将收藏状态从组件提升到页面状态所有者。
5. 添加 Loading、Empty、Error、Success 四种 Preview。
6. 编写 Compose UI Test 验证标题和点击回调。
7. 检查深色主题、长文本和字体缩放。

## 10. View/XML 开发者迁移路线

先从独立卡片、设置项、空态组件开始；再迁移一个列表页；最后才考虑复杂导航与整个 feature。Compose 可以与 View 共存，不要求重写全部项目。

## 11. 验收与练习

- [ ] 能解释声明式 UI 与命令式 View 更新方式的区别。
- [ ] 能编写无状态 Composable 和回调参数。
- [ ] LazyColumn 使用稳定 key。
- [ ] 能解释 Modifier 顺序影响。
- [ ] 有多状态 Preview 与 UI 测试。
- [ ] 不在 Composable 函数体执行不可控副作用。

练习：构建商品列表卡片，支持长标题、深色主题、空态、收藏和无障碍描述。思考：为什么把网络请求写在 Composable 函数体中会导致重复请求风险？

[上一案例](../11-workmanager/README.md) · [下一案例](../13-compose-state-effects-navigation/README.md)


## 官方资料

- [Compose accessibility](https://developer.android.com/develop/ui/compose/accessibility)
- [Semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics)
- [Coil Compose](https://coil-kt.github.io/coil/compose/)
- [Kotlin Serialization](https://kotlinlang.org/docs/serialization.html)

## 12. Sample Lab：Compose LazyColumn 实战

首页点击 `12 Compose`，进入使用 Material 3 和 LazyColumn 的 Compose 页面。数据通过 remember 保存，列表项使用稳定 id 作为 key。

源码：`samples/android-modern/app/src/main/java/com/example/androidmodernlab/case12/Case12Activity.kt`。

运行时向下滚动列表；自动化 UI 测试使用 testTag 定位 LazyColumn，并滚动到 Compose product 30，验证懒加载列表尾部内容存在。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
构建无状态 ProductCard，输入数据与回调由调用方提供；LazyColumn 使用稳定 product.id 作为 key。

### Complete
补齐 Loading/Empty/Error/Success 预览、无障碍描述、字体缩放、深色主题与列表交互测试。网络/数据库副作用放在状态所有者或 Effect 中，不放在 Composable 函数体直接执行。

### Wrong → Fixed：在 Composable 函数体直接发请求
**触发：** 父状态变化导致 Composable 重组。**错误：** 请求可能重复启动，UI 与网络副作用耦合。**根因：** 将可重复执行的 UI 描述误当成只执行一次的生命周期回调。**修复：** 将请求放入 ViewModel，或在确有 UI 生命周期语义时使用带稳定 key 的 Effect。**防回归：** UI 测试验证渲染与点击回调；ViewModel 单测验证请求次数/状态。不要用 Preview 证明请求只执行一次。

### 测试与实验
入口：Sample Lab「12 Compose」。自动化源码：Case12ComposeTest；CI 若只执行 compileDebugAndroidTestKotlin，只能证明测试源码可编译，不能写成 UI 测试已执行。执行命令按工程 CI 配置；连接模拟器后才可运行 connectedDebugAndroidTest。手工检查滚动到 Product 30、深色主题和大字体。
