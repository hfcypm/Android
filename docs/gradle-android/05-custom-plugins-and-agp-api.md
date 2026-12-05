# 05. 高级篇：自定义 Gradle 插件与 AGP Variant API 实战

> 当简单的 Task 无法满足需求时，我们可以编写带自定义配置项（Extension）的 Gradle 插件，并结合新版 AGP `androidComponents`（Variant API）在构建期动态修改产物。

---

## 1. 实战案例 1：使用 AGP Variant API 注入 Git Commit Hash

新版 AGP 推荐使用 `androidComponents.onVariants` 替代旧版 `applicationVariants.all`，因为它对 Configuration Cache 更友好、性能更好。

在 `app/build.gradle.kts` 中动态读取当前 Git Commit Hash 并注入到 `BuildConfig`：

```kotlin
import com.android.build.api.variant.BuildConfigField

val gitHashProvider = providers.exec {
    commandLine("git", "rev-parse", "--short", "HEAD")
}.standardOutput.asText.map { it.trim().ifEmpty { "unknown" } }

androidComponents {
    onVariants { variant ->
        variant.buildConfigFields.put(
            "GIT_COMMIT_HASH",
            gitHashProvider.map { hash ->
                BuildConfigField("String", "\"$hash\"", "Git commit hash")
            }
        )
    }
}
```

---

## 2. 实战案例 2：编写带 Extension 的自定义通知插件

需求：打完 Release 包后，自动将 APK 信息输出或发送到团队群（如钉钉/企业微信 Webhook）。

### 2.1 定义 Extension 与 Plugin
```kotlin
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.TaskAction

interface ApkNotifyExtension {
    val webhookUrl: Property<String>
    val appName: Property<String>
}

abstract class ApkNotifyTask : DefaultTask() {
    @get:Input
    abstract val webhookUrl: Property<String>

    @get:Input
    abstract val appName: Property<String>

    @get:InputDirectory
    abstract val apkDir: DirectoryProperty

    @TaskAction
    fun notifyTeam() {
        val apk = apkDir.get().asFile.walkTopDown().firstOrNull { it.extension == "apk" }
            ?: error("未找到 APK 文件")
        val sizeMb = "%.2f".format(apk.length() / (1024.0 * 1024.0))
        println("[通知] ${appName.get()} 构建成功！文件: ${apk.name} (${sizeMb} MB) -> 发送至 ${webhookUrl.get()}")
        // 实际项目中可使用 java.net.http.HttpClient 发送 POST 请求到 webhookUrl
    }
}

class ApkNotifyPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val ext = project.extensions.create("apkNotify", ApkNotifyExtension::class.java)
        project.tasks.register("notifyReleaseApk", ApkNotifyTask::class.java) {
            group = "distribution"
            dependsOn("assembleRelease")
            webhookUrl.set(ext.webhookUrl)
            appName.set(ext.appName)
            apkDir.set(project.layout.buildDirectory.dir("outputs/apk/release"))
        }
    }
}
```

### 2.2 在模块中应用
```kotlin
apply<ApkNotifyPlugin>()

configure<ApkNotifyExtension> {
    appName.set("MyAndroidApp")
    webhookUrl.set("https://oapi.dingtalk.com/robot/send?access_token=xxx")
}
```
运行 `./gradlew :app:notifyReleaseApk` 即可自动打包并触发通知。

---

## 3. 实战案例 3：基于 Git 自动计算 `versionCode` 与 `versionName` 插件

**痛点**：多人协作时经常忘记改 `versionCode`，或者修改 `build.gradle.kts` 导致频繁 Git 冲突。
**方案**：通过自定义插件，在构建时自动读取 Git Commit 总数作为 `versionCode`，读取最新 Git Tag 作为 `versionName`。

```kotlin
import org.gradle.api.Plugin
import org.gradle.api.Project
import com.android.build.api.variant.ApplicationAndroidComponentsExtension

class GitVersionPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val commitCountProvider = project.providers.exec {
            commandLine("git", "rev-list", "--count", "HEAD")
        }.standardOutput.asText.map { it.trim().toIntOrNull() ?: 1 }

        val gitTagProvider = project.providers.exec {
            commandLine("git", "describe", "--tags", "--abbrev=0")
        }.standardOutput.asText.map { it.trim().removePrefix("v").ifEmpty { "1.0.0" } }

        project.extensions.configure(ApplicationAndroidComponentsExtension::class.java) {
            onVariants { variant ->
                variant.outputs.forEach { output ->
                    output.versionCode.set(commitCountProvider)
                    output.versionName.set(gitTagProvider)
                }
            }
        }
    }
}
```
> **提示**：`project.providers.exec` 是惰性求值且完全兼容 **Configuration Cache** 的写法。

