# 06. Android Gradle 构建性能分析与优化

> 目标：先测量再优化，区分配置耗时、任务执行耗时、依赖下载和编译耗时，建立可复现的性能基线。

## 1. 性能优化的第一原则：先测量

记录环境：
- OS、CPU、内存和磁盘。
- JDK、Gradle Wrapper、AGP、Kotlin 插件版本。
- Android SDK 和依赖仓库。
- 冷构建/热构建、是否启用缓存、执行的任务。
- 是否有 IDE Sync、后台进程或并发任务干扰。

不要用一次构建时间作为优化结论。至少重复多次，并确保比较条件一致。

## 2. 先定位瓶颈

```bash
./gradlew :app:assembleDebug --profile
./gradlew :app:assembleDebug --scan
./gradlew :app:assembleDebug --info
```

Build Scan 的可用性、服务条款和数据上传范围需要遵循组织策略；敏感工程不要未经批准上传构建信息。

观察：
- 初始化和配置阶段耗时。
- 任务执行耗时。
- 依赖下载与仓库响应。
- Kotlin/Java 编译和 KSP/KAPT。
- 资源处理、Manifest、D8/R8、打包。
- 大量任务未命中缓存的原因。

## 3. 配置阶段优化

- 使用 `tasks.register` 而不是无必要的 eager task creation。
- 避免遍历并配置所有任务。
- 避免在配置阶段执行文件扫描、网络请求和外部进程。
- 将可复用逻辑放进 Convention Plugin。
- 避免跨项目随意访问其他 Project 的模型。
- 评估 Configuration Cache，见第 16 章。

## 4. 执行阶段优化

- 减少不必要的模块间依赖。
- 默认使用 `implementation`，谨慎暴露 `api`。
- 避免重复生成和重复处理输入。
- 优化 KAPT/KSP 处理器，评估是否可以迁移到 KSP。
- 控制过多的 Variant 和无意义的构建任务。
- 使用增量任务和 Build Cache，见第 11 章。

## 5. 常见 Gradle 属性

```properties
org.gradle.caching=true
org.gradle.parallel=true
org.gradle.configuration-cache=true
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
```

这些是可评估的配置，不是通用最佳答案。并行可能增加内存压力；堆内存过大可能挤压系统和编译器进程；Configuration Cache 需要插件兼容。应逐项启用并测量。

## 6. Android 专项优化

- 减少不必要的模块和 Variant。
- 优先使用增量友好的代码生成和注解处理。
- 评估资源、Manifest 和 BuildConfig 变化是否触发过大范围任务。
- 仅在确有需求时启用 Compose、Kotlin 或 AGP 特定优化选项，并核对版本文档。
- 检查 Debug 与 Release 构建的差异，不要用 Debug 性能代表 Release。

## 7. 性能回归基线

建议记录：
- clean build 时间。
- no-op build 时间。
- 修改单个 Kotlin 文件后的增量构建时间。
- 单模块测试时间。
- Configuration Cache 命中情况。
- Build Cache 命中率。
- CI 与开发机耗时差异。

## 8. 实验与验收

1. 在固定机器上测量一次 clean build 和 no-op build。
2. 生成 profile 报告，找出最耗时的 5 个任务。
3. 修改一个模块的依赖，观察受影响的任务。
4. 一次只调整一个性能参数，再重复测量。
5. 提交优化前后数据和环境信息。

**验收标准：** 能用证据定位瓶颈，能区分配置与执行耗时，并能说明优化带来的副作用。
