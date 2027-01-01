> Android Modern · 案例 22 · 进阶
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 22：Photo Picker 与最小权限设计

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

---

[上一案例](../21-credential-manager-passkeys/README.md) · [案例目录](../README.md)
