# Android Gradle 从入门到实战指南

本仓库整理了一套循序渐进的 Android Gradle 学习与实战文档，涵盖从基础概念、依赖管理、多渠道打包到约定插件（Convention Plugins）、AGP Variant API、构建性能优化，以及测试、R8 和安全发布的完整路径。

## 文档目录

1. [01. 入门篇：Gradle 核心概念与 Android 项目结构](docs/gradle-android/01-gradle-basics.md)
   - Project / Task / 构建生命周期
   - 配置文件全景与自定义 Task 实战（打印构建信息、APK 体积检查）
2. [02. 进阶篇：依赖管理与 Version Catalog 实战](docs/gradle-android/02-dependencies-and-version-catalog.md)
   - `implementation` / `api` / `compileOnly` 区别
   - `libs.versions.toml` 统一管理与依赖冲突排查实战
3. [03. 实战篇：BuildTypes、ProductFlavors 与多渠道/多环境打包](docs/gradle-android/03-build-variants-and-signing.md)
   - 多环境 + 多渠道风味维度配置
   - 安全签名配置与自动重命名输出 APK
4. [04. 架构篇：多模块拆分与 Convention Plugins（约定插件）](docs/gradle-android/04-multi-module-and-convention-plugins.md)
   - `build-logic` vs `buildSrc`
   - 从零搭建 `AndroidLibraryConventionPlugin`
5. [05. 高级篇：自定义 Gradle 插件与 AGP Variant API 实战](docs/gradle-android/05-custom-plugins-and-agp-api.md)
   - 使用 `androidComponents` 注入 Git Commit Hash
   - 编写带 Extension 的自定义 APK 构建通知插件
6. [06. 调优篇：Android Gradle 构建速度优化全攻略](docs/gradle-android/06-build-performance-optimization.md)
   - `--profile` / `--scan` 定位瓶颈
   - Configuration Cache、Build Cache、KSP 迁移等提速实战
7. [07. 实战专题：字节码插桩、隐私合规检查与 CI/CD 插件实战](docs/gradle-android/07-practical-plugins-and-cicd.md)
   - Manifest 敏感权限合规模检插件
   - AGP 8.x `AsmClassVisitorFactory` 字节码插桩
   - GitHub Actions 自动化构建与缓存配置
8. [08. 质量保障篇：测试、R8 混淆、依赖锁定与安全发布](docs/gradle-android/08-quality-testing-r8-and-release.md)
   - 单元测试、仪器测试与 Android Lint
   - R8 启用验证、mapping.txt 归档与 Retrace
   - Dependency Locking、Dependency Verification 与 Java Toolchain
   - CI Release 质量门禁与安全签名

## 推荐学习顺序

先完成 01–03，建立 Gradle 配置、依赖和变体的基础；再学习 04–05，理解多模块工程和构建逻辑复用；随后学习 06–07，掌握性能分析与自动化；最后通过 08 把测试、混淆、依赖供应链和发布质量串成完整流程。

每篇文档都应结合自己的 Android 工程执行命令、查看 Task 输出和检查构建产物。示例中的 AGP、Gradle、Kotlin 和 JDK 版本需要与实际项目兼容，不要不加判断地复制版本号或旧 API。
