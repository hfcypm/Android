# GitHub Actions CI/CD 从零到进阶

> 面向第一次接触 CI 的 Android 开发者。目标不是让你背 YAML，而是让你能读懂流水线、理解每个检查的意义、定位失败原因，并逐步设计可靠的自动化流程。

## 学习目标与路线

完成本文后，你应该能够：

1. 解释 CI、CD、Workflow、Job、Step、Runner、Artifact、Cache。
2. 读懂仓库中的 GitHub Actions YAML。
3. 判断 CI 失败属于代码、测试、环境、配置还是外部依赖问题。
4. 在本地复现 CI 命令，阅读测试报告。
5. 为 Android 项目设计 PR 检查、构建、Lint、模拟器测试。
6. 安全管理 Secrets、权限和发布凭据。
7. 进阶使用并行 Job、缓存、矩阵、并发控制和发布审批。

建议按章节顺序学习：概念 → 最小 Workflow → Android 检查 → 失败诊断 → Artifact/Cache → 安全 → 高级流水线 → 实战练习。

## 1. 为什么需要 CI

多人开发 Android 项目时，每个人的 JDK、Android SDK、Gradle 版本和本地操作习惯可能不同。“我电脑上能编译”并不能证明合并后的代码可靠。常见问题包括：

- 修改一个模块，却意外破坏另一个模块；
- 单元测试失败，但开发者没有运行；
- Debug 能构建，Release 或 R8 才暴露问题；
- 文档链接、代码格式或静态检查出现回归；
- 本地环境与 CI 环境不一致。

**CI（Continuous Integration，持续集成）**是指代码频繁集成到共享仓库，并由自动化流程在一致环境中执行构建、测试和质量检查，尽早反馈问题。

CI 不是自动修复工具，也不能保证没有 Bug。它只能证明：对某个提交，在指定环境中执行了指定检查，并得到了相应结果。

### CI、持续交付和持续部署

| 概念 | 含义 | 是否自动发布到用户 |
|---|---|---|
| CI | 自动构建、测试、Lint、静态检查 | 否 |
| Continuous Delivery（持续交付） | 通过 CI 后生成可发布产物，保持随时可发布 | 通常需要人工批准 |
| Continuous Deployment（持续部署） | 通过门禁后自动部署到生产环境 | 是 |

先把 CI 做可靠，再考虑 CD。自动构建和自动上架不是一回事。

## 2. GitHub Actions 的核心概念

工作流文件通常放在仓库的 .github/workflows/ 目录下。

| 术语 | 含义 | Android 例子 |
|---|---|---|
| Workflow | 一份自动化流程定义 | Android PR 检查 |
| Event / Trigger | 触发事件 | pull_request、push |
| Job | 一组运行在同一 Runner 上的步骤 | unit-test、android-build |
| Runner | 执行 Job 的机器 | ubuntu-latest、macos-latest |
| Step | Job 内的一个步骤 | 安装 JDK、运行 Gradle |
| Action | 可复用的步骤 | actions/checkout、setup-java |
| Artifact | 工作流产生并上传的文件 | APK、测试报告 |
| Cache | 为后续运行加速而保存的数据 | Gradle 缓存 |
| Secret | 加密保存的敏感变量 | 发布 Token、签名密码 |

### 最小可读 Workflow

~~~yaml
name: Android CI

on:
  pull_request:
    branches: [main]
  push:
    branches: [main]

permissions:
  contents: read

jobs:
  verify:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout source
        uses: actions/checkout@v4

      - name: Set up JDK
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "17"

      - name: Run unit tests
        run: ./gradlew test
~~~

逐项理解：

- name：工作流显示名称。
- on：哪些 GitHub 事件触发工作流。
- pull_request：PR 打开或更新时运行。
- push：代码推送到指定分支时运行。
- permissions：工作流 Token 的权限，遵循最小权限原则。
- jobs：定义一个或多个 Job。
- runs-on：选择 Runner 操作系统。
- steps：按顺序执行的步骤。
- uses：调用别人维护的 Action。
- run：执行 Shell 命令。

