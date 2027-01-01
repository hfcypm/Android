# Android 测试体系与 CI 分层

## 1. 测试金字塔

测试应在反馈速度、真实性和维护成本之间平衡。通常大量快速单元测试在底层，少量集成/设备测试在上层。不是所有 UI 或业务逻辑都需要启动模拟器。

## 2. 常见测试类型

| 类型 | 运行位置 | 适合验证 | 主要局限 |
|---|---|---|---|
| JVM Unit Test | 本地 JVM | 纯 Kotlin/Java 逻辑、状态转换 | Android Framework 行为有限 |
| Robolectric | JVM + Android API shadow | 部分 Android 组件行为 | 不是真实设备，需理解 shadow 边界 |
| Instrumentation Test | Android 设备/模拟器 | Framework、组件集成、真实运行时行为 | 慢、环境成本高 |
| Compose UI Test | 通常设备或配置的 Android 测试环境 | 语义树、交互、状态呈现 | 不应替代业务层单元测试 |
| Screenshot Test | 项目指定环境 | UI 视觉回归 | 易受字体、密度、系统版本影响 |
| Contract/Integration Test | 取决于架构 | 模块边界、序列化、数据流 | 需要稳定测试依赖 |

## 3. Test、Fake、Mock 与真实依赖

- Fake：轻量、可控的替代实现，适合验证业务逻辑和状态变化。
- Mock：记录/约束交互行为，适合验证协作协议，但不应让测试过度依赖内部调用细节。
- Stub：返回预设结果。
- 真实依赖：数据库、网络或设备集成测试中使用真实实现，通常需要隔离数据和环境。

测试名称必须准确反映测试范围。Fake Repository 测试不能称为 Hilt graph integration test。

## 4. Gradle 任务与证据

常见任务名依模块和变体变化：
```bash
./gradlew tasks --all
./gradlew testDebugUnitTest
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
./gradlew :app:compileDebugAndroidTestKotlin
./gradlew :app:lintDebug
```

compileDebugAndroidTestKotlin 证明测试源代码编译；connectedDebugAndroidTest 才会尝试在设备运行测试。查看 build/reports/tests/ 和 build/test-results/ 下的实际报告。

## 5. CI 分层建议

**PR 快速门禁**：文档校验、编译、JVM 测试、必要 Lint。  
**PR 设备门禁**：关键 Instrumentation/Compose 测试；若成本高，应明确哪些是必需检查，不能把未执行标为通过。  
**Nightly**：更广设备/API 矩阵、较慢集成测试、稳定性观察。  
**Release**：Release 构建、R8、签名验证、产物检查。

## 6. Flaky Test 治理

偶发失败常见来源：依赖真实时间、线程调度、网络、动画、异步等待、共享状态、设备资源和测试顺序。优先修复不确定性：使用测试时钟、Idling/同步机制、隔离数据、稳定 selector、可控 fake 和明确等待条件。重试只能缓解偶发性，不能代替根因修复。

## 7. 覆盖率不是质量结论

覆盖率只说明执行过哪些代码路径，不证明断言有效。关注关键行为、边界条件、错误路径、并发/取消和回归风险。对关键模块结合覆盖率与人工测试设计审查。

## 8. 验收练习

选一个 ViewModel 或 Repository：为正常、空数据、异常、取消、重复请求设计测试。标注每个测试类型、运行环境、命令和报告位置，并说明为什么不把全部测试放到模拟器。
