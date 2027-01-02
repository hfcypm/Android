# Android 现代化技术演进与实战架构路线图

> 范围：以 Android View Binding 在 Android Studio / Android Gradle Plugin 生态中普及的 2019–2020 年前后为起点，覆盖到 2027 年初的 Android 开发实践。本文是学习路线与架构决策文档，不代表所有技术都在同一年发布，也不意味着旧技术立即失效。

## 1. 为什么从 View Binding 开始

View Binding 不是 Android 架构的分水岭本身，而是一个很适合回顾 Android 工程演进的起点：

- 早期 XML 页面常用 `findViewById`，存在重复查找、类型转换和视图 ID 错误等问题。
- ButterKnife 等注解方案曾改善体验，但依赖代码生成/注解处理。
- View Binding 由 Android Gradle Plugin 根据 XML 自动生成绑定类，提供编译期类型检查，减少样板代码。
- Data Binding 更进一步，支持 XML 表达式与数据绑定，但复杂表达式容易让 UI 逻辑分散；两者不是同一概念。
- View Binding 解决的是“如何安全访问 View”，并没有解决页面状态、生命周期、异步任务、数据层和模块边界。

因此，学习路线从 View Binding 逐渐走向 Lifecycle、ViewModel、Flow、Repository、单向数据流和 Compose，而不是从一个控件库直接跳到 Compose。

## 2. 技术演进时间轴（按生态阶段梳理）

| 阶段 | 代表技术/方向 | 主要解决的问题 | 学习定位 |
|---|---|---|---|
| 2019–2020 | View Binding、Lifecycle、ViewModel、LiveData、Navigation、Room、WorkManager | 安全访问 View、配置变更、生命周期感知、导航、持久化与后台任务 | 必须理解，适合从现有 Java/XML 项目切入 |
| 2020–2021 | Kotlin Coroutines、Flow、Hilt、Paging 3、单 Activity 趋势、Repository | 异步代码结构化、数据流、依赖注入、分页与职责分层 | 现代业务开发核心 |
| 2021–2022 | Jetpack Compose 1.0、Material 3、Compose Navigation、协程与 Flow 深度整合 | 声明式 UI、状态驱动渲染、减少 XML/View 样板 | 新 UI 的核心方向 |
| 2022–2023 | Compose 稳定化、Baseline Profiles、Macrobenchmark、模块化与构建性能实践 | UI 性能、启动性能、可维护性、可测量优化 | 生产质量能力 |
| 2023–2024 | Edge-to-edge、Predictive Back、Window Size Classes/自适应布局、Credential Manager 等 | 新系统行为、全面屏、多设备形态、现代身份凭据体验 | 平台适配与产品体验 |
| 2024–2025 | Kotlin Multiplatform 扩展、Room/DataStore 等 Jetpack 库跨平台支持、Compose Multiplatform 生态发展 | 共享业务逻辑、跨平台数据层和 UI 方案 | 进阶选修，先掌握 Android 原生架构 |
| 2025–2027 | Compose-first 指引、Navigation 3、更多自适应 UI、现代 Android 平台安全/后台限制持续演进 | 新 UI 开发主线、复杂导航、多窗口/折叠屏与平台适配 | 当前方向；旧 View 工程仍需维护能力 |

**重要判断：** 到 2026 年，Android 官方已明确提出 Compose-first：新 UI 功能优先采用 Compose，传统 View 体系（包括常见 View 组件和部分 View 版 Jetpack 库）进入维护模式，而不是被立即删除。对存量项目，合理策略是按功能迭代渐进迁移；不应为了追新一次性重写所有 XML 页面。

## 3. 技术全景：从 UI 到工程质量

### 3.1 UI 与页面构建

- View Binding：XML View 的类型安全访问；存量 View 项目基础。
- Data Binding：XML 与数据源绑定；理解其能力与复杂度，不要求新项目默认采用。
- Fragment / Activity 生命周期：理解页面创建、销毁、重建与状态恢复。
- Jetpack Compose：声明式 UI、Composable、Modifier、Composition、Recomposition、Preview。
- Material 3：主题、颜色、排版、组件与动态颜色。
- Compose 与 View 互操作：ComposeView、AndroidView、ViewCompositionStrategy，支持渐进迁移。

### 3.2 状态管理与应用架构