示例使用 Gradle Wrapper。Android 项目应提交 Wrapper，并通过 Wrapper 固定 Gradle 版本，不应依赖 Runner 上碰巧安装的 Gradle。

### 一次执行的流程

~~~mermaid
flowchart TD
  A[Push 或 Pull Request] --> B[检查触发条件]
  B --> C[创建 Workflow Run]
  C --> D[分配 Runner]
  D --> E[执行 Job]
  E --> F[按顺序执行 Steps]
  F --> G{必需检查是否通过}
  G -->|是| H[Check 通过]
  G -->|否| I[查看日志并定位原因]
  I --> J[修复并提交新版本]
  J --> A
~~~

同一个 Job 内的步骤通常按顺序执行；不同 Job 默认可以并行。通过 needs 可以建立 Job 依赖。

## 3. 触发器与路径过滤

常见触发器：

~~~yaml
on:
  pull_request:
    branches: [main]
  push:
    branches: [main]
  workflow_dispatch:
  schedule:
    - cron: "0 2 * * 1"
~~~

- pull_request：PR 事件触发。
- push：推送提交触发。
- workflow_dispatch：允许在 GitHub 页面手动运行。
- schedule：按 cron 计划运行，时间按 UTC 解释。

### paths 过滤

~~~yaml
on:
  pull_request:
    paths:
      - "app/**"
      - "gradle/**"
      - ".github/workflows/**"
~~~

路径过滤可以减少不相关的 CI 运行，但也有风险：如果遗漏构建脚本、版本目录、校验脚本或 Workflow 自身的路径，重要改动可能没有触发检查。维护过滤规则时要把所有影响构建的输入都考虑进去。

建议至少有两层检查：

- PR 检查：尽早反馈，给合并决策提供证据。
- main 分支检查：验证最终合并后的提交。

## 4. Runner 与 Android 工具链

Android CI 常见环境包括：

- 操作系统：Ubuntu、macOS 或 Windows；
- JDK：例如 17；
- Gradle：由 Wrapper 固定；
- Android Gradle Plugin；
- Android SDK Platform 和 Build Tools；
- Kotlin、Compose Compiler、NDK 等工具链。

### 为什么要固定版本

“最新版”会随时间变化。今天成功的构建，明天可能因为上游默认版本变化而失败。

建议：

1. 提交 Gradle Wrapper。
2. 明确 JDK 主版本。
3. 统一管理 AGP、Kotlin、Compose 和依赖版本。
4. SDK Platform / Build Tools 选择项目实际需要的版本。
5. 有计划地升级，不在每次 CI 中追逐不受控的 latest。

### Android Emulator 的特殊性

模拟器测试比 JVM 单元测试重，需要 SDK、系统镜像、虚拟设备、ADB 和 CPU/图形能力。GitHub 托管 Runner 未必提供 KVM 等硬件虚拟化能力。

模拟器启动失败不一定是 App 代码错误。应先判断是否为：

- 系统镜像下载失败；
- AVD 创建失败；
- CPU 加速能力不可用；
- 模拟器启动超时；
- ADB 找不到设备；
- App 或测试本身崩溃。

软件模拟通常更慢，因此要给模拟器 Job 设置合理超时，并把快速 JVM 测试与设备测试分开。

## 5. Android CI 应该检查什么

| 检查 | 常见命令 | 主要证明 |
|---|---|---|
| JVM 单元测试 | ./gradlew testDebugUnitTest | 指定 JVM 测试通过 |
| Instrumentation Test | ./gradlew connectedDebugAndroidTest | 测试在设备或模拟器上执行 |
| Kotlin 编译 | ./gradlew compileDebugKotlin | 指定变体编译通过 |
| Debug 构建 | ./gradlew assembleDebug | Debug APK 可构建 |
| Release 构建 | ./gradlew assembleRelease | Release 变体可构建 |
| Lint | ./gradlew lintDebug lintRelease | Android 静态检查通过 |
| TestKit | 插件工程的 test | Gradle 插件测试通过 |
| 文档校验 | 项目自定义脚本 | 文档结构和约定通过 |

