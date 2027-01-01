> Android Modern · 案例 01 · 基础
>
> **内容状态：Guide（详细讲义）**。本文提供可照着完成的教学实现；只有在实际工程中完成运行与验收后，才能记录为 Completed。

# 案例 01：View Binding 与 Fragment 生命周期

## 0. 本课定位

这是 Android Modern 的第一课。我们从你熟悉的 Java、XML、Fragment 开发出发，解决一个存量项目中非常常见的问题：**Fragment 的 View 已经销毁，Fragment 对象却可能还活着；如果继续持有旧 View，就可能发生内存泄漏或访问失效对象。**

本课聚焦三个目标：

1. 理解 Fragment 生命周期与 Fragment View 生命周期不是一回事。
2. 理解 View Binding 是什么，以及它为什么必须跟随 View 生命周期。
3. 能独立写出一个安全的 Fragment Binding 模板，并知道如何验证它。

本课暂时不深入 ViewModel、Flow、UDF。这些内容分别在案例 02–04 学习，避免一次引入太多概念。

## 1. 学习目标与前置知识

完成本课后，你应该能够：

- 解释 Fragment 实例与 Fragment View 的生命周期差异。
- 解释 onCreateView()、onViewCreated()、onDestroyView() 各自负责什么。
- 解释 View Binding 如何根据 XML 布局生成 Binding 类。
- 说明 _binding 为什么声明为 nullable，以及为什么对外提供非空 binding getter。
- 正确使用 inflate(inflater, container, false)。
- 在 onDestroyView() 中释放 Binding。
- 在 viewLifecycleOwner 的生命周期范围内观察 View 相关数据。
- 识别 lateinit var binding、在 onCreate() 访问 Binding、把 Binding 放进 ViewModel 等错误写法。

前置知识：了解 Activity、Fragment、XML 布局、findViewById() 和 Kotlin 属性语法即可。

## 2. 先理解问题：Fragment 和 View 并不是同一个生命周期

假设有一个商品详情页：

