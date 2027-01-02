> Android Modern · 案例 18 · 综合项目
>
> **内容状态：Guide（项目蓝图与分阶段实作）**。这是综合课程项目，不代表仓库已包含完整可运行 App。

# 案例 18：综合项目——离线优先目录 App

## 0. 项目目标

把案例 01–17 的知识组合成一个有真实工程边界的商品目录应用。用户可以浏览商品、查看详情、搜索、收藏；断网时仍能读取缓存并记录操作；网络恢复后同步待办。

本案例以架构设计和分阶段实现为主，不虚构已完成的 sample app。

## 1. 需求与验收边界

功能：
- 商品列表、详情、搜索、筛选。
- 收藏/取消收藏。
- 本地缓存和离线只读。
- 离线收藏操作入队，恢复网络后同步。
- Loading/Empty/Error/Offline 状态。
- Release 构建与关键路径测试。

非目标：支付、真实账户系统、生产后端、复杂冲突解决平台。可用 MockWebServer/Fake 服务模拟 API。

## 2. 推荐模块结构

~~~text
app/
core:model/
core:network/
core:database/
core:datastore/
core:testing/
data:repository/
feature:catalog/
feature:detail/
feature:favorites/
feature:settings/
~~~

模块不要为了“看起来架构化”而过度拆分。只有当职责边界、复用、独立构建或团队协作确实需要时才拆模块。feature 不应直接依赖其他 feature 的内部实现。

## 3. 数据流

~~~mermaid
flowchart TD
  UI["Catalog UI"] --> VM["CatalogViewModel"]
  VM --> REPO["ProductRepository"]
  REPO --> DB["Room: local source of truth"]
  REPO --> API["Retrofit API"]
  API --> REPO
  REPO --> DB
  DB --> REPO
  REPO --> VM
  VM --> UI
  PENDING["Pending operation table"] --> WORK["WorkManager"]
  WORK --> API
  WORK --> DB
~~~

离线优先的关键：页面观察本地 Room；网络刷新结果写入 Room；离线操作先持久化为待办，再由 WorkManager 重试同步。

## 4. 数据模型草图

~~~kotlin
@Entity(tableName = "pending_operations")
data class PendingOperationEntity(
    @PrimaryKey val operationId: String,
    val accountId: String,
    val type: String,
    val payloadJson: String,
    val createdAt: Long,
    val retryCount: Int
)
~~~

operationId 用于服务端幂等；accountId 用于防止账号切换后错发数据。敏感 payload 不应随意明文保存，字段应最小化并评估加密/生命周期。

商品实体与待办操作分表。不要把“同步是否成功”塞进商品的单一 Boolean，真实同步状态可能包含 pending、inFlight、failed、conflict 等。

## 5. Repository 规则

- observeCatalog() 只观察 Room。
- refreshCatalog() 请求远端并更新 Room。
- setFavorite() 先在本地更新 UI 数据，并写入待同步操作。
- syncPending() 读取当前账号待办，调用服务端幂等 API，再标记成功/失败。
- 账号切换时隔离不同账号的缓存与待办。

## 5.1 Paging 3 + Room + RemoteMediator 的数据流

当目录需要分页且离线可读时，职责应明确分开：

1. UI 只收集 Room-backed PagingSource 返回的 PagingData。
2. RemoteMediator 负责决定何时从网络加载 REFRESH/APPEND，并将 DTO 映射后写入 Room。
3. 商品实体与 remote key（page/cursor/next token）必须在同一个数据库事务中更新，避免本地数据与远端分页位置不一致。
4. Room 变更触发 PagingSource invalidation，UI 从同一个本地 source of truth 更新。
5. 网络失败时保留可用缓存；UI 展示 stale/offline 状态和重试入口。

RemoteMediator 不是让 UI 同时观察网络与数据库的工具，也不是 Room PagingSource 的替代品。它协调远端加载与本地持久化。

## 6. 冲突策略必须先定义

可选策略包括：
- Server wins：服务端最终状态覆盖本地。
- Last-write-wins：只能在服务端定义统一版本/时间戳规则时使用；不要直接信任多设备客户端 wall-clock，因为时钟漂移会导致旧写入覆盖新写入。
- Version/ETag（推荐作为默认检测机制）：客户端提交 If-Match/version；服务端发现版本过期返回冲突，客户端重新拉取后执行业务合并或提示用户。
- Domain merge：按业务字段合并。

不能只说“同步成功后覆盖”就算有冲突策略。应明确服务端契约、重试、幂等和用户提示。

## 7. 分阶段实施

阶段 A：本地功能
1. Room Entity/DAO。
2. Repository 只读本地数据。
3. ViewModel + UiState + UDF。
4. Compose 或 Fragment 页面。

阶段 B：远程刷新
1. Retrofit API。
2. DTO → Domain → Entity mapper。
3. 下拉刷新写 Room。
4. MockWebServer 覆盖异常。

阶段 C：离线操作
1. pending_operations 表。
2. 收藏操作本地立即生效。
3. WorkManager 唯一同步任务。
4. 服务端 operationId 幂等。
5. 账号隔离与冲突策略。

阶段 D：质量
1. ViewModel、DAO、Repository、Worker 测试。
2. UI 关键路径测试。
3. R8 Release smoke test。
4. Macrobenchmark 基线。

## 6.1 两种最低限度冲突策略的可执行规则

