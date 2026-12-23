# SimpleJavaActor 传奇 MMORPG 5 服分布式游戏服架构与开发规范（AGENTS.md）

本文档记录 `SimpleJavaActor` 已达成共识的完整架构、Java 25 虚拟线程 Actor 并发模型、协议、**5 服一服一进程热血传奇 MMORPG（含静态地图多线分流、独立跨服 Map 与 Center 跨服组队/副本匹配）**业务规则、基础设施、配置表、运维工具、部署方案与代码规范。**所有编码与重构必须严格遵循本规范。**

> **项目定位与架构演进**：
> - 底座范式：纯 **Java 25 LTS 虚拟线程（Virtual Threads，含 JEP 491 彻底修复 `synchronized` Pinning 缺陷）+ `BlockingQueue` 邮箱 + 同步阻塞 I/O** 的分布式 Actor 框架。
> - 业务形态：**5 服一服一进程（`1服`~`5服`）暗黑鎏金传奇 MMORPG**，采用 **4 类节点（`portal` / `game` / `center` / `insight`）+ 同构 `game` 进程（`--serverType=normal|cross`）+ 带数据直连切服** 架构，复用与深化经典 MMO 地图战斗引擎（A* 寻路 + 灯塔 AOI + 静态地图动态分线 + 战法道 12 技能 + 暴击/闪避/吸血/护盾/毒雾破甲 + 世界 Boss + 屠龙宝刀死亡爆装）与商业级外围系统（跨服组队/换队长、跨服秘境与魔龙副本、任务、邮件、7 日签到、称号、三榜排行、多频道聊天与跑马灯）。

---

## 1. 项目总览与技术选型（对标 SimpleKtActor，纯 Java 25 同步栈）

| 维度 | 选型与版本（零 Kotlin、零预览特性，引入 Lombok 1.18.42 精简样板代码） |
|---|---|
| 客户端 | `client/`：Vue 3 + Vite + TypeScript + Pinia + 原生 HTML5 Canvas 2D + `protobufjs`（暗黑鎏金传奇客户端，支持 1~5 服选服、创角、地图分线切换、实时战斗、自动挂机、跨服组队与换队长） |
| 运维前端 | `server/insight_web/`：Vue 3 + Vite + TypeScript（分布式逻辑时间调整、全集群 11 容器状态巡检、Luban 策划表全服热重载） |
| 服务端构建 | **Gradle `9.2.0`** + **Java `25` LTS**（纯 `java-library` 多模块聚合，腾讯云 Gradle 镜像 + Docker `eclipse-temurin:25-jdk-noble` 容器内构建与测试，**宿主机无需本地安装 JDK**） |
| 并发模型 | **组合式虚拟线程 Actor 框架**：每个 Actor 独占 1 条 Java 25 虚拟线程 + `BlockingQueue` 邮箱 + `CompletableFuture` 回包；单线程串行仲裁，**严禁在业务中使用 Redis 分布式锁**（`RedisManager.tryLock` 仅限分布式逻辑时间偏移等极少数系统元数据场景） |
| 核心库版本 | Netty `4.1.112.Final`、Protobuf `4.33.0`（plugin `0.9.5`）、`grpc-java 1.68.1`（BlockingStub + 虚拟线程服务端执行器）、MongoDB `5.5.1`（`mongodb-driver-sync` + POJO Codec）、Lettuce `6.4.0.RELEASE`（同步 `RedisCommands`）、Nacos `3.1.0`（`pure`）、Jackson `2.18.x`（YAML/JSON）、Reflections、Gson `2.11.0`（供 Luban 生成代码）、SLF4J `2.0.16` + Log4j2 `2.24.1`、JUnit 5 |
| 进程间与 Actor 通信 | **显式 Protobuf gRPC（`grpc-java` BlockingStub）** + **`Cluster.call` / `Cluster.post` 门面**；Actor 间通信一等公民支持 Protobuf（`callProto` / `postProto`），`XxxRpcImpl` 零 Bean 转换直接透传 Protobuf |
| 客户端网络 | Netty WebSocket（`/ws`），完整保留 varint32 黏包/拆包编解码 + `CryptServerCodec`（RSA 交换 128 位 AES 密钥）+ `ClientMsg` Protobuf |
| HTTP 服务框架 | `game.common.http` 类型化 HTTP 契约框架（底层 JDK 25 `com.sun.net.httpserver.HttpServer` + `Executors.newVirtualThreadPerTaskExecutor()` + Jackson JSON），服务 `portal` 与 `insight`；支持 `@HttpEndpoint`、`@HttpPath`、`IResourceHandler`、自动 CORS / `OPTIONS`、重复路由启动校验与 `[HTTP]`/`[HTTP-ERR]` 结构化日志 |
| 策划配置表 | `excel/` 使用 Luban 4.11.0（`.NET 8`），包含 15 张传奇配置表（`GlobalConfig`/`RankConfig`/`HeroConfig`/`HeroLvConfig`/`ItemConfig`/`MapConfig`/`MapDoorConfig`/`MonsterConfig`/`MapMonsterConfig`/`ShopConfig`/`ShopItemConfig`/`SkillConfig`/`QuestConfig`/`TitleConfig`/`SignInConfig`），通过 `excel/导出配置.bat` 导出 JSON 与前后端代码，支持全集群热重载与失败回滚 |
| 服务发现与配置 | Nacos 3.1.0 做进程级节点注册发现（`NodeKind + NodeId`）；分层配置 `ConfigLoader`（`conf/{mongo,nacos,net,redis}.yml` 随包内置 + Nacos 配置优先 + 环境变量覆盖） |
| 数据库与缓存 | MongoDB `5.0.14-focal`（全局账号库 `mmo_global` + 5 服物理隔离库 `mmo_s1`~`mmo_s5`）+ Redis `7.0.15-alpine`（Lettuce 同步命令，分服隔离 ZSet 战力/等级/财富榜、在线快照、分布式时间偏移持久化；固定键名统一由 `RedisKeyEnum` 集中管理，**不使用 Lua 脚本**） |
| 压测工具 | `server/robot/` 独立加密 WebSocket 5 服传奇 MMO 压测 CLI（拉取 `/servers` 均匀分发至 `1服`~`5服` 登录、创角、进图、移动、施法、聊天与重连，不打入生产部署包） |
| 部署方式 | 不构建业务镜像，采用华为云 SWR 公共加速镜像 `eclipse-temurin:25-jdk-noble`；`deploy/start.bat` 在容器内挂载命名卷 `simplejavaactor-gradle-cache` 执行测试与 `:server:installDist`，按依赖顺序启停 11 容器全集群（`portal` + `game1`~`game5` + `center` + `cross1` + `insight` + `nacos/redis/mongodb`），全部端口由 `deploy/.env` 集中管理 |

