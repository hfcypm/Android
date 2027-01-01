# GitHub Actions CI/CD：从零到工程实践

> 面向 Android 开发者的主教材。目标是从理解 CI 概念，逐步达到能设计、维护、排错和演进 Android 项目流水线。

## 学习路线

1. **基础认知**：CI/CD、Workflow、Event、Job、Runner、Step、Artifact、Cache。
2. **读懂流水线**：触发器、YAML 结构、Job 依赖、条件和并发。
3. **Android 工程实践**：JVM 测试、Robolectric、设备测试、构建变体、Lint。
4. **诊断与优化**：失败分类、报告、缓存、构建性能、稳定性。
5. **安全与发布**：权限、Secrets、依赖治理、签名、AAB、发布门禁。
6. **架构化**：可复用 Workflow、Composite Action、多模块与多仓库模板。

## 1. CI、持续交付与持续部署

- **持续集成（CI）**：频繁集成代码，并自动构建、测试和检查，尽早发现回归。
- **持续交付（Continuous Delivery）**：代码通过自动化门禁后，始终保持可发布状态；生产发布通常需要人工批准。
- **持续部署（Continuous Deployment）**：通过门禁后自动部署到生产环境。

CI 结果只证明指定 SHA 在指定 Runner 和工具链上通过了指定检查，不等于“没有 Bug”，也不等于“已经在真实设备和生产环境验证”。

## 2. GitHub Actions 核心对象

| 对象 | 作用 |
|---|---|
| Workflow | YAML 定义的一条自动化流程 |
| Event | push、pull_request、workflow_dispatch 等触发事件 |
| Job | 在一个 Runner 上执行的一组步骤 |
| Runner | GitHub 托管或自托管执行机器 |
| Step | Job 内顺序执行的单步操作 |
| Action | 可复用的步骤实现 |
| Artifact | 本次运行生成并供下载的报告或产物 |
| Cache | 加速后续运行的可复用数据 |
| Environment | 发布环境，可绑定审批和环境级 Secrets |
| Check | GitHub 展示并可配置为合并门禁的检查结果 |

最小 Workflow：

```yaml
name: Android CI
on:
  pull_request:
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
          java-version: "17"
      - run: ./gradlew test
```

同一 Job 的 Step 通常顺序执行；不同 Job 默认可并行。用 needs 建立依赖关系。

## 3. 触发器与分支策略

常见触发器：push、pull_request、workflow_dispatch、schedule、release、workflow_call。路径过滤可以减少无关运行，但漏掉 build logic、版本目录、脚本或 Workflow 本身可能让关键检查不触发。

建议分层：
- PR：快速、必要、可重复的合并门禁。
- main：验证最终集成结果。
- nightly：较慢的全量测试、兼容性和依赖检查。
- tag/release：受保护的发布流程。

## 4. Android 工具链可重复性

明确固定 JDK 主版本、Gradle Wrapper、AGP、Kotlin、SDK 平台和必要 Build Tools。不要依赖 Runner 恰好预装的 Gradle，也不要在 CI 中无计划地追逐 latest。版本升级应单独提交，并参考官方兼容矩阵。

本地与 CI 结果不一致时，对比操作系统、JDK、Gradle、SDK、环境变量、网络、设备能力和实际执行命令。

## 5. Android 检查分层

| 检查 | 常见任务 | 能证明什么 |
|---|---|---|
| JVM 单元测试 | testDebugUnitTest | JVM 测试逻辑通过 |
| Robolectric | 项目配置的 test 任务 | 指定 Android API 行为模拟测试通过 |
| AndroidTest 编译 | compileDebugAndroidTestKotlin | 测试代码能编译 |
| 设备测试 | connectedDebugAndroidTest | 测试在连接设备/模拟器执行 |
| 构建 | assembleDebug / assembleRelease | 对应变体可构建 |
| Lint | lintDebug / lintRelease | 对应静态检查通过 |
| Gradle 插件测试 | TestKit test | 插件在测试构建中行为符合预期 |
| 文档校验 | 项目脚本、mkdocs build --strict | 文档结构或站点构建满足规则 |

