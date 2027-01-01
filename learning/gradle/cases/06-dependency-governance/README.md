# 案例 06：依赖治理与构建供应链

**目标：** 让构建结果可追踪、依赖版本可复现，并理解外部依赖校验的边界。

## 前置知识
完成案例 01–05；理解直接依赖、传递依赖和 Maven 坐标。

## 核心概念
- Version Catalog 统一声明依赖版本别名，但不等于锁定最终解析结果。
- Dependency Locking 记录配置实际解析出的模块版本。
- Dependency Verification 使用校验和或签名验证下载的依赖制品。
- Gradle Wrapper 固定构建工具版本；CI 固定 JDK、SDK 和构建工具版本。

## 实验步骤
1. 查看 lab/gradle/libs.versions.toml，确认依赖声明集中管理。
2. 查看 lab/build.gradle.kts 中的 dependency locking 配置。
3. 在 Lab 根目录执行：gradle :core:common:dependencies --configuration debugUnitTestRuntimeClasspath --write-locks。
4. 执行：gradle :android-app:dependencies --configuration freeDebugRuntimeClasspath --write-locks。
5. 检查生成的 gradle.lockfile，确认锁定的是解析结果，而不是 Version Catalog 中的别名。
6. 在受控分支运行：gradle --write-verification-metadata sha256 :android-app:assembleFreeDebug :core:common:testDebugUnitTest。
7. 审查生成的 gradle/verification-metadata.xml，确认来源可信后再提交；不要手工编造校验和。
8. 删除本地依赖缓存后重新构建，观察校验机制是否生效。

## 验收
- 能解释 Version Catalog、Dependency Locking、Dependency Verification 三者的区别。
- 能生成并审查锁文件。
- 能生成并审查校验元数据。
- 能解释为什么依赖校验元数据必须通过可信来源建立，而不能随意复制。

**全部完成：** 你已经具备 Gradle 日常使用、Android 多模块工程构建、插件测试和依赖治理的完整基础。
