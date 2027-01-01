# 13. 高级依赖解析与依赖治理

> 目标：从“能添加依赖”提升到“能控制依赖来源、版本选择、变体匹配和供应链风险”。

## 1. 依赖解析的完整链路

Gradle 解析依赖时需要考虑：
1. 声明的依赖坐标或项目依赖。
2. 依赖 Configuration 的属性。
3. 直接和传递依赖关系。
4. 版本约束、平台和冲突规则。
5. 组件元数据与变体属性。
6. 仓库顺序、内容过滤和可用制品。
7. 最终选择的组件变体和制品。

依赖树不是简单的文本列表；它反映某个 Configuration 的解析结果。

## 2. Constraints 与 Platforms

```kotlin
dependencies {
    constraints {
        implementation("com.example:codec:2.4.0") {
            because("Keep codec aligned with the supported runtime")
        }
    }
}
```

Constraint 表达版本约束，不等于在所有场景无条件强制版本。Platform/BOM 可集中声明一组相关模块的约束。是否使用 enforcedPlatform 应谨慎评估对消费者的影响。

## 3. 版本选择与冲突策略

Gradle 会按版本选择规则解决冲突。不要在不了解依赖图时直接使用 force。Force 可能压过上游库的兼容性预期，使构建通过但运行时出现 NoSuchMethodError 等问题。

诊断：

```bash
./gradlew :app:dependencyInsight --dependency guava --configuration debugRuntimeClasspath
```

## 4. Variant-aware Dependency Resolution

Android 和 JVM 依赖可能包含不同属性或变体，例如 API / Runtime、目标平台、构建类型等。Gradle 根据消费者和生产者属性选择兼容变体。出现 No matching variant 时，应该检查属性、插件类型和发布元数据，而不是盲目排除依赖。

## 5. Dependency Substitution

适用于本地开发替换模块、测试替身或迁移场景。替换规则会改变解析结果，应限制作用范围并记录原因。跨 Build 替换还涉及 Composite Build 和模块坐标匹配，见第 14 章。

## 6. 仓库治理

- 在 Settings 统一仓库入口。
- 使用内容过滤限制仓库可提供的 group/module。
- 避免同一坐标从多个不可信仓库获取。
- 内部 Maven 仓库应设置身份验证和 TLS。
- 不要把访问令牌硬编码进仓库 URL 或脚本。

## 7. Locking 与 Verification 的分工

- Dependency Locking 固定解析版本。
- Dependency Verification 校验下载制品与可信 checksum/签名元数据是否匹配。
- Version Catalog 集中管理声明。
- BOM/Constraints 影响版本选择。

四者解决不同问题，不能互相替代。

## 8. 实验与验收

1. 为一个依赖添加 Constraint。
2. 使用 dependencyInsight 观察版本选择。
3. 制造一次变体不匹配并定位原因。
4. 为 Maven 仓库添加内容过滤。
5. 解释 Catalog、BOM、Locking 和 Verification 的区别。

**验收标准：** 能从解析结果追溯依赖来源，能解释变体匹配，并能制定仓库治理规则。
