# 案例 05：自定义插件与 TestKit

**目标：** 从“会使用插件”进阶到“能编写并验证自己的 Gradle 插件”。

## 前置知识
完成案例 01–04；熟悉 Kotlin 基础、Task、Provider / Property。

## 代码位置
- lab/build-logic/src/main/kotlin/lab/gradle/GreetingPlugin.kt：插件入口。
- lab/build-logic/src/main/kotlin/lab/gradle/GreetingTask.kt：自定义 Task。
- lab/build-logic/src/test/kotlin/lab/gradle/GreetingPluginTest.kt：TestKit 功能测试。
- lab/build-logic/build.gradle.kts：插件 ID、测试依赖和测试任务配置。

## 实验步骤
1. 执行 gradle -p build-logic test。
2. 阅读测试代码，观察 TestKit 如何创建临时工程并运行 Gradle。
3. 修改 GreetingTask 的默认 recipient，再运行测试。
4. 修改插件注册的任务名，观察测试是否能捕获行为变化。
5. 讨论如何把插件从 included build 拆分为独立插件工程并发布到插件仓库。

## 验收
- 能区分 Plugin 与 Task。
- 能解释 Property 为什么优于在配置阶段直接读取普通变量。
- 能解释 TestKit 与普通单元测试的差异。
- 能独立为插件增加一个输入属性并补充功能测试。

**完成后进入：** [案例 06：依赖治理与构建供应链](../06-dependency-governance/README.md)。
