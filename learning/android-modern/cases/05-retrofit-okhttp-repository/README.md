> Android Modern · 案例 05 · 基础
>
> **内容状态：Guide（详细讲义）**。依赖版本以项目版本目录和官方兼容矩阵为准。

# 案例 05：Retrofit、OkHttp 与 Repository

## 0. 学习目标

从 Activity 直接请求 URL、解析 JSON 的旧方式，迁移到职责清晰的网络层：Retrofit 描述 API，OkHttp 执行 HTTP 请求，DTO 表达服务端协议，Repository 向业务层提供稳定模型。

## 1. 网络分层

~~~mermaid
flowchart TD
  UI["Fragment / Compose"] --> VM["ViewModel"]
  VM --> R["ProductRepository"]
  R --> API["Retrofit API interface"]
  API --> O["OkHttpClient"]
  O --> S["Remote API"]
  R --> M["Domain Model"]
~~~

职责：
- Retrofit：把接口声明转换成 HTTP 请求/响应调用。
- OkHttp：连接池、超时、拦截器、缓存、TLS、请求执行。
- DTO：贴近 JSON 字段和后端协议。
- Domain Model：贴近应用业务概念。
- Repository：协调远程/本地数据、转换模型、统一错误边界。

不要让 Fragment 知道 URL、HTTP 状态码或 JSON 字段名。

## 2. 定义 DTO 与 API

~~~kotlin
data class ProductDto(
    val id: String,
    val title: String,
    val price_cents: Long
)

interface ProductApi {
    @GET("products/{id}")
    suspend fun getProduct(@Path("id") id: String): ProductDto

    @GET("products")
    suspend fun searchProducts(
        @Query("q") query: String,
        @Query("page") page: Int
    ): ProductPageDto
}
~~~

DTO 字段应按服务端协议设计，可使用 SerializedName 或 SerialName 适配不一致命名。不要把服务端 DTO 直接作为长期 UI Model，否则后端字段调整会扩散到页面。

## 2.1 序列化选型：新 Kotlin 代码的默认值

本课程的 Retrofit 代码先展示 DTO 与 converter 的职责，实际 Sample 目前使用 Gson（见 Sample Lab）。新建 Kotlin 模块建议默认采用 Kotlin Serialization：

~~~kotlin
@Serializable
data class ProductDto(
    val id: String,
    val title: String,
    @SerialName("price_cents") val priceCents: Long
)
~~~

选择原则：
- Kotlin-first 新模块：优先 kotlinx.serialization，配合 Retrofit 对应 converter；明确未知字段、默认值、多态和日期策略。
- 存量 Gson/Moshi：继续使用已有稳定配置，除非有明确迁移收益，不要只为统一风格全量替换。
- DTO 与 Domain Model 分离；不要让 JSON 注解、后端字段名渗入 UI。
- 任何 converter 选择都要用真实响应样本与 MockWebServer 测试覆盖空值、未知字段和错误 JSON。

## 3. 创建 OkHttp 与 Retrofit

~~~kotlin
val okHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .writeTimeout(20, TimeUnit.SECONDS)
    .build()

val retrofit = Retrofit.Builder()
    .baseUrl("https://api.example.com/")
    .client(okHttpClient)
    .addConverterFactory(MoshiConverterFactory.create())
    .build()

val productApi = retrofit.create(ProductApi::class.java)
~~~

注意：
- baseUrl 必须以 / 结尾。
- 超时应按接口特点设置，不应一律无限延长。
- 生产环境必须 HTTPS；不要通过信任所有证书的 TrustManager 绕过 TLS 校验。
- 客户端不能把 API key、长期密钥当作安全秘密；客户端包可被分析。
- 日志拦截器只在开发环境按需启用，并对 Authorization、Cookie、个人信息和响应体脱敏。

## 4. DTO 转换为业务模型

~~~kotlin
data class Product(
    val id: String,
    val name: String,
    val priceCents: Long
)

fun ProductDto.toDomain() = Product(
    id = id,
    name = title,
    priceCents = price_cents
)
~~~

金额优先用最小货币单位整数或 BigDecimal 表达，避免用 Double 直接做财务精度计算。格式化应结合 Locale/Currency，而不是把货币符号硬编码进通用业务模型。

## 5. Repository 统一错误边界

~~~kotlin
sealed interface DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>
    data class Failure(val reason: FailureReason) : DataResult<Nothing>
}

