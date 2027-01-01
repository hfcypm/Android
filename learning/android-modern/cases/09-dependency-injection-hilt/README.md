> Android Modern · 案例 09 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 09：依赖注入与 Hilt

### 1. 要解决的问题
手动 new 导致依赖图隐藏、测试难替换。

### 2. 核心心智模型
构造器注入表达依赖；@Binds 绑定接口；@Provides 创建第三方对象；Scope 控制生命周期。

### 3. 分步实施
1. 画依赖图
2. 配置 Hilt Application
3. 区分 Inject/Binds/Provides
4. 选 Scope
5. 测试替换 Fake。

### 4. 核心代码
```kotlin
@Module @InstallIn(SingletonComponent::class)
abstract class RepoModule {
 @Binds abstract fun bind(impl: DefaultRepo): ProductRepository
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
将 API/DAO/Repository 注入 ViewModel，测试替换 Fake。

### 6. 运行与测试验证
检查循环依赖、Scope 和 Context 类型。

### 7. 常见错误
不要全部 Singleton；Hilt 不是 Service Locator。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
@Binds 和 @Provides 适用场景？

---

---

[上一案例](../08-navigation-deeplink-backstack/README.md) · [下一案例](../10-paging3/README.md)
