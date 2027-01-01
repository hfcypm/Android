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


---

## 15. 深入理解：一次 Fragment View 创建到底发生了什么

前面的模板可以直接使用，但要真正掌握它，需要把一次 View 创建拆成对象关系和时间顺序。

### 15.1 对象关系

一次页面显示至少涉及以下对象：

```text
FragmentManager
  └── Case01Fragment（Fragment 实例）
        ├── _binding（Fragment 持有的可空引用）
        │     └── FragmentCase01Binding
        │            └── root（根 View）
        │                 └── 子 View（TextView、Button……）
        └── viewLifecycleOwner（当前 View 对应的 LifecycleOwner）
```

这里要注意：Binding 不是 View 本身，它是一个生成的访问包装对象；但 Binding 会持有布局中控件的引用。因此，Fragment 字段只要持有 Binding，就间接持有整棵 View 树。

### 15.2 第一次进入页面

1. FragmentManager 创建或取得 Fragment 实例。
2. Fragment 进入创建阶段。
3. FragmentManager 请求 Fragment 创建 View，调用 onCreateView()。
4. FragmentCase01Binding.inflate() 将 XML 实例化为 View 对象，并建立 Binding 对控件的引用。
5. 将 Binding 赋给 _binding。
6. 返回 binding.root，FragmentManager 将 View 放入容器。
7. onViewCreated() 被调用，此时可以安全地访问当前 Binding。
8. View 生命周期继续进入 STARTED、RESUMED 等状态。

### 15.3 View 被销毁，但 Fragment 还在

当 Fragment 的 View 生命周期结束时，onDestroyView() 被调用。此时需要释放 Fragment 对 Binding 的引用：

```kotlin
override fun onDestroyView() {
    _binding = null
    super.onDestroyView()
}
```

这不会销毁 Fragment 实例，也不代表 Fragment 中所有字段都会自动清空。它只表达：Fragment 不再持有刚才那一套 View。

如果 Fragment 后续重新创建 View，onCreateView() 会再次执行，生成一个新的 Binding。不要把“同一个 Fragment 实例”和“同一套 View 实例”混为一谈。

### 15.4 生命周期与引用的对应关系

| 时机 | _binding | 是否可以访问 binding |
|---|---|---|
| Fragment 刚创建，View 未创建 | null | 不可以 |
| onCreateView() 完成 Binding 创建后 | 非 null | 可以 |
| onViewCreated() 与 View 存活期间 | 非 null | 可以 |
| onDestroyView() 清理之后 | null | 不可以 |
| 同一 Fragment 再次创建 View | 新 Binding，非 null | 可以 |

这个表格是代码审查时最实用的判断依据：任何访问 Binding 的代码，都必须能证明它发生在当前 View 存活期间。

## 16. Java 项目如何安全管理 View Binding

View Binding 同样支持 Java。下面给出一个与 Kotlin 模板等价的 Java 版本，便于你维护旧项目时直接使用。

假设布局文件是 fragment_product.xml，对应生成类 FragmentProductBinding：

```java
public class ProductFragment extends Fragment {

    private FragmentProductBinding binding;

    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentProductBinding.inflate(
                inflater,
                container,
                false
        );
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        binding.tvTitle.setText("商品详情");
        binding.btnRefresh.setOnClickListener(v ->
                binding.tvTitle.setText("标题已刷新")
        );
    }

    @Override
    public void onDestroyView() {
        // 必须在 View 生命周期结束时释放引用。
        binding = null;
        super.onDestroyView();
    }
}
```

Java 版本没有 Kotlin 的 nullable 类型系统，因此需要由开发者遵守访问时机。不要因为 Java 字段可以声明为普通引用，就认为它可以一直保留。

**Java 与 Kotlin 的差别主要是表达方式，不是生命周期规则：**

- Java：普通字段在 onDestroyView() 中赋值为 null。
- Kotlin：nullable 的 _binding 在 onDestroyView() 中赋值为 null，并用非空 getter 限制合法访问。
- 两者都必须遵守 View 创建、使用、销毁的边界。

## 17. View Binding 生成规则与命名细节

View Binding 类由布局文件名推导生成：

