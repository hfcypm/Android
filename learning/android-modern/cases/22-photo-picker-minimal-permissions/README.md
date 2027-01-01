> Android Modern · 案例 22 · 平台进阶
>
> **内容状态：Guide（详细讲义）**。Photo Picker 与 Activity Result API 应按目标 Android 版本和 AndroidX Activity 版本验证。

# 案例 22：Photo Picker 与最小权限设计

## 0. 学习目标

理解 Android 权限设计从“先申请整个媒体库”转向“只访问用户明确选择的内容”。掌握系统 Photo Picker、Activity Result API、content URI、ContentResolver、临时/持久授权和后台上传文件生命周期。

## 1. 最小权限原则

如果用户只是选择一张头像或几张图片上传，优先使用系统 Photo Picker。应用不需要因此获得整个照片/视频库读取权限。

只有产品确实需要自建媒体库浏览、批量管理或持续访问全部媒体时，才评估对应 Android 版本的媒体权限。权限应与真实功能相匹配，而不是为了省事提前申请。

## 2. Compose 选择单张图片

~~~kotlin
val picker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
) { uri ->
    if (uri != null) {
        viewModel.onPhotoSelected(uri)
    }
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
~~~

用户取消时回调 uri 为 null。Fragment/View 页面可通过 registerForActivityResult 使用相同 Activity Result 合约。Launcher 属于 UI/Activity Result 生命周期，不要让 ViewModel 持有 Launcher 或 Activity。

## 3. URI 不是文件路径

content:// URI 是内容提供方暴露的资源句柄，不是 /storage/... 这样的文件路径。不要尝试从 URI 字符串截取真实路径，也不要假设所有提供方都能返回 DATA 列。

使用 ContentResolver：
- getType(uri) 查询 MIME type（可能为空）。
- query(uri, projection, ...) 查询 DISPLAY_NAME、SIZE 等元数据（可能缺失）。
- openInputStream(uri) 或 openFileDescriptor 读取内容。
- 对读取失败、授权失效和提供方异常做好处理。

## 4. 文件处理边界

推荐流程：
1. 接收 URI。
2. 查询 MIME type、文件名、大小（允许缺失）。
3. 根据业务限制检查格式和大小。
4. 通过流读取并进行必要压缩/缩放。
5. 上传或复制到应用私有目录。
6. 释放流和临时文件。
7. 记录可恢复任务所需的最小信息。

不要把大图片字节数组放进 SavedStateHandle 或 Bundle。预览 UI 可使用图片加载库处理 URI，但数据层仍需处理读取失败。

## 5. 临时授权与持久授权

Picker 返回的 URI 授权通常有明确生命周期。若用户选择后立即上传，短时读取通常足够；如果要在稍后由 WorkManager 后台上传，必须评估 URI 授权能否持续到任务执行时。

可选策略：
- 对合约支持的 URI 获取持久读取授权（确认该 URI/provider 允许）。
- 立即把文件复制到应用私有目录，再由 Worker 读取。
- 如果无法安全持久化访问，提示用户稍后重新选择。

复制文件需要控制空间、命名、清理、加密与账号归属，不能无限期堆积缓存。

## 6. MIME、大小与安全检查

- MIME type 不一定可靠，必要时检查实际内容格式。
- 文件名可能为空、重复或包含特殊字符。
- 不信任文件扩展名作为唯一格式依据。
- 限制图片最大像素/字节数，避免 OOM。
- 上传前做压缩/缩放，但保留原图是否需要由产品决定。
- 对服务端上传也要验证文件类型、大小和内容，不能只靠客户端。

## 7. 多选与平台兼容

多选使用 PickMultipleVisualMedia，并设置合理最大数量。系统 Picker 在不同 Android 版本上可能有系统组件或兼容回退实现；不要硬编码某一个系统 UI 截图作为唯一验收标准。

## 8. 常见错误

- 把 URI 当成本地文件路径。
- 为头像选择申请全部照片/视频权限。
- 假设 URI 永远可读。
- 后台上传没有处理授权生命周期。
- 把图片字节数组塞入 SavedStateHandle。
- 未限制图片大小导致 OOM 或上传耗时过长。
- 只信任扩展名或客户端 MIME。
- Worker 执行后不清理私有临时文件。

## 9. 测试矩阵

- 用户取消选择。
- 选择一张、多张图片。
- MIME 缺失或未知。
- 文件不可读、授权失效。
- 大文件、超高分辨率图片。
- 云端媒体 URI、不同媒体提供方。
- 上传中断、重试、进程重启。
- 不出现全媒体库权限弹窗。

## 10. 实操步骤

1. 实现头像 Photo Picker。
2. 预览所选 URI。
3. 使用 ContentResolver 获取 MIME/文件名/大小。
4. 将图片流复制到受控的应用私有临时目录。
5. 交由 Repository 上传。
6. 失败时提供重试，成功后清理临时文件。
7. 若使用 WorkManager，测试进程重启后的文件可读性和清理策略。

## 11. Java 项目迁移

Activity Result API 同样可用于 Java Activity/Fragment。可以先把旧的 READ_EXTERNAL_STORAGE/READ_MEDIA_IMAGES 选择流程替换为系统 Picker；只有仍有完整媒体库浏览需求的功能保留相应权限。

## 12. 验收与练习

- [ ] 选择头像不触发全媒体库权限弹窗。
- [ ] 正确使用 content URI 和 ContentResolver。
- [ ] 处理取消、授权失效和 MIME 缺失。
- [ ] 大图处理有大小/像素限制。
- [ ] 后台上传的文件授权或私有副本策略明确。
- [ ] 上传成功/失败后有临时文件清理策略。

练习：实现头像选择、预览、压缩、上传和失败重试。分别说明 Picker、ContentResolver、应用私有文件与 WorkManager 的职责。

思考：为什么 content URI 不等于一个可以随意访问的本地文件路径？如果应用进程重启后仍要上传，应该保存 URI、持久授权还是私有文件副本？

[上一案例](../21-credential-manager-passkeys/README.md) · [案例目录](../README.md)


## 12. Sample Lab：Photo Picker 与最小权限

首页点击 `22 Picker`，可以选择单张或最多五张图片；可点击 Read selected image stream，通过 ContentResolver.openInputStream 在 IO Dispatcher 读取少量字节，避免把 URI 当文件路径或在主线程读取。使用 Activity Result 的 PickVisualMedia / PickMultipleVisualMedia；示例没有申请 READ_MEDIA_IMAGES 或 READ_EXTERNAL_STORAGE。

自动化：`PhotoSelectionValidatorTest` 使用 Robolectric 验证 content URI、image MIME、null 和非 content URI 边界；执行 `gradle :app:testDebugUnitTest`。设备验收仍需选择图片、取消选择、从系统返回，并确认真实 Provider 授权与 ContentResolver 读取行为。若业务要长期后台读取，需根据系统版本与 Picker 返回的授权能力评估是否持久化 URI 权限；不要为了展示图片而默认申请整个媒体库权限。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
通过 PickVisualMedia/PickMultipleVisualMedia 获取 content URI；用 ContentResolver 打开流读取内容，不把 URI 当文件路径，也不申请全媒体库权限。

### Complete
补齐取消、MIME 缺失、不可读 URI、大文件、授权生命周期、后台上传副本策略与临时文件清理。若后台任务需要长期读取，明确持久授权或复制到应用私有目录的选择。

### Wrong → Fixed：把 content URI 当成本地文件路径
**触发：** Picker 返回 content:// URI。**错误：** 从 URI 字符串截取 /storage 路径或查询 DATA 列。**根因：** 将 ContentProvider 资源句柄误认为文件系统路径。**修复：** 通过 ContentResolver.getType/query/openInputStream 读取；处理元数据缺失与授权失效。后台上传前评估持久授权或复制到应用私有目录。**防回归：** 测试取消、可读 URI、读取失败和 MIME 缺失；设备手工验证不同 Picker provider。

### 测试与实验
入口：Sample Lab「22 Picker」。当前自动化证据以 URI 解析/状态逻辑测试为准；设备选择、取消与授权行为仍需手工验收。确认 Manifest 未申请 READ_MEDIA_IMAGES/READ_EXTERNAL_STORAGE。重置：清除当前选择并重新打开 Picker。测试不证明任意 provider 的 URI 都可长期访问。
