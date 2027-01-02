# Android 现代化开发学习手册

## 学习定位
从 Java/XML/Activity/Fragment 经验出发，过渡到 Kotlin、Jetpack、Compose 和生产级工程实践。目标是既能维护存量项目，也能构建现代新项目。

## Java → Kotlin 语言桥（进入 Case 03 前完成）

架构案例会逐渐使用 Kotlin 语法；建议先掌握以下最小映射，避免把语言学习障碍误认为架构复杂度：

| Java 常见写法 | Kotlin 写法 | 阅读重点 |
|---|---|---|
| POJO + getter/setter | data class / val / var | copy、equals/hashCode、不可变优先 |
| null 检查与 Optional | nullable type、?.、?:、requireNotNull | 类型系统表达空值，!! 不应成为默认 |
| enum / 多个 Boolean | sealed interface/class | 用穷尽 when 表达互斥状态 |
| static utility | top-level / object / companion object | 理解顶层声明与 JVM 互操作 |
| 工具类方法 | extension function | 扩展不真正修改原类，也不具备虚分派 |
| Executor / Callback | Coroutine / suspend | 取消、异常传播与结构化并发 |
| interface + 多实现 | interface + delegation | by 委托的能力和边界 |

### 最小示例

~~~kotlin
data class Product(val id: String, val title: String)

sealed interface LoadState {
    data object Loading : LoadState
    data class Success(val products: List<Product>) : LoadState
    data class Error(val cause: Throwable) : LoadState
}

fun String.orFallback(): String = if (isBlank()) "未命名" else this
~~~

学习顺序：data class → null safety → sealed class/interface → extension → collection operators → delegation。完成后再进入 Case 03 的 suspend/CoroutineScope。

## Java 到 Kotlin 的映射

| 传统 Android | 现代 Kotlin/Jetpack | 必须理解 |
|---|---|---|
| Callback/Executor | suspend/CoroutineScope | 取消、异常、结构化并发 |
| Observer/LiveData | Flow/StateFlow | 冷热流、状态和生命周期收集 |
| 多个 Boolean 字段 | immutable UiState/sealed state | 状态互斥、UDF |
| 手工 new 依赖 | 构造器注入/Hilt | 对象图、Scope |
| SharedPreferences | DataStore | 异步读写、迁移 |
| SQLiteOpenHelper | Room | DAO、Migration、事务 |
| XML + View 操作 | Compose | 声明式 UI、状态提升 |
| 手工分页 | Paging 3 | 加载状态、重试、缓存 |

## 学习方法
每课：概念讲解 → 旧方案对比 → 最小示例 → 业务案例 → 用户实操 → 代码检查 → 小测验。看懂代码不等于掌握，必须独立完成练习。

## 技术优先级
- 必须掌握：生命周期、ViewModel、协程、Flow、Repository、Room、测试、Release。
- 新 UI 优先：Compose、StateFlow、DataStore、现代 Navigation。
- 存量维护：Data Binding、LiveData、RxJava、传统 Fragment。
- 按需进阶：KMP、Compose Multiplatform、Wear OS/TV/Automotive。

## 环境治理
使用 Android Studio 稳定版；JDK 遵循当前 AGP 兼容要求；Gradle、AGP、Kotlin、Compose BOM 和 AndroidX 版本由 Version Catalog 统一管理。不要把某个版本号写成永久正确；每批案例开始前核对官方 release notes 和兼容矩阵。

## 完成标准
能解释原理、独立完成练习、识别常见错误、运行测试/验收，并能判断该技术是否适合真实项目。
