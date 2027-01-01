# Android 现代化开发专题

从 Java/XML 存量项目维护出发，循序渐进掌握现代 Android 应用架构、Jetpack、Compose、工程质量与平台能力。

## 从哪里开始

1. 阅读[技术演进与架构路线图](architecture-roadmap.md)。
2. 阅读[学习手册](study-guide.md)，明确 Java 到 Kotlin 的迁移路径。
3. 从[案例 01：View Binding 与 Fragment 生命周期](cases/01-view-binding-fragment-lifecycle/README.md)开始实操。
4. 使用[22 个独立案例目录](cases/README.md)按顺序学习。

## 专题文档

- [架构路线图](architecture-roadmap.md)
- [学习手册](study-guide.md)
- [架构决策手册](architecture-decisions.md)
- [存量项目迁移手册](migration-playbook.md)
- [案例目录](cases/README.md)
- [综合实战 Lab](lab/README.md)

## 学习阶段

| 阶段 | 案例 | 目标 |
|---|---|---|
| 基础架构 | 01–04 | 生命周期、状态管理、协程与 Flow |
| 数据工程 | 05–09 | 网络、本地数据、导航、依赖注入 |
| UI 与后台 | 10–14 | 分页、后台任务、Compose、渐进迁移 |
| 工程质量 | 15–18 | 测试、Release、性能、自适应与综合项目 |
| 选修进阶 | 19–22 | KMP、系统窗口、凭据安全、媒体访问 |

案例页面默认状态为 **Guide**。只有存在可复现实现和验证证据时才标记 Implemented / Verified；学习者独立完成并通过验收后才标记 Completed。

Gradle 构建原理、插件开发与构建 Lab 独立放在 [Gradle 专题](../gradle/README.md)，本专题不复制 Gradle 课程内容。
