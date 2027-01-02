> Android Modern · 案例 16 · 进阶
>
> **内容状态：Guide（详细讲义）**。Release 构建参数应结合 AGP、R8 与 Play 发布流程核对。

# 案例 16：R8、Release、Baseline Profiles 与性能

## 0. 学习目标

理解 Debug 构建成功不代表 Release 包可用。掌握 R8 的代码收缩、优化和混淆，理解 mapping 文件、keep 规则、资源收缩、Release 验收与 Baseline Profile/Benchmark 的作用。重点是建立可测量、可回滚的发布质量流程。

## 1. R8 做什么

R8 在 Android 构建流程中执行代码分析和优化：
- **Shrinking**：移除不可达代码。
- **Optimization**：执行安全的字节码优化。
- **Obfuscation**：缩短类名、方法名等符号。
- **Resource shrinking**：配合资源收缩移除不可达资源（具体行为随 AGP 版本变化）。

R8 不是“把代码加密到无法逆向”。客户端仍可能被分析，不能把密钥或授权逻辑安全性建立在混淆之上。

## 2. Release 构建配置

Kotlin DSL 示例：

~~~kotlin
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
~~~

资源收缩需要满足对应 AGP/构建配置要求。先在本地建立可重复的 Release 基线，再逐步启用优化；不要一次性加大量宽泛 keep 规则。

## 3. keep 规则的原则

反射、JNI、序列化、动态加载或第三方 SDK 可能需要特定类/成员保留。优先使用库官方提供的 consumer ProGuard rules；自己编写规则时应尽可能精准。

错误示例：

~~~proguard
-keep class ** { *; }
~~~

这类全局规则会阻止大量优化，削弱 R8 的价值。正确做法是根据运行时反射入口、序列化配置和崩溃证据添加最小规则，并在 Release 包验证。

## 4. mapping 文件与崩溃还原

每一个发布版本都必须保留与该 APK/AAB 精确对应的 mapping.txt。不同构建即使代码很相似，mapping 也可能不同。

发布归档至少关联：
- versionCode / versionName。
- Git commit SHA。
- 构建 variant 与构建号。
- APK/AAB 文件校验值。
- mapping.txt。
- Native symbols（若有 NDK）。
- 测试与性能报告。

mapping 丢失后，混淆堆栈可能无法准确还原。不能用“相近版本”的 mapping 解混淆。

## 5. Release 验收流程

建议命令：

~~~bash
./gradlew test
./gradlew lint
./gradlew assembleRelease
~~~

若发布 AAB，则执行对应 bundle 任务。之后：
1. 安装 Release 构建。
2. 登录、核心页面、网络、支付/权限等关键流程回归。
3. 检查 ProGuard/R8 运行时问题。
4. 检查应用启动、列表滚动、图片加载。
5. 保存构建产物与 mapping。
6. 在 CI 中归档报告。

Debug 与 Release 的 manifest、资源、签名、优化行为可能不同，所以必须安装实际 Release variant 测试。

## 6. 性能测量与 Baseline Profile

不要凭主观感觉说“优化了”。先定义指标，例如：
- 首帧/完全显示时间。
- 启动 P50/P90。
- 列表滚动帧时间。
- 包体积与内存峰值。

Macrobenchmark 在设备上测量用户路径；Baseline Profile 提供常用代码路径的 profile 信息，让 ART 在安装/运行时更早优化关键路径。它不是简单的“开启一个开关就保证变快”，必须用相同设备、构建和场景比较。

典型步骤：
1. 选冷启动、打开商品列表、进入详情等稳定路径。
2. 编写 Macrobenchmark 测试。
3. 记录优化前 P50/P90。
4. 生成/集成 Baseline Profile。
5. 在可比环境重新测量。
6. 观察数据是否有稳定改善，避免只比较一次结果。

## 6.1 Baseline Profile 与 Startup Profile 不是一回事

