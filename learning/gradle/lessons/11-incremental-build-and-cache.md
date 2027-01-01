# 11. 增量构建、Up-to-date 与 Build Cache

> 目标：理解 Gradle 如何判断任务是否需要执行、如何复用任务结果，以及如何编写正确的增量任务。

## 1. 三个概念不能混为一谈

| 机制 | 判断/复用对象 | 结果 |
|---|---|---|
| Up-to-date Check | 当前工作目录中任务输入输出快照 | 输入未变且输出仍有效时跳过任务 |
| Build Cache | 可缓存任务的输入指纹 | 从本地/远程缓存恢复任务输出 |
| Incremental Task | 输入文件集合中发生变化的部分 | 任务只处理新增、修改或删除的输入 |

Build Cache 不等于 Gradle User Home 的依赖下载缓存；Configuration Cache 也不是任务输出缓存，见第 16 章。

## 2. 任务为什么需要输入和输出声明

Gradle 必须知道所有影响结果的输入。若任务读取一个没有声明的配置文件，输入变化后 Gradle 可能错误地认为任务仍然 up-to-date 或命中旧缓存。

输入包括文件、标量、嵌套属性、工具版本和其他会影响结果的配置。输出应明确声明，避免任务写入未声明目录。

## 3. Cacheable Task

```kotlin
@CacheableTask
abstract class NormalizeTextTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceFile: RegularFileProperty

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun normalize() {
        val text = sourceFile.get().asFile.readText()
        val output = outputFile.get().asFile
        output.parentFile.mkdirs()
        output.writeText(text.replace("\r\n", "\n"))
    }
}
```

只有任务结果可由声明输入完全决定、执行结果确定、输出路径处理正确时，才应使用 `@CacheableTask`。否则应默认不缓存，并说明原因。

## 4. PathSensitivity

输入文件路径是否影响结果，需要明确表达：
- `NONE`：路径不影响任务结果。
- `NAME_ONLY`：文件名影响结果。
- `RELATIVE`：相对路径影响结果。
- `ABSOLUTE`：绝对路径影响结果。

选择错误会降低缓存命中率，甚至造成不正确复用。通常应优先考虑可移植的相对路径语义。

## 5. 增量文件处理

当任务输入是文件集合时，可以使用 Gradle 的增量输入变更机制（例如 InputChanges）处理新增、修改、删除文件。要实现增量任务，必须声明增量输入并正确处理所有变更类型；如果无法可靠增量处理，应退回全量处理。

概念流程：

```text
输入快照
  -> 比较上次快照
  -> 新增 / 修改 / 删除
  -> 只更新受影响输出
  -> 维护一致的输出目录
```

不要只处理修改文件而忽略删除文件，否则旧生成产物可能残留。

## 6. 任务确定性

以下因素可能破坏缓存：
- 当前时间、随机数或不稳定文件遍历顺序。
- 未声明的环境变量和系统属性。
- 机器绝对路径进入输出文件。
- 依赖网络实时内容。
- 任务同时写同一输出文件。
- 外部工具版本未纳入输入。

如果结果确实依赖某个外部因素，应将其显式建模为输入，或避免缓存。

## 7. 本地与远程 Build Cache

```properties
org.gradle.caching=true
```

远程缓存适合团队和 CI 共享，但必须设置可信边界、写入权限和缓存清理策略。不要让不可信 PR 可以覆盖受信任分支使用的缓存条目。

## 8. 实验与验收

1. 为第 10 章任务添加正确输入输出。
2. 连续运行两次，观察第二次是否 UP-TO-DATE。
3. 修改输入，观察任务是否重新执行。
4. 启用 Build Cache，清理输出后观察是否 FROM-CACHE。
5. 增加一个输入文件删除场景，验证旧输出是否清理。

**验收标准：** 能区分三种机制，能解释缓存命中条件，并能避免不完整输入声明造成的错误结果。
