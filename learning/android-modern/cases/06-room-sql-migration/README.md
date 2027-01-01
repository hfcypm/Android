> Android Modern · 案例 06 · 基础
>
> **内容状态：Guide（详细讲义）**。数据库版本与 Room API 需与工程依赖版本匹配。

# 案例 06：Room、SQL 与 Migration

## 0. 学习目标

理解 Room 是 SQLite 之上的编译期抽象，不是另一种数据库。掌握 Entity、DAO、Database、Flow 查询、事务、索引、Migration 和迁移测试；能够解释为什么生产环境不能随意 destructive migration。

## 1. Room 与 SQLite 的关系

SQLite 负责本地关系型存储；Room 提供 Entity/DAO/Database 注解、SQL 编译期校验、Flow/协程支持和 Migration 管理。理解 SQL 仍然重要：Room 不会替你设计正确的表结构、索引或事务。

## 2. Entity：表结构映射

~~~kotlin
@Entity(
    tableName = "products",
    indices = [Index(value = ["categoryId"]), Index(value = ["updatedAt"])]
)
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val categoryId: String,
    val priceCents: Long,
    val isFavorite: Boolean = false,
    val updatedAt: Long
)
~~~

设计要点：
- 主键必须稳定；服务端 ID 通常比列表位置更合适。
- 常用过滤/排序字段可考虑索引，但索引会增加写入与存储成本。
- 货币用最小单位整数，避免浮点精度误差。
- Entity 是持久化结构，不必等于 Domain Model。

## 3. DAO：把 SQL 放在数据访问边界

~~~kotlin
@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun findById(id: String): ProductEntity?

    @Upsert
    suspend fun upsert(items: List<ProductEntity>)

    @Query("UPDATE products SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)
}
~~~

查询返回 Flow 时，Room 会在表数据变化后重新发出结果。写操作使用 suspend，避免在 Main 线程执行数据库操作。具体注解可根据项目 Room 版本选择 @Upsert 或 @Insert(onConflict=...)。

## 4. Database：单一数据库实例与 schema

~~~kotlin
@Database(
    entities = [ProductEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
}
~~~

通常通过 DI 提供一个应用级 Database 实例。启用 schema 导出并把 schema 文件纳入版本控制，才能审查版本差异并构建迁移测试。不要在每个 Fragment 中创建数据库实例。

## 5. Repository 处理持久化边界

~~~kotlin
class OfflineProductRepository(
    private val dao: ProductDao,
    private val api: ProductApi
) {
    fun observeProducts() = dao.observeAll().map { rows ->
        rows.map(ProductEntity::toDomain)
    }

    suspend fun refresh() {
        val remote = api.getProducts()
        dao.upsert(remote.map(ProductDto::toEntity))
    }
}
~~~

离线优先场景通常让 UI 观察本地数据库：网络刷新成功后写入 Room，Room Flow 发出新数据，页面自动更新。UI 不必分别处理“网络列表”和“缓存列表”两套来源。

## 6. 事务与一致性

~~~kotlin
@Dao
abstract class CatalogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertProducts(items: List<ProductEntity>)

    @Query("DELETE FROM products WHERE categoryId = :categoryId")
    abstract suspend fun deleteCategory(categoryId: String)

    @Transaction
    open suspend fun replaceCategory(
        categoryId: String,
        items: List<ProductEntity>
    ) {
        deleteCategory(categoryId)
        upsertProducts(items)
    }
}
~~~

事务边界应表达一个业务原子操作。不要为了方便把整个网络请求放进数据库事务中，避免长时间占用锁。

## 7. Migration：保护用户数据

假设 v1 只有 id/title，v2 新增 favorite：

~~~kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE products ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0"
        )
    }
}
~~~

升级时 Room 根据数据库版本调用对应 Migration。Migration 要考虑：
- 新字段默认值与旧数据语义。
- 表重命名/拆分时的数据复制。
- 索引、外键和唯一约束。
- 从所有仍受支持的旧版本升级的路径（如 1→2、2→3，也可能需要 1→3 的组合路径）。
- 迁移失败后的用户数据安全。

fallbackToDestructiveMigration() 会在缺少迁移路径时删除并重建数据库，可能丢失用户数据。除非数据明确可丢弃且产品接受，否则不要用它掩盖迁移缺失。

## 8. MigrationTestHelper

使用导出的 schema 创建旧版本数据库，插入旧数据，执行迁移，再验证数据和 schema：

~~~kotlin
@Test
fun migrate1To2_preservesExistingProducts() {
    helper.createDatabase(TEST_DB, 1).apply {
        execSQL("INSERT INTO products (id, title) VALUES ('p1', 'Keyboard')")
        close()
    }

    val db = helper.runMigrationsAndValidate(
        TEST_DB,
        2,
        true,
        MIGRATION_1_2
    )

    db.query("SELECT isFavorite FROM products WHERE id = 'p1'").use { cursor ->
        assertTrue(cursor.moveToFirst())
        assertEquals(0, cursor.getInt(0))
    }
    db.close()
}
~~~

测试代码需要按项目的 MigrationTestHelper、Instrumentation runner 和 schema 目录配置补全。

## 9. 常见错误

