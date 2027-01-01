> Android Modern · 案例 07 · 基础
>
> **内容状态：Guide（讲义已整理）**。是否已实现、运行和测试，请以本案例的实操记录为准。

# 案例 07：DataStore 与缓存策略

### 1. 要解决的问题
SharedPreferences 模型弱；结构化列表不应塞偏好设置。

### 2. 核心心智模型
Preferences 存小型键值；Proto 存 schema 设置；Room 存业务数据。

### 3. 分步实施
1. 创建单一 DataStore
2. 封装 SettingsRepository
3. edit 原子写
4. Room 缓存业务数据
5. 定义 TTL 和缓存策略。

### 4. 核心代码
```kotlin
val theme = dataStore.data.map { it[THEME_KEY] ?: "system" }
suspend fun setTheme(v: String) { dataStore.edit { it[THEME_KEY] = v } }
```

**代码理解：** 谁创建和持有关键对象？它在哪个线程/协程执行？生命周期结束、请求取消或发生异常时会怎样？

### 5. 独立练习
主题即时生效；商品先展示 Room 缓存再刷新网络。

### 6. 运行与测试验证
断网启动、缓存过期、并发写入、重启验证。

### 7. 常见错误
UI 不直接访问 DataStore；缓存必须有失效规则。

### 8. 验收清单
- [ ] 能用自己的话解释本课解决的问题和核心概念。
- [ ] 能从空白文件按步骤完成最小实现。
- [ ] 能处理至少一个失败、取消、重建或边界场景。
- [ ] 有自动化测试或可重复的运行验证记录。
- [ ] 能说明如何在现有 Java/XML 工程中渐进引入。

### 9. 小测验
主题偏好与商品列表分别放哪里？

---

---

[上一案例](../06-room-sql-migration/README.md) · [下一案例](../08-navigation-deeplink-backstack/README.md)
