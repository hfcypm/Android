# Android 架构决策手册

## UI 技术选择

| 场景 | 建议 |
|---|---|
| 维护 XML 页面 | View Binding |
| 既有 Data Binding 工程 | 先维护，按页面评估迁移 |
| 新建 UI 功能 | 优先评估 Compose |
| 老 View 组件复用 | ComposeView/AndroidView 互操作 |

## 状态与事件
- LiveData：理解存量项目。
- StateFlow：适合有当前值的持续 UI 状态。
- SharedFlow：适合广播型热流，需明确 replay/buffer。
- Channel：某些单消费者队列语义可用，但要定义丢失和生命周期策略。
先判断数据是状态还是事件，再选 API。

## Repository 与 UseCase
简单页面可由 ViewModel 调 Repository。业务规则复杂、跨 Repository 组合或需复用时再引入 UseCase；不要让每个函数都包一层空壳。

## Room 与 DataStore
Room 负责结构化关系数据、查询和事务；DataStore 负责轻量设置和偏好。两者不应互相替代。

## 后台任务
WorkManager 用于可延迟、可靠、可约束和可重试工作；Foreground Service 用于用户可感知的持续任务；AlarmManager 用于特定精确时间场景并受权限约束。

## 模块化
从 app/feature/core/data 的稳定边界开始；domain 按复杂度引入。模块依赖朝稳定抽象方向，core 不反向依赖 feature，避免循环依赖。不要为了模块数量而拆分。

## Compose 迁移
先抽离 ViewModel/Repository，再从低风险组件试点；统一 Theme、insets、无障碍和测试；逐功能迁移，保留回滚路径。

## KMP 门槛
只有共享业务逻辑收益大于抽象和调试成本时才采用。先共享纯 Kotlin 模型、校验和数据逻辑，UI 可以保持原生。