| XML 文件 | 生成的 Binding 类 |
|---|---|
| activity_main.xml | ActivityMainBinding |
| fragment_product.xml | FragmentProductBinding |
| item_user.xml | ItemUserBinding |
| dialog_confirm.xml | DialogConfirmBinding |

控件 ID 会转换为属性名：

| XML ID | Binding 属性 |
|---|---|
| @+id/tv_title | tvTitle |
| @+id/btn_refresh | btnRefresh |
| @+id/recycler_view | recyclerView |
| @+id/iv_product_cover | ivProductCover |

注意以下边界：

1. 没有 ID 的 View 不会生成可通过 ID 访问的属性。
2. 同名布局在不同资源限定符目录下需要保持结构兼容；如果某个布局变体缺少控件，生成属性可能变为 nullable。
3. View Binding 不负责网络请求、数据转换、状态管理或业务逻辑。
4. View Binding 不会自动解决 View 生命周期问题；生命周期管理仍然是 Fragment 作者的责任。
5. 不要手动修改生成的 Binding 类，它们属于构建产物。

## 18. 常见真实项目场景：RecyclerView Adapter

Binding 不只用于 Fragment，也常用于 RecyclerView 的 item View。Adapter 创建和绑定的是列表项 View，不能把 Fragment 的 Binding 生命周期模板机械套用到 ViewHolder。

```kotlin
class ProductAdapter(
    private val onClick: (Product) -> Unit
) : ListAdapter<Product, ProductAdapter.ProductViewHolder>(DIFF) {

    class ProductViewHolder(
        private val binding: ItemProductBinding,
        private val onClick: (Product) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Product) {
            binding.nameText.text = item.name
            binding.root.setOnClickListener {
                onClick(item)
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ProductViewHolder {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductViewHolder(binding, onClick)
    }

    override fun onBindViewHolder(
        holder: ProductViewHolder,
        position: Int
    ) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Product>() {
            override fun areItemsTheSame(old: Product, new: Product) =
                old.id == new.id

            override fun areContentsTheSame(old: Product, new: Product) =
                old == new
        }
    }
}
```

为什么 ViewHolder 可以持有 ItemProductBinding？

因为 ViewHolder 本身就是当前 item View 的持有者，RecyclerView 负责复用和管理这些 item View。这里不应该在每次 bind() 时重新 inflate；inflate 应放在 onCreateViewHolder()，bind() 只负责把数据绑定到已有 item View。

这与 Fragment 的差异：

- Fragment：Binding 的有效期跟随 Fragment View，必须在 onDestroyView() 清理。
- ViewHolder：Binding 的有效期跟随 item ViewHolder，ViewHolder 被回收并释放后，引用链自然结束；不要将它保存到静态字段或长期单例中。

## 19. 进阶边界：监听器、协程和异步回调

最容易被忽略的泄漏，不一定来自 _binding 本身，也可能来自一个比 View 活得更久的对象捕获了 Binding。

### 19.1 长期任务捕获 Binding

不推荐：

```kotlin
someSingleton.startLongRunningTask {
    binding.messageText.text = "完成"
}
```

如果任务比当前 View 活得久，回调可能在 View 销毁后继续访问旧 Binding。

本课的处理原则：

- 不要让单例、静态对象或长期任务保存 Fragment Binding。
- 对页面任务使用与页面生命周期匹配的协程作用域。
- 需要跨 View 重建保留的数据放入 ViewModel，而不是旧 View。
- 新 View 创建后重新订阅状态并渲染。

### 19.2 View 相关协程

当协程只服务于当前 View，可以使用 viewLifecycleOwner.lifecycleScope，并根据状态决定是否需要重复收集：

```kotlin
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.uiState.collect { state ->
            binding.messageText.text = state.message
        }
    }
}
```

这里有两个不同职责：

- viewLifecycleOwner.lifecycleScope：当当前 View 生命周期结束时取消外层协程。
- repeatOnLifecycle(STARTED)：页面不可见时停止内部收集，重新进入 STARTED 时重新启动收集。

这段代码涉及 Flow 与生命周期收集，完整内容放在案例 04；在案例 01 只需要理解：**收集当前 View 的 UI 状态，生命周期所有者应当是 viewLifecycleOwner。**

