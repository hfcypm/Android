# Gradle 编号案例

案例是课程的动手部分，统一使用一个持续演进的工程。必须按编号顺序完成，避免只复制代码却不理解构建模型。

| 编号 | 案例 | 前置案例 | 主要结果 |
|---|---|---|---|
| [01](01-gradle-core/README.md) | Gradle 核心机制 | 无 | JVM 多模块、任务图、自定义 Task |
| [02](02-android-multimodule/README.md) | Android 多模块工程 | 01 | Android App 依赖 Android Library |
| [03](03-variants-artifacts/README.md) | Build Variants 与 Variant API | 02 | Free/Pro × Debug/Release 变体 |
| [04](04-quality-r8-release/README.md) | 测试、Lint、R8 与 Release | 03 | 质量门禁和 Release APK |
| [05](05-plugin-testkit/README.md) | 自定义插件与 TestKit | 01–04 | 可测试的 Gradle 插件 |
| [06](06-dependency-governance/README.md) | 依赖治理与构建供应链 | 01–05 | 依赖锁定和校验流程 |

## 学习规则

1. 先阅读同编号案例，再打开对应代码。
2. 先运行基线命令，记录输出和产物。
3. 按步骤修改代码，不要一次跳到最终结果。
4. 每个案例完成验收题后，再进入下一编号。
5. 修改依赖或构建工具版本时，先查官方兼容矩阵，并在 CI 中验证。

代码统一位于 [lab 工程](../lab/README.md)。案例文档说明该改哪个文件、为什么改以及如何判断成功。
