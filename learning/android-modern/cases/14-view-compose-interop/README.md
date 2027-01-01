> Android Modern · 案例 14 · 基础
>
> **内容状态：Guide（详细讲义）**。本课以渐进迁移为目标，不要求重写旧页面。

# 案例 14：View 与 Compose 渐进互操作

## 0. 学习目标

在已有 Java/Kotlin + XML 项目中引入 Compose，而不是推倒重来。掌握 ComposeView、AndroidView、Composition 生命周期、ViewCompositionStrategy、状态单一来源和互操作测试。

## 1. 两个方向的桥接

- ComposeView：在传统 View/Fragment 页面中承载 Compose UI。
- AndroidView：在 Compose 页面中承载传统 Android View 或第三方 View 控件。

这使迁移可以按组件或页面分批进行。一个应用可以长期混合使用 View 与 Compose。

## 2. 在 XML 中放 ComposeView

~~~xml
<androidx.compose.ui.platform.ComposeView
    android:id="@+id/compose_price_card"
    android:layout_width="match_parent"
    android:layout_height="wrap_content" />
~~~

Fragment 中：

~~~kotlin
override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    binding.composePriceCard.setViewCompositionStrategy(
        ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
    )
    binding.composePriceCard.setContent {
        AppTheme {
            ProductPriceCard(
                price = uiState.price,
                onBuy = viewModel::buy
            )
        }
    }
}
~~~

Fragment View 销毁时，Composition 应随 ViewTreeLifecycleOwner 释放。策略要根据宿主环境选择；不要让 Composition 比它所依赖的 View 生命周期更长。

## 3. 在 Compose 中包装旧 View

~~~kotlin
@Composable
fun LegacyMapView(
    modifier: Modifier = Modifier,
    onMarkerClick: (String) -> Unit
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            LegacyMapWidget(context).apply {
                setOnMarkerClickListener(onMarkerClick)
            }
        },
        update = { view ->
            view.setOnMarkerClickListener(onMarkerClick)
        }
    )
}
~~~

factory 创建 View；update 在输入参数变化时更新现有 View。不要在每次 update 中重新 new View 或重复注册不可清理的监听器。若 View 需要销毁资源，使用对应释放 API/DisposableEffect 协调。

## 4. 状态只能有一个事实来源

例如价格和收藏状态由 ViewModel 管理：
- Compose 子组件只接收 price/isFavorite 与回调。
- 旧 View 通过 AndroidView update 接收同一份状态。
- 不允许 Compose 与旧 View 各自保存一份收藏值，再靠互相同步。

互操作层只负责桥接，不应变成新的业务状态中心。

## 5. 主题、Insets 与尺寸

混合页面容易出现：
- Compose Material Theme 与 XML Theme 颜色/字体不一致。
- WindowInsets 在父 View 与 Compose Scaffold 重复应用。
- ComposeView wrap_content 测量与传统父布局冲突。
- 点击区域和无障碍语义不一致。

迁移一个组件时同时检查字体、颜色、深色模式、Insets、滚动嵌套和无障碍。

## 6. 常见错误

- Composition 没有随 Fragment View 销毁。
- 每次 onViewCreated 都创建新 Composition 却不处理旧对象。
- AndroidView.update 中重复创建 View。
- 两套 UI 各自维护业务状态。
- View/Compose 双重应用 Insets。
- 只测试首次显示，不测试 Fragment 反复创建销毁。
- 迁移时把主题和导航也一次性重写，扩大回归范围。

## 7. 渐进迁移策略

1. 选择低风险、边界清楚的组件，例如价格卡片或空态。
2. 保持原 Fragment、ViewModel、Repository 不变。
3. 用 ComposeView 替换单个 XML 子区域。
4. 对照截图和交互测试。
5. 反向验证 AndroidView 能包装暂时无法替换的旧控件。
6. 组件稳定后再迁移整页，不要先拆业务架构。

## 8. 测试与验收

- Fragment 进入、离开、返回和旋转，Composition 正确释放/重建。
- ComposeView 点击回调能到达 ViewModel。
- AndroidView 的输入变化正确更新旧控件。
- 主题、字体缩放、Insets、滚动与无障碍保持一致。
- LeakCanary/内存分析未发现旧 Activity/View 被长期持有。

## 9. Java 项目迁移

Java Fragment 可通过 ViewBinding/普通 findViewById 获取 ComposeView，再调用 setContent（需 Kotlin 扩展或 Java 可访问的互操作入口）。更简单的策略是先新建 Kotlin UI 组件，通过现有 Fragment 容器承载。不要为引入 Compose 而要求旧 Java 模块一次迁 Kotlin。

## 10. 练习

只迁移商品详情页的价格卡片，保留 Fragment、ViewModel 和网络层。然后用 AndroidView 包装一个尚无 Compose 替代方案的旧控件。

思考：如果 ComposeView 在 Fragment 的 View 销毁后仍保留 Composition，它可能继续持有哪些对象？为什么？

[上一案例](../13-compose-state-effects-navigation/README.md) · [下一案例](../15-android-testing/README.md)


## 12. Sample Lab：View 与 Compose 渐进互操作

首页点击 `14 Interop`。页面主体仍由 XML 布局承载，使用 ComposeView 嵌入 Compose 内容；Compose 内容通过 AndroidView 创建一个传统 Android Button，点击后更新 XML TextView。

源码：
- `samples/android-modern/app/src/main/java/com/example/androidmodernlab/case14/Case14Activity.kt`
- `samples/android-modern/app/src/main/res/layout/activity_case14_interop.xml`

关键点：ComposeView 使用 `DisposeOnViewTreeLifecycleDestroyed`，让 Composition 在 View Tree Lifecycle 结束时释放。实际项目可以按页面或组件逐步迁移，不必一次性重写整个 Activity。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
在 XML/Fragment 中使用 ComposeView，设置与 ViewTreeLifecycleOwner 匹配的 ViewCompositionStrategy；Compose 中使用 AndroidView 包装旧控件。

### Complete
补齐 Fragment View 重建、监听器释放、单一状态来源、Insets/主题/无障碍和反复进入退出检查。

### Wrong → Fixed：Composition 生命周期长于 Fragment View
**触发：** Fragment View 销毁但 ComposeView Composition 未按 View 生命周期释放。**错误：** 旧 Composition 可能继续持有 View/Activity 引用。**根因：** 没有设置合适的 Composition disposal strategy。**修复：** 使用 DisposeOnViewTreeLifecycleDestroyed 等适配宿主的策略；AndroidView.update 只更新现有 View，不重复创建或注册不可清理监听器。**防回归：** 反复进入/退出与旋转检查；内存分析可作为设备级补充证据。

### 测试与实验
入口：Sample Lab「14 Interop」。当前自动化证据需以专属测试源码/CI 实际执行为准；没有测试时明确记录手工验证，不把 Activity 可启动等同生命周期回归测试。手工检查 XML TextView 与 Compose/AndroidView 按钮双向交互、旋转及返回。重置：重新进入页面。
