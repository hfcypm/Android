# 15. AGP Variant、Sources 与 Artifacts API

> 目标：掌握 Android Components 模型，理解插件如何针对不同 Android Variant 注册行为并安全消费或变换构建产物。

## 1. 为什么需要 Variant API

Android 工程可能有多个 Build Type 和 Flavor。插件若只按固定任务名或内部对象操作，很容易在 AGP 升级后失效。Android Components API 提供面向 Variant 的公开扩展点。

## 2. 关键阶段

- `finalizeDsl`：DSL 配置结束前的受支持调整点，具体可修改项受 API 限制。
- `beforeVariants`：Variant 创建前决定是否启用，并设置允许在该阶段调整的属性。
- `onVariants`：Variant 创建后读取 Variant 信息、注册任务和连接公开 API。

精确回调和可用属性应以目标 AGP 版本文档为准。

## 3. 访问 Variant

概念示例：

```kotlin
androidComponents {
    onVariants { variant ->
        logger.lifecycle("Variant = ${variant.name}")
    }
}
```

在独立 Gradle 插件中应使用 Android Components Extension 的公开 API，并正确处理插件应用顺序。不要通过字符串猜测 AGP 内部任务名称。

## 4. Sources API

Sources API 允许插件访问或扩展 AGP 支持的源码集合，例如生成的 Java/Kotlin 或资源来源。生成文件应放在 Gradle build 目录下，并通过受支持的 API 注册，避免直接写入 src/main 或 IDE 管理目录。

## 5. Artifacts API

Artifacts API 用于消费或变换受支持的构建产物。设计时要明确：
- 需要消费哪个 Artifact 类型？
- 是读取还是替换/追加？
- 变换是否保留原始产物语义？
- 多个插件同时处理时如何组合？
- 任务输入输出是否可缓存？
- 对哪些 Variant 生效？

API 类型和可操作 Artifact 会随 AGP 版本变化。

## 6. Instrumentation API

字节码插桩应优先使用 AGP 支持的 Instrumentation API，而不是旧 Transform API 或内部任务修改。必须评估性能、幂等性、类加载边界、Kotlin 生成字节码和 R8 交互。

## 7. 版本兼容策略

- 编译插件时依赖明确的 AGP API 版本。
- 声明支持的 AGP 范围。
- 对最低和最高支持版本执行插件测试。
- 不支持的版本应给出清楚错误，而不是静默跳过。
- 不把内部类作为公开插件 API 的一部分。

## 8. 实验与验收

1. 为每个启用的 Variant 输出一条信息。
2. 通过公开 API 过滤一个不需要的 Variant。
3. 注册一个生成文件任务，并把输出接入对应 Sources。
4. 阅读目标 AGP 版本的 Artifacts API 文档，列出可操作产物。
5. 在两个受支持 AGP 版本上运行测试。

**验收标准：** 能说明 Variant 生命周期，并能选择公开 Sources / Artifacts API 完成集成。
