# 07. 实战专题：字节码插桩、隐私合规检查与 CI/CD 插件实战

> 本篇聚焦企业级 Android 项目中最具实战价值的三个高级场景：**AGP 8.x 字节码插桩（ASM）**、**Manifest 敏感权限合规模检**，以及 **GitHub Actions 自动化打包流水线**。

---

## 1. 实战案例 1：隐私合规——Manifest 敏感权限拦截插件

**痛点**：引入第三方 SDK 时，它们经常会在自己的 `AndroidManifest.xml` 中偷偷声明 `READ_PHONE_STATE`、`ACCESS_FINE_LOCATION` 等敏感权限，合并后容易导致应用市场隐私审核被拒。
**方案**：利用 AGP Variant API 获取最终合并后的 `AndroidManifest.xml`（`SingleArtifact.MERGED_MANIFEST`），在打包前自动扫描并拦截未授权的敏感权限。

```kotlin
import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.TaskAction

abstract class CheckManifestPermissionsTask : DefaultTask() {
    @get:InputFile
    abstract val mergedManifest: RegularFileProperty

    @get:Input
    abstract val forbiddenPermissions: ListProperty<String>

    @TaskAction
    fun check() {
        val content = mergedManifest.get().asFile.readText()
        val hits = forbiddenPermissions.get().filter { perm ->
            content.contains(perm)
        }
        if (hits.isNotEmpty()) {
            throw GradleException(
                "Manifest 合规检查失败！发现被禁止的敏感权限（可能由第三方 SDK 引入）：\n" +
                    hits.joinToString("\n") { " - $it (请在主工程 Manifest 中使用 tools:node=\"remove\" 移除)" }
            )
        }
        println("Manifest 敏感权限检查通过。")
    }
}

class ManifestCompliancePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.extensions.configure(ApplicationAndroidComponentsExtension::class.java) {
            onVariants { variant ->
                val taskName = "check${variant.name.replaceFirstChar { it.uppercase() }}Permissions"
                val checkTask = project.tasks.register(taskName, CheckManifestPermissionsTask::class.java) {
                    mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
                    forbiddenPermissions.set(
                        listOf(
                            "android.permission.READ_PHONE_STATE",
                            "android.permission.REQUEST_INSTALL_PACKAGES"
                        )
                    )
                }
                // 挂载到打包任务之前
                project.tasks.matching { it.name == "assemble${variant.name.replaceFirstChar { it.uppercase() }}" }
                    .configureEach { dependsOn(checkTask) }
            }
        }
    }
}
```

---

## 2. 实战案例 2：AGP 8.x 字节码插桩（`AsmClassVisitorFactory`）

**痛点**：旧版 AGP 的 `Transform API` 已被彻底移除，现在统一使用 `androidComponents` + `AsmClassVisitorFactory` 进行无侵入式字节码插桩（如全局点击防抖、方法耗时统计）。
**优势**：支持增量编译与并行处理，性能比旧版 Transform 快数倍。

```kotlin
import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.InstrumentationParameters
import com.android.build.api.instrumentation.InstrumentationScope
import com.android.build.api.variant.AndroidComponentsExtension
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

// 1. 定义 ClassVisitorFactory
abstract class MethodLogClassVisitorFactory :
    AsmClassVisitorFactory<InstrumentationParameters.None> {

    override fun createClassVisitor(
        classContext: ClassContext,
        nextClassVisitor: ClassVisitor
    ): ClassVisitor {
        return object : ClassVisitor(Opcodes.ASM9, nextClassVisitor) {
            override fun visitMethod(
                access: Int,
                name: String?,
                descriptor: String?,
                signature: String?,
                exceptions: Array<out String>?
            ): MethodVisitor {
                val mv = super.visitMethod(access, name, descriptor, signature, exceptions)
                // 在这里可以对目标方法进行 ASM 字节码织入
                return mv
            }
        }
    }

    // 2. 精准过滤需要插桩的类，避免扫描三方库拖慢编译
    override fun isInstrumentable(classData: ClassData): Boolean {
        return classData.className.startsWith("com.example.myapp.ui")
    }
}

// 3. 在插件中注册
fun registerAsmInstrumentation(androidComponents: AndroidComponentsExtension<*, *, *>) {
    androidComponents.onVariants { variant ->
        variant.instrumentation.transformClassesWith(
            MethodLogClassVisitorFactory::class.java,
            InstrumentationScope.PROJECT // 仅插桩当前工程代码
        ) {}
    }
}
```

---

## 3. 实战案例 3：GitHub Actions CI/CD 自动化构建

将 Gradle 构建接入 CI/CD，实现每次 Push / PR 自动跑单测并打出 APK：

`.github/workflows/android-ci.yml`：
```yaml
name: Android CI

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      # 自动缓存 Gradle 依赖与 Build Cache，大幅缩短 CI 耗时
      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4

      - name: Run Unit Tests
        run: ./gradlew testDebugUnitTest

      - name: Build Debug APK
        run: ./gradlew assembleDebug

      - name: Upload APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: app-debug-apk
          path: app/build/outputs/apk/debug/*.apk
```
