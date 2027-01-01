> Android Modern · 案例 21 · 进阶
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 21：Credential Manager 与 Passkeys

### 目标与安全边界
把登录页面从“自己管理密码/拼接第三方登录 SDK”升级为统一凭据入口。Credential Manager 可以整合 Passkeys、密码和联合身份登录体验；它不替代业务服务器的身份验证，也不意味着客户端收到凭据后就可以自行认定登录成功。

### 核心模型
1. Android 客户端向服务器请求一次性 challenge / 创建选项。
2. 客户端通过 Jetpack Credential Manager 展示系统凭据选择 UI。
3. 用户完成设备验证后，客户端获得凭据响应。
4. 客户端把响应发送给业务服务器。
5. 服务器验证 challenge、RP ID、签名、origin/关联关系及凭据状态，成功后签发应用自己的会话。
6. 登出时清理应用会话，并按需要通知 Credential Manager 清除凭据状态。

### 客户端结构
建议拆分：
- AuthRepository：协调服务端 challenge、凭据请求与会话交换。
- CredentialClient：封装 Credential Manager，避免 ViewModel 直接依赖平台 UI API。
- AuthUiState：Loading、SignedIn、SignedOut、RecoverableError 等不可变状态。
- SessionStore：安全保存短期会话材料；不要保存用户密码或私钥。

### 教学代码骨架
以下仅表示调用边界；请求选项必须由服务端返回，不能在客户端硬编码 challenge：

```kotlin
suspend fun signInWithPasskey(
    activity: Activity,
    requestJsonFromServer: String
): AuthResult {
    val request = GetCredentialRequest(
        listOf(
            GetPublicKeyCredentialOption(
                requestJson = requestJsonFromServer
            )
        )
    )
    val result = credentialManager.getCredential(
        context = activity,
        request = request
    )
    val credential = result.credential as? PublicKeyCredential
        ?: return AuthResult.UnsupportedCredential
    return authRepository.verifyWithServer(credential.authenticationResponseJson)
}
```

具体构造参数、异常类型和支持的选项应以当前使用的 androidx.credentials 版本 API Reference 为准；上面的函数是架构示意，不是可直接复制的完整工程实现。

### 服务端绝不能省略
- challenge 必须由服务端生成、短时有效且只能使用一次。
- 校验 RP ID、origin、签名、credential ID、用户绑定和计数器/凭据状态。
- 注册和认证分别实现完整验证流程。
- 不信任客户端传回的用户名、显示名称或“成功”标志。
- 使用成熟 WebAuthn/FIDO 服务端库，不自行实现密码学验签细节。

### 测试与验收
- 有凭据、无凭据、用户取消、网络失败、challenge 过期、重复 challenge、服务器拒绝签名等路径。
- 兼容传统登录的渐进迁移路径仍然可用。
- 登出后再次进入登录页，不应错误地沿用上一次的凭据优先级。
- 日志不包含完整 credential JSON、challenge、访问令牌或敏感个人信息。

### 常见错误
- 把 Credential Manager 的 UI 成功等同于业务登录成功。
- 客户端自己生成 challenge 或自行验证签名。
- 把 Passkey 私钥或完整凭据响应写入普通偏好设置/日志。
- 没有保留用户取消和旧设备兼容路径。
- 自己拼接 Sign in with Google、密码和 Passkey 多套选择 UI，导致体验割裂。

### 练习与小测验
先画出“客户端—Credential Manager—凭据提供方—业务服务器”的时序图，再实现 Repository 接口与 Fake 测试。**小测验：** 为什么服务器必须验证 challenge 和签名，而不能相信客户端返回的认证结果？

---

---

[上一案例](../20-edge-to-edge-window-insets-predictive-back/README.md) · [下一案例](../22-photo-picker-minimal-permissions/README.md)
