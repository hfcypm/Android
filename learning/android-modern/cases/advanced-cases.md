# Android 现代化进阶案例 20–22

> 本组补齐 Android 15/16 时代对真实应用影响较大的平台能力。案例是教学设计与代码骨架，不代表已集成进可运行 App。开始实作前，先核对项目 compileSdk/targetSdk、AndroidX 版本和官方迁移说明。

## 案例 20：Edge-to-edge、WindowInsets 与 Predictive Back

### 目标与旧方案对比
旧页面常把状态栏/导航栏当作系统预留的固定区域，依赖默认窗口布局；现代 Android 要求应用正确处理内容绘制到系统栏背后的情况，并让返回手势能预览返回结果。不要用固定 dp 顶部间距或全局给根布局加 padding 来“修复”所有页面。

### 核心模型
- Window 是绘制边界；Insets 描述系统栏、显示缺口、IME 和手势区域。
- 背景可以延伸到系统栏后面；可点击控件与重要文本必须避开遮挡区域。
- Insets 应由明确的 UI 容器消费/分发，避免父子重复叠加。
- Predictive Back 是可取消的手势过程；用户未完成手势时不能提前执行最终返回动作。

### View 系列实施
1. 在 Activity 启用 edge-to-edge（根据项目 AndroidX Core 版本选用官方推荐 API）。
2. 根容器负责系统栏 Insets；滚动内容、顶部栏、底部操作区分别明确 padding/margin 归属。
3. 对 IME 使用独立 Insets 类型，验证输入框聚焦、键盘弹出和收起。
4. 移除拦截 KEYCODE_BACK / 旧式 onBackPressed() 的自定义返回逻辑，优先使用 AndroidX OnBackPressedDispatcher。
5. 只有确实需要自定义返回行为时才注册 callback；callback 的 enabled 状态应来自可观察 UI 状态。

```kotlin
ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
    val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
    view.updatePadding(
        left = bars.left,
        top = bars.top,
        right = bars.right,
        bottom = bars.bottom
    )
    insets
}
```

> 示例展示 Insets 的读取方式。真实页面不要不加判断地把所有 Insets 都加到根布局；应按页面结构决定由哪个容器处理，避免重复 padding。

### Compose 实施
- 使用 WindowInsets / Material 组件提供的 inset 支持。
- 明确 Scaffold 的 innerPadding 是否已应用，不要再次叠加同一系统栏 Insets。
- 自定义手势动画时评估 PredictiveBackHandler；普通返回优先使用导航框架默认处理。

### 测试与验收
- Android 15+、手势导航、三键导航分别检查。
- 状态栏透明/对比度、刘海屏、横屏、底部导航、输入法弹出均无控件遮挡。
- 从详情页侧滑返回时预览正确；中途取消手势时页面状态不变。
- 页面退出、Dialog、WebView、嵌套导航各自只处理自己负责的返回行为。

### 常见错误
- 根布局和子布局重复消费同一 Insets。
- 把状态栏高度写死为 24dp。
- 为记录埋点而消费返回事件，导致系统动画失效。
- 手势刚开始就清空表单或提交业务操作。
- 只在模拟器默认导航模式下验收。

### 练习与小测验
给一个旧 Fragment 页面增加沉浸式顶部图片、固定底部购买按钮和输入框。分别说明背景绘制区域、可点击区域、IME 区域由谁处理。**小测验：** Predictive Back 手势被用户取消时，哪些状态绝不能已经发生不可逆改变？

---

## 案例 21：Credential Manager 与 Passkeys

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

## 案例 22：Photo Picker 与最小权限设计

### 目标与旧方案对比
旧应用常为选择一张头像或上传几张图片就申请整个媒体库读取权限。现代 Android 应优先使用系统 Photo Picker，让用户只选择要分享给应用的媒体，不为一次性选择场景申请宽泛权限。

### 核心模型
- 能用系统 Picker 完成的选择任务，不要先申请全库读取权限。
- URI 是访问资源的句柄，不是文件路径；不要假设可以直接转换为真实磁盘路径。
- 临时授权与持久授权不同；后台稍后上传时，必须确认 URI 授权生命周期满足业务需要。
- 仅在确有媒体库浏览、批量管理等需求时，才评估对应版本的媒体权限。

### Compose / Activity Result 实施
```kotlin
val picker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
) { uri ->
    viewModel.onPhotoSelected(uri)
}

Button(onClick = {
    picker.launch(
        PickVisualMediaRequest(
            ActivityResultContracts.PickVisualMedia.ImageOnly
        )
    )
}) {
    Text("选择头像")
}
```

Fragment/View 系列使用 Activity Result API 的对应注册方式。把 URI 交给数据层处理，不要让 ViewModel 保存 Activity 或 Launcher。

### 数据层处理
1. 接收 content URI。
2. 通过 ContentResolver 查询 MIME type / display name（允许缺失）。
3. 使用流读取内容，不依赖历史路径字段。
4. 先检查大小、格式和业务限制，再上传。
5. 若需要延迟任务，评估持久化 URI 授权或把文件安全复制到应用私有目录。
6. 上传任务使用 WorkManager 时，明确文件保留、重试和清理策略。

### 测试与验收
- 用户取消选择、只选一张、选择多张、文件不可读、MIME 缺失、大文件和上传失败。
- Android 不同版本、不同媒体提供方和云端媒体 URI 均可处理。
- 选择头像不触发全媒体库权限弹窗。
- 后台上传在进程重启后仍能按设计完成，或清楚提示用户重新选择。

### 常见错误
- 把 URI 当作本地文件路径。
- 为了头像选择申请全部照片/视频权限。
- 假设 URI 永远可读，或没有处理授权失效。
- 把图片字节数组长期放进 SavedStateHandle。
- 未限制图片尺寸，导致 OOM 或上传耗时过长。

### 练习与小测验
实现头像选择、预览、压缩、上传和失败重试。分别列出 Picker、ContentResolver、应用私有文件和 WorkManager 的职责。**小测验：** 为什么 content URI 不等于一个可以随意访问的本地文件路径？

---

## 进阶组毕业标准
| 案例 | 必须交付 |
|---|---|
| 20 | Insets 分工图、手势返回测试记录、取消手势无副作用 |
| 21 | 客户端与服务端时序图、Fake Repository 测试、安全边界清单 |
| 22 | URI 处理封装、权限最小化说明、后台上传生命周期测试 |

## 官方资料
- [Edge-to-edge for Views](https://developer.android.com/develop/ui/views/layout/edge-to-edge)
- [Predictive Back](https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture)
- [Credential Manager](https://developer.android.com/identity/sign-in/credential-manager)
- [Passkeys relying-party guide](https://developers.google.com/identity/passkeys/developer-guides)
- [Photo Picker](https://developer.android.com/training/data-storage/shared/photopicker)