### 19.3 不要把 Binding 放入 ViewModel

ViewModel 可能跨越配置变化而继续存在，而 Fragment View 可能已经销毁并重新创建。若 ViewModel 持有旧 Binding，就会形成错误的生命周期依赖。

正确的方向是：

```text
ViewModel：保存可重建的 UI 数据状态
        ↓
Fragment：观察状态
        ↓
当前 Binding：把状态渲染到当前 View
```

ViewModel 不知道 TextView、Button 或 FragmentBinding 的存在。

## 20. 如何验证没有错误持有旧 View

单纯看到页面正常显示，并不能证明生命周期处理正确。建议按以下步骤验证：

### 20.1 使用断点观察

在以下位置设置断点：

1. onCreateView() 中 Binding inflate 完成之后。
2. onViewCreated() 第一行。
3. onDestroyView() 中 _binding = null 之前和之后。

执行“打开页面 → 离开页面 → 返回页面”，观察：

- 第一次进入时 _binding 从 null 变为非 null。
- 离开页面时 onDestroyView() 被调用。
- 清理后 _binding 为 null。
- 再次创建 View 时会创建新的 Binding 对象。

### 20.2 使用日志观察回调顺序

临时加入日志：

```kotlin
private val tag = "Case01Fragment"

override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
): View {
    Log.d(tag, "onCreateView")
    _binding = FragmentCase01Binding.inflate(inflater, container, false)
    return binding.root
}

override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
    super.onViewCreated(view, savedInstanceState)
    Log.d(tag, "onViewCreated")
}

override fun onDestroyView() {
    Log.d(tag, "onDestroyView: clearing binding")
    _binding = null
    super.onDestroyView()
}
```

请注意：日志只能帮助确认回调执行，不是内存泄漏检测工具。真正排查复杂泄漏时，可以使用 Android Studio Profiler / Heap Dump，或者 LeakCanary（在独立练习工程中引入）。检查是否有已销毁的 Fragment View 仍被长生命周期对象引用。

### 20.3 设备验收矩阵

| 测试动作 | 预期结果 | 证据 |
|---|---|---|
| 首次打开案例 01 | 页面正常显示 | 截图或录屏 |
| 点击 Update view | 文本发生变化 | 点击前后结果 |
| 离开案例页面 | onDestroyView() 执行 | Logcat / 断点 |
| 返回案例页面 | 新 View 正常显示 | 再次点击可用 |
| 连续进出 5 次 | 无崩溃、无旧 View 更新 | 操作记录 |
| 旋转设备（支持时） | 旧 View 清理，新 View 创建 | 回调日志 |
| 使用 Heap Dump 检查 | 不应由长期对象持有已销毁 View | 引用链检查 |

配置变化测试要结合 Activity 的实际配置处理方式判断。如果宿主 Activity 自行处理了某些配置变化，旋转时不一定按常见方式重建 Activity；不要只凭旋转一次没有看到回调，就断定代码错误。

## 21. Sample Lab 对照：仓库中的 Case01Fragment

仓库中的可运行示例位于：

`samples/android-modern/app/src/main/java/com/example/androidmodernlab/case01/Case01Fragment.kt`

重点对照：

| 讲义概念 | Sample 实现 |
|---|---|
| Binding 类型 | FragmentCase01Binding |
| 可空生命周期字段 | _binding |
| 非空访问入口 | binding getter + checkNotNull |
| 创建 Binding | FragmentCase01Binding.inflate(inflater, container, false) |
| 返回根 View | binding.root |
| 初始化控件 | onViewCreated() 中注册 changeButton 点击监听 |
| 释放旧 View | onDestroyView() 中 _binding = null |

布局文件：

`samples/android-modern/app/src/main/res/layout/fragment_case01.xml`

构建开关：

`samples/android-modern/app/build.gradle.kts` 中的 `buildFeatures { viewBinding = true }`。

### 21.1 本地运行

在仓库根目录执行：

```bash
cd samples/android-modern
gradle :app:assembleDebug
```

如果已经连接 Android 设备或启动模拟器，可以安装：

```bash
gradle :app:installDebug
```