**编译 UI 测试代码不等于运行 UI 测试。** compileDebugAndroidTestKotlin 只能证明测试源代码编译；真正运行通常需要 connectedDebugAndroidTest 和可用设备。

同样，assembleRelease 通过不代表真实签名、商店上传、设备兼容性或生产环境行为已经验证。

## 6. 如何读懂 CI 失败

看到红色 ❌ 时，不要第一反应就改代码。按顺序诊断：

1. 确认 PR 编号和当前 head commit SHA。
2. 打开对应 Workflow Run。
3. 找到红色 Job。
4. 展开失败 Step。
5. 从第一个真正的 ERROR 或异常向上看上下文，不要只看最后一行。
6. 判断失败类型，再决定修代码还是修环境。

### 常见失败类型

| 类型 | 日志线索 | 处理方向 |
|---|---|---|
| 代码/测试失败 | 编译错误、AssertionError、断言不符 | 修代码或测试 |
| 环境失败 | SDK 缺失、模拟器无法启动、磁盘不足 | 修 Runner 和工具安装 |
| Workflow 配置失败 | YAML 语法、路径错误、Action 输入无效 | 修 YAML |
| 外部依赖失败 | 下载超时、仓库 5xx、限流 | 判断暂时性，考虑重试或镜像 |

### 实例：模拟器设备不存在

~~~text
Software CPU emulation (-accel off) is not supported.
A hardware CPU accelerator is required
adb: device 'emulator-5554' not found
~~~

正确分析：

1. adb device not found 是后续现象：模拟器没有成功启动。
2. 向上找模拟器启动命令和第一条 ERROR。
3. 如果根因是软件 CPU 模拟被拒绝，应处理 Runner 的加速方式。
4. 修复后重新运行完整 Job，确认模拟器启动、ADB 连接和 UI 测试实际执行。
5. 不能仅凭 YAML 改动就宣称修复成功。

### failure、cancelled、skipped 不同

- failure：步骤或 Job 执行失败。
- cancelled：运行被取消，可能是新提交触发 concurrency 后取消旧运行。
- skipped：条件不满足而跳过。
- queued / in_progress：排队或仍在运行。
- success：该次运行完成且成功。

如果新提交触发了新 Run，旧 SHA 的成功结果不能证明新 SHA 通过。验收必须对准 PR 最新 head commit。

## 7. 本地复现 CI 命令

CI 中的 Gradle 命令应尽量能在开发机复现。

~~~bash
# 确认代码与工具链
git status
git rev-parse HEAD
java -version
./gradlew --version

# 查看项目结构和可用任务
./gradlew projects
./gradlew tasks --all

# 快速测试
./gradlew testDebugUnitTest

# 构建变体
./gradlew assembleDebug assembleRelease

# 静态检查
./gradlew lintDebug lintRelease

# 连接模拟器或真机后运行设备测试
./gradlew connectedDebugAndroidTest
~~~

Task 名称依模块和变体而异。若本地通过而 CI 失败，比较 JDK、Gradle、SDK、环境变量、操作系统和设备能力，不要直接推断 CI 有问题。

## 8. Artifact：保存测试报告和构建产物

CI 不应该只给一个绿色或红色图标。失败时应能找到测试报告；成功时也可以保留有价值的产物。

常见 Artifact：

- APK / AAB；
- JUnit XML；
- HTML 测试报告；
- Lint 报告；
- R8 mapping 文件；
- 崩溃符号或诊断包。

