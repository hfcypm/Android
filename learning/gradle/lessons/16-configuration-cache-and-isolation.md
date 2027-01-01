# 16. Configuration Cache、并行与项目隔离

> 目标：理解配置缓存与任务缓存的区别，识别不兼容写法，并逐步让插件支持更现代的 Gradle 配置模型。

## 1. Configuration Cache 缓存什么

Configuration Cache 缓存构建配置阶段的结果，使后续相同构建请求在配置输入未变化时能够复用配置状态。它不是 APK 缓存，也不是任务输出缓存。

启用与验证：

```bash
./gradlew :app:assembleDebug --configuration-cache
```

项目属性 `org.gradle.configuration-cache=true` 可作为工程级设置，但应先验证插件兼容性。

## 2. 与 Build Cache 区别

| 机制 | 缓存内容 | 主要收益 |
|---|---|---|
| Configuration Cache | 配置模型/任务图相关状态 | 减少配置阶段耗时 |
| Build Cache | 可缓存任务的输出 | 避免重复执行任务 |
| Up-to-date | 当前工作目录任务输入输出状态 | 跳过未变化任务 |

三者可以同时使用，但排查问题时要区分。

## 3. 常见不兼容模式

- TaskAction 中访问 Project、Gradle 或其他项目模型。
- 配置阶段读取不受追踪的环境状态。
- 使用任意全局可变状态在任务间通信。
- 在配置阶段执行外部进程或网络请求。
- Task 对配置对象的引用无法被序列化或重建。

Gradle 的错误报告会指出部分不兼容访问。不要简单关闭缓存绕过问题；先定位访问来源。

## 4. 面向缓存的任务设计

- 用 Provider / Property 表达输入。
- 将任务动作封装在独立 Task 类型。
- 使用注入服务代替捕获 Project。
- 声明全部影响结果的输入。
- 让任务动作只依赖其属性和受支持服务。
- 避免隐式跨项目访问。

## 5. Parallel 与 Isolated Projects

`org.gradle.parallel=true` 允许在依赖关系和项目隔离条件满足时并行执行任务。它不是强制所有任务并发，也不保证任何项目都能加速。

Isolated Projects 旨在限制项目配置之间的共享和访问，帮助 Gradle 更安全地并行配置。其可用状态和限制随 Gradle 版本变化，应按官方文档逐步试用。

## 6. 迁移策略

1. 先运行 Configuration Cache，保存问题报告。
2. 按问题来源分类：自有脚本、第三方插件、AGP/KGP。
3. 优先修复自有构建逻辑。
4. 升级或替换不兼容插件。
5. 将缓存验证加入 CI。
6. 再评估并行和 Isolated Projects。

## 7. 实验与验收

1. 对工程执行两次带 configuration-cache 的构建。
2. 记录第二次是否复用缓存。
3. 在练习插件中加入一次不兼容访问，观察报告。
4. 修复访问方式并再次验证。
5. 开启并行执行，对比性能和内存占用。

**验收标准：** 能区分 Configuration Cache 与 Build Cache，能定位并修复至少一种不兼容写法。
