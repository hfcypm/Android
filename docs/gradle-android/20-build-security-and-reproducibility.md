# 20. 构建安全、可复现构建与供应链治理

> 目标：建立从源码、工具链、依赖、CI 到发布产物的信任链，让构建可追溯、可审计并降低供应链风险。

## 1. 可复现构建的含义

可复现构建的目标是：在定义清晰且受控的输入条件下，构建结果能够重复得到一致或可解释的输出。它不仅是“本地和 CI 都能编译”。

影响可复现性的因素包括：
- 工具链和依赖版本。
- 依赖制品校验。
- 环境变量和系统属性。
- 时间戳、随机数和文件顺序。
- 绝对路径进入产物。
- 外部网络实时数据。
- 构建脚本中的隐式机器状态。

## 2. 固定构建输入

- 提交 Gradle Wrapper。
- 固定 Gradle、AGP、KGP 等插件版本。
- 使用 Version Catalog 管理声明版本。
- 在合适的 Configuration 上启用 Dependency Locking。
- 使用 Dependency Verification 校验制品。
- 统一 CI 和开发环境 JDK/SDK。
- 记录 Git Commit 和构建参数。

锁版本和校验制品解决不同问题：锁定解析选择不代表下载内容可信；checksum 匹配也不代表版本选择合理。

## 3. Wrapper 与依赖供应链

- 审查 Wrapper 脚本和 Gradle distribution URL。
- 高安全场景配置 distribution checksum。
- 限制插件和依赖仓库来源。
- 审查第三方插件和 GitHub Actions。
- 对 Action 固定可信 commit SHA，评估升级和安全公告。
- 不在构建脚本中执行来源不明的远程脚本。

## 4. Secret 与签名

- 使用 GitHub Secrets / Environments 或企业密钥服务。
- 采用最小权限。
- PR 验证任务不得读取生产签名密钥。
- 对发布环境启用审批和分支保护。
- 不打印环境变量、签名参数和令牌。
- 密钥轮换和撤销要有流程。

## 5. CI 权限与缓存信任

默认只授予必要权限，例如 PR 验证通常只需要读取仓库内容。发布 job 单独配置写入权限。来自 fork 的 PR 不应获得写入权限或生产 Secret。

远程 Build Cache 需要控制写权限：不可信构建不能覆盖可信分支的缓存条目。缓存不是可信来源本身，缓存命中仍需有正确的输入建模和访问控制。

## 6. 产物追踪与归档

建议每个正式产物关联：
- Git Commit SHA。
- Tag / Release 版本。
- Gradle / AGP / JDK 版本。
- Build Variant。
- 构建流水线编号。
- APK/AAB SHA-256。
- R8 mapping 文件。
- 测试和 Lint 报告。
- 依赖清单 / SBOM（如组织要求）。

mapping 文件属于敏感的诊断资产，应限制访问并与对应产物绑定归档。

## 7. SBOM 与漏洞治理

SBOM 描述产物包含的软件组件，便于追踪依赖风险和响应漏洞。它不能替代漏洞扫描、许可证审查和运行时风险评估。应明确生成时机、格式、归档位置和更新频率。

## 8. Release 安全检查表

- [ ] Release 从受保护分支或签名 Tag 构建。
- [ ] 工具链和依赖版本受控。
- [ ] 依赖校验通过。
- [ ] 测试、Lint 和 Release 构建通过。
- [ ] 签名密钥由受保护环境注入。
- [ ] 产物 SHA-256 已记录。
- [ ] mapping 与产物绑定归档。
- [ ] 产物、日志和 SBOM 有访问控制。
- [ ] 发布审批和回滚路径明确。

## 9. 实验与验收

1. 为练习工程启用依赖锁定。
2. 生成并审查依赖验证元数据。
3. 在 CI 中限制 permissions。
4. 将 Release Secret 放在受保护 Environment。
5. 为 APK 计算 SHA-256，并记录 Commit SHA、Variant 和 mapping 文件位置。
6. 设计一个最小 SBOM 归档流程。

**验收标准：** 能解释锁定、校验、Secret、缓存信任和产物追踪的区别，并能给出可审计的 Release 流程。
