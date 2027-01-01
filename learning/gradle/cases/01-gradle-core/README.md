# 案例 01：Gradle 核心机制

**目标：** 不依赖 Android SDK，先理解 Gradle 自身的 Build、Project、Task 和构建逻辑。

## 前置知识
了解 Java 类、方法和基本命令行操作即可。

## 代码位置
- lab/app：JVM 应用入口。
- lab/core/domain：纯 Java Library。
- lab/build-logic：独立 included build，提供约定插件和自定义 Task。

## 实验步骤
1. 在 learning/gradle/lab 执行 gradle projects，观察 Project 结构。
2. 执行 gradle :app:run，确认应用依赖 :core:domain。
3. 执行 gradle :app:generateBuildInfo，找到生成文件。
4. 连续执行两次 gradle :app:generateBuildInfo --info，观察 UP-TO-DATE。
5. 查看 build-logic 中的 convention plugin 和 GenerateBuildInfoTask。

## 验收
- 能区分 Build、Project、Task。
- 能解释 :app 为什么依赖 :core:domain。
- 能指出 Task 的输入、输出及其声明位置。
- 能说明 included build 与普通 subproject 的区别。

**完成后进入：** [案例 02：Android 多模块工程](../02-android-multimodule/README.md)。
