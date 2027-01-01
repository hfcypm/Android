> Android Modern · 案例 21 · 平台进阶
>
> **内容状态：Guide（详细讲义）**。Credential Manager API 会演进，客户端/服务端协议必须遵循当前 Android 与 WebAuthn 官方规范。

# 案例 21：Credential Manager 与 Passkeys

## 0. 学习目标

理解 Credential Manager 是 Android 凭据选择与管理的统一入口，Passkey 是基于公钥密码学的凭据。掌握客户端与服务端职责边界，避免把“系统凭据 UI 成功”误认为“业务登录成功”。

## 1. 传统密码登录的问题

密码需要用户记忆和输入，容易被钓鱼、重复使用或泄露。Passkey 使用公钥密码学：
- 注册时，设备/凭据提供方创建密钥对。
- 私钥由凭据提供方安全保存，通常不会交给业务服务器。
- 服务端保存公钥凭据记录。
- 登录时，服务端发 challenge，客户端使用私钥签名。
- 服务端验证签名与 challenge，确认持有对应私钥。

Credential Manager 将 Passkeys、密码和联合身份凭据等体验整合到 Android 系统凭据入口。

## 2. 认证时序

~~~mermaid
sequenceDiagram
  participant App as Android App
  participant Server as Business Server
  participant CM as Credential Manager
  participant Provider as Passkey Provider
  App->>Server: 请求一次性 challenge / request options
  Server-->>App: challenge 与 WebAuthn options
  App->>CM: 发起 GetCredentialRequest
  CM->>Provider: 展示可用凭据
  Provider-->>CM: 用户验证后签名响应
  CM-->>App: PublicKeyCredential response
  App->>Server: 发送认证响应
  Server->>Server: 验证 challenge、签名、RP ID、origin
  Server-->>App: 签发应用会话或拒绝
~~~

服务器必须验证 challenge、签名、RP ID、origin、credential ID、用户绑定和凭据状态。客户端不能自行验证后宣布业务登录成功。

## 3. 客户端分层

建议拆分：
- AuthRepository：协调服务端 challenge、凭据请求和会话交换。
- CredentialClient：封装 Credential Manager，避免 ViewModel 直接依赖 Activity UI API。
- AuthUiState：Loading、SignedIn、SignedOut、RecoverableError。
- SessionStore：按安全策略保存应用短期会话材料；不保存密码或 Passkey 私钥。

Activity/Fragment 是触发系统凭据 UI 的合适宿主。ViewModel 不应持有 Activity。

## 4. 客户端调用边界示意

~~~kotlin
suspend fun requestPasskeyCredential(
    activity: Activity,
    requestJsonFromServer: String
): PublicKeyCredential {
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
    return result.credential as? PublicKeyCredential
        ?: throw IllegalStateException("Unsupported credential type")
}
~~~

此为调用边界示意，不是完整可编译工程：CredentialManager 的创建、异常映射、依赖版本、请求 JSON 和凭据类型处理应按当前 androidx.credentials API Reference 补全。requestJson 必须来自服务端，不能在客户端硬编码 challenge。

## 5. 服务端安全边界

注册与认证是两套不同流程。服务端至少要：
- 生成高熵、短时有效、一次性 challenge，并绑定当前会话/用户操作。
- 校验 challenge 未使用、未过期且与本次请求匹配。
- 校验 RP ID、origin、签名和 credential ID。
- 注册时验证 attestation/credential 创建响应所需字段。
- 认证时根据已登记公钥验证 assertion 签名。
- 维护凭据与用户关系、凭据撤销状态及必要计数器/风险信号。
- 使用成熟 WebAuthn/FIDO 服务端库，不自行实现密码学验签。
- 认证成功后由服务器签发应用会话；客户端不能自己构造已登录状态。

具体校验要求应遵循所用 WebAuthn 规范与服务端库版本，不要只检查客户端返回的 success 字段。

## 6. 用户取消与降级路径

必须处理：
- 用户取消系统选择。
- 设备没有可用 Passkey。
- 凭据提供方不可用。
- 网络失败或 challenge 过期。
- 服务器拒绝签名。
- 用户需要传统登录或恢复账号。

