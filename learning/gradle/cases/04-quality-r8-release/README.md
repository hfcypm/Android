# 案例 04：测试、Lint、R8 与 Release

**目标：** 将“能编译”提升为“具备基础质量门禁的可发布构建”。

## 前置知识
完成案例 03；理解 Debug / Release 和单元测试概念。

## 代码位置
- lab/android-app/src/test：App 本地单元测试。
- lab/core/common/src/test：Library 本地单元测试。
- lab/android-app/proguard-rules.pro：项目自定义 R8 规则。
- lab/build-logic/src/main/kotlin/lab.android.application.gradle.kts：Release 混淆配置。

## 实验步骤
1. 执行 gradle :android-app:testFreeDebugUnitTest。
2. 执行 gradle :core:common:testDebugUnitTest。
3. 执行 gradle :android-app:lintFreeDebug，查看 HTML 报告。
4. 执行 gradle :android-app:assembleProRelease。
5. 检查 Release APK，理解 R8 在构建链路中的位置。
6. 修改一个无效的 ProGuard 规则或引入可检测的 Lint 问题，观察质量任务如何反馈，再恢复代码。

## 验收
- 能区分单元测试、Lint 和 R8。
- 能解释为什么 Release 变体开启 minification。
- 能找到测试报告、Lint 报告和 Release APK。
- 能说明签名配置与代码混淆是两件不同的事。

示例不包含真实签名密钥。真实 Release 签名应通过安全的 CI Secret 注入，不能把密钥提交到仓库。

**完成后进入：** [案例 05：自定义插件与 TestKit](../05-plugin-testkit/README.md)。
