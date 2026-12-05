# 06. 调优篇：Android Gradle 构建速度优化全攻略

> 大型 Android 项目构建动辄几分钟？本篇教你如何科学定位构建瓶颈，并通过一系列立竿见影的配置将构建速度提升 50% 以上。

---

## 1. 第一步：先测量，再优化

不要盲目调参，先用 Gradle 自带工具找出耗时大户：

```bash
# 方式 1：生成本地 HTML 性能报告（位于 build/reports/profile/）
./gradlew assembleDebug --profile

# 方式 2：生成 Gradle Build Scan（最直观的在线分析报告）
./gradlew assembleDebug --scan
```

重点关注报告中的三个指标：
1. **Configuration time（配置阶段耗时）**：如果超过 10 秒，说明脚本或插件在配置期做了过多工作。
2. **Task execution（Task 执行耗时）**：看哪些 Task 最慢（如 `kapt`、`mergeResources`、`dexBuilder`）。
3. **Cache hits（缓存命中率）**：看是否大量 Task 没有命中 Build Cache。

---

## 2. 实战优化清单（`gradle.properties`）

```properties
# 1. 合理分配 JVM 堆内存（建议 4G~8G，视机器内存而定）
org.gradle.jvmargs=-Xmx4096m -XX:+UseG1GC -Dfile.encoding=UTF-8

# 2. 开启并行构建（多模块项目必开）
org.gradle.parallel=true

# 3. 开启构建缓存（复用历史 Task 产物）
org.gradle.caching=true

# 4. 开启配置缓存（AGP 8.x+ 强烈推荐，二次构建配置阶段接近 0ms）
org.gradle.configuration-cache=true

# 5. 开启按需配置（仅配置当前构建涉及的模块）
org.gradle.configureondemand=true

# 6. 非传递 R 类（大幅减少多模块 R.java 生成体积与编译时间）
android.nonTransitiveRClass=true
```

---

## 3. 常见拖慢构建的陷阱与解决方案

### 陷阱 1：仍在使用 KAPT 处理注解
- **问题**：KAPT 需要生成 Java Stub，无法充分利用 Kotlin 增量编译。
- **方案**：将 Room、Hilt、Moshi 等全面迁移到 **KSP（Kotlin Symbol Processing）**，注解处理速度通常可提升 **2x 以上**。

### 陷阱 2：在 `build.gradle.kts` 顶层使用动态版本号或网络请求
- **反例**：`implementation("com.example:lib:1.0.+")` 会导致 Gradle 频繁联网检查最新版本。
- **方案**：在 `libs.versions.toml` 中锁定精确版本号。

### 陷阱 3：Debug 包也开启了不必要的优化
- **方案**：在 `debug` BuildType 中关闭测试用不到的构建特性，例如：
  ```kotlin
  buildTypes {
      debug {
          // 禁用 PNG 压缩，加快 Debug 资源打包
          isCrunchPngs = false
      }
  }
  ```
- 如果不需要生成 `BuildConfig`，在模块中显式关闭：
  ```kotlin
  android {
      buildFeatures {
          buildConfig = false
      }
  }
  ```
