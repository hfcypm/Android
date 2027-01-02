# Android 技术能力矩阵

本矩阵用于判断技术定位，不代表每个项目都必须引入全部技术。选择应基于产品需求、团队能力、最低支持版本和维护成本。

| 领域 | 存量项目常见方案 | 现代优先学习 | 采用建议 |
|---|---|---|---|
| View UI | XML、findViewById、ButterKnife | View Binding；新 UI 评估 Compose | 存量逐步改造，不强制重写 |
| 页面状态 | Activity 字段、MVP Presenter | ViewModel、SavedStateHandle、UDF | 页面状态与 View 生命周期分离 |
| 异步 | Handler、Executor、回调、RxJava | Coroutines、Flow、StateFlow | 新 Kotlin 模块优先结构化并发 |
| 网络 | 手写 HTTP、回调 | Retrofit、OkHttp、Repository | 协议 DTO 与业务模型分离 |
| 本地数据 | SQLiteOpenHelper、SharedPreferences | Room、DataStore | 关系型业务数据与偏好设置分开 |
| 导航 | 手动 FragmentTransaction、字符串 route | Navigation 2.8+ 类型安全 route；Navigation 3（Compose-only 选项） | 新增 Compose 导航先采用类型安全 route；多返回栈、深链、恢复先补测试；不因 Nav3 新就迁移稳定项目 |
| 序列化 | Gson、Moshi、手写 JSON | Kotlin Serialization | 新 Kotlin DTO 默认 kotlinx.serialization；存量 Gson/Moshi 保持稳定，不为统一而全量迁移 |
| 图片加载 | Picasso、Glide、自建 ImageView 下载 | Coil 3（Compose 与 View） | 新 Kotlin/Compose 示例默认 Coil；已有 Glide/Coil 体系不混搭，不为单张静态资源引入复杂图片栈 |
| 依赖注入 | 手动 new、Service Locator | 构造器注入、Hilt | 先理解依赖图，再引入容器 |
| 列表 | RecyclerView 手动分页 | Paging 3 | 数据规模和分页需求明确时使用 |
| 后台任务 | 自建 Service/线程、IntentService | WorkManager、按用途声明类型的 FGS、用户发起数据传输 Job | 延迟可靠任务优先 WorkManager；持续且用户可感知才用 FGS；不要用 FGS 绕过后台限制 |
| 通知与闹钟 | 普通 Notification、AlarmManager | POST_NOTIFICATIONS、通知渠道、ProgressStyle/Live Update、精确闹钟权限 | Android 13+ 运行时通知权限；Android 12+ 精确闹钟需评估权限；只有核心精确时刻场景才申请 exact alarm |
| UI | XML/View | Compose、Material 3、Material 3 Adaptive | 新 UI 优先 Compose；大屏使用自适应导航/Pane scaffold；不因组件新就重写存量 View |
| 设计系统 | 页面内散落颜色、字号、间距 | MaterialTheme、语义 token、可复用组件与 slot API | 建立 core:designsystem 统一主题与组件；小项目可先按包组织，不为抽象而抽象 |
| 测试 | 手工回归、只测点击路径 | JUnit、协程测试、Espresso、Compose UI Test、截图测试、语义树断言 | 交互测试验证行为，截图测试验证视觉回归，语义断言/Accessibility Test Framework 验证可访问性；截图基线需审查 |
| 可访问性 | 仅视觉检查 | Compose Semantics、contentDescription、48dp 触控目标、字体缩放、RTL | 自定义控件必须补语义；验收 TalkBack、字号放大和 RTL；不把 contentDescription 当装饰文案 |
| 启动性能 | 自定义 Splash、Application 中同步初始化 | SplashScreen API、App Startup（按需）、Macrobenchmark 启动测量 | 区分冷/温/热启动；Splash 不是性能优化；App Startup 不能消除初始化成本 |
| 发布质量 | 仅 Debug 编译 | R8、Lint、Release、Baseline Profile、Startup Profile | Baseline Profile 优化常用代码路径；Startup Profile 优化 DEX 布局；Release 作为交付门禁 |
| 大屏 | 固定宽度、按设备型号判断 | Window Size Classes、NavigationSuiteScaffold、ListDetailPaneScaffold、SupportingPaneScaffold | 按当前窗口与信息架构选择；小屏/大屏导航形态联动；不把设备型号作为断点 |
| 跨平台 | Android/iOS 分开 | KMP 共享合适的 Kotlin 逻辑 | 架构选项，不是默认前置 |
| 构建与模块化 | 单体 build.gradle、feature 间互相依赖 | feature/core 边界、Version Catalog、Convention Plugins、配置缓存 | Android feature/core/data 业务边界见本专题；插件、版本目录和构建性能见独立 Gradle 专题 |

## 选择原则

1. 先识别问题，再选择库；不要为了追新引入不必要依赖。
2. 评估官方维护状态、兼容要求、迁移成本和团队掌握程度。
3. 优先选择可测试、可观测、可逐步迁移的方案。
4. 新技术必须在真实项目边界条件下验证，不能只凭 Demo 判断适用性。