- ViewModel、SavedStateHandle：页面状态持有、配置变更与进程重建边界。
- LiveData：理解老项目常见实现；新 Kotlin 业务优先掌握 StateFlow/Flow。
- 单向数据流（UDF）：UI State 向下、用户 Action 向上。
- Repository、Data Source：隔离网络、数据库、缓存和业务数据来源。
- 分层架构：UI / Data，复杂业务按需增加 Domain / UseCase。
- 依赖规则：UI 不直接操作 Retrofit、DAO 或 SharedPreferences；通过 ViewModel 与 Repository 协作。
- 单 Activity 与 Navigation：以导航目的地组织页面；理解多返回栈、深链与状态恢复。

### 3.3 Kotlin 与异步编程

- Java → Kotlin 语言桥（Case 03 前置）：先学 data class/不可变属性、空安全、sealed class/interface、扩展函数、集合操作和 delegation；再进入 suspend/CoroutineScope。对应[学习手册](study-guide.md)。
- Kotlin 语言进阶：扩展函数、密封类、数据类、泛型、委托、作用域函数。
- Coroutines：suspend、CoroutineScope、Job、Dispatcher、结构化并发、取消与异常传播。
- Flow：冷流、热流、StateFlow、SharedFlow、操作符、背压与生命周期收集。
- Lifecycle-aware collection：在 View 页面使用 repeatOnLifecycle，在 Compose 页面使用 collectAsStateWithLifecycle。
- Java 互操作：从回调/Executor/RxJava 思维过渡到 suspend/Flow；维护旧代码时理解 RxJava，不把它作为新项目默认起点。

### 3.4 数据与网络

- Retrofit / OkHttp：HTTP 请求、拦截器、超时、错误映射、鉴权与日志脱敏。
- 序列化默认：新 Kotlin DTO 优先 Kotlinx Serialization；Gson/Moshi 用于维护存量项目或团队既有技术栈，不为统一而强制迁移。DTO 与 Domain/Entity 分离，明确未知字段、默认值、日期和多态策略。
- Room：SQLite 抽象、Entity、DAO、Migration、事务、Flow 查询。
- DataStore：替代简单偏好设置场景中的 SharedPreferences；区分 Preferences 与 Proto。
- Paging 3：网络/数据库分页、RemoteMediator、加载状态和重试。
- 缓存策略：内存缓存、磁盘缓存、数据库作为单一数据源（按业务选择）。
- 图片加载默认：新 Kotlin/Compose 页面优先 Coil 3；理解 ImageLoader、请求取消、内存/磁盘缓存、尺寸解码、占位/失败态与 contentDescription。存量 Glide 项目可继续使用，不要同一 feature 无理由混用。

### 3.5 依赖注入与模块化

- 手动依赖注入：先理解对象创建、依赖传递和生命周期。
- Hilt / Dagger：组件、Scope、Module、绑定、测试替换。
- Android 模块边界：feature/core/data 与可选 domain 的业务依赖规则在本专题定义；Gradle 专题负责 Version Catalog、Convention Plugin、插件测试、配置缓存和构建性能，不重复维护另一套业务架构图。
- API 边界：implementation / api、内部实现隐藏、依赖方向与循环依赖治理。
- 何时不拆模块：模块化应服务构建速度、团队边界和复用，不为追求模块数量而拆分。

### 3.6 后台任务与系统能力

- WorkManager：可延迟、可约束、需要可靠执行的持久后台工作。
- Foreground Service：只用于用户可感知的持续工作；按 Android 版本声明 FGS type 与对应权限，核对启动时机、超时和后台启动限制。Android 14+ 类型约束、Android 15 dataSync/mediaProcessing 时限和 BOOT_COMPLETED 限制、Android 16 job quota 都必须按 targetSdk/设备版本核查。
- AlarmManager：精确时间调度的适用边界。
- Runtime Permissions / Photo Picker：权限最小化与系统选择器。
- Credential Manager：现代登录凭据与 passkey 接入方向。
- 通知、深链、App Links、分享与文件访问：Android 13+ POST_NOTIFICATIONS 运行时权限、通知渠道、进度通知与 Live Updates 均需产品级设计；通知被拒绝时仍要有应用内状态反馈。精确闹钟只用于核心精确时间功能，不作为普通周期任务调度器。

### 3.7 测试、质量与性能

