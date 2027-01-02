> Android Modern · 案例 08 · 基础
>
> **内容状态：Guide（详细讲义）**。Navigation 版本、Compose/View 用法和深链配置按项目依赖选择。

# 案例 08：Navigation、深链与返回栈

## 0. 学习目标

掌握页面导航图、参数传递、返回栈、Deep Link/App Link 与登录后续接流程。核心原则：**导航传递稳定标识，不传递大型业务对象；外部深链输入必须视为不可信数据。**

## 1. 为什么需要导航组件

手写 FragmentTransaction、Bundle key 和返回逻辑，容易产生重复页面、参数错配、返回栈不一致。Navigation 将目的地、动作、参数和返回栈操作集中描述，但它不替代业务授权与数据校验。

## 2. 只传 ID，不传完整对象

推荐导航参数：
- productId
- orderId
- tab / filter 等小型 UI 参数

不推荐把整份 Product、Bitmap 或大型 JSON 放入 Bundle。原因：
- Bundle 有大小限制，可能导致 TransactionTooLargeException。
- 页面对象可能过期或与数据库不一致。
- 外部深链只能提供字符串，不能可信地提供完整对象。
- 传 ID 后，目标页可从 Repository 读取最新数据并检查权限。

## 3. View Navigation 的基本思路

使用 Navigation Graph 声明列表页与详情页，详情目的地定义 productId 参数。列表页只传 ID，详情 ViewModel 根据 ID 加载商品。实际 XML graph 和 Safe Args 插件配置应以工程版本为准。

~~~kotlin
val action = ProductListFragmentDirections
    .actionProductListToProductDetail(productId = product.id)
findNavController().navigate(action)
~~~

如果项目未使用 Safe Args，可用 Bundle，但 key 应集中定义，读取时要校验缺失和格式。

## 4. Compose 类型安全 Route 的基本思路

~~~kotlin
@Serializable
data class ProductRoute(val productId: String)

NavHost(navController, startDestination = ProductListRoute) {
    composable<ProductRoute> { entry ->
        val route = entry.toRoute<ProductRoute>()
        ProductRouteScreen(productId = route.productId)
    }
}
~~~

上面是类型安全 route 的示意，需启用对应 Kotlin Serialization 和 Navigation Compose 版本。不同 Navigation 版本 API 可能不同，先检查版本文档，不要把不同版本写法混用。

## 4.1 Navigation 2 类型安全 route（新 Compose 代码默认）

Navigation Compose / Kotlin DSL 从 Navigation 2.8.0 起支持类型安全 route。route 使用 Kotlin Serialization 标注的 object/data class；它能在编译期检查参数形状，但不能替代运行时业务校验、授权或深链输入验证。

~~~kotlin
@Serializable
data object ProductListRoute

@Serializable
data class ProductDetailRoute(val productId: String)

NavHost(
    navController = navController,
    startDestination = ProductListRoute
) {
    composable<ProductListRoute> {
        ProductListScreen(
            onProductClick = { id ->
                navController.navigate(ProductDetailRoute(id))
            }
        )
    }
    composable<ProductDetailRoute> { entry ->
        val route = entry.toRoute<ProductDetailRoute>()
        ProductDetailScreen(productId = route.productId)
    }
}
~~~

View/XML Navigation 可继续使用 XML graph + Safe Args；不要为了类型安全而强迫存量 Fragment 项目迁移 Compose。类型安全 route 需要 Kotlin Serialization plugin 与兼容 Navigation 依赖。

## 5. 返回栈与任务栈

- navigate：压入新的目的地。
- popBackStack：返回上一个目的地。
- popUpTo：清理一段返回栈，常用于登录完成后清除登录流程。
- launchSingleTop：避免顶部重复创建同一目的地，但不等于全局去重。
- restoreState/saveState：适用于特定导航状态恢复场景，需明确预期。

登录成功后通常不应让用户按返回键回到登录页；可清理登录目的地并进入主界面。登出时也要清理受保护页面，防止返回栈残留。

## 6. Deep Link 与 Android App Links

Deep Link 将 URI 映射到应用目的地；App Links 通过域名验证将 HTTPS 链接关联到应用。配置包括：
1. 定义 URI scheme/host/path。
2. 在 manifest 声明 intent-filter。
3. 对 App Links 配置域名验证文件。
4. 解析参数并验证格式。
5. 根据当前登录状态决定进入页面还是先登录。

