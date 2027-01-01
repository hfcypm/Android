# 18. Gradle、AGP、JDK 与 Kotlin 版本治理

> 目标：理解 Android 构建工具链的多个版本维度，制定可验证、可回滚的升级策略。

## 1. 不要把 Java 版本理解成一个数字

至少区分：
- Gradle Wrapper 版本。
- AGP 版本。
- 运行 Gradle 的 JDK。
- Java Toolchain 版本。
- Java sourceCompatibility / targetCompatibility。
- Kotlin Gradle Plugin 版本。
- Kotlin JVM target。
- compileSdk / targetSdk / Build Tools。

这些版本相互关联，但职责不同。

## 2. Gradle 运行 JDK 与 Toolchain

Gradle Daemon 使用某个 JDK 运行；Java Toolchain 可为编译任务选择编译 JDK。两者可以不同，但必须符合 Gradle 和 AGP 的兼容要求。

```kotlin
java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}
```

这段配置用于 Java Toolchain，不等于强制 Gradle Daemon 使用 JDK 17。

## 3. Java / Kotlin 字节码目标

Java 编译目标与 Kotlin JVM target 应保持项目预期一致。若不一致，可能出现构建校验错误或产物兼容性问题。Android 项目还要考虑 D8/R8、Android API 和 desugaring。

配置方式会随 Kotlin/AGP 版本演进；应使用目标插件版本推荐的 DSL，不要混合旧版 `kotlinOptions` 示例和新版 compilerOptions DSL。

## 4. 版本兼容矩阵

维护一份机器可读或文档化矩阵：

| 组件 | 当前选定版本 | 依据 |
|---|---|---|
| Gradle Wrapper | 项目锁定值 | AGP 最低/最高支持范围 |
| AGP | 项目锁定值 | Android 工具链需求 |
| Gradle JDK | CI 与开发机一致 | Gradle / AGP 要求 |
| KGP | 项目锁定值 | Kotlin 与 Gradle/AGP 兼容要求 |
| Java Toolchain | 项目锁定值 | 语言和字节码目标 |
| compileSdk | 项目锁定值 | Android API 需求 |

不要在教材中给一个永久有效的版本组合。官方兼容表会随时间变化。

## 5. 升级顺序

建议流程：
1. 阅读 AGP 和 Gradle Release Notes。
2. 确认目标 AGP 所需 Gradle 和 JDK。
3. 检查 Kotlin 插件兼容性。
4. 升级 Wrapper 和插件版本。
5. 修复弃用 API。
6. 运行 Sync、单测、Lint、Debug 和 Release。
7. 验证自定义插件和 CI。
8. 记录升级前后构建时间、产物和问题。
9. 保留回滚提交。

## 6. Wrapper 与分发校验

提交 Wrapper 脚本和配置。对于高安全要求项目，配置 Gradle distribution checksum，并审查 Wrapper 文件变更。不要仅依赖开发者本机安装的 Gradle。

## 7. 实验与验收

1. 记录项目所有工具链版本。
2. 查阅官方兼容矩阵，判断当前组合是否受支持。
3. 在独立分支升级一个工具链组件。
4. 跑完整质量门禁并比较产物。
5. 写一份升级/回滚记录。

**验收标准：** 能区分运行 JDK 和编译 Toolchain，能用兼容矩阵指导升级，而不是盲目修改版本号。