| 项目 | Baseline Profile | Startup Profile |
|---|---|---|
| 主要作用 | 将关键用户旅程的热代码/类方法信息交给 ART，减少首次运行时解释/JIT 成本 | 在编译期指导 DEX 布局，把启动关键代码更有利地组织在一起 |
| 主要阶段 | 安装/运行时 ART profile 优化路径 | DEX 编译/布局阶段 |
| 覆盖范围 | 启动 + 滚动/导航等常用交互路径 | 主要聚焦启动路径 |
| 如何验证 | 生成 profile，并在可比设备上 Macrobenchmark 对比 | 确认构建产物使用 Startup Profile，并通过启动 benchmark 验证 |

Baseline Profile 与 Startup Profile 可以互补，不是同一个 profile 的两个名字。不要只在 Gradle 打开配置就宣称启动性能已经提升；需要检查 profile 是否被生成、打包、安装使用，并用 benchmark 比较。

## 6.2 启动体验的三个不同职责

- **SplashScreen API（Android 12+）**：系统标准启动屏与进入应用动画；它是用户体验入口，不是性能优化本身。不要用人为延长 splash 来掩盖初始化慢。
- **App Startup**：统一组织 library/app initializer，减少多个 ContentProvider 初始化入口并控制初始化顺序；它不会让必须执行的初始化工作凭空消失。非启动必需的工作应延迟或按需初始化。
- **Macrobenchmark startup**：测量 cold/warm/hot 启动和 trace。冷启动进程从零创建；warm 通常重建 Activity 但进程可能仍在；hot 通常复用仍在内存的 Activity。报告时必须注明启动类型、设备、构建 variant、迭代次数与统计口径。

### 启动测量最小清单

1. 使用 StartupTimingMetric / Macrobenchmark，固定设备、Android 版本、variant 与启动路径。
2. 分别测量 cold / warm / hot，不混成一个平均值。
3. 报告 median/P50 与分位数；避免单次运行下结论。
4. 检查 Perfetto/System Trace，定位 Application、ContentProvider、DI、数据库、首屏 Compose 等耗时。
5. 优化后在同一设备/相同条件复测，并保留原始报告。

## 6.3 Release 安全与兼容门禁（不另开课程）

这些检查应纳入 Release checklist / CI gate，而不是再拆成独立课程：

### 16 KB page size

Android 15 起支持 16 KB page size 设备。如果应用直接或间接包含 NDK/.so（包括三方 SDK），必须检查 ELF 与 APK/AAB 对齐并在 16 KB 环境运行测试。Google Play 对 target Android 15/API 35+ 的 64-bit 应用要求支持 16 KB page size；官方当前公告的更新发布门槛日期为 **2027-02-01**。优先核对 AGP/NDK 和所有预编译 SDK 的兼容性，不要只检查自己编译的 native module。

### Play Integrity

Play Integrity 提供 app/device/account 等 integrity verdict，适合高风险服务端操作的风险信号。它不是客户端本地的“绝对可信”开关，也不能替代服务端授权、风控、会话安全或业务幂等。Token 应发送给后端验证，由服务端结合风险策略决定允许、限流、二次验证或拒绝。

### Backup 与 data extraction rules

Android 12+ 且 target API 31+ 使用 data-extraction-rules 区分 cloud backup 与 device-to-device transfer。检查是否会备份 access token、refresh token、私密数据库、临时文件、密钥材料或企业数据；按产品合规要求显式 include/exclude，并测试恢复后的账号/密钥状态。不要简单关闭所有备份而不评估用户数据迁移需求。

### Certificate pinning

Android 官方不建议一般应用默认启用 certificate pinning：服务端换 CA/证书时可能让旧客户端全部断网。优先使用系统 TLS 与 Network Security Configuration；只有威胁模型确有需要时才 pin，并必须准备多个 backup pins、过期策略、证书轮换与紧急客户端升级预案。禁止用 trust-all TrustManager 绕过 TLS。

## 7. 常见错误

- 只验证 Debug。
- 全局 keep 所有类，导致优化失效。
- mapping 没有按版本归档。
- 用不同设备/环境的单次数据宣称性能提升。
- 将混淆视为客户端安全边界。
- 忽略反射/JNI/序列化的 Release 问题。
- 资源收缩后未覆盖动态资源引用场景。

## 8. 实操步骤

