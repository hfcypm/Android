# CI Workflow 安全与权限设计

## 1. 威胁模型

CI 会检出代码、运行构建脚本、执行测试，并可能持有仓库写权限、发布凭据或云端访问权。PR 中的代码、Gradle 插件、测试脚本和依赖都可能在 Runner 上执行，因此要把 CI 看成一个执行不可信代码的自动化系统。

需要保护的资产：仓库写权限、发布 Token、签名密钥、云资源、Artifact、依赖供应链和构建环境。

## 2. pull_request 与 pull_request_target

- pull_request 通常在 PR 合并候选代码上下文中执行；来自 Fork 的 PR 默认不会获得仓库 Secrets，GITHUB_TOKEN 权限也受限制。
- pull_request_target 在 base 仓库上下文中运行，可能拥有更高权限和 Secrets。**不要 checkout 并执行不可信 PR head 的代码**，否则攻击者可借此窃取凭据或写入仓库。

需要评论、打标签等高权限操作时，将“读取/执行 PR 代码”和“对 PR 执行受信任写操作”拆成独立流程；严格校验事件来源、权限和输入。

## 3. GITHUB_TOKEN 与最小权限

在 Workflow 或 Job 层声明 permissions。只读检查通常从 contents: read 开始。需要写 PR 评论、创建 Release 或发布包的 Job 才授予对应最小权限。避免全局 write-all。

```yaml
permissions:
  contents: read
jobs:
  publish:
    permissions:
      contents: write
```

把写权限限制在最小 Job，避免测试脚本或第三方依赖意外获得它。

## 4. Secrets 生命周期

- 使用 Repository、Organization 或 Environment Secrets。
- 生产密钥尽量只绑定受保护 Environment。
- 不 echo、不写入日志、不作为可被不可信脚本读取的参数。
- 不把 Secret 放入缓存、Artifact、构建日志或测试快照。
- 一旦怀疑泄漏，立即撤销/轮换；仅删除当前文件不够，Git 历史和日志可能仍留有副本。

## 5. OIDC

OIDC 可让 Workflow 向云提供商申请短期身份凭证，避免长期保存云访问密钥。需明确配置 id-token: write，并在云端限制 issuer、subject、repository、branch 或 Environment 条件。该权限只给确实需要 OIDC 的 Job。

## 6. 第三方 Action 与供应链

- 优先使用官方或可信维护者 Action。
- 高安全要求下将 uses 固定到完整 commit SHA，并通过 Dependabot 或人工流程更新。
- 审查 Action 的权限、脚本和依赖。
- 不运行 PR 提供的未审查脚本来处理 Secrets。
- 依赖锁定和校验见 [依赖与构建安全](ci-gradle-performance.md)。

## 7. 安全检查清单

- [ ] 默认 permissions 最小化。
- [ ] Fork PR 不接触私密凭据。
- [ ] pull_request_target 不执行不可信 head。
- [ ] 发布密钥只在受保护环境可用。
- [ ] 第三方 Action 来源和版本可追溯。
- [ ] Artifact/Cache 不包含凭据。
- [ ] 泄漏后有撤销和轮换流程。
- [ ] 高权限操作与不可信构建步骤隔离。

## 8. 练习

检查仓库所有 Workflow：列出每个触发器、Token 权限、Secrets 使用点、第三方 Action 和写操作。对每个权限回答“哪个步骤必须要它？能否缩小到单个 Job？”。