外部 URI 不是可信命令。对 productId、redirect 参数、优惠码和 returnUrl 做白名单校验，禁止任意外部 URL 直接跳转敏感页面。

## 7. 登录后续接操作

例：用户点击分享链接进入商品详情，但尚未登录：
- 保存待执行意图（如目标 productId + action=favorite）。
- 导航到登录页。
- 登录成功后重新检查用户权限和商品存在性。
- 执行原意图，再导航到目标页面。
- 登录取消则清理或保留待执行意图，规则需明确。

不要把任意外部 Intent 原样序列化并在登录后重放。

## 7.1 多返回栈、进程恢复与测试边界

Bottom navigation 常见需求是每个顶级 tab 保留自己的 back stack。Navigation 2 的 saveState/restoreState、launchSingleTop、popUpTo 组合需按产品行为验证，尤其是切换 tab、重复点击当前 tab、深链进入非当前 tab 和进程重建。不要只凭一段常见代码片段断言所有组合都能恢复。

Navigation 2 常见多返回栈的 Compose 形态（示意；实际 start destination 与 route 类型按项目定义）：

~~~kotlin
navController.navigate(selectedTopLevelRoute) {
    popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
    }
    launchSingleTop = true
    restoreState = true
}
~~~

每个顶级目的地切换时保存当前栈，返回时恢复对应栈。类型安全 route 不会自动保证多返回栈语义正确；仍需在实际导航图中验证。

类型安全 route 也可以声明 Compose deep link：

~~~kotlin
composable<ProductDetailRoute>(
    deepLinks = listOf(
        navDeepLink<ProductDetailRoute>(
            basePath = "https://example.com/products"
        )
    )
) { entry ->
    val route = entry.toRoute<ProductDetailRoute>()
    ProductDetailScreen(route.productId)
}
~~~

Deep link path 与 route 属性序列化规则必须与外部 URI 契约一致。App Links 域名验证仍需 Digital Asset Links；route 解析成功不等于用户已登录或有资源访问权限。

至少测试：
- 每个顶级 tab 的独立返回栈。
- 从详情切换 tab 再切回，滚动/筛选状态是否保留。
- 深链冷启动进入详情后返回到合理的父页面。
- 系统进程回收后，route 参数与必要 UI 状态恢复。
- 登录/登出时清理受保护的 back stack。

## 7.2 Navigation 3 的定位：了解，不替换本课

Navigation 3 是面向 Compose 的导航库：应用持有可观察 back stack（key 列表），通过 NavDisplay 和 entry/decorator/scene strategy 将 key 映射到 UI；它允许更直接地控制 back stack，并支持多 destination 同时呈现和自适应 scene。

适合评估的场景：
- 新建 Compose-only 应用，需要完全自定义 back stack 行为。
- 复杂多栈、多 pane、窗口变化时多个 destination 同时显示。
- 团队愿意承担更显式的状态保存、deep link、entry 生命周期和测试责任。

暂不迁移的场景：
- 当前 Navigation 2 / XML graph 已稳定，只有普通列表详情和深链需求。
- 项目仍以 Fragment/View 为主。
- 团队尚未建立类型安全 route、多返回栈和进程恢复测试。
- 迁移收益不足以覆盖 API/生态学习和重写测试成本。

推荐顺序：先把 Navigation 2 升到支持类型安全 route 的版本，消除字符串 route；补齐多栈/深链/恢复测试；再做小型 spike 对比 Navigation 3。Nav3 不是 Navigation 2 的必须升级版，也不代表旧案例过时。

## 8. 常见错误

- 传递大型 Parcelable/Serializable 对象。
- 把深链参数当成可信用户输入。
- App Links 没做域名验证。
- 登录成功后未清理登录页面返回栈。
- 每次重组/重复点击都执行导航。
- 将 Activity task stack 与 Navigation back stack 混为一谈。
- 页面直接依赖前一页的内存对象，导致深链冷启动失败。

## 9. 测试与调试

使用 adb 验证 URI：

