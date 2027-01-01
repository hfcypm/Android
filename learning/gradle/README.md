# Gradle 专题学习包

Gradle 的课程、案例工程、构建脚本和 CI 集中在本目录。它是 Android 技术学习仓库中的独立专题；Kotlin、Jetpack Compose、架构组件、性能优化等内容使用各自专题目录。

## 学习路线

- [课程目录](lessons/README.md)：21 章，从基础构建到插件开发、性能和供应链治理。
- [编号案例](cases/README.md)：06 个循序渐进案例。
- [可运行实验工程](lab/README.md)：贯穿式多模块 Gradle Lab。
- [全局文档标准](../../docs/documentation-standard.md)：案例结构、状态标签与 Markdown 规范。

## 推荐顺序

1. 课程 01–03：基础认知、依赖管理、构建变体。
2. 课程 04–08：多模块、插件、构建性能、CI 和质量门禁。
3. 课程 09–17：Gradle 模型、Task API、缓存、隔离和插件测试。
4. 课程 18–21：版本治理、诊断、安全与综合 Lab。
5. 案例 01–06：在统一工程中完成实践和验收。

## 快速开始

环境版本以 Lab 配置和 CI 为准；升级前核对 Gradle、AGP、JDK 和 Kotlin 插件官方兼容矩阵。

```bash
cd learning/gradle/lab
gradle --version
gradle projects
gradle :app:run
gradle :android-app:assembleFreeDebug
gradle :android-app:testFreeDebugUnitTest
gradle -p build-logic test
```

## 目录约定

- lessons/：理论课程。
- cases/：按编号安排的实践任务。
- lab/：案例共享的实际工程代码。
- cases/NN-*/README.md：单案例唯一入口，说明改动文件、命令和验收标准。

新增 Gradle 案例使用下一个连续编号；非 Gradle 案例放在其他独立专题中。