用户取消不一定是系统错误，不应每次都弹红色错误提示。保留合理的密码/联合登录迁移路径，直到产品确认覆盖面和账号恢复策略。

## 7. 常见错误

- 把 Credential Manager UI 成功等同于业务登录成功。
- 客户端自行生成 challenge 或自行验证签名。
- 把 Passkey 私钥或完整 credential JSON 写入普通偏好设置/日志。
- 没有处理 challenge 重放和过期。
- 把 Activity 传进 ViewModel 长期持有。
- 没有账号恢复和旧设备兼容路径。
- 将用户名/显示名当作身份验证凭据。
- 把认证响应、Token、challenge 输出到日志或崩溃报告。

## 8. 测试与验收

- 正常注册、正常认证。
- 无凭据、用户取消、设备不支持。
- challenge 过期、重复使用、错误 RP ID/origin。
- 签名被篡改、credential ID 不匹配。
- 服务端拒绝和网络中断。
- 登出后会话清理，再次登录能重新选择凭据。
- 日志不包含敏感认证材料。

## 9. 实操路线

1. 先画客户端—Credential Manager—凭据提供方—服务器时序图。
2. 定义 AuthRepository 与 CredentialClient 接口。
3. 使用 Fake CredentialClient 测试 ViewModel。
4. 在测试环境接入服务端 challenge。
5. 集成 Credential Manager。
6. 由服务器完成 WebAuthn 验证并签发会话。
7. 补用户取消、无凭据和传统登录降级路径。

## 10. 验收与练习

- [ ] 能解释 Passkey 公钥/私钥工作方式。
- [ ] 能区分 Credential Manager 与业务服务器职责。
- [ ] challenge 由服务端生成且一次性有效。
- [ ] 服务端验证签名、RP ID、origin 和 credential。
- [ ] 用户取消、网络失败和无凭据有明确体验。
- [ ] 敏感认证数据不写入日志。

练习：只实现客户端接口层与 Fake 测试，再接测试服务器。思考：为什么 Android 系统显示了用户成功选择 Passkey，服务器仍然必须重新验证整个认证响应？

[上一案例](../20-edge-to-edge-window-insets-predictive-back/README.md) · [下一案例](../22-photo-picker-minimal-permissions/README.md)


## 12. Sample Lab：Credential Manager 与 Passkeys

首页点击 `21 Passkeys`。页面接收服务器生成的 WebAuthn request JSON，交给 Credential Manager 的 GetPublicKeyCredentialOption；成功时展示 authenticationResponseJson，应用必须将其发回依赖方服务器验证 challenge、origin、RP ID、签名和用户状态。

此示例不生成伪造 challenge，也不内置生产凭据。需要真实后端、正确配置的 relying party domain / Digital Asset Links，以及设备上可用的 passkey。没有这些条件时，API 返回错误是预期结果。不要把客户端返回成功当作登录已验证。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
客户端从服务端取得一次性 WebAuthn request JSON，调用 Credential Manager 获取凭据响应，再将 response 原样交回服务端验证。

### Complete
补齐取消/无凭据/Provider 不可用/网络失败/challenge 过期/服务端拒绝路径；服务端验证 challenge、签名、RP ID、origin、credential ID 与用户绑定。客户端不能自行宣布业务登录成功。

### Wrong → Fixed：把 Credential Manager 成功当作登录成功
**触发：** 系统凭据 UI 返回 PublicKeyCredential。**错误：** 客户端直接设置 SignedIn，而未让依赖方服务器验证响应。**根因：** 混淆“用户完成本地凭据操作”和“服务器确认身份”。**修复：** 将 authenticationResponseJson 发回服务端，由成熟 WebAuthn 库验证 challenge、签名、RP ID、origin 与凭据状态，成功后由服务器签发会话。**防回归：** Fake 服务端测试拒绝过期/重复 challenge、错误签名和 origin；设备测试覆盖取消和无凭据。

### 测试与实验
入口：Sample Lab「21 Passkeys」。自动化：当前请求输入校验单元测试只覆盖客户端输入边界，不验证真实 WebAuthn 服务端认证。手工需要测试 RP 服务端、Digital Asset Links、凭据提供方和真实设备。重置：服务端废弃 challenge 并重新请求。禁止将客户端返回 JSON 或系统 UI 成功写成认证通过证据。