- 把 Entity 直接当 UI Model，数据库字段变化影响全项目。
- 忘记导出 schema，无法审查历史结构。
- 生产环境使用 destructive migration 丢失数据。
- 忘记索引导致大表查询退化。
- 把网络请求放进数据库事务。
- 在 Main 线程执行阻塞 SQL。
- 认为 REPLACE 总等同于普通 UPDATE；冲突策略可能影响行行为和外键。
- 忽略金额精度、时区和时间戳语义。

## 10. 实操步骤

1. 建立 products 表与 DAO。
2. 创建 RoomDatabase 并通过 DI 提供。
3. Repository 暴露 Flow 查询。
4. 添加 favorite 字段并升级数据库版本。
5. 编写 Migration。
6. 用 MigrationTestHelper 从旧 schema 升级并检查数据。
7. 检查 SQL 查询计划与索引是否匹配真实查询。

## 11. Java 项目迁移

Room 同时支持 Java 与 Kotlin。旧 Java 项目可以先建立 Entity/DAO/Database，使用 LiveData 或 RxJava 查询；随后逐步引入 suspend/Flow。不要把数据库升级和整个数据层重写安排在同一次发布中。

## 12. 验收与练习

- [ ] 能解释 Entity、DAO、Database 的职责。
- [ ] 能编写带条件和排序的 SQL 查询。
- [ ] 能解释索引的收益和写入成本。
- [ ] 能用事务保证多步写入原子性。
- [ ] 能从 v1 安全迁移到 v2 并保留数据。
- [ ] 有 MigrationTestHelper 测试，不依赖人工猜测。

练习：v1 商品表升级到 v2，增加 favorite；v3 将价格字段从 Double 迁移为 priceCents Long，并验证旧数据转换规则。

思考：如果价格无法精确转换、旧数据存在异常值，Migration 应该如何处理并向产品/数据团队报告？

[上一案例](../05-retrofit-okhttp-repository/README.md) · [下一案例](../07-datastore-cache/README.md)


## 13. Sample Lab：Room 数据流与数据库迁移实战

首页的 `06 Room` 入口展示本地商品表。点击 Seed sample products 写入三条记录；点击 Toggle first favorite 更新第一条记录的收藏字段。Fragment 收集 DAO 暴露的 Flow，因此数据库更新会自动反映到页面。

源码阅读顺序：
1. `ProductEntity.kt`：表结构和默认列值。
2. `CatalogProductDao.kt`：SQL 查询、插入、更新和计数。
3. `CatalogDatabase.kt`：数据库实例和 schema version。
4. `CatalogMigrations.kt`：1→2 Migration，为旧表增加 category。
5. `CatalogRepository.kt`：封装本地数据访问。
6. `Case06ViewModel.kt`：把 Flow 绑定到 ViewModel 生命周期。
7. `CatalogDatabaseTest.kt`：Robolectric 验证 DAO/Flow 和迁移。

### 13.1 运行验收

- 点击 `06 Room`。
- 点击 Seed sample products，页面出现三条商品。
- 点击 Toggle first favorite，第一条商品的星标状态发生变化。
- 退出并重新进入案例，数据仍保留在本地数据库。
- 执行 `gradle :app:testDebugUnitTest`，确认 DAO/Flow 与迁移测试通过。

### 13.2 Migration 的关键点

当前 Sample 从数据库 v1 升级到 v2：旧表只有 id、title、isFavorite；v2 增加 category，迁移 SQL 使用默认值 `general`。当前测试以 Robolectric 创建 v1 测试数据库、写入旧数据，再使用 v2 Database + MIGRATION_1_2 打开数据库，确认旧记录仍在且新列值符合默认规则。此处并未使用 MigrationTestHelper；两种方式都可验证迁移，但讲义必须与实际测试实现保持一致。

示例显式注册 Migration，不使用 `fallbackToDestructiveMigration()`。生产项目还应把 schema JSON 纳入版本控制，并为每条仍受支持的升级路径建立迁移测试。


## 14. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
创建 Entity、DAO、RoomDatabase；用 Flow 观察本地数据，使用 suspend 写入。通过显式 Migration 将旧 schema 升级到新 schema。

### Complete
补齐 schema 导出与版本控制、所有受支持升级路径、索引/约束验证、事务边界，以及旧数据迁移后的内容校验。网络请求不得放在数据库事务中。

### Wrong → Fixed：缺少 Migration 时 destructive fallback
**触发：** 用户安装旧版本数据库，升级后没有可用迁移路径。**错误：** 使用 fallbackToDestructiveMigration() 自动删除并重建数据库，导致用户数据丢失。**根因：** 将迁移缺失当作可忽略的构建问题。**修复：** 为受支持版本提供显式 Migration；只有数据明确可丢弃且产品接受时才考虑 destructive fallback。**防回归：** 用历史 schema 创建旧数据库、插入旧数据、运行迁移并断言数据与新列默认值。

### 测试与实验
入口：Sample Lab「06 Room」。自动化测试：CatalogDatabaseTest，Robolectric/Room DAO、Flow 与 Migration 测试；执行 gradle :app:testDebugUnitTest。手工检查重新进入页面后数据仍存在。重置：使用案例提供的 Seed 操作；不要把清除应用数据当作迁移测试。测试覆盖当前示例的 1→2 路径，不代表所有生产历史版本均已覆盖。