- 单元测试：JUnit、MockK/Mockito、协程测试、Flow 测试。
- UI 测试：Espresso（View）、Compose UI Test（Compose）；增加 Semantics 树断言、Compose Preview Screenshot Testing 或 Roborazzi 等截图回归工具。截图测试检查视觉差异，不替代交互测试或真实设备可访问性检查。
- Hilt 测试替换、Repository Fake、测试数据构造。
- Static Analysis：Android Lint、Detekt、ktlint（按团队选择）。
- R8：代码压缩、优化、混淆、Keep 规则与 Mapping 文件；必须验证 Release，而不只验证 Debug。
- Baseline Profiles：将关键启动/交互路径编译优化信息交付给 ART。
- Macrobenchmark / Microbenchmark：用可重复数据测量启动、滚动和关键操作。
- 启动路径必须拆开理解：Android 12+ SplashScreen API 是系统启动 UI；App Startup 管理 initializer 顺序，不会自动减少初始化工作；Macrobenchmark 测量 cold/warm/hot startup。Baseline Profile 面向常用运行路径的 ART 编译优化，Startup Profile 面向 DEX 布局，二者不是同一文件或同一优化阶段。

### 3.8 自适应与跨平台

- Window Size Classes / WindowManager：按当前窗口而非设备型号决策；Material 3 Adaptive 提供 NavigationSuiteScaffold（导航栏/rail 形态）、ListDetailPaneScaffold、SupportingPaneScaffold，需把 pane 导航状态与 Case 08 的 route/back stack 规则对齐。
- Kotlin Multiplatform（KMP）：共享纯 Kotlin 业务逻辑、网络/数据层；平台 UI 可以保持原生。
- Compose Multiplatform：跨平台 UI 的可选进阶方向，不作为 Android 基础课程前置条件。
- Wear OS / TV / Automotive / XR：了解形态差异，按业务需求选学。

### 3.9 可访问性与设计系统

- Compose Semantics 是 TalkBack、自动化测试和辅助技术理解 UI 的语义树；优先使用 Material/Foundation 组件默认语义，自定义组件再补 role、stateDescription、contentDescription 和 traversal order。
- 可访问性验收不止检查图标描述：验证至少 48dp 触控目标、字号放大/Display size、长文本、对比度、键盘焦点和 RTL 镜像布局。
- 截图测试发现布局/颜色/字体回归；语义树断言验证可访问名称、角色和状态；TalkBack/Switch Access 手工检查仍不可省略。
- core:designsystem 负责颜色/动态颜色、Typography、Shapes、spacing tokens、主题入口和共享组件 slot API。Feature 不应复制主题常量，也不应把业务专属复杂组件全部塞进 DesignSystem。

### 3.10 离线同步边界

- Room 是上层读取数据的 single source of truth；网络响应先写本地，再由 Room Flow/PagingSource 更新 UI。
- Paging + Room 时，UI 观察 Room PagingSource，RemoteMediator 负责请求远端并把实体与 remote keys 在同一事务写入 Room；RemoteMediator 不是 UI 直接消费的第二数据源。
- 离线写操作使用 outbox/pending operations、稳定 operationId、重试退避、账号隔离和服务端幂等。
- 冲突策略必须由产品/服务端契约定义：last-write-wins 需要可靠版本/时间依据；优先使用 server version/ETag/乐观并发控制来检测冲突，必要时重新拉取、合并或提示用户。客户端时钟不能天然作为全局真相。

## 4. 推荐学习顺序与编号案例

案例编号全专题连续递增。每个案例都需要包含：目标、旧方案对比、关键概念、代码实现、运行步骤、自动化测试、常见错误和验收清单。

