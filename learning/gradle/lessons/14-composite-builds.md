# 14. Composite Build 与构建逻辑拆分

> 目标：理解一个 Gradle Build 与多个独立 Build 的差异，掌握 includeBuild 在插件开发和本地库协作中的用途。

## 1. Multi-project Build 与 Composite Build

- Multi-project Build：一个 Settings 管理多个 Project，通常通过 `include(":module")`。
- Composite Build：多个独立 Gradle Build 通过 `includeBuild("path")` 组合，每个 Build 保留自己的 Settings 和项目模型。

它们不是同一概念，也不能互换。

## 2. includeBuild 的典型用途

```kotlin
pluginManagement {
    includeBuild("build-logic")
}
```

将构建逻辑作为独立 Build 管理，可以让约定插件有独立依赖和测试边界。

普通 Composite Build：

```kotlin
includeBuild("../shared-library")
```

可在本地开发时用 included build 替换某些外部模块依赖（需满足模块坐标和替换规则）。

## 3. 为什么 build-logic 常使用独立 Build

- 插件依赖与应用依赖隔离。
- 插件可以独立编译和测试。
- 主工程不需要把所有构建代码塞进 buildSrc。
- 多个项目可以复用同一套构建逻辑。
- 更容易明确 Gradle / AGP / KGP API 的依赖版本。

## 4. 替换规则与注意事项

Composite Build 自动替换规则基于 included build 发布的模块坐标等信息；若坐标不匹配，需要明确配置替换。不要假设目录名等于模块坐标。

本地替换可能掩盖远程发布制品的问题，因此发布前应再用真正的仓库依赖验证。

## 5. 版本和依赖隔离

Included build 可以拥有自己的依赖解析和插件依赖。不要假设主工程 Version Catalog 自动对所有 included builds 生效；需要明确共享或复制版本治理策略，避免构建逻辑和应用工具链漂移。

## 6. 实验与验收

1. 将 Convention Plugin 从 buildSrc 迁移到 build-logic included build。
2. 让主工程通过插件 ID 应用该插件。
3. 创建一个独立的本地 library build。
4. 在开发场景中用 Composite Build 替换远程依赖。
5. 对比 include 与 includeBuild 的 Settings 和项目模型。

**验收标准：** 能解释两种构建结构的边界，并能用 included build 开发和测试构建逻辑。
