# 存量 Android 项目现代化迁移手册

## 阶段 0：盘点
记录 AGP/Gradle/Kotlin/SDK 版本、Java/Kotlin 比例、Activity/Fragment、View Binding/Data Binding、网络/数据库/异步/DI/导航、测试覆盖、Release/R8、崩溃/ANR/启动性能基线。

## 阶段 1：稳定 View 工程
1. 新 XML 页面用 View Binding。
2. 修复 Fragment binding 生命周期。
3. 把业务逻辑从 Activity/Fragment 移入 ViewModel/Repository。
4. 统一 UiState 和错误模型。
5. 为关键逻辑补单元测试。

## 阶段 2：异步与数据
1. 新 Kotlin 业务优先 Coroutines/Flow。
2. 旧回调/RxJava 按边界包装，不机械全量替换。
3. Repository 隔离 Retrofit/DAO。
4. 离线能力使用 Room；轻量设置使用 DataStore。
5. 定义缓存一致性、重试和冲突策略。

## 阶段 3：架构与模块
先识别 feature/core/data 边界；通过接口隔离实现；按需 Hilt；结合 Gradle 专题治理依赖方向和构建性能。

## 阶段 4：Compose 渐进迁移
从低风险组件开始；统一主题、字体、insets；使用 ComposeView/AndroidView；逐页补 UI 测试；保留旧实现回滚路径。

## 阶段 5：发布质量
Debug/Release 均验证；开启 R8 后回归；归档 Mapping；用 Macrobenchmark/Baseline Profile 测量；验证权限、后台执行、通知、edge-to-edge 和返回手势。

## 回滚
每个迁移点应可独立回滚或通过功能开关关闭。数据库 Migration 必须有明确升级策略，不要假设应用降级一定能回滚数据库。