**编译 UI 测试不等于运行 UI 测试。** 模拟器启动失败也不一定是应用代码错误。按测试成本分层：快速 JVM 测试先反馈，设备测试承担必须依赖真实 Android Runtime 的验证。

## 6. 失败诊断基本流程

1. 记录 PR 最新 head SHA。
2. 打开该 SHA 对应的 Workflow Run。
3. 找到失败 Job 和失败 Step。
4. 从第一个根因错误向上读上下文，不要只看最后一行。
5. 分类为代码/测试、环境、Workflow 配置、外部依赖或资源耗尽。
6. 本地复现同一命令；修复后验证新 SHA 的完整门禁。

success、failure、cancelled、skipped、queued、in_progress 是不同状态。旧 SHA 通过不能代表新 SHA 通过；cancelled 也不能直接归类为代码失败。

## 7. Artifact 与 Cache

Artifact 用于留存 APK/AAB、JUnit XML、HTML 报告、Lint 报告和 R8 mapping。Cache 用于加速依赖或构建数据复用。二者目的不同：报告不能当缓存，缓存命中也不能当测试通过。

失败时仍上传报告可用：
```yaml
- name: Upload reports
  if: always()
  uses: actions/upload-artifact@v4
  with:
    name: test-reports
    path: |
      **/build/reports/**
      **/build/test-results/**
    if-no-files-found: warn
    retention-days: 7
```

路径必须与实际任务产物一致。不要把密钥、keystore 或敏感文件放入 Artifact/Cache。

## 8. 并行、依赖、超时与并发

- 独立 Job 并行；通过 needs 表达真实依赖。
- 为模拟器、集成测试和下载设置合理 timeout-minutes。
- concurrency 可取消同分支旧运行，但验收必须检查最新 SHA。
- Matrix 只覆盖项目声明支持的版本组合，避免无意义扩张。

## 9. 安全原则

- 默认最小权限，按 Job 设置 permissions。
- 不把 Token、keystore、密码、服务账号 JSON 提交到仓库。
- Fork PR 不应获得仓库敏感 Secrets。
- 不可信 PR 代码不要在拥有写权限或敏感凭据的上下文中执行。
- 第三方 Action 优先固定完整 commit SHA，并评估维护状态。
- 云端发布优先评估 OIDC 短期身份凭证，减少长期静态密钥。

详见 [CI 安全专题](ci-workflow-security.md)。

## 10. Android 发布流水线

发布链路应包含版本标识、Release 构建、签名、产物留存、审批、分发和发布后验证。Debug 成功不代表 Release/R8 正确；Release 构建成功也不代表签名、商店上传和真实安装已验证。

详见 [Android 测试专题](ci-android-testing.md)、[Gradle 性能专题](ci-gradle-performance.md)、[失败诊断专题](ci-failure-diagnosis.md)、[发布专题](ci-release-pipeline.md) 和 [可复用架构专题](ci-reusable-architecture.md)。

## 11. 本仓库学习与验收

从 [CI 实战 Lab](ci-hands-on-lab.md) 开始，按练习顺序完成。每个实验都要求说明：改了什么、触发了什么、执行了什么、证据在哪里、失败如何诊断。不能只以“YAML 写好了”作为完成标准。

## 12. 官方资料

- [GitHub Actions Quickstart](https://docs.github.com/en/actions/get-started/quickstart)
- [Workflow syntax](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax)
- [Security hardening](https://docs.github.com/en/actions/security-for-github-actions/security-guides/security-hardening-for-github-actions)
- [Gradle GitHub Actions](https://docs.gradle.org/current/userguide/github-actions.html)
- [Android testing](https://developer.android.com/training/testing)
