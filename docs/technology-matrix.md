# Android 技术能力矩阵

本矩阵用于判断技术定位，不代表每个项目都必须引入全部技术。选择应基于产品需求、团队能力、最低支持版本和维护成本。

| 领域 | 存量项目常见方案 | 现代优先学习 | 采用建议 |
|---|---|---|---|
| View UI | XML、findViewById、ButterKnife | View Binding；新 UI 评估 Compose | 存量逐步改造，不强制重写 |
| 页面状态 | Activity 字段、MVP Presenter | ViewModel、SavedStateHandle、UDF | 页面状态与 View 生命周期分离 |
| 异步 | Handler、Executor、回调、RxJava | Coroutines、Flow、StateFlow | 新 Kotlin 模块优先结构化并发 |
| 网络 | 手写 HTTP、回调 | Retrofit、OkHttp、Repository | 协议 DTO 与业务模型分离 |
| 本地数据 | SQLiteOpenHelper、SharedPreferences | Room、DataStore | 关系型业务数据与偏好设置分开 |
| 导航 | 手动 FragmentTransaction | Navigation / Compose Navigation | 根据返回栈、深链和团队经验选择 |
| 依赖注入 | 手动 new、Service Locator | 构造器注入、Hilt | 先理解依赖图，再引入容器 |
| 列表 | RecyclerView 手动分页 | Paging 3 | 数据规模和分页需求明确时使用 |
| 后台任务 | 自建 Service/线程 | WorkManager、符合政策的 FGS | 根据可靠性和用户可感知性选择 |
| UI | XML/View | Compose、Material 3 | 新功能优先评估 Compose，支持互操作 |
| 测试 | 手工回归 | JUnit、协程测试、Espresso、Compose UI Test | 按业务风险分层测试 |
| 发布质量 | 仅 Debug 编译 | R8、Lint、Release、Baseline Profiles | Release 作为交付门禁 |
| 大屏 | 固定宽度布局 | Window Size Classes、自适应布局 | 按窗口尺寸响应 |
| 跨平台 | Android/iOS 分开 | KMP 共享合适的 Kotlin 逻辑 | 架构选项，不是默认前置 |
| 构建 | 单体 build.gradle、手工依赖 | Version Catalog、Convention Plugins、缓存 | 见独立 Gradle 专题 |

## 选择原则

1. 先识别问题，再选择库；不要为了追新引入不必要依赖。
2. 评估官方维护状态、兼容要求、迁移成本和团队掌握程度。
3. 优先选择可测试、可观测、可逐步迁移的方案。
4. 新技术必须在真实项目边界条件下验证，不能只凭 Demo 判断适用性。
