# Android Modern 可运行案例实验室

- [统一交付与验收标准](case-standard.md)：定义每个 Case 的基础实现、完整实现、Wrong → Fixed、测试分级和独立入口要求。
- [24 Case 标准化差距审计](case-standardization-audit.md)：记录当前自动化/手工验证边界和分批改进顺序。
- [24 个课程案例技术深度讲解与代码审查手册](technical-deep-dive.md)：逐案例解释源码调用链、关键概念、错误模式和生产边界。

本目录对应的课程文档位于 `learning/android-modern/cases/`；可运行代码位于仓库根目录 `samples/android-modern/`。课程目录现有 24 个案例文档，其中 01–22 有 Sample 实现/平台演示，23–24 为 Guide-only；两者分开维护，不能把 Guide 计为 Sample。

## 当前实现范围

| 案例 | 可运行入口 | 重点 | 自动化验证 |
|---|---|---|---|
| 01 | Case 01 / 01J 按钮 | Kotlin 与 Java Fragment Binding、RecyclerView ViewHolder Binding | 编译 + 人工旋转/切换/列表复用验证 |
| 02 | Case 02 输入框 | ViewModel、SavedStateHandle、生命周期收集 | SavedStateHandle 单元测试 |
| 03 | Case 03 Load/Cancel 按钮 | viewModelScope、Repository suspend API、Loading/Success/Error 状态、Job.cancel 与取消异常传播 | Fake Repository 覆盖成功、失败、取消 |
| 04 | Case 04 搜索框 | Action → query StateFlow → flatMapLatest → Repository → sealed UiState → lifecycle-aware UI | 成功、失败、最新查询覆盖与旧查询取消测试 |
| 05 | Case 05 Network 按钮 | Retrofit API、OkHttpClient、DTO→Domain、Repository、ViewModel UiState | MockWebServer 成功响应与 HTTP 500 测试 |
| 06 | Case 06 Room 按钮 | Entity、DAO、RoomDatabase、Repository、Flow、1→2 Migration | Robolectric DAO/Flow 测试与旧库迁移数据保留测试 |
| 07 | Case 07 DataStore 按钮 | Preferences DataStore、Repository、Flow、ViewModel 状态、Reset | 默认值/偏好写入测试；页面提供 Reset preference |
| 08 | Case 08 Navigation 按钮 | NavHost、导航图、稳定 ID 参数、Deep Link 输入校验与返回栈 | RouteParser 参数白名单单元测试 |
| 09 | Case 09 Hilt 按钮 | Hilt Application、Activity/Fragment EntryPoint、SingletonComponent Module、HiltViewModel | Fake Repository ViewModel 测试 |
| 10 | Case 10 Paging 按钮 | PagingSource、Pager、PagingDataAdapter、cachedIn、DiffUtil | paging-testing 滚动快照覆盖分页尾部 |
| 11 | Case 11 Work 按钮 | CoroutineWorker、WorkManager、唯一任务、LiveData 状态观察 | TestListenableWorker 成功、缺参 Failure、Retry 测试 |
| 12 | Case 12 Compose 按钮 | ComponentActivity、Material 3、LazyColumn、稳定 key | Compose UI 测试滚动到最后一项 |
| 13 | Case 13 Compose Nav 按钮 | rememberSaveable、LaunchedEffect、Snackbar、Navigation Compose | 状态保留与导航返回 UI 测试 |
| 14 | Case 14 Interop 按钮 | XML + ComposeView + AndroidView + ViewCompositionStrategy | 设备手工互操作验收 |
| 15 | Case 15 Testing 按钮 | Fake Repository、ViewModel 状态边界、可替换依赖 | 成功/失败单元测试 |
| 16 | Case 16 R8 按钮 | Release minify、shrinkResources、Gson keep rules、mapping | assembleRelease + mapping 检查 |
| 17 | Case 17 Adaptive 按钮 | Compose BoxWithConstraints、rememberSaveable 稳定 ID、紧凑列表/详情与宽屏双栏 | 当前以构建验证为主；窗口 resize/旋转仍需设备验收 |
| 18 | Case 18 Offline 按钮 | 独立 Room 数据库、事务式快照替换、缓存错误状态、Reset | Robolectric 验证快照替换、fetch 失败保留缓存、Reset |
| 19 | Case 19 KMP 按钮 | commonMain/commonTest、Android 消费、iOS static Framework targets | 新增 commonTest；macOS CI 运行 iOS Simulator test/link |
| 20 | Case 20 Insets 按钮 | enableEdgeToEdge、safeDrawing insets、BackHandler | 设备手工边到边与返回验收 |
| 21 | Case 21 Passkeys 按钮 | Credential Manager、JSON object / string challenge / rpId 输入校验、认证响应回传边界 | 单元测试覆盖空值、非法 JSON、非对象和缺失字段；不代表服务器验签 |
| 22 | Case 22 Picker 按钮 | PickVisualMedia / PickMultipleVisualMedia、content URI + image MIME 校验、清除选择、无广泛权限 | Robolectric validator 测试；真实 Provider 授权仍需设备验收 |
| 23 | 无（Guide-only） | Android 12–16 通知权限、FGS 类型/时限、精确闹钟与任务选择策略 | 无 Sample；需独立设备矩阵验收 |
| 24 | 无（Guide-only） | Compose 稳定性、Strong Skipping、Lazy key/contentType、Material 3 Adaptive | 无新增 Sample 或性能基准；练习复用 Case 12/13/17 |

