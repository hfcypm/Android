# CI 实战 Lab：从空白 Workflow 到 Android 发布门禁

> 本 Lab 是动手课程。每个实验都在独立分支完成，避免把故意制造的失败提交到 main。

## 实验 0：认识当前仓库

打开 .github/workflows，记录每个 Workflow 的触发器、Runner、Job、权限和执行命令。输出一张流程图，并标记快速检查与慢速检查。

**验收**：能说明每个 Job 检查什么，以及哪些结果是合并门禁。

## 实验 1：最小 CI

新建 Workflow：pull_request 触发、checkout、设置 JDK、运行一个安全的 Gradle 任务。

**验收**：能从 PR Checks 找到 Run，并对应到当前 commit SHA。

## 实验 2：测试与报告

运行 JVM 测试，上传 JUnit XML 和 HTML 报告。故意让一条断言失败，观察日志和报告，再恢复。

**验收**：能指出失败测试、断言差异、报告文件与恢复提交。

## 实验 3：区分编译与执行

先编译 AndroidTest，再在模拟器执行 connectedDebugAndroidTest。记录两条命令的差异和环境依赖。

**验收**：能解释“测试代码编译成功”为什么不能证明设备测试通过。

## 实验 4：Artifact 与 Cache

上传一个构建产物；另一次运行配置 Gradle 缓存。比较下载产物与缓存命中的用途。

**验收**：不会把 Artifact 当 Cache，也不会把 cache hit 当成功证据。

## 实验 5：并行与依赖

将文档校验与 JVM 测试拆成两个独立 Job；仅在确实需要时通过 needs 串联。

**验收**：说明并行带来的时间收益与额外 Runner 成本。

## 实验 6：失败诊断

从历史 Run 选一次真实失败，记录首个根因、连锁错误、环境信息、本地复现命令和修复证据。

**验收**：不是只写“重跑通过”，而是说明为什么失败、为何修复有效。

## 实验 7：安全审计

审查 Workflow permissions、Secrets、Fork PR 触发器、第三方 Action 和 Artifact 路径。

**验收**：每项权限都有理由；没有让不可信 PR 代码读取发布凭据。

## 实验 8：构建性能

记录 Gradle 构建基线，比较依赖缓存、Build Cache、Configuration Cache 对不同任务的影响。

**验收**：记录工具链、机器、命令、重复次数和结果；不使用单次运行下结论。

## 实验 9：Release 草案

设计 Tag 触发的 Release 流程：Release 构建、签名凭据隔离、Artifact、审批、发布后验证。使用假密钥或无签名练习，不接入真实生产凭据。

**验收**：能说明产物来源、签名边界、mapping 保存和回滚策略。

## 实验记录模板

```text
实验编号：
分支 / Commit SHA：
修改文件：
触发事件：
Runner：
执行的命令：
预期结果：
实际结果：
失败日志/报告：
根因：
修复：
最终证据：
仍未覆盖的风险：
```

## 最终毕业标准

- 能从零写出一份最小 Workflow。
- 能解释触发器、Runner、Job、Step、needs 和权限。
- 能区分 JVM、Robolectric、Instrumentation 与 UI 测试。
- 能读取并上传测试报告。
- 能正确使用 Artifact 和 Cache。
- 能诊断环境失败、代码失败和 flaky test。
- 能设计最小权限和 Fork PR 安全边界。
- 能解释 Android Release、签名、AAB、R8 mapping。
- 能设计可复用 Workflow，并说明何时不应抽象。