---

## 2. Java 25 虚拟线程 vs Kotlin 协程+Channel 映射设计（核心规范）

本项目核心体验目标是验证 **Java 25 虚拟线程如何等价替代 Kotlin 协程 + `Channel` 实现高并发无锁 Actor 模型**。具体概念与原语一对一映射如下：

| 能力维度 | `SimpleKtActor`（Kotlin 协程） | `SimpleJavaActor`（Java 25 虚拟线程） |
|---|---|---|
| Actor 串行执行载体 | `Dispatcher.Actor.limitedParallelism(1)` 单并发协程 | 每个 Actor 启动 1 条专属虚拟线程 `Thread.ofVirtual().name("actor-" + actorId).start(...)` |
| Actor 邮箱 | `kotlinx.coroutines.channels.Channel<ActorInvokeBase>` | `BlockingQueue<ActorInvokeBase>`（无界默认 `LinkedBlockingQueue`，有界用 `ArrayBlockingQueue` + `BufferOverflow` 溢出策略） |
| `callProto` 挂起回包 | `CompletableDeferred<Answer>` + `suspend fun callAwait()` | `CompletableFuture<Answer>` + 阻塞式 `callAwait()`（在虚拟线程上阻塞时自动 unmount 释放载体线程，零 `suspend` 函数染色） |
| 关闭完成通知与等待 | `CompletableDeferred<Unit>` + `suspend fun join()` | `CompletableFuture<Void>` + 阻塞式 `join()`（带超时重载） |
| 邮箱关闭唤醒机制 | `mailboxChannel.close()` 抛出 `ClosedReceiveChannelException` | 原子关闭标志 `closed` + 哨兵消息 `POISON_PILL`（`offer` 唤醒 `mailbox.take()`，避免中断污染 `onClose` 内的阻塞 I/O） |
| 关闭钩子防取消 | `withContext(NonCancellable) { hook() }` | `finally` 块中在退出前按注册顺序执行 `closeHooks`，执行前清除当前线程中断标记确保落库/RPC 不被误打断，全部完成后再从 `ActorGroup` 移除自身并完成 `completed` |
| 协程作用域与后台任务 | `CoroutineScope(SupervisorJob() + Dispatcher.Actor)` | `Executors.newVirtualThreadPerTaskExecutor()`（按任务派生虚拟线程，用于 `Cluster.post`、关闭窗口异步重试、gRPC 服务端分发、HTTP 服务） |
| 定时调度器 | `Dispatcher.Scheduler`（2~4 线程定时协程） | `ScheduledExecutorService`（轻量触发器，触发后仅通过 `postProto` / `broadcastProto` 或派发虚拟线程执行，绝不阻塞调度线程或直接读写 Actor 状态） |
| 调用来源上下文追踪 | `CallOriginContext`（`ThreadContextElement` 跨挂起恢复切换 `ThreadLocal`） | 普通 `ThreadLocal<CallOriginSnapshot>`（每 Actor 独占一条虚拟线程，整个生命周期天然绑定，跨阻塞 I/O 自动保留，无需额外上下文传播包装） |
| 远程 RPC / DB / Redis | `grpc-kotlin` / `mongodb-kotlin-coroutine` / Lettuce Coroutines（全链路 `suspend`） | `grpc-java` BlockingStub / `mongodb-driver-sync` / Lettuce 同步 `RedisCommands`（全链路普通同步方法，在虚拟线程上阻塞即自动让出载体线程） |

### 2.1 虚拟线程 Actor 并发安全约束（Java 25 规范）

1. **优先使用 `java.util.concurrent` 原语**：Java 25（JEP 491）已彻底解决虚拟线程在 `synchronized` 监视器内阻塞钉住载体线程（Pinning）的问题，但为保持代码可观测性与高并发扩展性，框架与业务代码仍统一优先使用 `ReentrantLock`、`BlockingQueue`、`CompletableFuture`、`ConcurrentHashMap` 等并发原语；运行时启动参数开启 `--enable-native-access=ALL-UNNAMED` 与 `--sun-misc-unsafe-memory-access=allow` 适配 Netty/gRPC/Protobuf。
2. **完整继承 `SimpleKtActor` 的全部 Actor 竞态修复**：
   - **构造即就绪退出句柄**：`completed = new CompletableFuture<>()`，避免 `putIfAbsent` 与线程启动窗口期内 `join()` 跳过等待。
   - **关闭窗口竞态防护**：当旧 Actor 处于 `closed = true` 尚未从 `ActorGroup` 移除的窗口期，新到的 `protoSpawn` / `protoRequestSpawn` 消息会等待旧实例 `join()` 完成后再重试创建（`callProto` 在调用方虚拟线程直接阻塞等待，`postProto` 交由虚拟线程执行器异步等待重试），杜绝重连/重建偶发丢消息。
   - **防僵尸 Actor**：若 `protoSpawn` 首条初始化消息抛异常，框架自动调用 `actor.close()` 并清理，禁止未初始化 `state` 的 Actor 残留于 Map。
   - **邮箱残余排空**：退出 `mainLoop` 后在 `finally` 中 `drainRemaining()`，对所有等待 `callProto` 的消息回调 `ActorNotFoundException`（`ActorGroup.callProto` 捕获并返回 `null`），防止调用方死等。
   - **有界邮箱校验**：有界容量不支持 `BufferOverflow.SUSPEND`（因 `postProto` 非阻塞 `offer` 无法挂起），启动期 fail-fast 拒绝。
   - **广播校验**：`broadcastProto` 仅投递允许已存在 Actor 处理的 `request` 任务，拒绝误广播纯 `spawn` 处理器。
   - **停服统一收口**：`ActorManagerService.onShutdown()` 统一对所有未主动 `finalizeProto` 的 `ActorGroup` 执行 `closeAccepting()` -> `shutdown(gracefulTimeoutMillis)`，防止关库/停线程池时仍有 Actor 运行。
   - **禁止自调用与双向互调死锁**：Actor A 严禁在邮箱内 `callProto` 自己，也不允许 A ⇄ B 双向 `callProto`；跨层调用保持单向（`Game -> Center -> Room`），反向通知一律使用 `postProto` / `Cluster.post`。
