# 05. 自定义 Gradle 插件与 AGP API

> 目标：掌握插件生命周期、扩展对象和公开 API 的基本用法，理解通用 Gradle 插件与 Android 专属插件的边界。

## 1. 什么时候值得写插件

适合插件化的内容：
- 多个模块重复出现的构建约定。
- 有明确输入输出的代码生成或校验任务。
- 统一的构建元数据注入。
- 团队级质量门禁。

不适合插件化的内容：
- 只在一个模块使用的一行配置。
- 与业务逻辑强耦合的脚本。
- 依赖 AGP 内部类、反射或任务名称猜测的临时 hack。

## 2. 插件的基本结构

```text
build-logic/convention/
├── build.gradle.kts
└── src/main/kotlin/
    ├── ExamplePlugin.kt
    └── ExampleExtension.kt
```

插件模块使用 `java-gradle-plugin` 注册 ID 与实现类。插件应声明自己依赖的 Gradle API、AGP API 或 KGP API，不要把这些 API 的版本兼容性混在一起。

## 3. Extension：把配置交给使用者

```kotlin
abstract class BuildInfoExtension {
    abstract val channel: Property<String>
}
```

插件应用时注册 Extension：

```kotlin
class BuildInfoPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create(
            "buildInfo",
            BuildInfoExtension::class.java
        )
    }
}
```

真实插件应优先使用抽象属性和 Provider/Property 类型，让 Gradle 管理惰性配置和任务输入。

## 4. 插件设计原则

1. 应用插件时只做必要的模型注册和约定配置。
2. 避免在 apply 阶段执行重型 IO 或网络访问。
3. 不要让任务动作捕获整个 Project。
4. 通过 Extension 提供稳定、可验证的用户配置。
5. 将工作委托给独立 Task 类型。
6. 对不支持的插件组合给出明确错误信息。

## 5. AGP Variant API

AGP 提供 Android 专属的 Variant 模型。现代 Android 插件应优先使用公开的 Android Components API，而不是依赖内部 Variant 类型或修改 AGP 私有任务。

```kotlin
class VariantLoggingPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.pluginManager.withPlugin("com.android.application") {
            val androidComponents = project.extensions
                .getByType(com.android.build.api.variant.AndroidComponentsExtension::class.java)

            androidComponents.onVariants { variant ->
                project.logger.lifecycle("Configured variant: ${variant.name}")
            }
        }
    }
}
```

这是概念示例；AndroidComponentsExtension 的泛型参数和注册方式应按所用 AGP 版本核对。不要将该片段当作所有 AGP 版本都可直接复制的通用实现。

## 6. Variant API 的职责

- `beforeVariants`：在 Variant 创建前调整是否启用及受支持的构建选项。
- `onVariants`：在 Variant 模型可用后注册与该变体相关的逻辑。
- Sources API：访问或扩展受支持的源码集合。
- Artifacts API：以受支持方式消费或变换构建产物。

具体能力随 AGP 版本演进，开发插件时应查看当前目标版本的官方 API 文档。

## 7. 不要依赖内部 API

以下做法风险较高：
- 导入 `com.android.build.gradle.internal.*`。
- 强转到 AGP internal output 实现类。
- 通过字符串拼接猜测内部任务名。
- 反射修改 AGP 内部对象。
- 在多个 AGP 版本中没有测试就宣称兼容。

内部实现变化可能导致插件在升级后失效。公开 API 不意味着永远不变，但有明确兼容承诺和迁移文档。

## 8. 实验与验收

1. 创建一个只输出插件配置值的 Gradle 插件。
2. 加入 Extension，并通过 Property 配置 channel。
3. 在 Android 项目中注册插件。
4. 使用公开 Variant API 打印实际启用的 Variant。
5. 检查代码中是否引用 AGP internal 包。

**验收标准：** 能区分 Gradle API 与 AGP API，能创建 Extension，并能解释公开 API 与内部 API 的维护风险。
