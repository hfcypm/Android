# 19. 构建诊断、日志与性能分析

> 目标：建立系统化排障流程，能从失败任务、依赖解析、环境差异和性能报告中定位根因。

## 1. 先分类，不要先猜

常见故障类别：
- Wrapper / JDK 启动失败。
- 插件解析失败。
- 依赖下载或解析失败。
- 编译 / 资源 / Manifest 失败。
- 自定义 Task 失败。
- R8 / D8 / 签名失败。
- CI 环境与本地环境不一致。
- 构建成功但产物行为错误。
- 构建变慢或缓存失效。

## 2. 常用诊断命令

```bash
./gradlew --version
./gradlew projects
./gradlew tasks --all
./gradlew :app:assembleDebug --dry-run
./gradlew :app:assembleDebug --stacktrace
./gradlew :app:assembleDebug --info
./gradlew :app:dependencies --configuration debugRuntimeClasspath
./gradlew :app:dependencyInsight --dependency okhttp --configuration debugRuntimeClasspath
./gradlew :app:assembleDebug --profile
```

`--debug` 会输出大量细节，可能包含路径或敏感环境信息；分享日志前必须脱敏。

## 3. 排查顺序

1. 记录完整命令、失败任务和退出码。
2. 记录 Wrapper、JDK、AGP、KGP、SDK 和 OS。
3. 使用 `--stacktrace` 找到最深层异常。
4. 区分配置失败、依赖解析失败和任务执行失败。
5. 检查最近代码、工具链、仓库和 CI 配置变更。
6. 在最小模块或最小任务上复现。
7. 修复后运行针对性任务，再运行完整门禁。
8. 记录根因、修复和预防措施。

## 4. 本地成功、CI 失败

对比：
- JDK 发行版和版本。
- Gradle Wrapper 是否一致。
- Android SDK / Build Tools 是否安装。
- 环境变量和 Gradle properties。
- 网络代理、仓库镜像和凭据。
- 文件大小写和操作系统差异。
- CI 缓存是否污染或命中不当。
- Secret 是否只在受保护环境可用。

不要用“清缓存”作为第一反应。先保存日志和缓存命中信息，再做可控清理。

## 5. 构建性能诊断

使用 Profile 或组织允许的 Build Scan 工具，区分配置阶段、任务执行和依赖解析。Gradle Profiler 可用于更可重复的性能实验。报告可能包含项目路径、任务名和环境信息，应遵循隐私和企业政策。

## 6. 错误报告模板

```text
命令：
失败任务：
错误摘要：
Gradle / AGP / JDK：
本地或 CI：
最近变更：
复现步骤：
已尝试操作：
```

这比只贴一张红色 CI 截图更容易定位问题。

## 7. 实验与验收

1. 人为制造一个依赖解析失败。
2. 使用 dependencyInsight 定位依赖来源。
3. 制造一个 Task 输入文件缺失错误。
4. 用 stacktrace 和 info 找出根因。
5. 写一份包含环境、命令、根因和修复的故障报告。

**验收标准：** 能把错误分类并稳定复现，能提供足够信息而不泄露凭据。