3. **三种消息注册原语与启动期校验**：
   - `protoSpawn(Ask.class, Answer.class, (actor, ask) -> ...)`：`spawn = true, request = false`（仅新建，可搭配 `initialState`）。
   - `protoRequest(Ask.class, Answer.class, (actor, ask) -> ...)`：`spawn = false, request = true`（仅发给已存在 Actor）。
   - `protoRequestSpawn(Ask.class, Answer.class, (actor, ask, spawning) -> ...)`：`spawn = true, request = true`（常驻单例型 Actor 如 `GomokuMatchActor`、`GomokuRoomMgrActor`）。
   - 启动期强制校验：入站 `Ask` 必须位于 `game.rpc.proto` 且类名以 `Ask` 结尾；回包 `Answer` 必须位于 `game.rpc.proto` 且类名以 `Answer` 结尾；同一 Actor 重复注册相同 `Ask` 或重复注册同一 `ActorId` 分组时直接抛 `IllegalArgumentException`。

---

## 3. 仓库根目录与子模块规划（1:1 对标 SimpleKtActor 五子棋底座）

```text
SimpleJavaActor/
├── AGENTS.md                 # 本架构与编码规范（含全部研发共识）
├── README.md                 # 项目说明、Kotlin vs Java 虚拟线程架构对比与运行指南
├── excel/                    # Luban 策划配置表目录（精简保留五子棋与排行榜配置）
│   ├── luban.conf            # Luban 导出配置（server / client / all）
│   ├── Defines/builtin.xml   # 内置扩展类型定义
│   ├── Excels/               # __tables__.xlsx / __beans__.xlsx / __enums__.xlsx / GlobalConfig.xlsx / RankConfig.xlsx
│   ├── Tools/Luban/          # 项目自包含 Luban 工具（不依赖外部绝对路径）
│   └── 导出配置.bat           # 相对路径一键导出 JSON 与前后端代码
├── protobuf/                 # 所有 Protobuf 定义与客户端导出脚本
│   ├── client/               # 客户端 <-> 服务端业务协议
│   │   ├── msgId.proto       # 仅包含 enum MsgId（Req 奇数、Resp/Push 偶数）
│   │   ├── common.proto      # 公共结构（ClientMsg、LoginType、HeadProfile、PlayerBrief、SectorInfo）
│   │   ├── error.proto       # 统一业务错误码（无通用 MsgErrorPush，错误码一律在各 Resp 返回）
│   │   ├── login.proto       # 账号登录、1 服区服列表、玩家登录、心跳、逻辑时钟与跨日同步
│   │   ├── gomoku.proto      # 五子棋匹配、棋盘快照、落子、认输、求和、结算与 72 小时回放
│   │   ├── chat.proto        # 房间内聊天（仅保留 ChatRoom 频道与历史/发送/推送协议）
│   │   └── rank.proto        # 积分排行榜与豆子排行榜
│   ├── rpc/                  # 服务端进程间 gRPC 与 Actor 内部 Protobuf 定义
│   │   ├── game_rpc.proto
│   │   ├── center_rpc.proto
│   │   ├── gomoku_room_rpc.proto
│   │   ├── daemon_rpc.proto  # 全集群节点通用运维服务（分布式时间同步 / 节点状态 / 配置热重载）
│   │   └── actor_internal.proto # Actor 间内部通信 Protobuf 消息
│   └── 导出协议.bat           # 导出 protobuf/client/*.proto 为静态 TS/JS 代码至 client/src/proto/
├── server/                   # Java 25 LTS + Gradle 9.2.0 多模块服务端
│   ├── buildSrc/             # java-conventions.gradle.kts（纯 JDK 25 编译与 JUnit 5 约定）
│   ├── gradle/               # Gradle Wrapper 与 libs.versions.toml
│   ├── doc/                  # 服务端框架使用指南（01~08 篇，对标 Kotlin 版并更新为 Java 25 虚拟线程）
│   ├── common/               # 公共模块（CommonStart、IServerStart、虚拟线程 Actor、Cluster/gRPC、DaemonRpcImpl、类型化 HTTP、Netty 加密编解码、MongoDB/GlobalDb、Redis、6 个 Luban 配置模块、EventService、GameClock/GameTimeService、GomokuReplayArchiveService、PlayerOnlineService、RankRedisService、IdService、MsgLog/CallOrigin、Protobuf/gRPC 生成代码）
│   ├── portal/               # Portal 服（根目录仅 PortalStart.java，GET /game 与 GET /health）
│   ├── game/                 # Game 服（根目录仅 GameStart.java，WS 接入、Session/Account/Player 三层 Actor、跨服互踢、5 分钟脏存盘、跨天调度、五子棋代理与回放、排行榜查询、房间聊天转发）
│   ├── center/               # Center 服（根目录仅 CenterStart.java，CenterPlayerService、GomokuMatchActor、GomokuRoomMgrActor、ReplayCleanupService）
│   ├── room/                 # Room 服（根目录仅 RoomStart.java，GomokuRoomActor、15x15 棋盘状态机、房间聊天、终局棋谱归档与结算回调）
│   ├── insight/              # Insight 运维服（根目录仅 InsightStart.java，分布式逻辑时间调整、全集群节点状态巡检、Luban 配置全服热重载）
│   ├── insight_web/          # Vue 3 + Vite + TypeScript 运维管理前端（时间调整 / 节点巡检 / 配置热重载）
│   ├── server/               # 聚合统一启动入口（game.Application，产出 bin/ + lib/server.jar，含架构守卫与路由集成测试）
│   └── robot/                # 独立加密 WebSocket 虚拟线程压测机器人 CLI（不打入生产部署包）
├── client/                   # Vue 3 + Vite + TypeScript + Pinia 五子棋客户端
└── deploy/                   # Docker Compose 一键部署目录（含 portal / game1 / game2 / center / room1 / room2 / insight / nacos / redis / mongodb）
    ├── docker-compose.yml
    ├── .env & .env.example
    ├── etc/redis/redis.conf
    ├── data/gameserver/
    ├── start.bat
    └── stop.bat
```

---

## 4. 四类节点职责、同构 Game 端口自增与通信架构

### 4.1 节点角色与端口自增规则