案例 01–22 的 Sample 课程均已补充统一的 Minimum / Complete / Wrong → Fixed 教学章节，并在对应章节说明自动化测试、手工验收、重置方式与已知限制。文档结构补齐不代表所有自动化/设备/外部平台缺口已经消失；请以标准化差距审计和 CI 实际执行结果为准，不将源码编译写成 UI 测试通过。

## 工程结构

```text
samples/android-modern/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── shared-kmp/                 # commonMain + Android/iOS targets
└── app/                        # 01–22 sample host（23–24 为 Guide-only）
    └── src/
        ├── main/
        │   ├── java/com/example/androidmodernlab/
        │   │   ├── MainActivity.kt
        │   │   ├── case01/
        │   │   ├── case02/
        │   │   ├── case03/
        │   │   └── case04/
        │   └── res/layout/
        └── test/
```

这是一个用于案例 01–22 的 View、Compose、数据与平台能力教学宿主，案例按独立 Fragment/状态对象隔离。案例 04 是可输入查询的 StateFlow 搜索演示；案例 05 接入 Retrofit/OkHttp 网络请求；案例 06 以 Room 作为本地商品数据源，并验证 1→2 数据库迁移；案例 07 通过 Preferences DataStore 保存主题偏好；案例 08 使用 Navigation Component 组织列表/详情目的地；案例 09 用 Hilt 管理网络 API、Repository 和 ViewModel 依赖；案例 10 使用 Paging 3 从确定性 Fake PagingSource 加载列表；案例 11 使用 WorkManager 调度唯一后台同步任务；案例 12–13 展示 Compose UI、状态与导航；案例 14 展示 View/Compose 渐进互操作；案例 15–18 补齐测试、Release、Adaptive UI 和离线优先综合场景；案例 19–22 覆盖 KMP、Edge-to-edge、Passkeys 与 Photo Picker。后续案例若引入独立 Gradle 插件、Compose 编译配置、Room schema 或特殊 manifest 能力，再拆成独立 module 或独立 sample；不要为模块数量而拆模块。

## 环境基线

详见[版本兼容矩阵](compatibility-matrix.md)。当前 Sample Lab 基线：JDK 17、Gradle 8.13、AGP 8.13.2、Kotlin 2.2.21、compileSdk 36。版本是本示例工程的可复现基线，不代表所有现有 Android 项目都应立即升级到这些版本。

## 本地运行

在仓库根目录执行：

```bash
cd samples/android-modern
gradle :app:testDebugUnitTest
gradle :app:compileDebugAndroidTestKotlin
gradle :app:assembleDebug :app:assembleRelease
gradle :app:lintDebug :app:lintRelease
```