项目当前没有提交 Gradle Wrapper，命令使用本机安装的 Gradle 8.13。若本机没有该版本，请先按 Sample Lab 文档配置工具链。

### 21.2 本案例的验收边界

- CI 构建成功：说明 Sample 可以通过自动化构建，不等于设备生命周期场景全部通过。
- 页面点击成功：说明基础 UI 交互可用，不等于已经验证返回栈和 View 重建。
- 手工完成设备矩阵：才可以把本案例的设备验证记录为完成。
- 个人独立实现：需要你在练习分支中不照抄 Sample，自己写出安全模板并解释为什么这样做。

## 22. 本课最终验收任务

请在独立分支中完成一个“订单详情 Fragment”，不要直接复制 Case01Fragment：

1. 创建 order_detail.xml，包含订单编号 TextView、状态 TextView 和刷新 Button。
2. 启用 View Binding，使用生成的 OrderDetailBinding。
3. 声明 nullable 的 _binding 和非空 binding getter。
4. 在 onCreateView() 创建 Binding 并返回 root。
5. 在 onViewCreated() 初始化控件和点击监听。
6. 在 onDestroyView() 释放 _binding。
7. 进入页面、点击按钮、离开页面、再次进入，确认交互正常。
8. 用断点或日志证明旧 Binding 被释放，新 View 创建时生成新 Binding。
9. 写下为什么不能把 Binding 保存到 ViewModel。
10. 用自己的话解释为什么 onDestroyView() 比 onDestroy() 更适合清理 Binding。

### 交付检查清单

- [ ] XML 布局可以成功生成 Binding 类。
- [ ] Kotlin 代码没有使用 lateinit 长期持有 Fragment Binding。
- [ ] inflate() 使用 container 和 attachToRoot=false。
- [ ] 控件初始化放在 onViewCreated()。
- [ ] _binding 在 onDestroyView() 中置空。
- [ ] 没有将 Binding/View 保存到 ViewModel、单例或静态字段。
- [ ] 页面返回后可以重新创建并正常交互。
- [ ] 能说明 Fragment 与 Fragment View 的生命周期差异。
- [ ] 能独立完成 Java 或 Kotlin 版本的安全写法。

完成后再把个人进度表中的 Case 01 从“未开始”升级到与你实际证据相符的状态。仓库示例存在或 CI 通过，不会自动替你勾选个人学习状态。


## 23. Sample Lab：Java Fragment 与 RecyclerView ViewHolder 实战

除 Kotlin 基础实现外，Sample Lab 还提供了可以从主菜单进入的 Java 版本。点击首页的 `01J` 按钮即可运行。

源码位置：
- Java Fragment：`samples/android-modern/app/src/main/java/com/example/androidmodernlab/case01/Case01JavaFragment.java`
- Java Adapter：`samples/android-modern/app/src/main/java/com/example/androidmodernlab/case01/Case01ProductAdapter.java`
- Fragment 布局：`samples/android-modern/app/src/main/res/layout/fragment_case01_java.xml`
- Item 布局：`samples/android-modern/app/src/main/res/layout/item_case01_product.xml`

### 23.1 Java Fragment 的 Binding 生命周期

Java 的 View Binding 类与 Kotlin 一样由 Android Gradle Plugin 生成。布局 `fragment_case01_java.xml` 对应 `FragmentCase01JavaBinding`。Fragment 在 `onCreateView()` 中 inflate，在 `onDestroyView()` 中把字段置为 null。

```java
private FragmentCase01JavaBinding binding;

@Override
public View onCreateView(
        LayoutInflater inflater,
        ViewGroup container,
        Bundle savedInstanceState
) {
    binding = FragmentCase01JavaBinding.inflate(inflater, container, false);
    return binding.getRoot();
}

@Override
public void onDestroyView() {
    binding = null;
    super.onDestroyView();
}
```

Java 没有 Kotlin nullable property 的语法糖，因此要通过代码约定和访问范围保证：Binding 只在 View 生命周期内使用。更复杂的 Java 页面可以增加一个显式的非空 getter，在字段为空时抛出带有生命周期说明的异常。

### 23.2 RecyclerView ViewHolder 为什么持有 Binding

