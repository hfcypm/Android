> Android Modern · 案例 09 · 基础
>
> **内容状态：Guide（详细讲义）**。Hilt 插件、KSP/KAPT 与 Android Gradle Plugin 版本需按项目兼容矩阵配置。

# 案例 09：依赖注入与 Hilt

## 0. 学习目标

理解依赖注入（DI）解决的是对象创建和依赖关系管理问题。掌握构造器注入、@Binds、@Provides、Component、Scope，并能解释为什么 Hilt 不是 Service Locator，也不应该把所有对象都标成 Singleton。

## 1. 从手动 new 到依赖图

传统写法：

~~~kotlin
class ProductViewModel {
    private val api = Retrofit.Builder().build().create(ProductApi::class.java)
    private val repository = ProductRepository(api)
}
~~~

问题：
- ViewModel 自己决定网络实现，职责膨胀。
- 测试时难以替换 Fake。
- 创建规则散落各处，依赖关系隐藏。
- 生命周期和共享实例策略不统一。

构造器注入把依赖显式表达出来：

~~~kotlin
class ProductViewModel(
    private val repository: ProductRepository
) : ViewModel()
~~~

## 2. 先掌握三种注入方式

**@Inject constructor**：你的类可以通过构造器创建，依赖也能继续解析。

~~~kotlin
class DefaultProductRepository @Inject constructor(
    private val api: ProductApi,
    private val dao: ProductDao
) : ProductRepository
~~~

**@Binds**：把接口绑定到已有实现，方法体不需要手动 new。

~~~kotlin
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindProductRepository(
        impl: DefaultProductRepository
    ): ProductRepository
}
~~~

**@Provides**：用于第三方类或需要自定义构造过程的对象，例如 Retrofit、OkHttp、Room。

~~~kotlin
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient =
        OkHttpClient.Builder().build()

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://api.example.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()

    @Provides
    fun provideProductApi(retrofit: Retrofit): ProductApi =
        retrofit.create(ProductApi::class.java)
}
~~~

## 3. Component 与 Scope

Hilt Component 表示依赖对象的生命周期范围。常见范围：
- SingletonComponent：应用进程级。
- ActivityRetainedComponent：跨 Activity 配置变化保留。
- ViewModelComponent：ViewModel 范围。
- ActivityComponent：Activity 实例范围。
- FragmentComponent：Fragment 实例范围。

Scope 的含义是“在这个 Component 范围内复用实例”，不是“这个对象永远存在”。错误 Scope 会导致不必要的共享或对象过早销毁。

不要把每个类都标注 @Singleton。Repository 若无状态、可安全共享，可能适合应用级；页面状态应归 ViewModel；View、Activity 不应被 Singleton 持有。

## 4. Application 与 Android 入口

Application 标注 @HiltAndroidApp，Activity/Fragment 标注 @AndroidEntryPoint。ViewModel 使用 @HiltViewModel 和 @Inject constructor。具体 Gradle 插件、依赖和 kapt/ksp 配置要统一，不要混用不兼容版本。

