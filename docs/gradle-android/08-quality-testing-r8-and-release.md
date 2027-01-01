# 08. 测试、Lint、R8 与 Release 质量门禁

> 目标：让构建成功不再等于“质量合格”，建立从测试、静态分析、Release 混淆到产物归档的完整验证链。

## 1. 质量门禁分层

| 层级 | 典型检查 | 目的 |
|---|---|---|
| 快速反馈 | 编译、单元测试 | 尽早发现代码问题 |
| 静态质量 | Android Lint、格式检查 | 发现 API、资源和代码风险 |
| 集成验证 | 仪器测试、冒烟测试 | 验证 Android 运行环境行为 |
| Release 验证 | R8、资源收缩、签名、安装 | 验证真实发布产物 |
| 供应链 | 依赖锁定、校验、凭据保护 | 控制构建输入和发布风险 |

## 2. 单元测试、仪器测试与 Lint

```bash
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
./gradlew lintDebug
```

仪器测试需要可用模拟器或设备；CI 应明确使用的系统镜像、API Level 和运行方式。Lint 任务可能按变体生成，先查看当前项目任务列表。

测试策略：
- 纯业务逻辑尽量使用本地 JVM 单元测试。
- 依赖 Android Framework 行为的测试使用合适的 Android 测试环境。
- 关键用户路径通过仪器测试或冒烟测试覆盖。
- 测试失败报告应作为 CI 产物保存。

## 3. R8 与资源收缩

Release 常见配置：

```kotlin
android {
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
```

R8 不只是“改名混淆”，还可能执行代码收缩和优化。资源收缩与代码收缩相关联。具体行为受 AGP/R8 版本、构建类型和配置影响。

注意：
- 反射、JNI、序列化、依赖注入和动态加载可能需要精确 keep 规则。
- 不要为了解决一个崩溃而无差别 keep 整个包。
- 规则应有原因说明和回归测试。
- Debug 构建通过不能证明 Release 混淆正确。

## 4. Release 验证清单

```bash
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```

按项目实际 Variant 和签名配置选择任务。验证：
1. 产物是否生成且大小符合预期。
2. 是否使用正确 applicationId、版本号和签名。
3. 是否能安装/升级。
4. 登录、网络、序列化、推送、支付等关键路径是否正常。
5. 崩溃日志是否能通过对应 mapping 文件还原。

mapping 文件必须与发布产物一一对应，按版本、Variant、Commit SHA 和构建编号归档。丢失 mapping 会显著增加线上问题定位难度。

## 5. Retrace 与 mapping

R8 mapping 是还原混淆堆栈的重要输入。必须保留与发布版本严格匹配的 mapping；不能拿新版本 mapping 还原旧版本堆栈。使用 Retrace 时遵循当前 R8 工具文档和发布平台流程。

## 6. Dependency Locking

依赖锁定用于记录解析后的依赖版本，使后续解析更可控。启用方式和锁文件生成方式需按 Gradle 版本和工程 Configuration 设计。锁定并不保证依赖制品本身未被篡改，也不替代依赖校验。

## 7. Dependency Verification

Gradle Dependency Verification 可对依赖制品进行 checksum 或签名校验。校验元数据应通过可信流程生成、审查和更新。不要看到 checksum 就认为依赖一定安全；它只能证明下载内容与已信任的校验值一致。

## 8. Java Toolchain 与字节码目标

区分：
- 运行 Gradle 的 JVM。
- Java 编译 Toolchain。
- Java source/target compatibility。
- Kotlin JVM target。
- Android DEX 运行时兼容范围。

这些不是同一个设置。第 18 章会系统说明版本治理。

## 9. CI Release 质量门禁

PR 阶段：单测、Lint、Debug 编译。  
受保护 Release 阶段：Release 构建、R8、签名、安装冒烟、mapping 归档、产物校验和发布审批。

不要在 PR job 中暴露生产签名密钥。

## 10. 实验与验收

1. 为一个 Release Variant 启用 R8。
2. 运行 Release 构建并检查产物。
3. 为一个反射使用点编写最小 keep 规则并验证。
4. 归档 mapping 文件并记录 Commit SHA。
5. 设计 PR 和 Release 两套 CI 门禁。

**验收标准：** 能解释 R8 风险，能验证 Release 产物，并能把 mapping、签名和发布版本关联起来。