enum class FailureReason { Network, Unauthorized, NotFound, Server, InvalidResponse }

class ProductRepository(private val api: ProductApi) {
    suspend fun getProduct(id: String): DataResult<Product> =
        try {
            DataResult.Success(api.getProduct(id).toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            val reason = when (e.code()) {
                401, 403 -> FailureReason.Unauthorized
                404 -> FailureReason.NotFound
                in 500..599 -> FailureReason.Server
                else -> FailureReason.InvalidResponse
            }
            DataResult.Failure(reason)
        } catch (e: IOException) {
            DataResult.Failure(FailureReason.Network)
        }
}
~~~

真实项目还需决定错误体解析、业务错误码、重试策略和可观测性。不要把所有异常都映射成“网络错误”，也不要将原始异常堆栈直接显示给用户。

## 6. 拦截器与认证

- Application Interceptor：适合统一添加 Header、日志、请求标识。
- Network Interceptor：观察真实网络交换过程，使用场景更具体。
- Authenticator：适合处理服务端 401 后的认证挑战/刷新流程，必须避免刷新请求自身循环。
- Token 刷新要处理并发：多个请求同时过期时应尽量合并刷新，失败时清理会话并回到登录流程。
- 日志严禁输出完整 Token、密码、身份证明或敏感响应。

## 7. 测试：MockWebServer

用 MockWebServer 替代真实服务器，验证请求路径、Header、查询参数和响应解析。

~~~kotlin
@Test
fun getProduct_mapsResponse() = runTest {
    server.enqueue(
        MockResponse()
            .setResponseCode(200)
            .setBody("""{"id":"p1","title":"Keyboard","price_cents":12900}""")
    )

    val result = repository.getProduct("p1")

    assertEquals("Keyboard", (result as DataResult.Success).data.name)
    val request = server.takeRequest()
    assertEquals("/products/p1", request.path)
}
~~~

还应覆盖 401、404、500、超时、断网、非法 JSON、空字段和慢响应取消。测试响应 JSON 要与实际序列化配置一致。

## 7.1 图片加载默认：Coil 3

新 Kotlin/Compose 页面建议默认评估 Coil 3；它也支持传统 View。Compose 示例：

~~~kotlin
AsyncImage(
    model = product.imageUrl,
    contentDescription = product.accessibilityImageDescription,
    placeholder = painterResource(R.drawable.image_placeholder),
    error = painterResource(R.drawable.image_error),
    modifier = Modifier.fillMaxWidth()
)
~~~

工程上应明确：
- 统一 ImageLoader，避免每个页面自行创建加载器。
- 为列表图片提供尺寸约束，避免解码超大原图。
- 利用内存/磁盘缓存，按业务设置缓存 key 和策略。
- 页面离开时请求应能正确取消；占位、失败、无网络状态要有 UI。
- contentDescription 应描述有意义的图片；纯装饰图不应制造重复播报。
- 已有 Glide/Coil 项目可继续使用，不在同一 feature 无理由混用多个图片库。

Coil 3 依赖、网络引擎和平台支持以其官方文档为准。图片库不替代服务端图片尺寸/CDN 策略。

## 8. 常见错误

- DTO 直接传到 UI，导致后端协议渗入页面。
- baseUrl 缺少末尾 /。
- 把所有错误统一当作网络错误。
- 在生产版本打印 Authorization Header。
- 为“解决证书问题”关闭证书校验。
- 每个页面创建一个 OkHttpClient，失去连接池复用。
- 在 Repository 吞掉 CancellationException。
- 将金额用 Double 累加或比较。
- 在 ViewModel 中拼接 URL 和 JSON。

## 9. 实操步骤

1. 定义 ProductDto、ProductApi。
2. 创建单例 OkHttpClient 和 Retrofit provider。
3. 为开发日志配置脱敏拦截器。
4. 编写 DTO → Domain mapper。
5. 创建 Repository，映射网络错误。
6. ViewModel 只调用 Repository，不直接依赖 Retrofit。
7. 用 MockWebServer 验证请求与异常路径。

## 10. Java 项目迁移

可先在 Java 项目中创建 Retrofit API 和 Repository，Java 调用普通回调接口；再逐步把 Repository 封装为 Kotlin suspend API。不要让迁移同时改变后端协议、页面架构和网络库，分阶段降低风险。

## 11. 验收与练习

- [ ] 能说清 Retrofit 与 OkHttp 的职责差异。
- [ ] DTO 与业务 Model 分离。
- [ ] 网络错误映射为稳定的业务错误类型。
- [ ] 认证日志完成脱敏。
- [ ] MockWebServer 覆盖成功、授权失败、服务器失败和非法 JSON。
- [ ] 取消请求不会被转成普通错误状态。

练习：实现商品列表、详情和搜索接口，增加统一 requestId、认证 Header 和 401 刷新策略设计。

思考：如果一个请求返回 200，但业务 JSON 表示库存不足，应该在哪一层映射成业务错误？

[上一案例](../04-flow-stateflow-udf/README.md) · [下一案例](../06-room-sql-migration/README.md)


## 官方资料

- [Kotlin Serialization](https://kotlinlang.org/docs/serialization.html)
- [Coil 3 Getting Started](https://coil-kt.github.io/coil/getting_started/)
- [Coil Compose](https://coil-kt.github.io/coil/compose/)

## 12. Sample Lab：Retrofit + OkHttp + Repository 实战

本课可运行页面入口为 Sample Lab 首页的 `05 Network`。点击 `Load post #1` 后，请求 JSONPlaceholder 演示 API。

源码阅读顺序：
1. `Post.kt`：区分网络 DTO 与页面使用的领域模型。
2. `PostsApi.kt`：使用 Retrofit 声明 HTTP 接口。
3. `PostsServiceFactory.kt`：显式配置 OkHttpClient 超时和 Retrofit Converter。
4. `PostsRepository.kt`：把网络数据源隔离在 Repository 后面。
5. `Case05ViewModel.kt`：将请求过程映射为 Idle/Loading/Success/Error。
6. `Case05Fragment.kt`：通过 repeatOnLifecycle 收集 UiState。

### 12.1 运行步骤

- 确保设备/模拟器可访问互联网。
- 点击首页的 `05 Network`。
- 点击 `Load post #1`。
- 成功时显示 post 标题和正文；网络不可用或服务端错误时显示 Error。
- 快速离开页面时，ViewModel 的请求随 ViewModel 生命周期取消；取消异常会继续向上传播，不会被当作普通请求失败。

### 12.2 自动化测试

Sample 的 Retrofit Converter 使用 Gson（`converter-gson`），文档中若看到 Moshi 片段应视为另一种可选配置，不是当前 Sample 的依赖。`PostsRepositoryTest` 使用 MockWebServer，不依赖真实公网服务：
- 返回 JSON 时验证 DTO 被映射为 Post 领域模型，并检查请求路径。
- 返回 HTTP 500 时验证错误不会被静默转换为空数据。

### 12.3 安全与工程边界

- 演示 API 是公共占位服务，不提供可用性保证；真实项目应使用自己的 API 域名。
- OkHttp 日志默认不输出请求/响应 Body，避免把令牌、个人数据写入日志。
- 生产项目应统一处理 HTTP 状态码、超时、重试、认证刷新、错误模型和脱敏日志。
- 不要在 Fragment 中直接创建 Retrofit；本示例将创建逻辑集中在 ServiceFactory，后续 Case 09 再演进到 Hilt 注入。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
先只完成一个 GET /posts/{id} 请求：Retrofit API 返回 DTO，Repository 转换为领域模型，ViewModel 暴露 Loading/Success/Error。Fragment 只观察状态，不直接拼 URL 或解析 JSON。

### Complete
在 Minimum 上补齐连接/读取超时、HTTP 状态映射、非法响应处理、取消传播、日志脱敏和 MockWebServer 回归测试。不要将演示公网 API 当作稳定测试依赖。

### Wrong → Fixed：把所有异常都当作网络错误
**触发：** 服务端返回 404/500，或 JSON 格式错误。**错误：** 所有异常都映射为 Network，页面无法区分断网、资源不存在和服务端故障。**根因：** Repository 丢失了 HTTP/解析错误语义。**修复：** 先保留 CancellationException，再分别映射 IOException、HttpException 与解析异常；只向 UI 暴露稳定错误类型。**防回归：** 使用 MockWebServer 分别返回 200、404、500、非法 JSON，并断言错误类别及请求路径。

### 测试与实验
入口：Sample Lab「05 Network」。自动化测试：PostsRepositoryTest，JVM 测试 + MockWebServer；执行 gradle :app:testDebugUnitTest。手工检查断网、快速离开页面与日志脱敏。重置：重新进入页面并再次 Load。当前测试不证明真实公网 API SLA 或生产认证刷新流程。
