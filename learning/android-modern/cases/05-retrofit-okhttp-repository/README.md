> Android Modern · 案例 05 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 05：Retrofit、OkHttp 与 Repository

### 1. 要解决的问题
Activity 直接请求和解析 JSON，网络细节与 UI 耦合。

### 2. 核心心智模型
Retrofit 描述 API；OkHttp 负责请求执行；DTO 贴近协议，Domain Model 面向业务。

### 3. 分步实施
1. 定义 DTO/API
2. 配置超时和脱敏日志
3. 创建 Retrofit
4. Repository 转换模型
5. 映射错误
6. MockWebServer 测试。

### 4. 核心代码
```kotlin
interface ProductApi {
 @GET("products/{id}") suspend fun get(@Path("id") id: String): ProductDto
}
class ProductRepo(private val api: ProductApi) {
 suspend fun get(id: String) = api.get(id).toDomain()
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
实现列表、详情、搜索和统一错误类型。

### 6. 运行与测试验证
MockWebServer 返回 200/401/500/超时/非法 JSON。

### 7. 常见错误
日志不打印 Token；DTO/Response 不直接泄漏给 UI。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
为什么 DTO 与业务 Model 分离？

---

---

[上一案例](../04-flow-stateflow-udf/README.md) · [下一案例](../06-room-sql-migration/README.md)