1. 记录当前 Release APK/AAB 大小与核心流程。
2. 开启 minify，执行 Release 构建。
3. 安装并回归关键页面。
4. 对 R8 崩溃进行最小 keep 规则修复。
5. 将 mapping 和构建元信息归档。
6. 建立 Macrobenchmark 基线。
7. 生成 Baseline Profile 并比较启动数据。

## 9. Java 项目迁移

R8 对 Java/Kotlin 均适用。旧项目可能使用第三方混淆服务或自定义 ProGuard 规则，迁移前先盘点现有规则、反射、JNI 和 SDK consumer rules。不要在不清楚规则来源时删除全部 keep 配置。

## 10. 验收与练习

- [ ] 能解释 shrinking/optimization/obfuscation。
- [ ] Release 构建可安装并完成核心流程。
- [ ] keep 规则有明确依据且范围最小。
- [ ] mapping 与具体发布版本绑定归档。
- [ ] 有可重复的性能基线和对比数据。
- [ ] 能说明 Baseline Profile 不等于性能保证。

练习：为商品 App 建立 Release smoke test 与启动 Macrobenchmark，记录包体积、冷启动 P50/P90。思考：为什么不能拿一个 Release 包的 mapping 去还原另一个构建版本的堆栈？

[上一案例](../15-android-testing/README.md) · [下一案例](../17-adaptive-large-screens/README.md)


## 官方资料

- [16 KB page size compatibility](https://developer.android.com/guide/practices/page-sizes)
- [Play Integrity API overview](https://developer.android.com/google/play/integrity/overview)
- [Auto Backup and data extraction rules](https://developer.android.com/identity/data/autobackup)
- [Network Security Configuration](https://developer.android.com/privacy-and-security/security-config)
- [TLS and certificate pinning guidance](https://developer.android.com/privacy-and-security/security-ssl)
- [Baseline Profiles](https://developer.android.com/topic/performance/baselineprofiles/overview)
- [Startup Profiles overview](https://developer.android.com/topic/performance/startupprofiles/overview)
- [Baseline vs Startup Profiles](https://developer.android.com/topic/performance/baselineprofiles/difference-baseline-startup)
- [SplashScreen API](https://developer.android.com/develop/ui/views/launch/splash-screen)
- [App Startup](https://developer.android.com/topic/libraries/app-startup)
- [Startup measurement](https://developer.android.com/topic/performance/appstartup/analysis-optimization)

## 12. Sample Lab：R8 Release 验证

首页点击 `16 R8` 可以查看当前 BuildConfig 信息。真正的验收不是点击页面，而是执行：

```bash
cd samples/android-modern
gradle :app:assembleRelease
```

Release 变体启用 minify 和资源压缩，规则位于 `app/proguard-rules.pro`。构建后检查 `app/build/outputs/mapping/release/mapping.txt`，并验证 Gson DTO 在混淆后仍按 @SerializedName 解析。不要把 Debug 构建成功当成 Release 验收。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
启用 Release minify，运行 assembleRelease，检查 mapping.txt 与构建产物；为反射/序列化入口提供有依据的最小 keep 规则。

### Complete
补齐 Release 安装 smoke test、mapping 与 commit/version 绑定归档、崩溃还原流程和可重复性能基线。Baseline Profile/Benchmark 需要在可比设备和场景中测量。

### Wrong → Fixed：用全局 keep 规则掩盖 R8 问题
**触发：** Release 下反射/序列化失败。**错误：** 添加 -keep class ** { *; }，使大量代码无法收缩优化。**根因：** 未定位真正的反射入口或缺少库 consumer rules。**修复：** 根据具体模型/成员和序列化方式添加最小规则，并用 Release 包验证。**防回归：** 执行 assembleRelease，检查 mapping 与序列化 smoke test；保留构建版本对应 mapping。

### 测试与实验
入口：Sample Lab「16 R8」。自动化：gradle :app:assembleRelease；检查 app/build/outputs/mapping/release/mapping.txt。当前构建/映射检查不等于 Macrobenchmark 或 Baseline Profile 性能实测。手工安装 Release variant 并验证关键流程。重置：重新构建同一 commit/variant。
