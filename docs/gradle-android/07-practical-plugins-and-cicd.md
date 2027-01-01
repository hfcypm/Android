# 07. 实用插件、自动化与 CI/CD

> 目标：理解构建自动化如何落地到团队流水线，并掌握把重复校验变成可靠任务的设计方法。

## 1. 自动化任务的边界

一个好的自动化任务应该：
- 有明确的输入和输出。
- 可重复执行，尽量无副作用。
- 失败时返回非零状态并给出可读错误。
- 不在日志中泄露凭据。
- 不依赖开发者机器上的隐式状态。

简单任务可放在模块脚本中；跨模块、需要测试或需要复用的逻辑应放入 build-logic 插件。

## 2. 常见质量任务

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

任务名称取决于插件、模块和变体。先运行 `./gradlew tasks --all` 确认当前工程真实任务，不要把某个项目的任务名当成 Gradle 永久标准。

## 3. 任务依赖与生命周期任务

```kotlin
tasks.register("verifyLocal") {
    group = "verification"
    description = "Runs the project's local verification tasks"
    dependsOn("testDebugUnitTest", "lintDebug")
}
```

实际项目中更推荐通过任务 Provider 连接任务，而不是硬编码字符串；相关内容见第 10 章。不要把所有检查都塞进一个巨型任务，否则失败定位和并行执行都会变困难。

## 4. 字节码插桩与 Android 插件

字节码插桩属于高级能力。现代 AGP 提供公开的 Instrumentation API（例如 ASM 相关扩展点），应按目标 AGP 版本使用公开接口。不要直接修改 AGP 内部 Transform 实现或依赖旧 Transform API 的教程片段。

插桩必须考虑：
- Debug / Release 和各 Flavor 是否都需要。
- 多次插桩是否幂等。
- Kotlin、Java、协程和生成代码的字节码形态。
- 插桩对启动、运行时和包体的影响。
- R8 混淆后的验证。
- AGP 版本兼容和回归测试。

## 5. CI 的基本阶段

```text
Checkout
  -> Setup JDK / Android SDK
  -> Validate Wrapper and Dependencies
  -> Unit Tests + Lint
  -> Assemble
  -> Artifact Upload
  -> (Protected Release) Sign + Publish
```

PR 流水线应优先执行快速、确定的质量门禁；Release 发布应使用受保护环境、最小权限和审批策略。

## 6. GitHub Actions 示例骨架

```yaml
name: Android CI
on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read

jobs:
  verify:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'
      - uses: gradle/actions/setup-gradle@v4
      - name: Verify
        run: ./gradlew testDebugUnitTest lintDebug assembleDebug
```

这是工作流结构示例。Action 版本应按组织的供应链策略固定到经过审查的 tag 或 commit SHA；JDK 版本必须与项目的 Gradle/AGP 兼容要求一致。Android SDK 安装和缓存配置也要按工程需求补齐。

## 7. 缓存和产物

- Gradle User Home 缓存与构建输出缓存不是同一概念。
- 缓存键应包含影响构建结果的工具链和依赖信息。
- 不要缓存签名私钥、凭据或不可信的构建产物。
- 上传 APK/AAB、测试报告、Lint 报告和 mapping 文件时，明确保留期和访问权限。
- 失败时保留诊断日志，但清理敏感信息。

## 8. Release 安全边界

Release Secret 应放在受保护的 GitHub Environment 或企业密钥服务中。PR 来自不可信 fork 时，不应暴露发布凭据。发布 job 应与普通验证 job 分离，并在发布前验证版本、签名和产物。

## 9. 实验与验收

1. 创建一个 verify 任务组合测试和 Lint。
2. 在 PR 上执行 CI。
3. 上传测试报告和 Debug APK。
4. 检查 workflow 权限是否为最小必要。
5. 解释 PR 验证与正式发布为何应该分离。

**验收标准：** 能建立可重复的 PR 质量门禁，能安全归档产物，并能说明发布凭据的保护边界。
