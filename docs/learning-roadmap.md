# Android 学习路线图

## 学习目标

建立从 Android 应用开发基础到现代架构、构建工程化、质量保障和平台适配的完整能力。既能维护已有 Java/XML 项目，也能为新功能选择现代 Android 技术。

## 推荐路线

| 顺序 | 学习主题 | 仓库内容 | 达成标准 |
|---|---|---|---|
| 1 | Gradle 基础与构建模型 | [Gradle 课程](../learning/gradle/lessons/README.md) | 能解释生命周期、依赖解析、任务图与构建变体 |
| 2 | Gradle 工程实践 | [Gradle 案例](../learning/gradle/cases/README.md) | 能维护多模块、Convention Plugin、质量门禁与插件测试 |
| 3 | View Binding 与生命周期 | [案例 01](../learning/android-modern/cases/01-view-binding-fragment-lifecycle/README.md) | 能安全管理 Fragment View 引用 |
| 4 | ViewModel、协程与 Flow | [案例 02–04](../learning/android-modern/cases/README.md) | 能构建生命周期感知的单向状态流 |
| 5 | 网络、数据、导航和 DI | [案例 05–09](../learning/android-modern/cases/README.md) | 能建立可测试的数据层和依赖边界 |
| 6 | Paging、后台任务与 Compose | [案例 10–14](../learning/android-modern/cases/README.md) | 能开发现代 UI 并渐进迁移存量页面 |
| 7 | 测试、Release 与性能 | [案例 15–16](../learning/android-modern/cases/README.md) | 能验证关键行为、R8 和性能基线 |
| 8 | 自适应与综合项目 | [案例 17–18](../learning/android-modern/cases/README.md) | 能组合技术完成离线优先应用 |
| 9 | 平台与跨平台选修 | [案例 19–24](../learning/android-modern/cases/README.md) | 理解 KMP、系统窗口、身份凭据、媒体权限、后台政策与 Compose 生产 UI 边界 |

## 学习节奏

概念讲解 → 旧方案对比 → 最小实现 → 真实场景 → 用户实操 → 测试/运行验收 → 复盘小测验。通过后再进入下一课。

技术内容成熟度与学习者个人进度是两个不同维度；不能用文档标签代替个人学习记录。