同类型节点按 `--id=<N>`（默认 `1`）与 `--serverType=<normal|cross>`（仅 `--kind=game` 支持）自动递增端口，启动参数严格仅支持 `--key=value`：
- 内部 gRPC 端口：`baseRpcPort + index`（跨服 `cross` 基准 `21400`，`id > 100` 时索引为 `id - 101`）
- 容器对外监听端口：`basePublicPort + index`（普通服 `20100+`，跨服 `20200+`）；Nacos 暴露对外端口叠加 `portOffset`
- 全集群端口由 `deploy/.env` 集中管理（Portal `20000`、Game1~5 `20100~20104`、Cross1 `20200`、Insight `20900`、RPC `21000`/`21200+`/`21300`/`21400+`/`21500`、Nacos `38080`/`38848`/`39848`、Redis `36379`、MongoDB `37017`）。

| NodeKind | 实例数 | 对外基准端口 | RPC 基准端口 | 核心职责 | 承载 Actor |
|---|---|---|---|---|---|
| `portal` | 唯一（1） | HTTP `20000` | `21000` | 聚合 Nacos 返回 `serverType=normal` 的 `1服`~`5服` 区服列表与 `crossReady`/`crossGameCount` 健康状态（`GET /servers`、`GET /game`、`GET /health`） | 无业务 Actor |
| `game (normal)` | 5（`game1`~`game5`，`--id=1..5 --serverType=normal`） | WS `20100~20104` | `21200~21204` | 账号原子占位与跨服互踢、单服最多 3 角色管理、本服常驻地图多线分流（`map1` 比奇主城安全区 / `map2` 盟重荒野与赤月恶魔）、背包/装备/技能/商店/任务/邮件/7日签到/称号/GM、5 分钟脏存盘、上海逻辑零点跨天广播、本服 Redis 三榜、跨服主权状态机（`TransferService`） | `SessionActor`、`AccountActor`、`PlayerActor`、`MapActor` |
| `game (cross)` | N（默认 1：`cross1`，`--id=101 --serverType=cross`） | WS `20200+` | `21400+` | 同构跨服游戏服：仅连接 `mmo_global`、受理一次性 `TransferLoginReq` 直连接入、同进程承载跨服公共大地图 `map4` 多线分流（沙巴克秘境）与动态跨服副本 `map3`（魔龙巢穴），定时/Boss 掉落/下线经 `SyncCrossRoleSnapshot` / `CommitTransferBack` 回写归属本服落库 | `SessionActor`、`AccountActor`、`PlayerActor`、`MapActor` |
| `center` | 唯一（1） | — | `21300` | 1~5 服与跨服在线索引（区分 `sectorId` 与 `currentNodeId`）、跨服组队与换队长/队聊（`TeamActor`）、跨服魔龙副本匹配与跨服公共图分线调度（`CrossMatchActor`） | `TeamActor`、`CrossMatchActor` |
| `insight` | 唯一（1） | HTTP `20900` | `21500` | 分布式逻辑时间调整与重置、全集群 11 节点状态采集（区分 `NORMAL`/`CROSS`）、全集群 Luban 配置表热重载 | 无业务 Actor |

### 4.2 跨进程 `Cluster`（`call` / `post`）与全 Protobuf 通信

- **统一路由链路**：
  - 上行：`Client --WS--> Game(SessionActor / AccountActor / PlayerActor) --gRPC--> Center / Room`
  - 下行：`Center / Room --gRPC--> Game(PlayerActor / SessionActor) --WS--> Client`
  - 运维：`Insight --gRPC(DaemonRpcService)--> Portal / Game / Center / Room / Insight`
- **跨进程 `Cluster` 门面**：
  - 底层基于 `NodeSubscriber` + `ManagedChannel` 连接池与标准 `grpc-java` BlockingStub，统一提供 **`call`**（同步阻塞等待返回，在虚拟线程中自动挂起并带默认 `withDeadlineAfter` 超时）、**`post`**（提交至虚拟线程执行器异步 fire-and-forget）以及 **`callAllByNodeKind`** / **`postAllByNodeKind`** / **`callAllDaemon`**。
  - 每个进程的 `RpcServer` 配置 `executor(Executors.newVirtualThreadPerTaskExecutor())`，自动挂载 `DaemonRpcImpl`、`HealthStatusManager` 与 `ProtoReflectionService`，配合 `RpcServerLoggingInterceptor` / `RpcClientLoggingInterceptor` + `RpcLogHeaders` 记录并透传调用源与结构化流向日志。
- **Actor 与模块间通信全 Protobuf 化**：
  - `ActorManagerService` 与 `ActorRegistryBuilder` 一等公民支持 Protobuf：`protoSpawn` / `protoRequest` / `protoRequestSpawn` 与 `callProto` / `postProto` / `broadcastProto` / `finalizeProto`。
  - Game 握手完成后用 `SessionConnectedAsk` 搭配 `initialState` 创建 `SessionActor`（Netty `Channel` 仅保存在本地状态中）。全服跨进程 RPC、跨领域调用与 Actor 通信一律直接透传 Protobuf，**杜绝重复编写 Request/Reply Bean 包装类**；仅棋盘状态机（`GomokuBoard`）等纯进程内业务模型使用普通 Java 类。

---

## 5. 依赖注入、生命周期与领域分层规范

- **模块根目录唯一入口**：每个 Gradle 模块根包下**仅保留唯一启动类**（`CommonStart`、`PortalStart`、`GameStart`、`CenterStart`、`InsightStart`、`Application`）。
- **业务领域组织**：业务功能统一按领域组织在 `modules/<领域>/` 下：
  - 领域根包**仅保留唯一的 `XxxService`** 作为对外唯一入口；
  - 子功能实现为 `XxxManager` 放入 `manager/`（协议组装统一放 `manager/XxxProtoManager`）；
  - 领域业务模型（棋盘状态、HTTP Model、运行时结构）放入 `model/`；
  - 客户端协议处理器放入所属领域的 `handler/MsgXxxHandler.java`；
  - HTTP 接口处理器放入 `controller/XxxController.java`；
  - **Actor 三件套独立 `actor/` 包（硬性规范）**：凡包含 Actor 的业务领域，必须在 `modules/<领域>/actor/` 下独立建包，且每个 Actor 成套具备 3 个文件：
    1. `XxxActor.java`：`public final class XxxActor extends Actor<XxxActorId, XxxActorState>`（替代 Kotlin `typealias`，业务方法签名统一使用 `XxxActor`）；
    2. `XxxActorId.java`：`public record XxxActorId(...) implements ActorIdBase`（单例型 Actor 使用 `public enum XxxActorId implements ActorIdBase { INSTANCE }` 或单一 `record` 常量，确保 `equals`/`hashCode`/`toString` 正确）；
    3. `XxxActorState.java`：`public class XxxActorState implements ActorStateBase<XxxActorId>`（存放该 Actor 独占的可变内存状态）。