如果本机没有 Gradle 8.13，请先安装/切换到版本矩阵所列版本。安装 Android SDK Platform 36，并在 Android Studio 中打开 `samples/android-modern` 目录。构建产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 手工验证矩阵

| 案例 | 操作 | 预期结果 |
|---|---|---|
| 01 | 点击 Update view，再切换到其他案例并返回 | 新 View 正常显示；旧 Binding 不被复用 |
| 01J | 点击首页 01J，再滚动列表 | Java Fragment Binding 正常创建/释放；RecyclerView ViewHolder 复用 item Binding |
| 01 | 旋转设备 | Fragment View 重建后按钮仍可用，无旧 View 引用崩溃 |
| 02 | 输入关键词并旋转设备 | ViewModel 保留当前查询；输入框与状态一致 |
| 02 | 切换其他案例再返回 | 新 Fragment 实例按新的导航操作创建；不要把此场景误认为 SavedStateHandle 进程恢复测试 |
| 03 | 点击 Load | 先显示 Loading，约 1.5 秒后显示 Repository 返回值 |
| 03 | 点击 Load 后立即点击 Cancel | 任务收到取消，界面恢复 Ready，不显示普通失败状态 |
| 03 | 点击 Load 后切换到其他案例 | Fragment/ViewModel 退出各自生命周期，旧页面不再更新 UI |
| 03 | 快速离开页面 | View 订阅随 viewLifecycleOwner 停止；ViewModel 作用域随 ViewModel 生命周期管理 |
| 04 | 输入 Kotlin | 先显示 Searching，再显示匹配的 Kotlin Coroutines Handbook |
| 04 | 输入 error | Repository 失败被映射为 Error UiState，页面显示错误提示 |
| 04 | 快速输入 old 再输入 new（自动化测试） | flatMapLatest 取消旧查询，最终状态只对应 new |
| 05 | 点击 Load post #1 | 从 JSONPlaceholder 请求数据，展示 DTO 映射后的领域模型；离线/服务端错误显示 Error |
| 06 | 点击 Seed sample products，再点击 Toggle first favorite | 数据写入 Room；收藏字段更新后由 Flow 自动刷新页面 |
| 06 | 执行 CatalogDatabaseTest | 验证 DAO/Flow 更新，以及 v1→v2 Migration 保留旧记录并填充默认 category |
| 07 | 选择 Dark，再离开并重新进入案例 | DataStore 保留主题偏好，重新收集时显示 dark |
| 08 | 点击 Open product p-100，再按系统返回 | Navigation 从列表进入详情，并正确弹回列表 |
| 08 | 使用无效 productId 参数 | 目标页拒绝非法标识，不把外部 URI 当可信数据 |
| 09 | 点击 Load injected repository | Hilt 自动提供 PostsRepository，页面展示请求结果或明确错误 |
| 10 | 滚动 Paging 列表至底部 | 分页继续加载，列表项不重复，最终显示 Product 57 |
| 11 | 点击 Enqueue catalog sync | WorkManager 展示 Queued/Running/Succeeded 状态，成功时显示输出数据 |
| 12 | 滚动 Compose 列表 | LazyColumn 按需创建项目，UI 测试能滚动到 Product 30 |
| 13 | 增加计数、进入详情再返回 | rememberSaveable 状态恢复，导航返回正确；进入时显示 Snackbar Effect |
| 14 | 点击 Compose 中的 Update XML TextView | AndroidView 回调成功更新既有 XML TextView |
| 15 | 点击 Load fake items | 显示 Fake Repository 返回结果，单元测试覆盖成功/失败 |
| 16 | 执行 assembleRelease | Release 变体完成 R8 压缩，生成 mapping.txt |
| 17 | 在手机与平板/模拟器不同宽度运行 | 窄屏使用紧凑布局，宽屏显示列表-详情双栏 |
| 18 | 点击 Refresh remote catalog，再重新进入页面 | Room 保存数据，UI 始终观察本地数据源；离开后数据仍在 |
| 19 | 输入 Android developer 并点击 Run shared Kotlin | Android UI 调用 commonMain 的 GreetingService，返回共享逻辑结果 |
| 20 | 打开页面并点击对话框，再按返回键 | 内容避开安全绘制区域；返回键先关闭对话框 |
| 21 | 粘贴服务端生成的 WebAuthn request JSON 并继续 | Credential Manager 返回凭据响应或明确错误；响应需交给服务端验证 |
| 22 | 分别选择一张与多张图片，再取消一次 | 返回 URI 列表；取消不崩溃；无需 READ_MEDIA_IMAGES 权限 |

