# Android Modern 案例实现与验证路线

本轮为案例 01–22 补齐 Sample 实现或平台演示，并统一放入 `samples/android-modern`（KMP 共享逻辑单独位于 `shared-kmp`）。新增案例 23–24 是 Guide-only，不包含在 Sample 工程中。这代表代码覆盖面已经建立，不代表每个案例都达到生产级完整度或完成设备验证。

## 当前覆盖

| 案例 | 当前 Sample 能力 | 验证边界 |
|---|---|---|
| 01–04 | Fragment Binding、SavedStateHandle、协程、Flow/UDF | JVM 测试 + Fragment/设备手工验证 |
| 05–09 | Retrofit、Room/Migration、DataStore、Navigation、Hilt | MockWebServer、Robolectric、JVM 测试；公网演示 API 不是 SLA |
| 10–11 | Paging 3、WorkManager | Paging snapshot 与 Worker 测试 |
| 12–14 | Compose、状态/Effect/导航、View/Compose 互操作 | Compose UI 测试源码编译；互操作需设备验收 |
| 15–18 | 测试边界、R8 Release、自适应 UI、离线优先 | JVM 测试、Release build；大屏和离线行为需设备/集成验证 |
| 19 | KMP commonMain 逻辑与 Android 消费 | Android CI 验证；iOS framework 需 macOS/Xcode |
| 20–22 | Edge-to-edge、Credential Manager Passkeys、Photo Picker | 手工系统验收；Passkeys 需要真实 relying-party 服务端 |
| 23–24 | Android 后台/通知政策、Compose 性能与 Material 3 Adaptive | Guide-only；无 Sample/设备验证/性能数据 |

## Sample 模块边界

- `app` 是学习入口和可运行宿主，按 `caseXX/` 隔离案例。
- `shared-kmp` 只放纯 Kotlin 共享逻辑，不依赖 Android UI 或 Context。
- 真实项目可以继续拆分 `core:network`、`core:database`、`core:designsystem` 等模块；当前学习工程避免为了模块数量过度拆分。
- Hilt、Room、Navigation、Compose、Paging、WorkManager 等依赖已加入 Sample app，课程示例仍保持各自边界。

## 质量门禁

CI 应执行：

```bash
gradle :app:testDebugUnitTest
gradle :app:compileDebugAndroidTestKotlin
gradle :app:assembleDebug :app:assembleRelease
gradle :app:lintDebug :app:lintRelease
```

- JVM 单元测试必须通过。
- Android UI 测试源码必须编译；除非 CI 配置模拟器，否则不能声称 connected UI tests 已执行。
- Release 必须启用 R8，归档 `mapping.txt`。
- 文档 CI 只证明文档构建，不证明 Android sample 编译。
- iOS target 配置存在，不等于 Linux CI 已完成 iOS 编译。
- 设备尺寸、系统栏、Photo Picker、Passkey 交互必须保留手工验收记录。

## 已知教学边界

- Case 18 使用 Fake 远程快照，尚未实现生产级 outbox、冲突解决和账号隔离。
- Case 20 展示 edge-to-edge 与 BackHandler，不包含完整 Predictive Back 进度动画。
- Case 21 需要服务端生成 challenge/request options，并验证 credential response；客户端不能自行判定认证成功。
- Case 08 Deep Link 的 example.com 仅用于演示，不是已验证的生产 App Link。
- Case 16 不包含发布签名、渠道配置和 Baseline Profile 生成/宏基准测试。

## 成熟度规则

- **Implemented**：源码和对应 Sample 入口存在。
- **Verified**：相关 CI 任务通过，且必要的设备/平台检查有记录。
- **Completed**：学习者亲自运行、理解并完成课程验收。

不要因为一次 PR 合并、文档站构建成功或生成 APK，就自动把所有案例标记为 Verified/Completed。
