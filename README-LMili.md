# TradeSystem — LMili 适配版

- 原仓：https://github.com/erikzimmermann/TradeSystem （depth-1 克隆，`.git` 已删）
- 协议：MIT（Copyright (c) 2023 Erik Zimmermann），原文保留在 `LICENSE`
- 上游版本：2.6.3_Hotfix-9

## 改动

上游已声明 `folia-supported: true`，调度走第三方 UniversalScheduler
（Anon8281，经 CodingAPI 传递引入）。在 LMili（Folia 系）上它会走 Folia
区域调度，绕过 LMili 统一调度，因此全部替换为模板适配层。

适配层复制自 LMili-Plugin-Template `universal` 模板，位于
`TradeSystem-Spigot/src/main/java/de/codingair/tradesystem/spigot/lmili/scheduler/`。
在模板基础上扩展了 `runAsyncRepeating`、`runDelayedForEntity`、
`runRepeatingForEntity`、`cancelAll`（任务跟踪）和
`SelfCancellableRunnable`（替代 `UniversalRunnable` 自取消）；
`PlatformDetector.createAdapter` 按插件缓存。LMili 上全部走统一调度
（`Mili.scheduler()`），不自建线程；Folia 走区域/实体调度，
Bukkit/Paper 走 BukkitScheduler。

调用点迁移（29 处 `TradeSystem.scheduler().*`）：

- `runTask` → `runGlobal`，`runTaskLater` → `runDelayed`，
  `runTaskTimer` → `runRepeating`，`runTaskAsynchronously` → `runAsync`，
  `runTaskLaterAsynchronously` → `runAsyncDelayed`，
  `runTaskTimerAsynchronously` → `runAsyncRepeating`，
  `cancelTasks()`（onDisable）→ `cancelAll()`
- `MyScheduledTask` → 适配层 `Cancellable`（更新检查、邀请过期处理）
- `UniversalRunnable` → `SelfCancellableRunnable`（交易倒计时、
  代理交易初始化等待），`getCountdown()` 返回类型随之变更
  （仅 PlaceholderAPI 集成做非空判断）
- 单玩家任务改为实体调度：加入提示、皮肤同步重试、拾取平衡、
  Floodgate GUI 重开（`runDelayedForEntity`）
- 主类新增 `TradeSystem.scheduler()` 静态入口（懒初始化）

其他：

- `TradeSystem-Spigot/src/main/resources/lmili.json`：id `codingair.tradesystem`、
  type `plugin`、trust `LOCAL`、声明 `mainClass`（通用插件供 LMili 检查）；
  version 用 `${project.version}`，与 plugin.yml 一样经资源过滤填充
- `plugin.yml` 已有 `folia-supported: true`，补 `mili-supported: true`
- `TradeSystem-Spigot/pom.xml` 加 provided 依赖 paper-api 1.21.4-R0.1-SNAPSHOT
  与 lmili-api 26.2-R0.3，及 papermc 仓库；运行时由服务端提供，
  适配器类仅在平台检测通过后加载
- Spigot 模块编译版本 1.8 → 25：模板适配层用 switch 表达式且 lmili-api
  类文件为 Java 25；因此本适配版要求 Java 25 运行时（LMili 本身即 Java 25）。
  Packets/Bundle 模块未动（仍 Java 8 目标，shade 产物含 Java 25 类）

未改：交易/GUI/数据库/代理协议逻辑、CodingAPI 与 PacketManagement 依赖。
残余风险：双人交易 GUI 的延迟更新（`Trade.updateLater`、倒计时等）跨两个玩家，
无法钉单个实体，保持与上游 Folia 相同的 global 调度语义；CodingAPI 内部
若有自建线程/调度不在本仓源码内，未审计。

## 验证

- 项目构建（Maven）：**未尝试成功** —— 本机 Maven 无法访问 Maven Central
  （直连超时、代理 wagon 卡死，WorldGuardExtraFlags 构建在解析
  `maven-resources-plugin` 阶段即失败），TradeSystem 依赖更多（jitpack 等），
  需在能访问 Central 的环境跑 `mvn -DskipTests package`。
- javac 适配层验证：通过。8 个适配层源文件以
  `lmili-api-26.2-R0.3.jar`（含 Bukkit/Folia 类型）+ annotations + adventure-api
  为 classpath 编译，生成 14 个 class，无错误。
- 全源码语法解析：215 个 `.java` 文件 parse 0 错误（仅语法，不含类型检查）。
- 静态检查：适配层外无 `UniversalScheduler`/`UniversalRunnable`/
  `MyScheduledTask`/`BukkitRunnable`/`BukkitScheduler` 残留，
  无 `new Thread`/`Executors` 自建线程，无重复 import。
- 未做：LMili/Folia/Bukkit 实机运行验证；全项目类型检查未完成（构建受阻于网络）。