~~~bash
adb shell am start -W -a android.intent.action.VIEW \
  -d "https://example.com/products/p-100" \
  com.example.app
~~~

测试：
- 应用冷启动与热启动。
- 已登录/未登录。
- 未知 productId、非法字符、缺失参数。
- 重复点击链接。
- 登录后返回目标页。
- 返回栈清理和横竖屏重建。
- App Links 未验证时浏览器兜底行为。

## 10. Java/XML 渐进迁移

可以先把一个 Fragment 流程迁移到 Navigation Component，其余 Activity 继续保留。先统一目的地参数与返回规则，再处理深链，不要同时重构整个应用的 Activity Task 设计。

## 11. 验收与练习

- [ ] 能画出列表→详情→登录→回到详情的导航图。
- [ ] 页面间只传稳定 ID 和必要小参数。
- [ ] 深链参数校验并处理冷/热启动。
- [ ] 登录/登出正确清理返回栈。
- [ ] 未知 ID、未登录和非法 URI 有明确结果。

练习：实现商品分享链接，登录后继续收藏。思考：如果用户点击链接时商品存在，登录完成时商品已下架，应该展示什么页面？

[上一案例](../07-datastore-cache/README.md) · [下一案例](../09-dependency-injection-hilt/README.md)

## 14. 官方资料

- [Navigation type safety（2.8.0+）](https://developer.android.com/guide/navigation/design/type-safety)
- [Navigation 3 概览](https://developer.android.com/guide/navigation/navigation-3)
- [Navigation 2 → 3 migration guide](https://developer.android.com/guide/navigation/navigation-3/migration-guide)


## 12. Sample Lab：Navigation、稳定参数与 Deep Link 实战

首页点击 `08 Navigation` 会打开独立的 `Case08Activity`，其内容由 Navigation Host 和 `case08_nav_graph.xml` 管理。

源码阅读顺序：
1. `Case08Activity.kt`：承载 NavHost。
2. `case08_nav_graph.xml`：声明列表页、详情页、action、productId 参数和 HTTPS Deep Link。
3. `Case08ListFragment.kt`：只传递稳定的 productId。
4. `Case08DetailFragment.kt`：读取参数并校验。
5. `ProductRouteParser.kt`：拒绝空值、过长值和路径穿越字符。
6. `ProductRouteParserTest.kt`：验证合法与非法参数。

### 12.1 运行验收

- 点击首页 `08 Navigation`。
- 在列表页点击 Open product p-100，应进入详情页并显示 productId。
- 使用系统返回，应回到列表页。
- 执行 `gradle :app:testDebugUnitTest`，确认路由标识校验测试通过。
- 可以使用 adb 测试示例 URI：`https://example.com/products/p-100`。

### 12.2 安全边界

示例 Manifest 声明了可浏览的 HTTPS intent-filter，域名仅为演示用途，未配置 Digital Asset Links，因此不代表已验证的生产 App Links。生产接入必须由自己控制域名并部署 `/.well-known/assetlinks.json`，并在目标页重新校验 ID、登录状态和业务权限。Deep Link 参数不是授权凭据。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
声明列表与详情目的地，只传递稳定的 productId；详情页读取参数后通过解析器校验，再加载对应数据。

### Complete
补齐冷启动/热启动、登录前后返回栈、未知 ID、重复链接、未登录状态和 App Links 域名验证边界。示例域名仅用于演示，不能声称已验证。

### Wrong → Fixed：把外部 Deep Link 参数当作可信输入
**触发：** 外部应用发送缺失、超长或包含路径穿越字符的 productId。**错误：** 未校验参数就导航或访问资源。**根因：** 将 URI 匹配误认为身份/业务授权。**修复：** 通过 ProductRouteParser 做格式、长度和白名单校验；详情页仍需检查登录状态、资源存在性与业务权限。**防回归：** 单元测试覆盖合法 ID、空值、超长值和非法字符，并用 adb 验证冷启动链接。

### 测试与实验
入口：Sample Lab「08 Navigation」。自动化：ProductRouteParserTest，JVM 单元测试；执行 gradle :app:testDebugUnitTest。手工验证列表→详情→返回及 adb Deep Link。重置：返回首页重新进入。URI 命中不证明 Digital Asset Links 已配置或 App Links 已通过域名验证。