**重要边界：**普通旋转验证配置变化；开发者选项中的“不要保留活动”可以辅助观察重建；系统进程回收需要通过真实任务恢复场景验证。强制停止应用不等于系统保存状态恢复。SavedStateHandle 不是数据库。

## 运行与测试命令

```bash
gradle :app:testDebugUnitTest
gradle :app:compileDebugAndroidTestKotlin
gradle :app:assembleDebug :app:assembleRelease
gradle :app:lintDebug :app:lintRelease
```

本分支更新后的 CI 计划通过 Android Emulator 执行 `connectedDebugAndroidTest`，并在 macOS job 执行 KMP iOS Simulator tests 与 framework link。必须以本次 PR head 对应的最新 Actions 结果为准；在工作流完成前，不得把 UI/KMP 测试标记为已通过。即使自动化通过，也不等于完整真机矩阵、真实 Passkey RP 服务端或生产同步链路已验收。

## 扩展新案例的约定

1. 在对应 `caseXX/` 包中实现页面与状态逻辑，避免把所有代码堆进 MainActivity。
2. View 层使用 View Binding；Fragment 在 `onDestroyView()` 释放 Binding。
3. 页面状态由 ViewModel/状态持有者暴露不可变 StateFlow；UI 只发送 Action。
4. Flow 收集使用 `viewLifecycleOwner.repeatOnLifecycle(STARTED)`。
5. 依赖通过构造函数注入；测试用 Fake，不依赖真实网络或真实时钟。
6. 为每个状态转移、失败分支、取消边界补单元测试。
7. 在对应课程文档中补充可运行代码链接、实现解释、测试步骤与已知限制。
8. 只有 CI 和必要的手工验收均有记录时，才更新成熟度状态。

## 已知限制

- Sample Lab 已提供案例 01–22 的示例入口/能力实现；各案例的 CI 与设备验证状态仍需按本页记录，不自动标记为 Verified 或 Completed。Case 04 通过 Fake Repository 演示 Flow/StateFlow/UDF；Case 05 依赖 JSONPlaceholder 公共演示 API，离线时应显示错误状态。
- 示例为教学用途，不是生产级应用模板；所有平台功能均需结合具体产品需求、账号体系、后端接口和发布配置进一步完善。
- Case 03 使用 delay 模拟可取消的异步 Repository；Case 04 使用 Fake Repository 演示搜索状态流；Case 05 使用 JSONPlaceholder 公共演示 API。
- Case 06 提供 Room v1→v2 Migration 和 Robolectric 测试；生产项目还需把真实 schema JSON 纳入版本控制，并覆盖所有仍受支持的升级路径。
- Case 08 的 example.com Deep Link 是演示域名，不是经过 Digital Asset Links 验证的生产 App Link。
- Case 14、17、20、22 仍需在真实手机/平板和不同系统版本上手工验证；Case 20 展示 BackHandler 基础返回处理，不包含完整 Predictive Back 手势进度动画。
- Case 16 启用 R8 Release，CI 归档 mapping.txt；发布签名、渠道和 Baseline Profile 生成/宏基准测试不属于本 Sample 的自动完成范围。
- Case 18 使用 Fake 远程快照写入 Room，演示本地单一数据源，不包含真实后端冲突解决、outbox、账号隔离和可靠重试。
- Case 19 配置 Android/iOS KMP targets；Linux CI 只验证 Android 消费和共享 Kotlin 逻辑，不编译 iOS framework（需要 macOS/Xcode）。
- Case 21 需要服务端生成 WebAuthn request JSON，并由依赖方服务端验证 authentication response、challenge、origin、RP ID 和签名；当前没有配套生产后端。
- Case 22 使用系统 Photo Picker，不申请广泛媒体权限；长期后台访问需另行评估 URI 授权持久化。
