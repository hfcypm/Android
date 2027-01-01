> Android Modern · 案例 06 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 06：Room、SQL 与 Migration

### 1. 要解决的问题
手写 SQLite 容易遗漏资源；业务数据不适合放偏好设置。

### 2. 核心心智模型
Entity 是表；DAO 是查询边界；Migration 保证升级不丢数据。

### 3. 分步实施
1. 设计 Entity/索引
2. DAO 用 suspend 写、Flow 查
3. 复用 Database
4. schema 入库
5. 版本升级写 Migration
6. MigrationTestHelper 验证。

### 4. 核心代码
```kotlin
@Entity data class ProductEntity(@PrimaryKey val id: String, val title: String)
@Dao interface ProductDao {
 @Query("SELECT * FROM ProductEntity") fun observe(): Flow<List<ProductEntity>>
 @Upsert suspend fun upsert(items: List<ProductEntity>)
}
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
v1 升 v2 增加 favorite 字段并保留旧数据。

### 6. 运行与测试验证
测试空库、升级、重复写入、事务回滚。

### 7. 常见错误
生产环境不要用 destructiveMigration 掩盖问题。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
Migration 为什么需要版本化和测试？

---

---

[上一案例](../05-retrofit-okhttp-repository/README.md) · [下一案例](../07-datastore-cache/README.md)