---

## 4. 实战案例 4：大图资源拦截插件（防止未压缩图片合入）

**痛点**：开发偶尔会把设计师给的几 MB 原始 PNG/JPG 直接放进 `res/drawable`，导致 APK 体积暴涨。
**方案**：编写一个资源体积检查插件，在 `preBuild` 之前扫描所有 `res/` 目录，超过阈值（如 200KB）直接报错拦截。

```kotlin
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.TaskAction

interface ImageCheckExtension {
    val maxSizeKb: Property<Long>
}

abstract class CheckLargeImagesTask : DefaultTask() {
    @get:InputFiles
    abstract val resDirs: ConfigurableFileCollection

    @get:Input
    abstract val maxSizeKb: Property<Long>

    @TaskAction
    fun check() {
        val limitBytes = maxSizeKb.get() * 1024
        val oversized = mutableListOf<String>()
        val imageExts = setOf("png", "jpg", "jpeg", "webp")

        resDirs.files.filter { it.exists() }.forEach { dir ->
            dir.walkTopDown()
                .filter { it.isFile && it.extension.lowercase() in imageExts }
                .forEach { file ->
                    if (file.length() > limitBytes) {
                        oversized += "${file.name} (${file.length() / 1024} KB)"
                    }
                }
        }

        if (oversized.isNotEmpty()) {
            throw GradleException(
                "发现超过 ${maxSizeKb.get()} KB 的图片资源，请压缩或转为 WebP：\n" +
                    oversized.joinToString("\n") { " - $it" }
            )
        }
        println("图片资源体积检查通过（阈值 <= ${maxSizeKb.get()} KB）。")
    }
}

class ImageCheckPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val ext = project.extensions.create("imageCheck", ImageCheckExtension::class.java)
        ext.maxSizeKb.convention(200L)

        val checkTask = project.tasks.register("checkLargeImages", CheckLargeImagesTask::class.java) {
            group = "verification"
            maxSizeKb.set(ext.maxSizeKb)
            resDirs.from(project.layout.projectDirectory.dir("src/main/res"))
        }

        // 挂载到 preBuild，每次构建自动检查
        project.tasks.matching { it.name == "preBuild" }.configureEach {
            dependsOn(checkTask)
        }
    }
}
```
在 `app/build.gradle.kts` 中启用并自定义阈值：
```kotlin
apply<ImageCheckPlugin>()
configure<ImageCheckExtension> {
    maxSizeKb.set(150L) // 严格限制为 150KB
}
```

---

## 5. 实战案例 5：构建耗时统计与慢 Task 告警插件

**痛点**：团队平时不注意，某天突然发现编译变慢了，但不知道是哪个 Task 导致的。
**方案**：使用 `BuildEventsListenerRegistry`（兼容 Configuration Cache）统计每个 Task 的耗时，构建结束时自动打印 **Top 5 最慢 Task**。

```kotlin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.build.event.BuildEventsListenerRegistry
import org.gradle.tooling.events.FinishEvent
import org.gradle.tooling.events.OperationCompletionListener
import org.gradle.tooling.events.task.TaskFinishEvent
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

abstract class BuildTimeService : BuildService<BuildServiceParameters.None>,
    OperationCompletionListener, AutoCloseable {

    private val taskTimes = ConcurrentHashMap<String, Long>()

    override fun onFinish(event: FinishEvent) {
        if (event is TaskFinishEvent) {
            val durationMs = event.result.endTime - event.result.startTime
            if (durationMs > 100) { // 只记录超过 100ms 的 Task
                taskTimes[event.descriptor.taskPath] = durationMs
            }
        }
    }

    override fun close() {
        if (taskTimes.isEmpty()) return
        println("\n========== 本次构建最慢 Task Top 5 ==========")
        taskTimes.entries
            .sortedByDescending { it.value }
            .take(5)
            .forEachIndexed { index, (path, ms) ->
                println("${index + 1}. $path : ${"%.2f".format(ms / 1000.0)} s")
            }
        println("=============================================\n")
    }
}

abstract class BuildTimePlugin @Inject constructor(
    private val listenerRegistry: BuildEventsListenerRegistry
) : Plugin<Project> {
    override fun apply(project: Project) {
        val serviceProvider = project.gradle.sharedServices.registerIfAbsent(
            "buildTimeService",
            BuildTimeService::class.java
        ) {}
        listenerRegistry.onTaskCompletion(serviceProvider)
    }
}
```
在根项目 `build.gradle.kts` 中应用 `apply<BuildTimePlugin>()`，每次构建结束后都会自动在控制台输出最慢的 5 个 Task，方便日常监控构建性能。