Adapter 在 `onCreateViewHolder()` 中 inflate 一次 `ItemCase01ProductBinding`，并把 `binding.getRoot()` 交给 ViewHolder。后续滚动复用时，`onBindViewHolder()` 只更新已有 View 的数据，不重复 inflate。

```java
ItemCase01ProductBinding itemBinding = ItemCase01ProductBinding.inflate(
        LayoutInflater.from(parent.getContext()),
        parent,
        false
);
return new ProductViewHolder(itemBinding);
```

ViewHolder 持有的是它负责的 item View；其 Binding 生命周期与该 item View 一致。不要把 Binding 放进静态字段、单例或长生命周期缓存。

### 23.3 运行验收

1. 打开 Sample Lab，点击 `01J`。
2. 确认页面显示三个列表项。
3. 滚动列表，确认 ViewHolder 复用正常。
4. 切换到其他案例，再返回 `01J`，确认页面可重新创建。
5. 旋转设备，确认没有旧 Binding 引用导致的崩溃。

这部分是可运行 Java/RecyclerView 示例；设备旋转和内存分析仍需在本地设备/模拟器完成，不将静态代码存在视为已完成设备验收。


## 13. 统一实验交付：基础版、完整实现与 Wrong → Fixed

### 13.1 基础实现（Minimum）

先只实现一个 Fragment 和一份布局：在 `onCreateView()` inflate `FragmentCase01Binding`，在 `onViewCreated()` 设置按钮监听，在 `onDestroyView()` 清空 Binding。对应 Sample：`case01/Case01Fragment.kt`。从 Sample Lab 首页进入 **Case 01**，点击 Update view，文本应更新。

核心代码：

~~~kotlin
private var _binding: FragmentCase01Binding? = null
private val binding get() = checkNotNull(_binding)

override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
): View {
    _binding = FragmentCase01Binding.inflate(inflater, container, false)
    return binding.root
}

override fun onDestroyView() {
    _binding = null
    super.onDestroyView()
}
~~~

### 13.2 完整实现（Complete）

在基础版上补齐：
- 所有 View 访问都发生在 View 已创建之后；View 相关 Flow 订阅绑定到 `viewLifecycleOwner`。
- Fragment View 销毁时释放 Binding；Fragment 重建 View 时重新 inflate，不能复用旧 Binding。
- Java 入口 Case 01J 与 RecyclerView ViewHolder 示例分别验证 Java Binding 和列表项 Binding 生命周期。
- 返回栈/旋转后重新进入页面，按钮仍能更新当前 View。

### 13.3 错误演示：把 Binding 当作 Fragment 全生命周期对象

**触发条件：** Fragment 的 View 被销毁，但 Fragment 实例仍在返回栈中保留。

错误写法：

~~~kotlin
// WRONG：非空字段一直持有旧 View 树
private lateinit var binding: FragmentCase01Binding

override fun onCreateView(
    inflater: LayoutInflater,
    container: ViewGroup?,
    savedInstanceState: Bundle?
): View {
    binding = FragmentCase01Binding.inflate(inflater, container, false)
    return binding.root
}
// 缺少 onDestroyView() 清理
~~~

**表现与根因：** Fragment 可能继续引用已销毁的 View 树；再次创建 View 时旧引用可能被误用，且旧 View 无法及时释放。

**修复：** 使用 nullable backing property，在 `onDestroyView()` 中置空；只在 View 生命周期内访问非空 getter。修复代码见 `Case01Fragment.kt`。

**防回归验证：** 当前 Sample Lab 的 Case 01 旋转/切换手工矩阵可观察 View 重建；本案例目前没有专属自动化生命周期测试，不能将手工验收写成自动化测试。Batch C 将补自动化验证。

### 13.4 测试与实验入口

- 自动化：当前没有专属 Case 01 生命周期自动化测试。
- 手工：进入 Case 01，点击按钮；旋转设备；切换到其他案例再返回；确认新 View 正常更新且无崩溃。
- Java 对照：从首页进入 Case 01J，滚动列表，观察 ViewHolder 复用。
- 重置：退出案例并重新进入即可重建页面；不需要先运行其他案例。
- 代码路径：`samples/android-modern/app/src/main/java/com/example/androidmodernlab/case01/Case01Fragment.kt`。

