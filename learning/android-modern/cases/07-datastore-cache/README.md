> Android Modern · 案例 07 · 基础
>
> **内容状态：Guide（详细讲义）**。示例侧重职责边界；依赖和 API 需与工程版本一致。

# 案例 07：DataStore 与缓存策略

## 0. 学习目标

理解 SharedPreferences 的局限，掌握 Preferences DataStore、Proto DataStore 的选择，知道哪些数据应该放 DataStore、哪些应该放 Room，并为缓存定义新鲜度、过期、刷新和失败策略。

## 1. SharedPreferences 到 DataStore

SharedPreferences 是同步键值 API，调用时机不当可能阻塞主线程；多处读写容易分散，类型和迁移也较弱。DataStore 提供基于 Flow 的异步读模型和一致性写入机制。

DataStore 适合小型设置和偏好，例如主题、语言、是否完成引导、排序方式。它不是关系型数据库，不适合商品列表、复杂查询、事务关联或大量记录。

## 2. Preferences 与 Proto 如何选

| 方案 | 数据模型 | 适合 |
|---|---|---|
| Preferences DataStore | Key-value，运行时定义 key | 简单偏好设置 |
| Proto DataStore | 明确定义 schema 的消息对象 | 字段较多、需要类型化 schema 的设置 |
| Room | 表、关系、SQL 查询 | 业务数据、列表、离线缓存 |

不要仅因为 Proto 更“结构化”就全部迁移；小型设置用 Preferences 往往更简单。

## 3. 创建单一 DataStore

推荐通过顶层 delegate 或 DI 提供一个 DataStore 实例，避免同一文件创建多个实例：

~~~kotlin
val Context.settingsDataStore by preferencesDataStore(name = "settings")

private val THEME_KEY = stringPreferencesKey("theme")

class SettingsRepository(
    private val dataStore: DataStore<Preferences>
) {
    val theme: Flow<String> = dataStore.data
        .map { preferences -> preferences[THEME_KEY] ?: "system" }

    suspend fun setTheme(value: String) {
        dataStore.edit { preferences ->
            preferences[THEME_KEY] = value
        }
    }
}
~~~

读取返回 Flow，UI 可观察设置变化；edit 是挂起写入并提供事务式更新。不要在 Activity 的每次重建中创建新 DataStore。

## 4. Proto DataStore 的思路

Proto 先定义 schema（例如 UserSettings.proto），生成类型化 message，再用 Serializer 处理默认值、读写和损坏恢复。字段编号一旦发布就应稳定，不要随意复用已删除的 field number。Proto 适合设置结构逐渐增长、希望 schema 明确的场景。

## 5. 缓存不是“存下来就结束”

缓存策略必须回答：
- **Cache source**：缓存来自哪里，谁拥有它？
- **Freshness**：多久算新鲜？由服务端时间、ETag、更新时间还是 TTL 决定？
- **Refresh**：何时主动刷新？启动、下拉、进入页面还是后台同步？
- **Fallback**：网络失败时是否展示旧缓存？是否标记 stale？
- **Invalidation**：用户登出、账号切换、数据权限变化时如何清理？
- **Conflict**：离线修改与服务端更新冲突如何处理？

示例缓存元信息：

~~~kotlin
data class CacheMetadata(
    val lastFetchedAtMillis: Long,
    val etag: String?,
    val isStale: Boolean
)
~~~

业务列表通常放 Room；DataStore 只保存小型配置或缓存策略参数。缓存失效时间不应在多个页面各写一份。

## 6. Room + 网络的 stale-while-revalidate 模型

1. UI 先观察 Room，快速展示本地数据。
2. Repository 根据 TTL 判断是否需要刷新。
3. 网络成功后在事务中更新 Room 与同步时间。
4. Room Flow 推送新结果给 UI。
5. 网络失败时保留旧数据，并在 UiState 中提示“显示缓存内容”。

不要让 UI 同时拼接两个来源；Repository 决定数据协调规则，数据库作为页面一致的数据源。

## 7. 常见错误

