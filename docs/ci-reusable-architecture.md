# 可复用 CI 架构：Workflow、Composite Action 与模板

## 1. 何时抽象

当多个 Workflow 重复相同的 JDK 设置、依赖安装、测试或报告上传逻辑时，可以考虑抽象。不要为了“看起来高级”过早抽象；抽象后要明确输入、输出、权限、运行环境和版本兼容。

## 2. 三种复用方式

| 机制 | 复用粒度 | 适用情况 |
|---|---|---|
| Reusable Workflow | Job/整条流程 | 多仓库或多流水线共享完整 CI 任务 |
| Composite Action | Step 序列 | 复用一组安装、配置或报告步骤 |
| YAML Anchor / 普通脚本 | 配置片段/命令 | 简单重复配置或项目本地逻辑，注意平台支持范围 |

## 3. Reusable Workflow

通过 workflow_call 定义输入、Secrets 和输出，由调用方使用 jobs.<id>.uses 调用。调用方与被调用方权限关系必须明确；不要假设调用方所有权限自动安全继承。

## 4. Composite Action

通常放在 action.yml 所在目录，声明 inputs、outputs 和 runs.using: composite。内部每个 run step 要声明 shell。Composite Action 不会自动提供独立 Runner；它运行在调用它的 Job 环境中。

## 5. 版本化与兼容

共享 Workflow/Action 应使用不可变或受控版本引用，记录 breaking change，提供迁移说明。跨仓库共享时优先固定版本 Tag 或 SHA，并建立升级节奏。

## 6. Android 多模块组织

可按职责拆分：
- docs：文档和结构校验。
- unit：JVM 测试。
- android-build：变体构建和 Lint。
- device：模拟器/设备测试。
- kmp：macOS/iOS 目标测试。
- release：受保护的签名与发布。

只有真实依赖才用 needs；独立检查应并行。将慢速设备测试与快速反馈分开，但明确 required checks 的门禁范围。

## 7. 设计审查清单

- [ ] 复用边界清晰，不隐藏关键逻辑。
- [ ] inputs/outputs 有类型和默认值说明。
- [ ] permissions 最小化。
- [ ] Secrets 不在不可信步骤暴露。
- [ ] 版本引用可追溯。
- [ ] 失败日志仍可定位到具体执行命令。
- [ ] 调用方可在本地或测试仓库验证。
- [ ] 共享组件有兼容策略和变更记录。

## 8. 练习

将两个重复的只读检查步骤抽成 Composite Action，比较抽象前后的可读性；再设计一个 Reusable Workflow 接口草案，写明输入、输出和权限要求。