| 案例 | 阶段 | 实战主题 | 核心技术 |
|---|---|---|---|
| 01 | View 基础现代化 | 把 findViewById 页面改为 View Binding，并处理 Fragment View 生命周期 | View Binding、Activity/Fragment 生命周期 |
| 02 | 页面状态 | 登录/资料页旋转屏幕后状态不丢失 | ViewModel、SavedStateHandle、LiveData（对照） |
| 03 | Kotlin 异步 | 将回调式请求改为可取消的结构化并发 | suspend、CoroutineScope、Dispatcher |
| 04 | 响应式状态 | 搜索框输入驱动列表、加载、空态和错误态 | Flow、StateFlow、UDF |
| 05 | 网络与数据层 | 新闻/商品列表的网络请求与 Repository | Retrofit、OkHttp、Repository、Result |
| 06 | 本地持久化 | 收藏功能离线可用并支持数据库迁移 | Room、DAO、Migration、Flow |
| 07 | 设置与缓存 | 用户设置、主题偏好与轻量本地配置 | DataStore、缓存策略 |
| 08 | 页面导航 | 多页面流程、深链、返回栈和状态恢复 | Navigation、单 Activity 思路 |
| 09 | 依赖注入 | 将网络、数据库和 Repository 从手动创建迁移到容器管理 | Hilt、Scope、Module |
| 10 | 分页加载 | 大列表下拉刷新、加载更多、失败重试 | Paging 3、RemoteMediator |
| 11 | 后台任务 | 离线同步、约束条件、重试和任务唯一性 | WorkManager |
| 12 | Compose 入门 | 用 Compose 重建一个列表与详情 UI | Composable、State、Modifier、Preview |
| 13 | Compose 状态与导航 | Compose 页面状态、表单、导航和 ViewModel 协作 | State hoisting、Navigation、Lifecycle |
| 14 | 混合迁移 | 同一应用中 XML/View 与 Compose 共存并逐页迁移 | ComposeView、AndroidView、互操作 |
| 15 | 自动化测试 | 为 ViewModel、Repository、Flow 和 UI 建立测试 | JUnit、协程测试、Espresso/Compose Test |
| 16 | Release 质量 | 真实 Release 构建、R8 规则与启动性能测量 | R8、Baseline Profiles、Macrobenchmark |
| 17 | 平台适配 | 手机、平板、折叠屏下的列表-详情自适应 | Window Size Classes、Adaptive UI |
| 18 | 综合项目 | 多模块业务 App：登录、列表、详情、收藏、离线、设置与测试 | 前述技术集成 |
| 19 | 跨平台进阶（选修） | 抽取共享网络/数据逻辑，Android 与 iOS 共用 | Kotlin Multiplatform、平台边界 |
| 20 | 平台 UI 与系统行为 | Edge-to-edge、Insets 与返回手势 | WindowInsets、Predictive Back |
| 21 | 身份凭据 | Passkey 登录请求与安全边界 | Credential Manager、WebAuthn |
| 22 | 媒体访问 | 使用系统 Photo Picker 并处理 Content URI | Photo Picker、ContentResolver |
| 23 | 后台平台政策 | 通知权限、FGS 类型/时限、AlarmManager 精确闹钟 | Android 12–16 行为与 targetSdk 限制 |
| 24 | Compose 生产 UI | 性能/稳定性诊断与 Material 3 自适应骨架 | Strong skipping、Lazy key/contentType、Adaptive scaffolds、Semantics |

**执行顺序说明：** 01–02 建立 View 生命周期和状态基础；在 Case 03 前完成 Java→Kotlin 语言桥，再学协程/Flow；05–11 建立数据、导航和后台能力；12–14 学 Compose 与渐进迁移；15–18 补测试、Release、自适应与离线项目；19 为 KMP 选修；20–24 深化平台与生产 UI。23、24 是 Guide 课程，不表示已有 Sample 实现。

## 5. 最终综合项目建议

建议以“内容/商品目录 App”作为贯穿项目，而不是每个案例都创建一个互不相关的 Demo。

核心功能：
1. 首页列表：网络数据、分页、加载/错误/空态。
2. 详情页：导航参数、状态恢复。
3. 收藏：Room 持久化、离线读取。
4. 设置：DataStore、主题切换。
5. 同步：WorkManager。
6. 登录：Credential Manager 概念与安全边界（不在初期接入真实生产凭据）。
7. UI：先用 View Binding 完成基础版本，再逐步用 Compose 实现新页面。
8. 架构：ViewModel + StateFlow + Repository + Data Source，复杂业务按需增加 UseCase。
9. 工程：多模块、单元测试、UI 测试、Lint、R8 Release、性能基准。

建议模块边界（随案例演进，不要求第一天全部建立）：

```text
app
core/
  common/
  model/
  network/
  database/
  datastore/
  designsystem/
  testing/
feature/
  home/
  detail/
  favorites/
  settings/
  login/
data/
  repository/
domain/       # 业务复杂或跨 Feature 复用时再引入
```

依赖方向原则：
- Feature/UI 依赖公开的业务接口和模型，不直接依赖具体网络客户端。
- Repository 实现负责协调远程与本地数据源。
- Core 模块不反向依赖 Feature。
- Domain 是可选层，不为了“标准架构图”而强行增加。
- 模块拆分由真实边界和构建/协作收益驱动。

## 6. 针对存量 Java/XML 项目的迁移策略

不要把“现代化”理解为必须重写。

1. 继续维护已有 Java 页面，先保证生命周期、线程和内存使用正确。
2. 新增 XML 页面优先 View Binding；逐步消除不安全的 View 查找。
3. 把业务逻辑从 Activity/Fragment 迁到 ViewModel / Repository。
4. 新 Kotlin 业务优先使用 Coroutines/Flow；旧 RxJava/回调代码按模块逐步迁移。
5. 以功能为单位引入 Compose，可先在单个页面或组件中与 View 互操作。
6. 每次迁移都补测试、比较行为、验证 Release；不以“Debug 能运行”作为完成标准。