- **`SingletonFactory` 依赖注入与分层约束**：
  - 所有 `XxxService`、`XxxManager`、`IActorHandler`、`AbsPlayerRequestHandler`、`IResourceHandler` 与 `XxxRpcImpl` 均实现 `IService` 接口，由 `CommonStart.start(...)` 通过 `ServiceLifecycle.init` + `ClassScanUtil` 自动扫描并按 `EServiceOrder` 注册到 `SingletonFactory`，依次执行 `onInit()`（全量依赖字段装配与初始化）-> `onAfterInit()`（基础设施就绪后启动）；停服时逆序执行 `onShutdown()` 并清理工厂。
  - **统一简洁依赖写法（零注解、零反射黑盒）**：
    - 领域根 `XxxService` 与公共/节点底座组件（`RedisManager`、`ActorManagerService`、`PlayerRequestRegistry`、`XxxRpcImpl` 等）统一提供 `public static Xxx getIns() { return SingletonFactory.getInst(Xxx.class); }`；**禁止业务领域 `modules/<领域>/manager/` 下的 `XxxManager` 暴露 `public static getIns()`**。
    - **所有托管业务组件（`Service`、`Manager`、`MsgXxxHandler`、`XxxController`、`XxxActorHandler`、`XxxRpcImpl`）完全统一**：依赖一律声明为类顶部实例字段（每条注入字段上方必须用 `// ...` 单行注释说明为何引入该 `Service`/`Manager` 以及用到了什么功能），并在 `onInit()` 中一次性绑定（内部/兄弟 `Manager` 用 `SingletonFactory.getInst(...)`，外部 `Service` 用 `XxxService.getIns()`，测试可缺省依赖用 `SingletonFactory.findInst(...)`），业务方法体内只通过字段调用；禁止写 3 行私有延迟 `SingletonFactory.getInst` getter 样板，也禁止在 `onInit()` 之外的业务方法体内散落调用 `.getIns()`（确保打开任意业务类即可在顶部一眼看全依赖及用途）。
    - `XxxService.getIns()` 仅用于 `onInit()` 字段绑定以及非托管入口（`CommonStart`/`GameStart`/`CenterStart`/`RoomStart`/`RpcServer`/测试）；Netty 等外部创建的对象通过构造函数注入依赖。
  - 各节点的 Actor 消息注册类统一放在本节点的 `modules/actorHandler/`，每个 Actor 对应一个 `XxxActorHandler.java`。注册块内按 `玩家请求` / `非玩家请求` 分区注释（省略空分区），每条注册前写 `//功能：（请求来源）处理说明`。
  - 客户端 `handler/`、Actor 的 `actorHandler/` 和 HTTP 的 `controller/` 均为接口层，业务只能经所属或目标领域的 `XxxService` 调用，严禁绕过 `XxxService` 直接访问其他领域的 `manager/`；同领域 `manager/` 之间可直接协作，但禁止回调本领域 `XxxService`（由 `DomainServiceBoundaryTest` 进行类与源码双层强校验，并校验全节点 `onInit()` 依赖闭环）。

---

## 6. Protobuf、网络编解码、客户端分发与类型化 HTTP 规范

### 6.1 Protobuf 命名与协议清单（硬性约定）

| 通信方向 | 后缀 | 示例 |
|---|---|---|
| 客户端向 Game 发起请求 | `Req` | `GomokuMoveReq` |
| Game 向客户端返回对应请求的结果 | `Resp` | `GomokuMoveResp` |
| 服务端向客户端推送通知 | `Push` | `GomokuMovePush` |
| 服务端内部向其他节点或 Actor 发起调用、投递通知 | `Ask` | `CenterJoinGomokuMatchAsk`、`PlayerSaveProfileAsk` |
| 内部 gRPC 或 Actor 返回处理结果 | `Answer` | `CenterJoinGomokuMatchAnswer`、`SessionPushAnswer`（与 `XxxAsk` 严格一一对应） |

1. `protobuf/client/msgId.proto` 仅定义 `enum MsgId`：**`Req` 为奇数**、**`Resp`/`Push` 为偶数**；不设通用 `MsgErrorPush`，错误码一律在对应 `XxxResp` 的 `ErrorCode code` 返回。五子棋子项目保留协议号段：
   - **100~199 登录与会话**：`MsgHeartBeatReq/Resp`、`MsgAccountLoginReq/Resp`、`MsgSectorListReq/Resp`、`MsgPlayerLoginReq/Resp`、`MsgAccountFailPush`、`MsgAccountLogoutPush`、`MsgPlayerLoginFinishPush`、`MsgPlayerInfoPush`、`MsgGameTimeSyncPush`、`MsgPlayerDayChangedPush`；
   - **200~399 五子棋匹配与对局**：`MsgGomokuMatchStartReq/Resp`、`MsgGomokuMatchCancelReq/Resp`、`MsgGomokuMatchSuccessPush`、`MsgGomokuMoveReq/Resp`、`MsgGomokuResignReq/Resp`、`MsgGomokuDrawOfferReq/Resp`、`MsgGomokuDrawRespondReq/Resp`、`MsgGomokuRoomSnapshotPush`、`MsgGomokuMovePush`、`MsgGomokuDrawOfferPush`、`MsgGomokuDrawResultPush`、`MsgGomokuGameOverPush`、`MsgGomokuPlayerStatusPush`；
   - **400~499 房间聊天（仅 `ChatRoom`）**：`MsgChatSendReq/Resp`、`MsgChatHistoryReq/Resp`、`MsgChatMessagePush`；
   - **700~799 双维度排行榜**：`MsgRankListReq/Resp`；
   - **900~999 五子棋 72 小时棋谱回放**：`MsgGomokuReplayListReq/Resp`、`MsgGomokuReplayPlayReq/Resp`。
2. 客户端业务 `.proto` 文件结构固定为：成对紧邻的 `XxxReq` + `XxxResp`、独立的 `XxxPush`、底部 `//////////下面是一些结构//////////` 下方的公共结构与枚举；每个字段与枚举项必须带列对齐的行尾注释。
3. `.proto` 中 gRPC `service` 的 `rpc` 方法名采用 **PascalCase**，服务端由 `server/common/build.gradle.kts` 直接编译 `../../protobuf/client` 与 `../../protobuf/rpc`（仅启用 `grpc-java`，不生成 Kotlin 代码）；客户端由 `protobuf/导出协议.bat` 静态导出至 `client/src/proto/`。

### 6.2 Game WebSocket Pipeline（完整对齐 SimpleKtActor）

