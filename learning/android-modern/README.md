# Android 现代化开发专题

从 Java/XML 存量项目维护出发，循序渐进掌握现代 Android 应用架构、Jetpack、Compose、工程质量与平台能力。本专题采用**文档课程 + 独立案例 + 实操验收**的方式学习，不要求一次性重写现有项目。

## 从哪里开始

1. 阅读[技术演进与架构路线图](architecture-roadmap.md)，了解技术出现的背景和采用边界。
2. 阅读[学习手册](study-guide.md)，明确 Java 到 Kotlin 的迁移路径。
3. 从[案例 01：View Binding 与 Fragment 生命周期](cases/01-view-binding-fragment-lifecycle/README.md)开始。
4. 按[24 个课程案例目录](cases/README.md)的编号顺序学习；不要跳过前置知识直接复制高级代码。
5. 每课完成后，按该课的验收清单记录自己的运行结果；文档存在不代表练习已完成。

## 每课应该怎样学习

每个案例围绕同一条学习闭环展开：

1. **问题背景**：旧项目中遇到什么真实问题，为什么需要新方案。
2. **心智模型**：先理解对象、状态、生命周期和数据流，再看 API。
3. **旧方案对照**：结合 Java、XML、Fragment、LiveData、Executor 等已有经验。
4. **分步实现**：从最小可运行边界开始，不把完整架构一次性堆出来。
5. **代码理解**：明确谁创建对象、谁持有对象、在哪个线程运行、何时取消和释放。
6. **错误与排查**：列出高频错误和定位方法。
7. **验证**：优先自动化测试，辅以旋转、进程恢复、断网、Release 等手工场景。
8. **独立练习**：在不照抄主示例的情况下扩展功能。
9. **验收与思考**：能解释原理、独立实现、说明边界，才算掌握。

代码片段是教学示例。若页面标注 Guide，不代表仓库中已有完整 App 实现，也不代表代码已在所有 Android/Gradle 版本上执行验证。实际使用前需核对项目版本与官方 API 文档。

## 专题文档

- [架构路线图](architecture-roadmap.md)
- [学习手册](study-guide.md)
- [架构决策手册](architecture-decisions.md)
- [存量项目迁移手册](migration-playbook.md)
- [案例目录](cases/README.md)
- [综合实战 Lab](lab/README.md)

## 可运行案例与学习验收

- [可运行案例实验室](sample-lab.md)：案例 01–22 的源码入口、运行命令和手工验证矩阵；案例 23–24 为 Guide-only。
- [版本兼容矩阵](compatibility-matrix.md)：记录 Sample Lab 的 JDK/Gradle/AGP/Kotlin/SDK 基线。
- [案例实现路线](implementation-roadmap.md)：05–22 的分批实现边界与交付条件。
- [统一交付与验收标准](case-standard.md)：每个案例必须具备的基础实现、完整实现、错误演示、测试与独立实验要求。
- [24 个课程案例技术深度讲解与代码审查手册](technical-deep-dive.md)：逐案例解释核心机制、源码路径、错误模式、生产边界与练习。
- [24 Case 标准化差距审计](case-standardization-audit.md)：以 main 基线记录每个案例当前测试级别、设备依赖和下一步补齐事项。
- [个人学习进度记录](practice-tracker.md)：只有学习者本人完成并留存证据后才更新。

## 学习阶段

| 阶段 | 案例 | 目标 |
|---|---|---|
| 基础架构 | 01–04 | 生命周期、ViewModel、协程、Flow、UDF 与 UiState |
| 数据工程 | 05–09 | 网络、本地数据库、偏好缓存、导航、依赖注入 |
| UI 与后台 | 10–14 | 分页、可靠后台任务、Compose、状态与渐进互操作 |
| 工程质量 | 15–18 | 测试、R8/Release、性能、自适应布局、离线优先综合项目 |
| 选修与平台进阶 | 19–23 | KMP、Edge-to-edge、Passkeys、Photo Picker、后台/通知政策 |
| Compose 生产实践 | 24 | Compose 稳定性、性能诊断、Material 3 自适应骨架 |

## 学习环境建议

- Android Studio 与 JDK 版本应符合仓库 Gradle Wrapper 和 Android Gradle Plugin 要求。
- 优先使用仓库现有版本目录/依赖约束；不要从不同年份教程复制一组不兼容版本。
- 先完成 JVM 单元测试，再按案例需要配置 Android Emulator、Instrumentation Test 或真实设备。
- Compose、Credential Manager、WindowInsets 等平台 API 变化较快，按当前项目 SDK 与官方文档核对。
- 学习时保留每课的 Git 分支或独立练习提交，避免实验性改动污染主项目。

## 内容成熟度

- **Planned**：仅规划。
- **Guide**：详细讲义和教学代码示例已整理。
- **Implemented**：对应实现代码已存在仓库。
- **Verified**：有明确环境、命令和可复现验证证据。
- **Completed**：学习者独立完成实操并通过验收。

不能仅凭文档 CI 通过或存在代码片段，就把案例标记为 Implemented、Verified 或 Completed。

Gradle 构建原理、插件开发与构建 Lab 独立放在 [Gradle 专题](../gradle/README.md)，本专题不复制 Gradle 课程内容。