**Last-write-wins（LWW）**：
- 服务端产生单调递增 version 或可信 serverUpdatedAt，客户端不自行决定全局先后。
- 写入时比较版本；较旧版本拒绝或覆盖策略由服务端明确。
- UI 显示最终服务端状态；记录被覆盖操作，避免用户误以为离线修改仍生效。
- 测试：两个客户端基于同一版本修改，后提交/高版本的结果按服务端规则确定；模拟设备时钟偏差不得改变结果。

**Version-based optimistic concurrency**：
- 每个实体携带 version/ETag。
- 更新时带上读取到的版本；服务端仅在版本匹配时接受。
- 409/412 表示冲突；客户端重新拉取远端与本地 pending operation，执行 field-level merge、用户选择或放弃本地操作。
- 测试：旧版本写入被拒绝、冲突重试不会重复提交、合并后版本推进。

生产系统还要定义删除 tombstone、账号切换、幂等 operationId、重复/乱序事件和冲突审计。不要把“最后写入”简单等同“最后点击”。

## 8. 常见架构错误

- UI 同时直接读网络和数据库，出现两份数据源。
- Worker 被当作业务数据源。
- 离线操作只保存在内存。
- 没有 operationId，重试造成重复写入。
- 账号切换后旧任务使用新账号 Token。
- 一开始拆十几个模块，维护成本超过收益。
- Repository 变成巨大万能类，缺少按业务能力拆分。

## 9. 验收测试矩阵

| 场景 | 预期 |
|---|---|
| 首次联网 | 拉取数据并写入 Room |
| 已有缓存、断网启动 | 立即展示缓存并标记离线 |
| 离线收藏 | UI 更新且待办持久化 |
| 进程重启 | 待办仍存在 |
| 网络恢复 | Worker 幂等同步 |
| 同步重复执行 | 不产生重复服务端操作 |
| 账号切换 | 不跨账号同步 |
| Release 安装 | 核心路径可用、mapping 归档 |

## 10. 最终验收

- [ ] 能画出模块依赖图与数据流。
- [ ] UI 只观察本地数据源。
- [ ] 断网可读取缓存。
- [ ] 离线写操作持久化。
- [ ] Worker 重试与服务端幂等正确。
- [ ] 账号隔离与冲突策略有测试。
- [ ] Release 构建和关键 UI 路径通过。

思考：如果用户在离线状态下收藏商品 A，随后商品 A 被服务端删除，恢复网络后应该如何反馈？这不是技术细节，而是产品与数据一致性决策。

[上一案例](../17-adaptive-large-screens/README.md) · [下一案例](../19-kotlin-multiplatform/README.md)


## 官方资料

- [Offline-first architecture](https://developer.android.com/topic/architecture/data-layer/offline-first)
- [Paging 3 RemoteMediator](https://developer.android.com/topic/libraries/architecture/paging/v3-network-db)

## 12. Sample Lab：离线优先目录实战

首页点击 `18 Offline`，点击 Refresh remote catalog。示例用确定性 Fake 远程快照模拟同步，再写入 Room；页面始终观察 Room Flow，而不是直接显示网络响应。

源码位于 `case18/`。Case 18 复用 Case 06 的 Entity/DAO 类型，但使用独立的 `Case18Database` 和 `android-modern-case18-offline.db` 文件，避免两个案例的实验数据互相污染。刷新先获取 Fake 快照，再通过 Room transaction 替换本地快照；刷新失败保留旧缓存并显示 Error 状态。页面提供 Reset Case 18 cache。该 Demo 的远程源仍是本地 Fake，不代表真实 API、账号同步冲突或 WorkManager 重试已经接入；生产综合项目仍需补充 outbox、幂等、账号隔离和失败重试。


## 13. 标准化综合实验：Minimum / Complete / Wrong → Fixed

### Minimum
先完成本地闭环：Room 是 UI 唯一数据源，Repository 暴露 Flow，ViewModel 映射 UiState。网络刷新成功后写入 Room；页面不直接展示网络响应。

### Complete
再分阶段加入 pending_operations/outbox、稳定 operationId、WorkManager 唯一任务、账号隔离、服务端幂等与冲突策略。为 DAO、Repository、Worker、ViewModel 和关键 UI 路径分别建立测试；明确 Sample 的 Fake 远程源边界。

### Wrong → Fixed：网络响应直接覆盖 UI，绕过本地数据源
**触发：** 网络刷新与 Room Flow 同时更新页面。**错误：** UI 可能出现两份数据源竞态，断网时无缓存可读。**根因：** Repository 没有把 Room 定义为 source of truth。**修复：** 网络只负责刷新并写入 Room；UI 始终观察 Room；离线写操作先持久化为 outbox。**防回归：** Repository 测试验证刷新写入本地库，断网场景验证缓存仍可展示；同步测试验证 operationId 去重与 accountId 隔离。

### 测试与实验
入口：Sample Lab「18 Offline」。自动化：`OfflineCatalogRepositoryTest` 使用 Robolectric/内存 Room 验证快照替换、远程失败时保留旧缓存和 Reset；执行 `gradle :app:testDebugUnitTest`。它不证明生产 outbox、WorkManager 重试、账号隔离或冲突解决已实现。手工点击 Refresh remote catalog，退出重进检查本地数据。重置：点击 Reset Case 18 cache。