- 把大列表 JSON 塞进 DataStore。
- 同一文件创建多个 DataStore 实例。
- 在 UI 层直接访问 DataStore。
- 只设置 TTL，却不考虑账号切换和权限变化。
- 网络失败时清空缓存，造成页面空白。
- 把 SharedPreferences 的同步读写迁移成每次页面都手动阻塞等待。
- 认为缓存永远正确，没有版本、时间和失效策略。

## 8. 实操步骤

1. 将主题偏好从 SharedPreferences 迁移到 Preferences DataStore。
2. 抽 SettingsRepository 暴露 theme Flow。
3. ViewModel 把 theme 转为 UiState。
4. 商品列表仍存 Room，不存 DataStore。
5. 定义列表 TTL 和手动刷新策略。
6. 断网启动应用，确认缓存仍能显示。
7. 登录另一个账号，确认不会泄露前一账号的数据。

## 9. 测试与验收

- DataStore 单元测试：默认值、修改、重启后读取。
- 缓存测试：新鲜缓存不重复请求，过期缓存触发刷新。
- 异常测试：网络失败时保留旧数据并正确提示。
- 安全测试：登出/账号切换清理或隔离用户数据。
- 验收：能解释 DataStore 与 Room 的边界，并能说明 TTL 不等于完整缓存策略。

## 10. Java 项目迁移

可先封装 SettingsRepository，Java 页面通过 LiveData/回调读取设置，不需要立刻改成 Compose。迁移时保留旧 key 的读取与一次性转换逻辑，确认迁移成功后再移除旧存储。

练习：实现主题设置、语言设置和商品离线缓存。思考：如果用户离线收藏商品后，服务端同时删除该商品，恢复网络时如何解决冲突？

[上一案例](../06-room-sql-migration/README.md) · [下一案例](../08-navigation-deeplink-backstack/README.md)


## 11. Sample Lab：Preferences DataStore 设置实战

首页点击 `07 DataStore`，可以选择 System、Light、Dark 三种主题偏好。当前演示只持久化偏好值，不会自动改变系统/应用主题；它聚焦 DataStore 的读写与状态流。

源码阅读顺序：
1. `SettingsRepository.kt`：定义 DataStore key、默认值、Flow 读取和 edit 写入。
2. `Case07ViewModel.kt`：把 Repository Flow 转为页面状态，并封装用户选择 Action。
3. `Case07Fragment.kt`：通过 repeatOnLifecycle 收集设置状态。
4. `SettingsRepositoryTest.kt`：用临时文件验证默认值和写入后的读取结果。

### 11.1 运行验收

1. 打开 `07 DataStore`，首次应显示 system。
2. 点击 Dark，页面显示 dark。
3. 切换其他案例后再返回，仍应显示 dark。
4. 结束并重新启动应用，偏好仍应保留。
5. 执行 `gradle :app:testDebugUnitTest`，验证默认值和写入。

### 11.2 与 Room 的边界

主题、语言、排序偏好等少量键值设置适合 DataStore；商品列表、收藏记录和复杂查询仍应放在 Room。不要把整个商品 JSON 列表塞进 DataStore，也不要为同一个文件创建多个 DataStore 实例。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
使用单一 DataStore 实例暴露设置 Flow；通过 edit 在异步事务中更新偏好。DataStore 保存轻量设置，不承担商品列表或关系查询。

### Complete
明确 key 与默认值、数据迁移、读写错误处理、测试隔离和重置方式；避免在 UI 主线程同步等待数据。需要结构化/关联数据时使用 Room。

### Wrong → Fixed：为同一文件创建多个 DataStore 实例
**触发：** 不同页面或 Repository 各自为同一文件创建 DataStore。**错误：** 可能引发多实例访问冲突或数据一致性问题。**根因：** DataStore 实例生命周期与文件所有权分散。**修复：** 按文件提供单一 DataStore 实例，并通过 Repository 暴露读写 API；不要在每次调用时新建实例。**防回归：** 测试通过同一 Repository 连续更新并重新收集 Flow，确认值一致；另检查工程中实例创建位置。

### 测试与实验
入口：Sample Lab「07 DataStore」。自动化：执行 gradle :app:testDebugUnitTest；测试应验证默认值、更新后 Flow 值和隔离文件。手工修改设置后重启/重新进入页面检查持久化。重置：使用页面 Reset 操作或测试专用临时文件。测试不等同于多进程一致性验证。