```text
HttpServerCodec -> HttpObjectAggregator(65536) -> WebSocketServerProtocolHandler("/ws")
  -> WebSocketFrameCodec (BinaryWebSocketFrame <-> ByteBuf)
  -> ReadTimeoutHandler(30s) & WriteTimeoutHandler(20s)
  -> ProtobufVarint32FrameDecoder & ProtobufVarint32LengthFieldPrepender
  -> CryptServerCodec（首次收客户端 X.509 RSA 公钥 -> RSA/ECB/PKCS1Padding 返回 128-bit AES 密钥 -> fireChannelActive -> 后续全帧 AES/ECB/PKCS5Padding）
  -> ProtobufDecoder(ClientMsg) & ProtobufEncoder
  -> GameClientHandler（channelActive 投递 SessionConnectedAsk，经 protoSpawn 创建 SessionActor）
```

### 6.3 客户端请求分发与 `ClientMsgProtocol`

- Game 每个客户端请求只有一个入口，位于 `modules/<领域>/handler/MsgXxxHandler.java`，统一继承 `AbsPlayerRequestHandler<Owner, Request>`。协议泛型决定消息号和解析器，启动期由 `PlayerRequestRegistry` 强校验重复注册或缺失入口（`ClientMsgRoutingTest` 覆盖验证）。
- `ClientMsgProtocol` 负责请求号判断、下行响应/推送按类名匹配 `MsgId` 以及 `buildInvalidRequestReply`（参数非法时保持配对 `Resp` 类型并返回 `ErrInvalidParam`）。
- 握手后的心跳与账号登录由 `SessionActor` 处理，区服列表与角色登录由 `AccountActor` 处理；角色登录后在 `PlayerActor` 虚拟线程邮箱内同步调用领域 Handler -> `XxxService` -> 远端 gRPC（阻塞挂起不阻塞载体线程）-> 取出 `Resp` 回发客户端。

### 6.4 类型化 HTTP 契约框架（`game.common.http`）

- Portal 与 Insight 共用 `game.common.http` 公共框架（底层 JDK 25 `HttpServer` + `Executors.newVirtualThreadPerTaskExecutor()` + Jackson `JsonInclude.Include.NON_NULL`）。
- 每个业务接口在所属领域的 `controller/XxxController.java` 中声明 `@HttpEndpoint(HttpVerb)`、`@HttpPath("/...")` 并实现 `IResourceHandler<Path, Req, Rep>`，直接返回响应对象。
- `HttpHandlerRegistry` 统一负责：启动期重复路由 fail-fast 校验、GET 接口禁止声明请求体校验、自动 CORS 响应头与 `OPTIONS` 204 预检、`Cache-Control: no-store`、`CallOrigin` 上下文注入以及统一 `[HTTP]`/`[HTTP-ERR]` 结构化日志（响应写回成功后再打成功日志，杜绝虚假 200 日志）。

---

## 7. 业务规格：登录互踢、模块事件、五子棋完整闭环与分布式时钟

### 7.1 登录、1 服选服与账号跨服互踢

1. 客户端 HTTP `GET /game` 请求 Portal 获取 `ip` 与 `port`（无可用节点时返回空 JSON `{}`），拼接 `ws://{host}:{port}/ws` 直连所选 Game 完成 RSA/AES 加密握手。
2. `SessionActor` 校验登录名并调用本进程 `AccountService`，经 `AccountActor` 执行 MongoDB 原子占位：
   - 本 Game 已存在 `AccountActor`：踢掉旧连接（下发 `AccountLogoutPush(LogoutOtherLogin)` 并关闭连接），拒绝本次新登录返回 `AccountFailPush(LoginAlreadyLogin)`，由客户端重试。
   - 本 Game 不存在 `AccountActor`：执行原子占位更新 -> 若无文档则插入 -> 若主键冲突则查 `oldGameId` 跨服 `kickAccount`（失联且物理时间超 1 分钟则原子清空过期占位），拒绝本次新登录返回 `LoginAlreadyLogin`。
3. 占位成功后返回 `AccountLoginResp` -> `MsgSectorListReq` 返回固定 1 服（来自 `AccountConfigModule`） -> `MsgPlayerLoginReq(sectorId = 1)` 创建/初始化 `PlayerActor`，登记 `PlayerOnlineService` 与 `Center.PlayerOnline`，检查 `Center.GomokuRoomMgrActor` 是否存在未结束对局并自动触发断线重连恢复。
4. **玩家主档存盘（`PlayerSaveManager`）**：首次建档立即写入 MongoDB；在线变更由 `PlayerActor` 串行修改，定时每 5 分钟检查脏数据存盘（只写入与上次成功存盘不同的主档）；正常下线与优雅停服强制保存最终状态后再释放账号占位。

### 7.2 玩家登录与跨天模块事件（`EventService` + `PlayerDailyResetManager`）

- 通用事件总线放在 `common` 的 `game.common.modules.event`（`EventService`、`EventManager`、`EventListener`、`IEventData`）；Game 专用玩家事件放于 `game.game.modules.event.model`（`IPlayerEventData`、`PlayerLoginEventData`、`PlayerSyncModuleDataEventData`、`PlayerLoginAfterSyncEventData`、`PlayerMinuteHeartbeatEventData`、`PlayerGameSettledEventData`）。
- 角色登录时在 `PlayerActor` 邮箱内依次发布：`PlayerLoginEventData`（初始化）-> `PlayerSyncModuleDataEventData`（模块数据同步）-> 下发 `PlayerLoginFinishPush` -> `PlayerLoginAfterSyncEventData`（同步后处理）。
- 每个 Game 的 `PlayerDailyResetManager` 按上海逻辑零点调度一次广播（GM 调时通过 `IGameTimeListener` 唤醒重新计算零点），向在线 `PlayerActor` 广播 `PlayerCheckDayAsk`，核对主档 `lastModuleSyncDay` 并在跨日时推送 `MsgPlayerDayChangedPush` 与最新玩家摘要；在线期间依托客户端心跳触发分钟级节流事件 `PlayerMinuteHeartbeatEventData`。

### 7.3 五子棋核心规则、经济、回放、排行榜与房间聊天

