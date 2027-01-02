# Android Engineering Learning Hub

**面向 Android 开发学习的系统化知识库与实战资源**。从 Java/XML 存量项目，到 Kotlin、Jetpack、Compose、Gradle 工程化与生产级质量实践。

## 技术专题

| 专题 | 内容 | 入口 |
|---|---|---|
| Gradle 工程化 | 构建模型、依赖治理、多模块、插件、AGP API、性能与供应链 | [进入 Gradle 专题](learning/gradle/README.md) |
| Android 现代化开发 | View Binding、ViewModel、Coroutines、Flow、Room、Compose、测试、R8、平台能力 | [进入 Android Modern](learning/android-modern/README.md) |

## 推荐学习路线

```mermaid
flowchart LR
 A[Android 基础与存量维护] --> B[Gradle 工程化]
 B --> C[Kotlin 与现代架构]
 C --> D[数据层与异步]
 D --> E[Compose 与 UI 迁移]
 E --> F[测试 / R8 / 性能]
 F --> G[综合项目与平台进阶]
```

1. **先理解构建**：[Gradle 课程](learning/gradle/lessons/README.md) → [Gradle 案例](learning/gradle/cases/README.md) → [Lab](learning/gradle/lab/README.md)。
2. **再学现代 Android**：从[案例 01](learning/android-modern/cases/01-view-binding-fragment-lifecycle/README.md)开始，按顺序完成 24 个课程案例（23–24 为 Guide-only，暂不含 Sample）。
3. **贯穿实践**：使用统一实验工程，不只阅读孤立代码片段。

## 学习与质量规则

- 先理解原理，再复制代码；每个案例必须有独立练习和验收。
- 案例编号连续，专题目录相互独立；新专题不要塞进 Gradle 案例包。
- 明确区分 Guide、Implemented、Verified、Completed，不把代码骨架说成已验证工程。
- 修改依赖和构建工具前检查官方兼容矩阵；涉及 Release/R8 必须验证 Release 变体。
- 通过 PR 集中交付一批相关变更；PR 由仓库维护者审阅并决定是否合并。

## 文档入口

- [全局学习路线](docs/learning-roadmap.md)
- [文档编写标准](docs/documentation-standard.md)
- [Android 技术矩阵](docs/technology-matrix.md)
- [Gradle 专题](learning/gradle/README.md)
- [Android Modern 专题](learning/android-modern/README.md)
- [CI/CD 从零到进阶](docs/ci-from-zero-to-advanced.md)
- [CI 实战 Lab](docs/ci-hands-on-lab.md)

## 仓库结构

```text
.
├── docs/                       # 全局学习路线、文档标准、技术矩阵
├── learning/
│   ├── gradle/                 # 独立 Gradle 课程、案例与 Lab
│   └── android-modern/         # 现代 Android 课程、24 个课程案例（22 个 Sample + 2 个 Guide）与 Lab
├── scripts/                    # 文档完整性校验
├── .github/workflows/           # CI 与文档站点构建
├── mkdocs.yml                   # Material for MkDocs 站点配置
└── README.md                    # 仓库统一门户
```

本仓库使用 Material for MkDocs 构建响应式文档站点。执行 `pip install -r requirements-docs.txt`、`python scripts/prepare_docs_site.py`、`mkdocs build --strict` 即可本地构建，产物位于 `docs-site/site/`。CI 自动执行结构校验、站点构建并上传产物；是否发布到 GitHub Pages 由维护者另行启用。
