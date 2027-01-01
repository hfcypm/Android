# Android CI/CD 发布流水线

## 1. 发布流水线目标

发布流程要保证产物可追溯、签名安全、版本明确、质量门禁完整，并能在失败时停止或回滚。CI 绿色不是发布成功的同义词。

## 2. Debug 与 Release

Debug 常用于开发验证；Release 可能启用 R8、资源压缩、不同 BuildConfig、签名和渠道配置。必须对 Release 变体执行构建和测试策略，不能只凭 Debug 结果推断 Release 正常。

## 3. APK 与 AAB

- APK：可直接安装的 Android 包。
- AAB：提交给 Google Play 的发布格式，由商店按设备生成 APK。
- 选择产物应符合分发渠道；不要把 AAB 当作可直接安装的 APK。

## 4. 签名与密钥管理

Keystore、alias、store password、key password 均为敏感信息。使用 GitHub Environment Secrets 或外部密钥管理服务；不要提交仓库、上传普通 Artifact 或打印到日志。生产发布 Job 应受审批保护，并与 PR 验证 Job 分离。

## 5. R8 与 mapping

Release 开启 R8/资源压缩时，检查构建结果和必要测试。mapping 文件用于反混淆崩溃堆栈，必须按版本安全归档，并限制访问。mapping 与发布版本建立一一对应关系；丢失后可能无法准确还原堆栈。

## 6. 版本与 Tag

使用明确的版本策略，例如语义化版本或项目约定的 versionCode/versionName。Tag 应指向已验证提交；发布说明记录源码 SHA、版本、产物摘要和变更范围。不要只依赖可变分支名称追溯产物。

## 7. 推荐阶段

1. PR：测试、Lint、Debug/Release 构建。
2. main：生成候选构建产物并上传。
3. Tag：验证 Tag 指向与版本号。
4. Protected Environment：审批后注入签名凭据。
5. Sign & Publish：签名、校验、发布到目标分发渠道。
6. Post-release：验证版本、下载、签名、崩溃和分发状态。

## 8. 发布失败与回滚

发布失败先判断产物是否已上传、是否已分发、是否可撤回。回滚可能是停止 rollout、恢复上一版本或发布修复版本；移动端用户已安装的版本无法简单“服务器回滚”。提前设计版本兼容、数据库迁移和服务端 API 向后兼容策略。

## 9. 练习与验收

在不使用真实生产密钥的练习分支中构建 Release、生成校验和、上传 Artifact。验收需说明产物类型、SHA、版本、签名状态、mapping 归档位置和审批边界。