- **五子棋规则**：15×15 无禁手（`boardSize` 来自 `GomokuConfigModule`），开局随机黑白，黑棋先手，无单步超时；支持落子、认输、求和（发起/同意/拒绝）、房间聊天（`ChatRoom`，内存保留近 `chatHistoryLimit = 50` 条），横/竖/斜连成 ≥ 5 子获胜，225 格满盘判和。
- **匹配与无锁资金一致**：
  - 玩家初始 `1000` 豆、`1000` 积分（由 `GlobalConfig.xlsx` 经 `PlayerConfigModule` 加载）。
  - 匹配前由 `Game.PlayerActor` 串行校验未在匹配/未在房且 `beans >= matchEntryFee(50)`，预扣 `50` 豆后调用 `Center.GomokuMatchActor`；若远端拒绝或超时原地回滚豆子。
  - 取消匹配或匹配中断线，仅在 `Center.GomokuMatchActor` 确认移出队列成功（`removed == true`）后才全额退还 `50` 豆，杜绝“既退豆又开房”竞态。
  - 开局后不退入场豆，胜/负/和按 `GomokuConfigModule` 结算（`winRewardBeans` / `drawRefundBeans` / `scoreWinDelta = +10` / `scoreLoseDelta = -10` 最低 `0` / `scoreDrawDelta = 0`）。
- **纯内存房间与断线重连**：
  - 进行中的 `GomokuRoomActor` 保持纯内存，不入 MongoDB；任意一方（甚至双方）掉线绝不判负、绝不毁房，仅通知对手 `GomokuPlayerStatusPush(online = false)`。
  - 重连登录 1 服（即使落到另一台 `Game` 实例）时，向 `Center` 查得未结束房间并调用 `GomokuRoomRpcService.PlayerReconnect` 更新 `newGameNodeId` 与 `latestBrief`，房间立即下发全量 `GomokuRoomSnapshotPush`（棋盘、轮次、最后一手、待回应求和、近 50 条房间聊天）无缝续弈。
- **72 小时终局棋谱回放**：
  - 开房时由 `IdService` 的独立 `SeqType.GomokuReplay` 序列预分配全局唯一不复用 `replayId`；每次通过校验的落子、认输、发起/拒绝/同意求和各记录一步（五连或满盘由最后一步落子自然结束，断线与聊天不入棋谱）。
  - 终局时按上海逻辑时钟时间通过 `GomokuReplayArchiveService` 写入双方共用的 MongoDB `DbGomokuReplay` 文档；大厅 `GomokuReplayListReq` 与 `GomokuReplayPlayReq` 均不暴露 `roomId`，由服务端按当前玩家身份与逻辑时间二次校验；`Center.ReplayCleanupService` 每 60 秒清理过期文档，且在 GM 重置逻辑时钟前同步清理已过期棋谱防止复活。
- **双维度 Redis 排行榜**：
  - 支持 **积分排行榜（`RankScore`）** 与 **豆子排行榜（`RankBeans`）**，由 `RankConfig.xlsx` + `RankConfigModule` + `RankRedisService` 驱动，采用 Redis ZSet + `RANK_PLAYER_META_HASH` 维护（按数值降序、同值按首次达到时间先后排序，重新登录不改变顺序），打开排行榜界面时按需拉取。
  - 离线结算由 `Room` 回调后直接更新目标 `DbPlayer` 落库并同步刷新 Redis 排行榜。

### 7.4 分布式逻辑时钟与 `insight` / `insight_web`

- **硬性约定**：常规调时禁止时间回退（目标时间不得早于当前逻辑时间或物理系统时间，目标偏移量不得小于当前偏移量）；“重置系统时间”为独立运维操作，仅将偏移量清零，并在清零前同步调用 `GomokuReplayArchiveService.deleteExpiredAt` 清理已过期棋谱防止复活。
- 全服业务时间戳、跨天判定、棋谱终局与过期校验一律使用 `GameClock.nowMillis()` / `GameClock.now()` / `GameClock.today()` / `GameClock.currentDayKey()`，严禁在业务代码中直接调用 `System.currentTimeMillis()` 或 `Instant.now()`（账号登录占位物理超时除外）。
- 偏移量通过 `GameTimeOffsetManager`（进程内 `ReentrantLock` + Redis `SET NX EX` 锁，不使用 Lua 脚本）持久化于 `RedisKeyEnum.GAME_TIME_OFFSET`，任意节点启动时在 `CommonStart.start()` 自动加载恢复。
- `insight`（HTTP `20900`）配合 `server/insight_web/` 提供：一键推进时间（`+1h` / `+6h` / `跨到次日 00:00` / `跨到下周一` / 指定未来时间）与重置、全集群节点状态巡检、全集群 Luban 配置表热重载（通过 `Cluster.callAllDaemon` 广播至所有节点）。

---

## 8. 数据库、Redis、配置模块与日志规范

- **Luban 配置模块（全部归口 `server/common`）**：
  - 所有 `IConfigModule` 实现必须位于 `game.common.modules.<领域>.config`（由 `DomainServiceBoundaryTest` 强校验），包含 6 个模块：
    1. `GlobalConfigModule`（`@ConfigModule(order = 0)`）
    2. `AccountConfigModule`
    3. `PlayerConfigModule`
    4. `GomokuConfigModule`
    5. `ChatConfigModule`
    6. `RankConfigModule`
  - `ConfigService` + `ConfigManager` + `ModuleConfigRegistry` 统一管理启动加载与热重载；各模块在 `loadConfig(tables)` 中用 `xxxTmp` 校验整理后原子替换 `volatile` 属性，校验失败保留旧配置不生效。
- **MongoDB 文档与发号器**：
  - 独立集合文档放于 `game.common.db`：`DbAccount`、`DbPlayer`、`DbGlobal`（持久化分区码 `code`、`SeqType` 原子序号 `Player`/`GomokuRoom`/`GomokuReplay`、`firstOpenAt`）、`DbGomokuReplay`。内嵌模型放于 `game.common.db.model`：`GomokuPlayerStats`、`GomokuRecordedAction`、`GomokuReplayParticipant`。
  - 基础设施沿用 `Mongo`、`Db`、`DbCollection`、`DbDocument`、`GlobalDb` 命名，放于 `game.common.mongo`，采用 `mongodb-driver-sync` + `PojoCodecProvider`（配置 `Instant` / `LocalDate` BSON Date 编解码器；业务日取上海时区日期并存为该日 UTC 零点）。
  - 业务 ID 在 Java 中用 `long`，Protobuf 中用 `int64`，前端用十进制字符串传递展示；`IdService` 分配玩家、房间、棋谱 ID，Game 会话与聊天消息使用进程内 `IdGroup`。
