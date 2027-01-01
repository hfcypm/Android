# 09. 构建生命周期、项目模型与任务图

> 目标：从“运行一个命令”深入到“Gradle 如何构造并执行一次 Build”，理解初始化、配置、执行和任务图。

## 1. 一次 Gradle Build 的三个阶段

1. **Initialization**：读取 Settings，确定参与构建的 Gradle Build 和 Project，加载 included builds。
2. **Configuration**：评估相关构建脚本、应用插件、创建/配置任务模型，并确定请求任务的依赖关系。
3. **Execution**：执行任务图中需要执行的任务，跳过 up-to-date 或可复用缓存的工作。

这不是“所有项目的所有任务都会执行”。配置阶段会评估构建模型中的项目脚本，但任务动作只对任务图中需要执行的任务运行。Configuration Cache 命中时，配置阶段还可能复用已保存的配置结果。

## 2. Settings 与 Project 模型

Settings 决定当前 Build 的项目结构和构建逻辑入口；Project 代表根项目或子项目。多个 Gradle Build 可以通过 Composite Build 组合，但仍然保留各自的构建边界。

```kotlin
rootProject.name = "Demo"
include(":app", ":core:network")
```

`:core:network` 是项目路径，不只是一个文件夹名称。目录映射可以自定义。

## 3. Task 是有向无环图中的节点

例如执行 `:app:assembleDebug`，Gradle 会根据任务依赖关系构建图。一个任务可能依赖编译、资源处理、Manifest 合并、打包等任务。具体任务名和图会随 AGP 版本、Variant 和插件变化。

```bash
./gradlew :app:assembleDebug --dry-run
./gradlew :app:assembleDebug --info
```

`--dry-run` 展示计划执行的任务，不代表任务动作已成功。

## 4. 注册、配置、执行

```kotlin
val verifyTask = tasks.register("verifyGreeting") {
    group = "verification"
    description = "Verify the sample build"
    doLast {
        check(true) { "Verification failed" }
    }
}
```

- 注册：创建任务提供者，任务可以保持惰性。
- 配置：设置任务属性、输入输出和依赖关系。
- 执行：运行任务动作。

任务配置代码本身不是任务动作。不要在配置阶段做昂贵 IO。

## 5. 生命周期任务与工作任务

生命周期任务通常用于聚合其他任务，例如 `check`、`build`；工作任务执行具体动作，例如编译或测试。不要把所有业务逻辑塞入一个聚合任务。聚合任务应通过依赖关系组合可独立诊断的任务。

## 6. 任务依赖关系

- `dependsOn`：声明依赖任务，保证依赖先执行。
- `mustRunAfter`：仅当两个任务都进入任务图时约束顺序，不会自动添加依赖。
- `shouldRunAfter`：尽可能遵守的软顺序约束。
- `finalizedBy`：任务完成后安排收尾任务，适用于清理或报告等场景。

不要用顺序约束替代真正的输入输出依赖。

## 7. 配置阶段常见反模式

- 在脚本顶层下载文件或访问网络。
- 遍历所有任务并强制配置。
- 读取所有子项目的模型并相互修改。
- 在配置阶段运行外部命令。
- 在 TaskAction 中访问 Project 或 Gradle 全局模型。

这些做法会伤害配置缓存、项目隔离和构建性能。

## 8. 实验

1. 运行 `./gradlew projects` 查看项目模型。
2. 运行 `:app:assembleDebug --dry-run` 查看任务图。
3. 创建两个独立 Task，并用 dependsOn 组合。
4. 比较 dependsOn 与 mustRunAfter 的执行行为。
5. 解释三个生命周期阶段分别做什么。

**验收标准：** 能画出一次 Build 的阶段和目标任务依赖图，并能识别配置期副作用。
