> Android Modern · 案例 20 · 进阶
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 20：Edge-to-edge、WindowInsets 与 Predictive Back

### 目标与旧方案对比
旧页面常把状态栏/导航栏当作系统预留的固定区域，依赖默认窗口布局；现代 Android 要求应用正确处理内容绘制到系统栏背后的情况，并让返回手势能预览返回结果。不要用固定 dp 顶部间距或全局给根布局加 padding 来“修复”所有页面。

### 核心模型
- Window 是绘制边界；Insets 描述系统栏、显示缺口、IME 和手势区域。
- 背景可以延伸到系统栏后面；可点击控件与重要文本必须避开遮挡区域。
- Insets 应由明确的 UI 容器消费/分发，避免父子重复叠加。
- Predictive Back 是可取消的手势过程；用户未完成手势时不能提前执行最终返回动作。

### View 系列实施
1. 在 Activity 启用 edge-to-edge（根据项目 AndroidX Core 版本选用官方推荐 API）。
2. 根容器负责系统栏 Insets；滚动内容、顶部栏、底部操作区分别明确 padding/margin 归属。
3. 对 IME 使用独立 Insets 类型，验证输入框聚焦、键盘弹出和收起。
4. 移除拦截 KEYCODE_BACK / 旧式 onBackPressed() 的自定义返回逻辑，优先使用 AndroidX OnBackPressedDispatcher。
5. 只有确实需要自定义返回行为时才注册 callback；callback 的 enabled 状态应来自可观察 UI 状态。

```kotlin
ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
    val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
    view.updatePadding(
        left = bars.left,
        top = bars.top,
        right = bars.right,
        bottom = bars.bottom
    )
    insets
}
```

> 示例展示 Insets 的读取方式。真实页面不要不加判断地把所有 Insets 都加到根布局；应按页面结构决定由哪个容器处理，避免重复 padding。

### Compose 实施
- 使用 WindowInsets / Material 组件提供的 inset 支持。
- 明确 Scaffold 的 innerPadding 是否已应用，不要再次叠加同一系统栏 Insets。
- 自定义手势动画时评估 PredictiveBackHandler；普通返回优先使用导航框架默认处理。

### 测试与验收
- Android 15+、手势导航、三键导航分别检查。
- 状态栏透明/对比度、刘海屏、横屏、底部导航、输入法弹出均无控件遮挡。
- 从详情页侧滑返回时预览正确；中途取消手势时页面状态不变。
- 页面退出、Dialog、WebView、嵌套导航各自只处理自己负责的返回行为。

### 常见错误
- 根布局和子布局重复消费同一 Insets。
- 把状态栏高度写死为 24dp。
- 为记录埋点而消费返回事件，导致系统动画失效。
- 手势刚开始就清空表单或提交业务操作。
- 只在模拟器默认导航模式下验收。

### 练习与小测验
给一个旧 Fragment 页面增加沉浸式顶部图片、固定底部购买按钮和输入框。分别说明背景绘制区域、可点击区域、IME 区域由谁处理。**小测验：** Predictive Back 手势被用户取消时，哪些状态绝不能已经发生不可逆改变？

---

---

[上一案例](../19-kotlin-multiplatform/README.md) · [下一案例](../21-credential-manager-passkeys/README.md)
