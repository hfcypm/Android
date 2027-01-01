# Android 技术学习仓库

这里按技术专题组织 Android 学习内容。每个专题独立维护课程文档、编号案例、可运行代码和自动化验证，避免不同技术点混在同一个目录。

## 当前专题

<details>
<summary><strong>Gradle：从入门到构建架构</strong></summary>

- [Gradle 专题学习包](learning/gradle/README.md)
- [课程文档目录](learning/gradle/lessons/README.md)
- [编号案例 01–06](learning/gradle/cases/README.md)
- [可运行实验工程](learning/gradle/lab/README.md)

案例按顺序完成：Gradle 核心机制 → Android 多模块 → Build Variants → 测试与 Release → 插件与 TestKit → 依赖治理。

</details>

<details>
<summary><strong>Android 现代化开发：View Binding 到 Compose-first</strong></summary>

- [现代化开发专题入口](learning/android-modern/README.md)
- [技术演进与实战架构路线图](learning/android-modern/architecture-roadmap.md)

覆盖 View Binding、Lifecycle/ViewModel、Coroutines/Flow、Repository、Room/DataStore、Navigation、Hilt、Paging、Compose、测试、R8/性能、自适应 UI 与 KMP。案例按 01 起连续编号。

</details>

## 统一编排规则

1. 每个技术专题独立成包，拥有自己的 README。
2. 每个专题内的案例使用连续编号：01、02、03……。
3. 案例按前置知识递进，说明目标、代码位置、步骤、命令和验收标准。
4. 一批案例完成后再整体提交 PR；避免每完成一个小案例就拆成一个 PR。
5. 代码、文档和 CI 一起交付，不把“计划完成”当作“实际验证通过”。
