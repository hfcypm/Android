# 10. Task、Provider 与 Property API

> 目标：能够设计类型安全、惰性配置、具有明确输入输出的自定义任务，为缓存和插件开发打基础。

## 1. 为什么不能只靠 doLast

`doLast` 适合小型临时任务，但复杂任务需要独立类型，以便声明输入、输出、缓存策略和测试边界。

## 2. TaskProvider 与惰性任务注册

```kotlin
val generateReport = tasks.register<DefaultTask>("generateReport") {
    group = "reporting"
}
```

`TaskProvider<T>` 是任务的惰性句柄。优先使用 `register`，避免不必要的 eager creation。将一个任务接到另一个任务上时，尽量传递 Provider，而不是立即取出任务实例。

## 3. Provider 与 Property

- `Provider<T>`：只读的惰性值来源。
- `Property<T>`：可配置的值容器，也实现 Provider 能力。
- `DirectoryProperty` / `RegularFileProperty`：目录和文件属性。
- `ListProperty<T>` / `MapProperty<K,V>`：集合属性。

Provider 表达数据流和惰性计算；不要把它当成普通变量随意提前 `.get()`。尽可能把 Provider 连接到消费者属性。

## 4. 一个有输入输出的 Task

```kotlin
abstract class GenerateGreeting : DefaultTask() {
    @get:Input
    abstract val person: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun generate() {
        val target = outputFile.get().asFile
        target.parentFile.mkdirs()
        target.writeText("Hello, ${person.get()}!")
    }
}
```

注册：

```kotlin
tasks.register<GenerateGreeting>("generateGreeting") {
    person.set("Android Developer")
    outputFile.set(layout.buildDirectory.file("generated/greeting.txt"))
}
```

这是最小教学例子。真实任务还应处理编码、异常、输出目录、确定性和测试。

## 5. 常用 Task 属性注解

| 注解 | 含义 |
|---|---|
| `@Input` | 标量或可序列化输入 |
| `@InputFile` | 单个输入文件 |
| `@InputFiles` | 输入文件集合 |
| `@OutputFile` | 输出文件 |
| `@OutputDirectory` | 输出目录 |
| `@Internal` | 不参与 Gradle 输入快照的内部属性 |
| `@Nested` | 嵌套输入对象 |
| `@Optional` | 允许属性未设置 |
| `@PathSensitive` | 指定输入文件路径敏感性 |

注解必须符合属性真实语义。把影响结果的值标成 `@Internal` 会导致错误的 up-to-date/cache 判断。

## 6. 避免在 TaskAction 捕获 Project

任务执行逻辑应依赖已声明的属性和注入服务，而不是通过 Project 临时查找模型、读取任意环境或访问其他模块。这样才能更容易兼容 Configuration Cache 和 Isolated Projects。

## 7. Provider 数据流

```kotlin
val generated = tasks.register<GenerateGreeting>("generateGreeting") {
    person.set(providers.gradleProperty("greetingPerson").orElse("Developer"))
    outputFile.set(layout.buildDirectory.file("generated/greeting.txt"))
}
```

Gradle Property 可从命令行属性、环境变量或其他 Provider 派生。对于敏感值，不要将其作为普通任务输入或日志输出。

## 8. 实验与验收

1. 创建 GenerateGreeting Task 类型。
2. 把 person 改成 Gradle Property 输入。
3. 输出路径改成 RegularFileProperty。
4. 连续运行两次，观察 up-to-date 行为（缓存注解见第 11 章）。
5. 检查 TaskAction 是否依赖 Project。

**验收标准：** 能说明 Provider、Property 和 TaskProvider 的差异，能声明正确的任务输入输出。