~~~kotlin
@HiltViewModel
class ProductViewModel @Inject constructor(
    private val repository: ProductRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel()
~~~

## 5. 依赖图与循环依赖

建议先画图：

~~~text
ProductFragment
  -> ProductViewModel
      -> ProductRepository
          -> ProductApi
          -> ProductDao
              -> AppDatabase
          -> Retrofit
              -> OkHttpClient
~~~

如果 A 依赖 B、B 又依赖 A，通常说明职责边界不清。不要第一反应就使用 Provider/Lazy 遮住循环；先拆接口、事件方向或模块职责。

## 6. 测试替换实现

测试时可以用 FakeProductRepository 替换 ProductRepository。DI 的价值不只是自动生成对象，更是让业务依赖抽象边界，测试能控制依赖行为。

## 7. 常见错误

- 所有对象都标 @Singleton。
- 接口绑定与第三方对象构造混用 @Binds/@Provides。
- 在业务类中主动从容器取对象，形成 Service Locator。
- 为绕过循环依赖滥用 Provider。
- Fragment/ViewModel 直接持有 Application Context 之外的 UI Context。
- DI 模块散落且命名不清，无法定位对象创建规则。
- KAPT/KSP 与 Kotlin/AGP/Hilt 版本不兼容。

## 8. 实操步骤

1. 画出现有商品详情页对象依赖图。
2. 将 ViewModel 改为构造器注入 Repository。
3. 为 Repository 接口添加 @Binds。
4. 为 Retrofit、OkHttp、Room 添加 @Provides。
5. Application 与页面入口启用 Hilt。
6. 检查各依赖 Scope 是否符合生命周期。
7. 用 Fake Repository 编写 ViewModel 测试。

## 9. Java 项目迁移

如果旧项目使用 Dagger 2，Hilt 是建立在 Dagger 之上的 Android 集成方案，迁移时可以先保留现有 Dagger 图，按 feature/入口逐步迁移。若项目规模很小，手动构造依赖也可能足够；DI 框架不是每个应用的硬性要求。

## 10. 验收与练习

- [ ] 能解释构造器注入、@Binds、@Provides 的区别。
- [ ] 能画出一个页面的依赖图。
- [ ] 能说明 Singleton 与 ViewModel Scope 的生命周期差异。
- [ ] 能用 Fake 替换 Repository。
- [ ] 能定位循环依赖并从设计上解决。

练习：把 Api、Dao、Repository、ViewModel 注入商品页面；再写一个测试模块替换 Repository。思考：为什么让 Fragment 自己从 Hilt EntryPoint 取 Repository，通常不如构造器注入 ViewModel 清晰？

[上一案例](../08-navigation-deeplink-backstack/README.md) · [下一案例](../10-paging3/README.md)


## 12. Sample Lab：Hilt 依赖注入实战

首页点击 `09 Hilt`。本案例复用 Case 05 的 Retrofit API 和 Repository，但对象创建不再由 Fragment 手动完成，而是交给 Hilt。

对象关系：
- `AndroidModernApplication`：`@HiltAndroidApp`，建立应用级容器。
- `MainActivity` 与 `Case09Fragment`：`@AndroidEntryPoint`，允许 Android 组件接入容器。
- `NetworkModule`：在 `SingletonComponent` 中提供 PostsApi 与 PostsRepository。
- `Case09ViewModel`：通过 `@HiltViewModel` 和构造函数 `@Inject` 获得 Repository。
- Fragment 使用 `by viewModels()` 获取由 Hilt 创建的 ViewModel。

### 12.1 运行验收

1. 启动 Sample Lab，点击 `09 Hilt`。
2. 点击 Load injected repository。
3. 网络可用时显示 post 标题；网络失败时显示错误状态。
4. 执行 `gradle :app:testDebugUnitTest`，验证 ViewModel 可使用 Fake Repository 独立测试。注意：当前 `Case09ViewModelFakeRepositoryTest` 是手动注入 Fake 的 ViewModel 单元测试，不是 Hilt Component/依赖图集成测试；Hilt 依赖图由编译期代码生成与构建验证。

### 12.2 依赖注入边界

Hilt 负责对象创建与生命周期 Scope，不会自动设计 Repository 的职责，也不会自动处理网络错误。SingletonComponent 适合应用级共享对象；ViewModel 的生命周期仍由 ViewModelStore 管理。不要为了使用 Hilt 而把所有对象都标记为 Singleton。


## 13. 标准化实验：Minimum / Complete / Wrong → Fixed

### Minimum
通过构造器注入让 ViewModel 依赖 Repository；当前 Sample 的 NetworkModule 使用 @Provides 创建 PostsApi 与 RetrofitPostsRepository。@Binds 可作为接口实现绑定的替代方式，适合直接绑定已有实现，不是当前 Sample 的实际写法。

### Complete
补齐 Application/AndroidEntryPoint 接入、ViewModel 注入、Scope 生命周期审查、Fake 替换和构建期依赖图验证。不要将所有对象机械标记为 Singleton。

### Wrong → Fixed：把页面对象绑定到 SingletonComponent
**触发：** 应用级对象持有 Activity、Fragment、View 或页面状态。**错误：** 页面对象可能被应用级实例长期持有，造成泄漏或跨页面状态污染。**根因：** 把 Scope 理解为“越长越好”。**修复：** UI 状态归 ViewModel；Activity/Fragment 依赖使用匹配的 Component；应用级单例只持有可安全共享的非 UI 依赖。**防回归：** 检查依赖图与 Scope，并运行 ViewModel Fake Repository 测试及 Hilt 编译验证。

### 测试与实验
入口：Sample Lab「09 Hilt」。自动化：`Case09ViewModelFakeRepositoryTest` 验证 ViewModel 可替换 Fake；Gradle 构建验证 Hilt 依赖图。手工点击 Load injected repository。重置：重新进入页面。构建通过只证明依赖图可生成，不证明 Scope 设计一定正确。