## 7. 每课交付标准

每个课程/案例至少交付：
- 一份讲解文档：解决什么问题、原理、与旧技术的区别、适用边界。
- 一个最小可运行示例：避免只贴伪代码。
- 一个真实业务场景：说明技术如何协作。
- 一个练习任务：由用户完成关键部分。
- 一组验收步骤：运行、测试、日志/界面结果。
- 常见坑与排查方法。
- 必要的 CI 检查；涉及 Release、R8 或性能时提供对应验证。

学习节奏采用“讲解 → 小例子 → 用户实操 → 检查结果 → 小测验 → 下一课”。每批案例完成后整体提交一个 PR，不逐个小案例创建 PR。

## 8. 明确不作为主线的技术

- Navigation 3：它是面向 Compose 的新导航架构，提供可控 back stack、entry state 与 scene/adaptive 呈现；先在 Navigation 2 中完成类型安全 route（Navigation 2.8+）、多返回栈、深链、进程恢复和测试。只有 Compose-only 新项目且确有自定义 back stack/多场景自适应需求时评估 Nav3；不要把 Case 08 全篇改写成 Nav3，也不要将 View/Fragment 项目迁移到 Compose-only 导航。
- 端侧生成式 AI：Gemini Nano / ML Kit GenAI 是设备能力/API 接入，不是新的 UI 架构；按设备支持、模型可用性、隐私、下载体积和降级方案选修。
- Wear OS / TV / Automotive / XR：按产品形态和用户需求独立学习，不作为手机 App 主线前置。
- Compose Multiplatform：跨平台 UI 的可选方案，不替代 Android Activity/Process 生命周期、Android Navigation 选择和后台执行政策。

- ButterKnife：作为历史方案了解，不作为新案例主实现。
- Data Binding：掌握已有项目维护能力即可；新 UI 优先评估 View Binding 或 Compose。
- LiveData：理解存量代码；Kotlin 新模块优先 Flow/StateFlow。
- RxJava：理解和维护既有项目；新模块优先 Coroutines/Flow，除非项目生态有明确理由。
- MVP/MVC：作为架构演进背景学习，不作为本路线的最终目标。
- KMP / Compose Multiplatform：进阶选修，不能替代 Android 基础架构学习。
- 所有 Jetpack 库：按问题选择，不追求全部引入。

## 9. 官方资料入口

- [Android app architecture](https://developer.android.com/topic/architecture)
- [Android architecture recommendations](https://developer.android.com/topic/architecture/recommendations)
- [UI layer](https://developer.android.com/topic/architecture/ui-layer)
- [Jetpack Compose](https://developer.android.com/develop/ui/compose)
- [Android Jetpack libraries](https://developer.android.com/jetpack)
- [Paging 3](https://developer.android.com/topic/libraries/architecture/paging/v3-overview)
- [Type-safe Navigation routes](https://developer.android.com/guide/navigation/design/type-safety)
- [Navigation 3](https://developer.android.com/guide/navigation/navigation-3)
- [Adaptive navigation and NavigationSuiteScaffold](https://developer.android.com/develop/adaptive-apps/guides/build-adaptive-navigation)
- [Compose performance best practices](https://developer.android.com/develop/ui/compose/performance)
- [Material 3 adaptive apps](https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps)
- [Foreground service types and changes](https://developer.android.com/develop/background-work/services/fgs/service-types)
- [Notification runtime permission](https://developer.android.com/develop/ui/compose/notifications/notification-permission)
- [Exact alarms](https://developer.android.com/develop/background-work/services/alarms)
- [Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/overview)
- [Startup Profiles overview](https://developer.android.com/topic/performance/startupprofiles/overview)
- [Baseline vs Startup Profiles](https://developer.android.com/topic/performance/baselineprofiles/difference-baseline-startup)
- [SplashScreen API](https://developer.android.com/develop/ui/views/launch/splash-screen)
- [App Startup](https://developer.android.com/topic/libraries/app-startup)
- [Compose accessibility](https://developer.android.com/develop/ui/compose/accessibility)
- [Screenshot testing](https://developer.android.com/training/testing/ui-tests/screenshot)
- [Offline-first architecture](https://developer.android.com/topic/architecture/data-layer/offline-first)
- [Kotlin Multiplatform on Android](https://developer.android.com/kotlin/multiplatform)

> 本文记录的是学习路线和架构原则。具体依赖版本、API 稳定性、Android 系统行为和官方推荐会持续变化；开始每个案例前应再核对对应官方文档。
