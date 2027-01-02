# Android Modern Lab：综合实战工程

## 目标
以离线优先的商品/内容目录 App 串联 Android Modern 课程案例 01–24（其中 23–24 为 Guide-only）：列表、详情、搜索、收藏、设置、登录、同步、分页、测试、Release 和自适应布局。

## 推荐模块（随课程逐步拆分）
```text
app
core/model
core/network
core/database
core/datastore
core/designsystem
core/testing
data/repository
feature/home
feature/detail
feature/favorites
feature/settings
feature/login
```
不要第一天建立全部模块。01–04 先单模块；05–09 抽数据和基础能力；10–14 加分页、后台与 Compose；15–18 补质量与综合功能；19 单独实验 KMP。

## 完成定义
本次交付包含完整课程架构、24 个课程案例（22 个 Sample 案例 + 2 个 Guide-only 进阶专题）、关键代码模式和文档 CI。案例代码片段是教学示例，不冒充完整可编译 App。完整 Lab 源码应按案例逐阶段实现，并在 Android SDK/Gradle CI 验证后才能标记完成。
