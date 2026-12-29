# 服务端回归测试

在仓库根目录使用 Java 25 和 Gradle Wrapper。Windows PowerShell 将下面的 `./gradlew` 换成 `.\gradlew.bat`。测试任务不发布构件，无需本地 init 脚本。运行前请确保同一工作树的构建输出没有被其他进程占用。

| 目标 | 命令 |
| --- | --- |
| Common 全部单测 | `./gradlew :common:test` |
| 按类名运行一组 JUnit 测试 | `./gradlew :common:test --tests '*BossFieldTest'` |
| Fabric 在线战报重试、奖励回执与场地收藏 | `./gradlew :fabric:runGameTest` |
| 月面双人提示和停留冷却 | `./gradlew :fabric:runGameTest '-PgameTestFilter=lunar_effects_game_test_*'` |
| 普通祭坛正负坐标和翼饰事件 | `./gradlew :fabric:runGameTest '-PgameTestFilter=altar_effect_game_test_*'` |
| 跨进程的居民结算、共享奖励和挑战补记 | `./gradlew :fabric:restartGameTest` |

与 CI 一致的回归命令为

```sh
./gradlew :common:test :fabric:runGameTest :fabric:restartGameTest --continue --no-daemon
```

## 选测与登记

普通服务端测试在 `src/gametest/java`，通过 [测试模组入口](resources/fabric.mod.json) 的 `fabric-gametest` 登记。过滤器只填写测试路径，任务自动加上本项目的命名空间。Fabric 将类名和方法名用下划线连接，在小写字母到大写字母的边界插入下划线，再转为小写。例如 `LunarEffectsGameTest.oneRingAndPrivateHints` 对应 `lunar_effects_game_test_one_ring_and_private_hints`。可用 `*` 或 `?`，带通配符的参数建议整体加引号。未匹配到项目用例时任务失败。不同功能可能共享世界状态，建议按功能分次启动。

重启用例仅在 [独立测试模组](../restartTest/resources/fabric.mod.json) 登记，普通测试不会加载。重启任务串行启动两次服务端，第一次写入未完成事务并关服，第二次在同一份临时世界里检查恢复结果。两个阶段分别校验三条用例。只完成准备、缺少报告或跳过验证都不能通过。增加重启用例时同步更新 [构建脚本](../../../gradle/fabric-gametest.gradle) 中的预期用例集合。

## 目录与报告

- 每次调用创建独立临时目录，任务结束后清理。项目位于 Windows E 盘时默认使用 `E:/Temp/reverie-dreams-tests`，其他环境默认使用 JVM 的临时目录。可用 `-PgameTestRoot=E:/Temp/reverie-dreams-tests` 指定临时父目录，Windows 下须与 Fabric 工程位于同一盘。该参数只隔离运行世界，并行构建仍需使用独立工程副本。
- Common 结果在 `common/build/test-results/test/` 和 `common/build/reports/tests/test/index.html`。Fabric 报告在 `fabric/build/test-results/gameTest/`，普通测试为 `gameTest.xml`，重启两阶段为 `restartPrepare.xml` 和 `restartVerify.xml`。检查对应执行的任务结果与报告，旧报告不能代替本次执行。
- CI 在构建现有加载器前执行回归，成功与失败均尝试上传 `test-results`。本地仅运行回归时不需要执行加载器构建、客户端、数据生成或打包任务。