\`\`\`text
MainActivity
  └── FragmentManager
        └── ProductFragment（Fragment 实例）
              └── Fragment View（实际 UI）
                    ├── TextView
                    ├── ImageView
                    └── Button
\`\`\`

这里存在两个不同的对象：

- **ProductFragment**：由 FragmentManager 管理，负责页面逻辑和生命周期。
- **Fragment View**：由 Fragment 创建并返回，负责实际显示控件。

Fragment 的 View 可以被销毁，而 Fragment 实例仍然存在。例如：

1. 用户从商品列表进入商品详情。
2. 商品详情 Fragment 被放入返回栈。
3. 用户继续进入下一个页面。
4. 为了释放不再显示的界面资源，商品详情的 View 可以被销毁。
5. 用户按返回键，原来的 Fragment 可能重新创建一套 View。

因此，不能认为 Fragment 还存在，就意味着它之前创建的 View 也还存在。

### 2.1 两套生命周期分别管理什么

| 生命周期回调 | Fragment 实例 | Fragment View |
|---|---|---|
| onAttach() | 已关联宿主 | 尚未创建 |
| onCreate() | 创建/恢复非 View 状态 | 尚未创建 |
| onCreateView() | 仍然存在 | 在这里创建 View |
| onViewCreated() | 仍然存在 | View 已创建，可初始化控件 |
| onStart() / onResume() | 进入前台 | View 可见/可交互 |
| onPause() / onStop() | 离开前台 | View 不再处于前台 |
| onDestroyView() | Fragment 可能继续存在 | 当前 View 生命周期结束 |
| onDestroy() | Fragment 实例销毁 | View 已经销毁 |
| onDetach() | 与宿主解除关联 | View 已经销毁 |

注意：表格是帮助建立心智模型的简化顺序，不代表每次页面操作都会完整经历所有回调。具体回调取决于导航、返回栈、宿主状态和 FragmentManager 操作。

### 2.2 重点记住这条时间线

\`\`\`mermaid
flowchart TD
    A["Fragment 实例创建"] --> B["onCreate()"]
    B --> C["onCreateView()：创建 View / Binding"]
    C --> D["onViewCreated()：初始化控件"]
    D --> E["页面运行"]
    E --> F["onDestroyView()：释放 Binding"]
    F --> G{"Fragment 实例是否还需要保留？"}
    G -->|是，例如仍在返回栈| H["Fragment 继续存在，但没有旧 View"]
    H --> C
    G -->|否| I["onDestroy() / onDetach()"]
\`\`\`

本课最重要的结论：

> Binding 引用的是当前这一套 View。View 销毁时，Binding 也必须释放；下一次创建 View 时，必须创建新的 Binding。

## 3. 从 findViewById 到 View Binding

### 3.1 传统 Java 写法

以前通常在布局加载后，通过 findViewById() 查找控件：

\`\`\`java
public class ProductFragment extends Fragment {

    private TextView title;
    private Button refreshButton;

    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState
    ) {
        View root = inflater.inflate(
                R.layout.fragment_product,
                container,
                false
        );

        title = root.findViewById(R.id.tv_title);
        refreshButton = root.findViewById(R.id.btn_refresh);

        return root;
    }
}
\`\`\`

这种方式的问题：

- 每个控件都要手动查找和声明。
- 控件类型错误可能在运行时才暴露。
- 控件很多时，初始化代码比较繁琐。
- 如果字段长期保留旧 View 引用，也需要开发者自行处理生命周期。

### 3.2 View Binding 做了什么

启用 View Binding 后，Android Gradle Plugin 会根据 XML 布局生成对应的 Binding 类。

例如：

- 布局文件：fragment_product.xml
- 自动生成类：FragmentProductBinding
- XML 中的 @+id/tv_title：通过 binding.tvTitle 访问
- XML 中的 @+id/btn_refresh：通过 binding.btnRefresh 访问

原来：

\`\`\`java
TextView title = root.findViewById(R.id.tv_title);
\`\`\`

现在：

\`\`\`kotlin
binding.tvTitle
\`\`\`

View Binding 的主要价值：

1. **类型安全**：控件类型由布局生成，不需要手动强转。
2. **空安全改善**：当前布局中不存在的控件不会被当成普通非空字段随意访问；不同布局变体也会影响生成类型。
3. **减少样板代码**：不用反复调用 findViewById()。
4. **编译期生成**：不需要在运行时通过反射查找控件。

注意：View Binding 不是数据绑定框架。它不会自动观察 ViewModel，也不会自动把数据变化同步到 XML。它主要负责安全、便捷地访问布局中的 View。

## 4. 启用 View Binding

在 Android 模块的 build.gradle.kts 中配置：

\`\`\`kotlin
android {
    buildFeatures {
        viewBinding = true
    }
}
\`\`\`

如果项目使用 Groovy DSL：

\`\`\`groovy
android {
    buildFeatures {
        viewBinding true
    }
}
\`\`\`

同步 Gradle 后，编译器会为布局生成 Binding 类。若没有生成：

1. 检查是否修改了正确的 Android module。
2. 检查 XML 是否存在语法错误。
3. 执行 Gradle Sync。
4. 执行 Build / Rebuild Project。
5. 检查布局文件名和生成类名是否对应。

例如 fragment_product.xml 对应 FragmentProductBinding。生成类名由布局文件名转换而来。

## 5. 准备一个最小布局

文件：res/layout/fragment_product.xml

\`\`\`xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="24dp">

    <TextView
        android:id="@+id/tv_title"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="商品详情"
        android:textSize="22sp" />

    <Button
        android:id="@+id/btn_refresh"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="刷新标题" />

</LinearLayout>
\`\`\`

生成的 Binding 类会提供 tvTitle 和 btnRefresh 两个可访问属性。命名转换规则是把 XML 的 snake_case 转成 Kotlin/Java 常见的 camelCase。

## 6. Fragment 中的标准写法

文件：ProductFragment.kt

\`\`\`kotlin
class ProductFragment : Fragment() {

    // 仅在当前 Fragment View 存活期间持有 Binding。
    private var _binding: FragmentProductBinding? = null

    // 业务代码通过非空属性访问 Binding。
    // 如果在 View 生命周期之外访问，会尽早抛出异常，暴露生命周期错误。
    private val binding: FragmentProductBinding
        get() = checkNotNull(_binding) {
            "Binding 只能在 Fragment View 生命周期内访问"
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentProductBinding.inflate(
            inflater,
            container,
            false
        )
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvTitle.text = "商品详情"

        binding.btnRefresh.setOnClickListener {
            binding.tvTitle.text = "标题已刷新"
        }
    }

    override fun onDestroyView() {
        // 先释放对旧 View 树的引用。
        _binding = null
        super.onDestroyView()
    }
}
\`\`\`

这就是本课需要掌握的标准模板。下面逐段拆开。

## 7. 逐行理解关键代码

### 7.1 为什么 _binding 必须是 nullable？

\`\`\`kotlin
private var _binding: FragmentProductBinding? = null
\`\`\`

因为它的有效期不是整个 Fragment 生命周期：

- Fragment View 尚未创建：_binding == null。
- onCreateView() 创建 Binding 后：_binding != null。
- onDestroyView() 执行释放：_binding == null。

所以 nullable 不是为了写代码方便，而是准确表达对象的生命周期状态。

### 7.2 为什么还需要一个非空的 binding getter？

\`\`\`kotlin
private val binding: FragmentProductBinding
    get() = checkNotNull(_binding)
\`\`\`

_binding 是生命周期管理字段，允许为空；binding 是业务代码访问入口，只允许在有效期间使用。

这种写法把两件事分开：

- _binding：负责创建、持有和释放。
- binding：负责在合法时间内提供非空访问。

如果 View 已经销毁，你仍然访问 binding，checkNotNull 会立即报错。这比静默使用一个已经失效的 View 更容易定位问题。

不要在 onDestroyView() 之后访问 binding，也不要为了绕过异常而把它改成一个长期非空引用。

### 7.3 为什么在 onCreateView() 中 inflate？

\`\`\`kotlin
val fragmentBinding = FragmentProductBinding.inflate(
    inflater,
    container,
    false
)
\`\`\`

三个参数分别是：

- inflater：负责把 XML 布局实例化成 View 对象。
- container：Fragment View 最终要放入的父容器，通常由 FragmentManager 提供。
- false：这里不要立即把根 View 添加到父容器；FragmentManager 会负责添加。

为什么传入 container，却又传 false？

因为 inflater 仍然需要父容器信息来正确生成布局参数（LayoutParams）；但 View 的添加时机由 FragmentManager 管理，不能在这里提前 attach。

### 7.4 为什么返回 fragmentBinding.root？

Binding 代表整套布局，root 就是 XML 布局的根 View。

Fragment 的 onCreateView() 需要返回 View，因此这里返回 fragmentBinding.root。不要返回一个无关的 View，也不要在同一个回调中重复 inflate 同一份布局。

### 7.5 为什么在 onViewCreated() 初始化控件？

此时 onCreateView() 已经返回 View，Fragment 的 View 已经创建完成。

因此适合在这里：

- 设置控件初始值。
- 注册点击监听。
- 配置 RecyclerView。
- 设置 Adapter。
- 观察与当前 View 相关的数据。

不要在 Fragment 的 onCreate() 中访问 Binding，因为那个时间点 View 还没有创建。

### 7.6 为什么在 onDestroyView() 置空？

\`\`\`kotlin
_binding = null
\`\`\`

Binding 内部持有布局中的控件引用。只要 Fragment 字段继续引用 Binding，整套旧 View 树就可能无法被垃圾回收。

置空后，Fragment 不再持有旧 Binding。下一次 onCreateView() 会创建一套新的 View 和新的 Binding。

这也是为什么不能只在 onDestroy() 中清理：View 可能早于 Fragment 实例销毁。

## 8. 与传统 Java 写法对照

| 传统 Java / 手工管理 | Kotlin + View Binding |
|---|---|
| root.findViewById(R.id.tv_title) | binding.tvTitle |
| 手工声明多个 View 字段 | 通过生成的 Binding 统一访问 |
| 自己判断字段何时失效 | _binding 明确表达 View 生命周期 |
| 容易忘记清理旧 View 字段 | 在 onDestroyView() 统一置空 |
| 控件类型可能需要强转 | 编译期生成对应控件类型 |

如果维护的是 Java 项目，也可以使用 View Binding。它并不是 Kotlin 专属技术；本课用 Kotlin 展示，是为了与后续 Jetpack 课程保持一致。

## 9. 进一步理解：View 生命周期与观察者

Fragment 有自己的 lifecycleOwner，它的 View 也有独立的 viewLifecycleOwner。

当观察的数据只用于更新当前 Fragment View 时，应使用 viewLifecycleOwner，不要让观察者的生命周期超过 View：

\`\`\`kotlin
viewModel.product.observe(viewLifecycleOwner) { product ->
    binding.tvTitle.text = product.name
}
\`\`\`

这里的关键不是 LiveData 本身，而是观察者与哪一个生命周期绑定：

- Fragment 自身：生命周期可能长于当前 View。
- viewLifecycleOwner：跟随当前 View 生命周期。

本课先理解这个边界。后续案例 02–04 会逐步学习 ViewModel、StateFlow 和 repeatOnLifecycle 的完整用法。

## 10. 常见错误与排查

### 错误一：在 onCreate() 中访问 Binding

原因：View 还没有创建。

处理：把控件初始化放在 onViewCreated()。

### 错误二：只在 onDestroy() 中清理 Binding

原因：Fragment View 可能先销毁，Fragment 实例仍留在返回栈。

处理：在 onDestroyView() 中置空。

### 错误三：使用 lateinit var binding

例如：

\`\`\`kotlin
private lateinit var binding: FragmentProductBinding
\`\`\`

它无法表达 View 销毁后 Binding 应该失效。若 Fragment 实例继续存在，字段仍可能持有旧 View。lateinit 解决的是延迟初始化问题，不是生命周期管理问题。

### 错误四：把 Binding 或 View 放进 ViewModel

原因：ViewModel 的生命周期可能长于某一套 Fragment View。ViewModel 不应该持有 Activity、Fragment、View 或 Binding。

处理：ViewModel 保存页面所需的数据状态；Fragment 根据状态更新自己的 View。后续课程会详细讲解。

### 错误五：在异步回调中长期持有旧 View

例如请求完成后，回调仍然直接更新一个已经离开页面的 View。

处理原则：

- 让页面相关任务跟随合适的生命周期取消。
- 数据状态交给 ViewModel 管理。
- View 重建后由新 View 重新观察状态。
- 不要把旧 Binding 捕获到长期运行的任务或单例中。

### 错误六：重复 inflate 或重复注册监听

每次 onCreateView() 都会创建新 View。初始化逻辑应与本次 View 创建对应，不要把上一次 View 的控件或监听对象缓存到 Fragment 字段中。

## 11. 实操步骤

请在独立练习工程或现有 Android 项目中完成：

1. 找到一个使用 XML 的 Fragment 页面。
2. 在对应 Android module 开启 View Binding。
3. 创建一个包含 TextView 和 Button 的 XML。
4. 在 Fragment 中声明 nullable _binding 和非空 binding getter。
5. 在 onCreateView() inflate 并返回 root。
6. 在 onViewCreated() 设置标题、注册按钮点击事件。
7. 在 onDestroyView() 置空 _binding。
8. 编译并运行，确认按钮可以更新标题。

### 建议测试场景

| 场景 | 操作 | 观察目标 |
|---|---|---|
| 首次进入 | 打开商品详情 | 标题和按钮正常显示 |
| 页面返回 | 进入下一个页面，再返回 | 页面重新显示，控件可交互 |
| 反复进出 | 多次进入、退出详情页 | 不崩溃，不重复触发旧监听 |
| 配置变化 | 旋转设备（若工程允许） | 新 View 正常创建，Binding 重新初始化 |
| View 销毁 | 在 onDestroyView() 断点观察 | _binding 被置空 |
| View 重建 | 再次进入 onCreateView() | 创建的是新 Binding，不复用旧对象 |

不要只凭“页面能显示”判断生命周期正确。至少检查一次 onDestroyView() 和重新创建的过程。

## 12. 独立练习

### 基础练习

实现一个商品详情 Fragment：

- 页面显示商品名称。
- 点击按钮，把标题改为“已刷新”。
- 返回上一级再进入，页面仍能正常工作。

### 进阶练习

给页面增加三个展示状态：

- Loading：显示加载中。
- Success：显示商品名称。
- Error：显示错误提示和重试按钮。

本课可以先用普通变量模拟状态，重点放在 View 的创建、更新和释放。下一阶段再把状态迁移到 ViewModel。

### 自我检查

- [ ] 我能解释 Fragment 实例和 Fragment View 的区别。
- [ ] 我知道为什么 _binding 必须允许为 null。
- [ ] 我知道 binding getter 为什么只在 View 生命周期内有效。
- [ ] 我能解释 inflate(inflater, container, false) 的三个参数。
- [ ] 我能独立写出 onCreateView()、onViewCreated() 和 onDestroyView()。
- [ ] 我能解释为什么 ViewModel 不应该持有 Binding。
- [ ] 我实际运行并测试了页面返回或 View 重建。

## 13. 本课知识回顾

请记住这四句话：

1. Fragment 生命周期不等于 Fragment View 生命周期。
2. onCreateView() 创建当前这一套 View 和 Binding。
3. onViewCreated() 初始化当前 View 的控件与监听。
4. onDestroyView() 释放 Binding，不能等到 Fragment onDestroy() 才清理。

## 14. 思考题

1. Fragment 已经进入返回栈，为什么它的 View 仍然可以被销毁？
2. _binding 为什么需要 nullable，而 binding getter 为什么可以声明为非空？
3. 如果把 _binding = null 放在 onDestroy()，会留下什么问题？
4. 为什么观察当前页面数据时通常应该使用 viewLifecycleOwner？
5. lateinit 能解决延迟初始化，为什么不能替代生命周期管理？

建议先独立写出代码，再回到本页对照解释。下一课是[案例 02：ViewModel 与 SavedStateHandle](../02-viewmodel-savedstatehandle/README.md)。

---

[返回案例目录](../README.md) · [Android Modern 专题入口](../../README.md)


## 可运行 Sample

本课对应的最小可运行实现位于 [Case 01 源码](https://github.com/hfcypm/Android/tree/main/samples/android-modern/app/src/main/java/com/example/androidmodernlab/case01)。请结合[案例实验室说明](../../sample-lab.md)运行和验收；Sample 是教学实现，不替代本课的独立练习。
