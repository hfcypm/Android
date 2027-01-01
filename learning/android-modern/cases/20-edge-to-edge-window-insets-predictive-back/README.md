> Android Modern · 案例 20 · 平台进阶
>
> **内容状态：Guide（详细讲义）**。Android 15+ 对 edge-to-edge 的行为有重要变化；请按 targetSdk 与 AndroidX 版本验证。

# 案例 20：Edge-to-edge、WindowInsets 与 Predictive Back

## 0. 学习目标

理解应用窗口、系统栏、IME、手势区域之间的关系；能够让背景绘制到系统栏后方，同时保证文本、按钮等重要内容不被遮挡；理解 Predictive Back 是可取消的手势过程，并正确管理返回行为。

## 1. Edge-to-edge 是什么

传统布局常假设状态栏和导航栏区域由系统预留，内容从系统栏下方开始。Edge-to-edge 允许应用内容延伸到系统栏背后，系统栏透明或半透明，应用自行处理内容安全区域。

注意两个概念：
- **绘制区域**：背景可以延伸到状态栏/导航栏后面，形成沉浸式视觉。
- **交互安全区域**：文字、输入框、按钮等重要内容应避开系统栏、刘海和手势冲突区域。

Edge-to-edge 不等于“把整个根布局随便加一个 padding”。

## 2. Insets 的类型

常见 WindowInsets：
- systemBars：状态栏、导航栏等系统栏。
- displayCutout：刘海/挖孔等显示缺口。
- ime：软键盘区域。
- systemGestures / mandatorySystemGestures：系统手势区域。
- tappableElement：可点击系统元素区域。

不同页面需要的 Insets 不同。顶部沉浸图片可能让背景延伸到 status bar，但标题仍需 top inset；底部输入框需要 IME inset；边缘手势控件还需考虑 gesture inset。

## 3. View 系列处理

~~~kotlin
WindowCompat.setDecorFitsSystemWindows(window, false)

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
~~~

这是读取和应用 Insets 的示意。真实页面应由明确的容器负责相应 Insets：
- 背景容器可 edge-to-edge。
- Toolbar 负责顶部安全距离。
- Bottom action bar 负责底部系统栏距离。
- 输入区域负责 IME 避让。

如果父容器已应用 Insets，子容器不要再重复加同一组值。需要时使用 WindowInsetsAnimationCompat 处理键盘动画。

## 4. Compose 系列处理

Compose 可使用 WindowInsets、Scaffold 的 contentWindowInsets/innerPadding，以及 Material 组件内置的 inset 支持。关键是明确谁负责消费系统栏与 IME：
- Scaffold 已提供 innerPadding 时，确认是否包含系统栏 Insets。
- 不要同时对根布局和每个子项重复应用 systemBars。
- 背景与内容可使用不同 inset 策略。
- 软键盘出现时验证输入框、底部按钮和滚动区域。

## 5. Predictive Back

Predictive Back 让用户在完成返回手势前预览返回结果。它是一个可取消的交互过程：
- 手势开始：可以开始预览。
- 手势进度：UI 可根据进度进行可逆动画。
- 手势完成：真正执行返回。
- 手势取消：恢复原状态，不能留下已提交的业务副作用。

普通 Navigation/系统返回优先使用平台与 AndroidX 默认集成。只有确实需要自定义行为时才注册返回 callback，并保持 enabled 状态与当前 UI 状态一致。

## 6. 旧返回代码迁移

旧项目可能重写 onBackPressed() 或拦截 KEYCODE_BACK。应逐步迁移到 OnBackPressedDispatcher/Navigation 的返回处理。不要在手势刚开始时就清空表单、提交数据或关闭不可恢复资源。

## 7. 常见错误

- 把状态栏高度写死为 24dp。
- 根布局与子布局重复消费 Insets。
- 所有 Insets 都加到根布局，导致页面内容整体偏移。
- 忽略 IME Insets，键盘遮挡输入框。
- 忽略 displayCutout 和横屏刘海。
- 仅测试三键导航，不测试手势导航。
- 在 Predictive Back 手势完成前执行不可逆操作。
- 自定义 callback 抢占系统返回，却不提供正确的返回动画。

## 8. 实操步骤

1. 选一个带顶部图片、Toolbar、底部按钮和输入框的旧页面。
2. 启用 edge-to-edge。
3. 让背景延伸到系统栏后方。
4. 只给 Toolbar/底部交互区应用对应 Insets。
5. 加入 IME 适配。
6. 清理旧式返回拦截，验证系统返回。
7. 若有自定义返回动画，验证手势完成与取消两条路径。

## 9. 测试矩阵

- Android 15+ 与项目支持的较低版本。
- 手势导航、三键导航。
- 状态栏、导航栏透明度和图标对比度。
- 刘海屏、横屏、分屏。
- 键盘弹出/收起、输入法切换。
- Dialog、WebView、嵌套导航。
- Predictive Back 完成与中途取消。

## 10. 验收与练习

- [ ] 背景可延伸到系统栏后面，重要内容不被遮挡。
- [ ] Insets 由明确容器处理，没有重复 padding。
- [ ] IME 弹出时输入区域可见。
- [ ] 手势导航与三键导航都正常。
- [ ] 返回手势取消时业务状态没有提前改变。

练习：为旧 Fragment 页面增加沉浸式顶部图片、固定底部购买按钮和输入框，画出每个容器负责的 Insets。思考：Predictive Back 被取消时，哪些状态绝不能已经发生不可逆改变？

[上一案例](../19-kotlin-multiplatform/README.md) · [下一案例](../21-credential-manager-passkeys/README.md)


## 12. Sample Lab：Edge-to-edge 与返回处理

首页点击 `20 Insets`。Activity 调用 `enableEdgeToEdge()`，Compose 内容使用 `WindowInsets.safeDrawing` 避开系统安全区域；对话框显示时由 BackHandler 优先处理返回操作。

在不同 Android 版本、手势导航/三键导航和横竖屏下手工检查系统栏、内容安全区与返回行为。该示例展示基础边界，不等同于完整的 Predictive Back 进度动画实现。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
启用 edge-to-edge，让背景可延伸到系统栏后方；为实际交互容器应用 systemBars/IME 等 Insets，避免重要内容被遮挡。

### Complete
补齐手势/三键导航、横竖屏、刘海、IME 弹出收起、Dialog 与返回手势完成/取消矩阵。区分基础 BackHandler 与真正实现 Predictive Back 进度动画。

### Wrong → Fixed：父子容器重复应用 Insets
**触发：** 根布局与 Toolbar/底部栏都对同一 systemBars Insets 加 padding。**错误：** 内容被重复推离边缘，出现额外空白。**根因：** Insets 所有权和消费边界不明确。**修复：** 指定唯一负责容器，背景与内容使用不同 inset 策略；避免对子树重复应用已处理的 inset。**防回归：** 在手势/三键导航与键盘弹出场景检查顶部、底部和输入区域边界。

### 测试与实验
入口：Sample Lab「20 Insets」。当前示例 enableEdgeToEdge + safeDrawing + BackHandler，展示基础安全区与返回处理，不代表完整 Predictive Back 进度动画。若无专属自动化测试，标为设备手工矩阵。手工检查不同导航模式、IME、横屏与返回中途取消。
