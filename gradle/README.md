# 多工作区构建

使用仓库的 Gradle 9.4.1 Wrapper 和 JDK 25。IDEA 的 Gradle JVM 指向相同 JDK，构建和测试委托给 Gradle。IDEA 导入、命令行和 CI 继续使用原任务。每个同时写入的工作区应有自己的工程根。

## 在 Windows 上排队

从自己的工程根运行。以下命令按需选一条。

```powershell
& .\gradle\queued-gradle.ps1 :fabric:compileJava
& .\gradle\queued-gradle.ps1 :neoforge:compileJava
& .\gradle\queued-gradle.ps1 :fabric:compileJava :neoforge:compileJava --info
```

脚本透传参数，调用当前目录的 `.\gradlew.bat`。自动化脚本须检查 `$LASTEXITCODE`，并把异常当作失败。含空格的参数在 PowerShell 中作为单个字符串放入数组，通过 `& .\gradle\queued-gradle.ps1 @opts` 调用。不要把参数拼成字符串再经另一层 shell 拆分。已有独立副本可以从其工程根用绝对路径调用这个脚本。构建副本须包含本次修改、未跟踪的新输入、依赖锁、`gradle/`、`build-logic/` 和实际用到的本地库。验证前后核对输入是否又有变化。

- PowerShell 在启动 Wrapper 前最多放行两个调用。其余调用只占用等待脚本。常规 `gradlew` 和 IDEA 直接进入下一层，等待时已有 JVM。
- 根 `settings.gradle` 对同一系统用户的不同 Gradle 进程最多放行两个构建。Loom 配置期间串行访问共享的 Minecraft 缓存，两个构建仍可并发编译。长时间运行的客户端和服务端会占用构建名额直到任务结束。独立的 Gradle 根、IDEA 自带编译器和旧版副本不会自动参加这个限制。
- 两层分别使用用户主目录 `.gradle/reverie-dreams/` 下的操作系统文件锁。PowerShell 按登记时间排队，进入构建后自动释放排队文件。Gradle 层与直接调用、IDEA 共享名额，不保证全局先后顺序。锁的存在由打开的句柄决定，空文件可以保留。每层等满 30 分钟会报错。排查时看 `--info` 中的 `[Reverie]`，不要删除锁文件或全局停止 Daemon。
- 默认每个构建 2 个 worker，关闭项目并行，Daemon 堆上限 3 GiB，JVM 按 4 个处理器安排内部线程，空闲约 2 分钟后退出。这些配置针对 12 线程、32 GiB 的开发机。测试、NeoForm、游戏 JVM 各有独立预算。不要将 worker 数理解为全机 Java 进程上限。

## 根据输入选验证范围

| 改动 | 首选检查 | 需要追加的检查 |
| --- | --- | --- |
| 单端主 Java | `:fabric:compileJava` 或 `:neoforge:compileJava` | 对应行为测试，涉及现代 Sparkle 接口时加该端 `compileSparkleModernJava` |
| Common 主 Java、共享编译配置、进入两端的 pak 源 | 同一次调用 `:fabric:compileJava :neoforge:compileJava` | 迭代时可先 `:common:compileJava`，按受影响接口加定向测试和其他 source set 检查 |
| 单测或 GameTest 源 | 对应的 `:common:compileTestJava`、`:fabric:compileTestJava` 或 `:fabric:compileGametestJava` | 用 `--tests` 运行受影响的 JUnit 用例，游戏行为走项目的 GameTest 流程 |
| datagen 代码、生成数据输入 | 备份和隔离输出后从工程根运行 `.\gradlew.bat datagen`，排队时用 `& .\gradle\queued-gradle.ps1 datagen` | 比对文件集合、语义、日志、冲突和实际消费端，按改动范围补编译 |
| 手写 JSON、语言或元数据 | 解析、格式和引用检查，验证相应端 `processResources` 中的最终路径及变量展开 | Mixin、access widener、access transformer 和依赖声明会影响编译或启动，按实际消费者复验 |
| PNG、模型、动画 | 检查解码、尺寸、透明度、模型引用、UV 和导出来源 | 核对目标端资源处理结果并按项目美术规范做视觉验收 |
| 结构 NBT、地图源 | 解压解析，核对版本、尺寸、调色板、坐标、实体及接地；分页输入变化跑 `:common:compileGensokyoPages` | 核对目标端资源处理、必要的生成与游戏验证 |

多个范围取并集。只请求对应的完整任务，让 Gradle 推导上游。两个加载器都会直接编译 Common 和部分 pak 源，各有独立的 Minecraft 类路径。不要用 Common 的 class 替代加载器输出。测试过滤器仍会编译整个测试 source set。资源任务可能自带 Java 工具依赖。需要核对实际任务图时给目标加 `--dry-run`，它不能代替编译。

可以给双端 `compileJava` 或单独的 `:common:compileGensokyoPages` 加上 `--configure-on-demand` 减少无关项目配置。后者只执行地图工具编译和分页。该选项仍在孵化，项目还存在跨模块任务配置，IDE 导入、发布和未经核对的任务组合沿用默认配置。

## 缓存与隔离

1. 同机可信工作区共用正常的 `GRADLE_USER_HOME`，使用 Gradle 管理的本地 Build Cache、依赖缓存和工具链。不同用户目录默认不共享这些缓存。必须分开用户目录时，Gradle 的 `GRADLE_RO_DEP_CACHE` 可指向预先准备且不再写入的 `modules-2` 快照的父目录，仅供读取依赖。不要并发复制活跃缓存、手工植入旧 Minecraft JAR 或禁用产物任务。依赖刷新策略沿用项目配置，离线模式只用于输入已核实的受控验证。
2. 各工程根独立保留 `.gradle`、`build-logic` 的状态、所有模块 `build`、运行目录、生成树和报告。Loom 还在工程根和模块内写 `.gradle/loom-cache`。单独设置 `--project-cache-dir` 或更改输出路径无法隔离这些固定位置。队列不提供文件隔离。同一物理工作树的写操作仍需协调。
3. 在同一轮隔离验证里保持路径稳定，避免反复 `clean`。用 `--info` 区分同目录的 `UP-TO-DATE`、跨目录相同输入的 `FROM-CACHE` 和变化后的 `Incremental compilation`。空目录里首次见到的新输入可能需要全量编译。检查失败时先读首条错误和任务输入变化，必要时用 `--no-build-cache --rerun-tasks` 在干净的隔离副本复核。
4. 只复用任务自己声明且允许缓存的输出。测试可能读取工程外部输入，禁用其跨工作区结果缓存。地图分页的键包含五个命名源文件、工具运行类路径和原生平台。不要给所有 JavaExec、复制任务或发布任务强制开启缓存。没有启用 Configuration Cache，复用配置可能跳过 settings 中的调度。
5. 开发验证结束后清理本次临时工程，保留共享缓存。发布仍走既有 CI 和 `jarAll` / `distJars`，从正式工作树串行执行，确认 `build/dist` 的同步范围。局部编译和缓存命中不构成发布验收。