~~~yaml
- name: Upload test reports
  if: always()
  uses: actions/upload-artifact@v4
  with:
    name: android-test-reports
    path: |
      **/build/reports/**
      **/build/test-results/**
    if-no-files-found: warn
    retention-days: 7
~~~

if: always() 让上传步骤在前面步骤失败时也有机会执行。路径必须与项目真实产物匹配。上传成功不代表测试通过；找不到报告也不能被误读为测试成功。

## 9. Cache：加速而不是掩盖问题

Gradle 构建耗时常来自依赖下载和重复任务执行。可以使用 Gradle 官方 Action 管理 Gradle User Home 缓存：

~~~yaml
- name: Set up Gradle
  uses: gradle/actions/setup-gradle@v4
  with:
    gradle-version: "8.13"
~~~

缓存目标是减少重复工作，不是存放构建正确性所依赖的唯一数据。

注意：

- 缓存命中不等于构建通过。
- 依赖锁定、Wrapper 和版本目录仍然重要。
- 不要把密钥或签名文件放进公开缓存。
- 疑似缓存污染时可清缓存验证，但不要把清缓存当成通用修复。
- 自定义 cache key 应覆盖相关版本和输入，避免错误复用。

## 10. 多 Job 并行与依赖

独立 Job 可以并行，缩短总耗时：

~~~yaml
jobs:
  docs:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: ./scripts/check-docs.sh

  unit-tests:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: ./gradlew testDebugUnitTest

  package:
    needs: [docs, unit-tests]
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - run: ./gradlew assembleRelease
~~~

没有依赖关系的 Job 通常可以并行；needs 表示 package 等待前置 Job 成功。

设计原则：

- 快速、稳定、便宜的检查优先。
- JVM 测试和文档校验适合独立并行。
- 模拟器测试单独成 Job，避免拖慢所有检查。
- 发布 Job 必须依赖质量门禁。

## 11. Secrets、权限和供应链安全

CI 可能拥有访问仓库、发布包或签名 APK 的权限，安全设计必须从第一天开始。

### 不要把秘密写进仓库

禁止提交 GitHub Token、keystore、私钥、签名密码、Play Console service account JSON 或云服务访问密钥。

使用 GitHub Repository / Environment Secrets：

~~~yaml
env:
  RELEASE_TOKEN: ${{ secrets.RELEASE_TOKEN }}
~~~

不要 echo 打印 Secret，也不要把 Secret 拼进可能被记录的命令行参数。

### 最小权限

~~~yaml
permissions:
  contents: read
~~~

只读代码的 Job 不应拥有写权限。需要创建 Release 或推送包时，只给对应 Job 必需的权限。

### Fork PR 风险

来自 Fork 的 PR 不应自动获得仓库 Secrets。不要为了方便外部 PR 运行，而使用会把敏感凭据暴露给不可信代码的触发方式。

### 第三方 Action

- 优先选择可信维护者的 Action。
- 关注版本更新和安全公告。
- 高安全要求场景可将 Action 固定到完整 commit SHA。
- 不要随意运行来源不明的脚本。

## 12. 高级：Matrix、条件、超时与并发

### Matrix

需要验证多个 JDK 时，可以用矩阵展开 Job：

~~~yaml
jobs:
  test:
    strategy:
      fail-fast: false
      matrix:
        java: ["17", "21"]
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: ${{ matrix.java }}
      - run: ./gradlew test
~~~

矩阵会为每个组合创建执行实例。不要盲目扩大组合数量，只测试项目真实支持的范围。

### 条件执行

- if: always()：前序步骤失败也尝试执行。
- if: success()：前序步骤成功时执行。
- if: failure()：前序步骤失败时执行诊断步骤。

### 超时

~~~yaml
jobs:
  emulator:
    runs-on: ubuntu-latest
    timeout-minutes: 45
~~~

为模拟器、集成测试和下载步骤设置合理超时，避免挂起占用 Runner。超时不是修复，只是限制失败成本。

### Concurrency

~~~yaml
concurrency:
  group: android-ci-${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: true
~~~

同一分支新提交时可以取消旧运行，节省资源。但旧 SHA 的 Run 可能显示 cancelled。检查 CI 时始终确认最新 head SHA 对应的 Run。

## 13. 从 CI 进阶到 CD

CI 稳定后，可以增加发布流程：

1. PR 检查：测试、Lint、构建。
2. 合并 main：生成带版本号的发布候选产物。
3. 创建 Tag：触发 Release Workflow。
4. 发布 Job：读取 Environment Secrets，签名并上传。
5. Environment 审批：生产发布前由维护者批准。
6. 发布后验证：检查产物、版本、签名和分发状态。

发布签名应使用受保护的环境变量或专用密钥管理方案。不要在普通 PR Job 中暴露发布密钥。

CI 证明代码符合门禁；CD 负责把通过门禁的产物安全交付。两者应有清晰的权限边界和审计记录。

## 14. 本仓库 CI 实例

核心 Workflow 位于：

~~~text
.github/workflows/gradle-architecture-lab.yml
~~~

它把检查拆成几个 Job：

| Job | 主要职责 | 学习重点 |
|---|---|---|
| verify | 文档校验、Gradle JVM Lab、TestKit、Android 变体、测试和 Lint | 检查命令能否本地复现 |
| Android Modern Sample Lab | Sample 单元测试、UI 测试编译、Debug/Release、Lint、模拟器 UI 测试 | 编译与设备执行是两回事 |
| KMP commonTest and iOS framework | iOS Simulator 测试与 Framework link | 该 Job 运行在 macOS Runner |

大致执行链：

1. Checkout 当前提交。
2. 安装 JDK、Android SDK 和 Gradle。
3. 执行文档结构校验。
4. 执行 JVM / TestKit 测试。
5. 构建 Android 变体并运行 Lint。
6. 在 Android Emulator 上执行 UI / Instrumentation tests。
7. 在 macOS 上执行 KMP commonTest 并链接 iOS Framework。
8. 上传 APK、测试报告和诊断产物。

每个 Job 的成功只覆盖它执行的检查。文档构建成功不能证明模拟器测试成功；UI 测试编译成功也不能证明 UI 测试已经在设备上运行。

### PR 合并前的检查方法

- 打开 PR 的 Checks 页面。
- 确认所有必需 Job 都是 completed / success。
- 对照 PR 当前 head SHA，而不是旧提交。
- 如果有 cancelled Run，确认它是被新提交替代还是意外取消。
- 对失败 Job 查看第一个实际错误和对应报告。
- 修复后等待新 SHA 的全套检查完成。

## 15. 常见误区

| 误区 | 正确认知 |
|---|---|
| CI 绿了，项目就没有 Bug | 只说明覆盖范围内的检查通过 |
| APK 构建成功，功能就正常 | 构建不等于运行时验证 |
| UI 测试编译成功，UI 测试就通过 | 编译与设备执行是不同阶段 |
| 旧提交曾经绿过，新提交也算绿 | 每个提交 SHA 都要独立验证 |
| cancelled 等于 failure | cancelled 是取消，不是断言失败 |
| 清缓存能解决所有问题 | 应先定位依赖、环境或缓存根因 |
| CI 失败就直接重跑 | 先判断是否暂时性、确定性或配置性 |
| 给所有 Job 写权限更方便 | 违反最小权限原则 |
| 删除已提交的密钥就安全 | Git 历史可能保留泄漏内容，应立即轮换 |

## 16. 从零到进阶：8 个实战练习

按顺序完成，不要一次性复制所有 YAML。

### 练习 1：读懂现有 Workflow

打开 .github/workflows/gradle-architecture-lab.yml，标记每个 Job 的 Runner、Step、命令和产物。

验收：能解释 on、jobs、runs-on、steps、uses、run。

### 练习 2：本地运行一条 CI 命令

选择一个快速 Gradle 命令，在本地运行并保存结果。

验收：能说明命令检查什么，以及失败时会产生什么报告。

### 练习 3：新增轻量文档检查

写一个只读脚本，检查某个必须存在的 Markdown 文件，并在 Workflow 中运行它。

验收：文件存在时通过；临时改错路径时失败，并能从日志定位。

### 练习 4：故意制造单元测试失败

在练习分支临时改变断言，观察 GitHub Actions 失败结构，然后恢复测试。

验收：能找到失败测试名称、断言差异和报告位置。

### 练习 5：上传测试报告

为测试 Job 添加 upload-artifact，并让失败时也尝试上传。

验收：能下载报告，并解释 Artifact 与 Cache 的区别。

### 练习 6：拆分并行 Job

把文档校验与 JVM 测试拆成两个 Job。

验收：知道何时并行，何时用 needs。

### 练习 7：安全使用 Secret

在个人练习仓库创建无敏感价值的测试 Secret，注入环境变量但不打印。

验收：能解释 Secret 作用域、日志脱敏和 Fork PR 风险。不要使用真实生产密钥。

### 练习 8：设计发布门禁

设计 Tag 触发的 Release Workflow 草案，要求测试成功后才能进入需要人工批准的发布 Environment。

验收：能解释 CI/CD 区别、发布权限边界和回滚思路。

## 17. 进阶能力地图

| 阶段 | 能力 | 达标标准 |
|---|---|---|
| 初级 | 读懂 YAML、触发器、Runner、Job、Step | 能解释并定位单个失败 Step |
| 初级 | 运行 Gradle 测试和构建 | 能本地复现常见 CI 命令 |
| 中级 | 多 Job、needs、Artifact、Cache | 能设计清晰可诊断的流水线 |
| 中级 | Emulator、Instrumentation Test | 能区分环境失败与应用失败 |
| 中级 | Secrets、permissions、Fork 安全 | 不泄漏密钥，遵守最小权限 |
| 高级 | Matrix、concurrency、条件、超时 | 能控制耗时、成本和执行边界 |
| 高级 | CD、Environment 审批、签名发布 | 能安全交付可追溯产物 |
| 专家 | 供应链安全、依赖审计、可观测性 | 能评估流水线自身风险与可靠性 |

## 18. 术语速查

- Commit SHA：提交的唯一标识。CI 结果必须对应明确的 SHA。
- Check：GitHub 展示的检查结果，常与 PR 合并门禁关联。
- Workflow Run：一次工作流运行实例。
- Job：工作流中的执行单元。
- Runner：执行 Job 的机器。
- Exit code：命令退出码，通常 0 表示成功，非 0 表示失败。
- JUnit XML：测试结果机器可读格式。
- Artifact：供下载和留存的构建输出或报告。
- Cache：为后续运行加速而保存的数据。
- Secret：平台保护的敏感值。
- Environment：可配置审批和 Secret 的部署环境。
- Matrix：按多个参数组合展开多个 Job。
- Concurrency：控制工作流运行的并发和取消策略。
- Flaky test：偶发成功、偶发失败的非稳定测试。
- Reproducible build：相同输入在约定环境下产生可重复结果的构建。

## 19. 官方资料

- [GitHub Actions 快速入门](https://docs.github.com/en/actions/get-started/quickstart)
- [Workflow 语法](https://docs.github.com/en/actions/reference/workflows-and-actions/workflow-syntax)
- [GitHub 托管 Runner](https://docs.github.com/en/actions/hosting-your-own-runners)
- [加密 Secrets](https://docs.github.com/en/actions/security-for-github-actions/security-guides/using-secrets-in-github-actions)
- [GITHUB_TOKEN 权限](https://docs.github.com/en/actions/security-for-github-actions/security-guides/automatic-token-authentication)
- [Artifact](https://docs.github.com/en/actions/using-workflows/storing-workflow-data-as-artifacts)
- [Gradle 与 GitHub Actions](https://docs.gradle.org/current/userguide/github-actions.html)
- [Android 应用测试](https://developer.android.com/training/testing)

## 最终验收清单

- [ ] 能从头解释一份 Workflow YAML。
- [ ] 能判断 Workflow 由哪个事件触发。
- [ ] 能找到失败 Job 和第一个真正错误。
- [ ] 能区分代码、环境、配置和外部依赖失败。
- [ ] 能在本地运行对应 Gradle 命令。
- [ ] 能下载并阅读测试报告。
- [ ] 能解释 Artifact 与 Cache 的差别。
- [ ] 能解释为什么新提交必须重新验证。
- [ ] 能安全使用 Secrets 和最小权限。
- [ ] 能设计 PR 检查与受保护的发布流程。

**学习建议：** 先完成练习 1–4，再学习 Artifact、Cache 和 Job 并行。最后才接触签名发布与 CD。先学会读懂、解释、复现和诊断，再逐步成为能设计流水线的人。