- **Redis 访问与 Key 管理**：
  - `game.common.redis.RedisManager` 仅保留连接管理、Lettuce 同步命令入口、Redis 时间查询与 `SET NX EX` 锁等基础设施，严禁混入具体业务；排行榜（`RankRedisService`）、在线快照（`PlayerOnlineService`）、分布式时间（`GameTimeService`）均独立按领域组织。
  - 禁止使用 Lua 脚本；固定 Redis Key 统一定义在 `RedisKeyEnum`（`RANK_PLAYER_META_HASH`、`ONLINE_PLAYER_HASH`、`GAME_TIME_OFFSET`、`LOCK`）并在启动时校验去重。
- **结构化日志与调用链追踪（`game.common.log`）**：
  - 完整保留 `Log4j2`（`log4j2.xml`）、`MsgLog`（独立 Logger：`ClientMsg`、`ActorMsg`、`RpcMsg`、`HttpMsg`）、`CallOrigin`、`CallOriginSnapshot` 与 gRPC `RpcLogHeaders` 拦截器。

---

## 9. 编码、目录与脚本硬性规范

1. **文件编码与换行**：所有文本文件统一 **UTF-8 无 BOM**，换行符默认 **LF（`\n`）**（Windows `.bat` 可使用 CRLF）。
2. **单文件单类（硬性需求）**：业务 `.java` 文件每个文件只允许包含 1 个顶层类/接口/枚举/记录（`record`）。
3. **纯 Java 25 + Lombok 规范**：不使用 Kotlin、不开启 `--enable-preview`；不可变 ID 与 DTO 优先使用 `record`，可变状态、领域实体、配置与 MongoDB POJO 使用 Lombok（`@Getter` / `@Setter` / `@NoArgsConstructor` / `@AllArgsConstructor` / `@EqualsAndHashCode`）消除样板 getter/setter（自定义校验/钳制逻辑手写覆写，Luban/Protobuf 生成类不修改，且**严禁在 `XxxService` / `XxxManager` 上使用类级 `@Getter`** 以守住领域边界）。
4. **接口与抽象类命名**：自定义接口以 **`I` 开头**（如 `IServerStart`、`IService`、`IActorHandler`、`IConfigModule`、`IEventData`、`IGameTimeListener`、`IResourceHandler`；沿用 Mongo 文档接口 `DbDocument`）；自定义抽象类以 **`Abs` 开头**（如 `AbsPlayerRequestHandler`）。
5. **控制语句格式**：严禁单行无括号控制语句，`if`/`else`/`for`/`while`/`switch` 分支体必须使用完整大括号与换行。
6. **命名见名知意**：
   - 变量名清晰表达业务语义，杜绝 `res`、`req`、`p`、`pid`、`kv`、`client`、`connection` 等脱离上下文的泛化短名。
   - 内存与运行时 `Map` 变量统一采用 `<keyDesc>2<ValueDesc>Map` 命名（如 `actorId2ActorMap`、`playerId2RoomRouteMap`、`serviceClass2InstanceMap`）；MongoDB 文档字段保持简洁 Schema 命名。
   - 在 Actor 邮箱内直接执行消息处理的 Service/Manager 方法统一以 `handle<领域/Actor><动作>` 命名（如 `handleRoomMove`、`handlePlayerReconnect`），与外部投递的 `requestXxx` / `notifyXxx` 明确区分。
7. **Service / Manager / Rpc 注释规范**：所有 `XxxService`、`XxxManager`、`XxxRpcImpl` 类前与每一个对外方法前必须添加 `/* 功能：... */` 多行块注释；多步骤方法体内必须按 `// 1. ...`、`// 2. ...`、`// 3. ...` 划分逻辑步骤，且每个步骤注释（`// 2.` 及以后）上方必须保留一个空行，避免代码过于密集。
8. **脚本零绝对路径**：`protobuf/导出协议.bat`、`excel/导出配置.bat`、`deploy/start.bat`、`deploy/stop.bat` 全部基于 `%~dp0` 相对路径解析，严禁硬编码本机绝对路径。
9. **Git 提交规范**：所有 Git `commit message` 统一使用简洁清晰的中文（如 `新增：`、`修复：`、`优化：`、`重构：`、`文档：`）。

---

## 10. 测试套件、架构守卫与文档要求（对标 SimpleKtActor）

1. **公共框架与虚拟线程单测（`server/common`）**：
   - `FrameworkBugfixTest`：完整对标 Kotlin 版，覆盖 `protoSpawn`/`protoRequest`/`protoRequestSpawn`、单 Actor 严格串行无锁计数、万级虚拟线程 Actor 并发创建与吞吐、关闭窗口竞态重连、`spawn` 异常防僵尸、`drainRemaining` 唤醒等待者、`onClose` 清理顺序与 `finalizeProto` 优雅停机。
   - `HttpHandlerRegistryLogTest`、`MsgLogTest`。
2. **架构边界与路由守卫集成测试（`server/server`）**：
   - `DomainServiceBoundaryTest`（校验所有 `IConfigModule` 归口 `common`、`IActorHandler` 归口各节点 `modules.actorHandler`、`manager/` 仅被同领域 `Service`/`Manager` 访问）。
   - `ClientMsgRoutingTest`（校验每个客户端 `Req` 在 Game 有且仅有 1 个 `AbsPlayerRequestHandler`、无效请求回包保持配对 `Resp` 类型）。
   - `HttpControllerTest`（校验 Portal 空地址返回 `{}`、路径/查询/Body 解析、重复路由报错、CORS `OPTIONS` 204、`[HTTP]`/`[HTTP-ERR]` 日志）。
3. **五子棋业务与基础设施单测**：
   - `server/game`：`GomokuReplayHistoryTest`、`PlayerDailyResetTest`、`PlayerProfileSaveTest`、`SessionGameTimeTest`。
   - `server/room`：`GomokuBoardTest`、`GomokuConfigModuleTest`。
   - `server/robot`：`CryptCodecRoundTripTest`（客户端/服务端 RSA+AES 编解码往返一致校验）。
4. **框架文档（`server/doc/`）与压测实测**：
   - 对标 Kotlin 版产出 `server/doc/README.md` 与 `01`~`08` 篇服务端框架文档（全面适配 Java 25 虚拟线程模型与 Docker 容器化开发构建）。
   - 启动 Docker Compose 集群后，支持通过 `client/` 浏览器双开完整体验登录/互踢/匹配/对弈/聊天/重连/榜单/回放，通过 `server/insight_web/` 验证逻辑调时/72h 棋谱过期/节点巡检/配置热重载，并通过 `server/robot/` 进行虚拟线程并发压测。
