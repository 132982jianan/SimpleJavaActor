# SimpleJavaActor

> 基于纯 **Java 25 LTS 虚拟线程（Virtual Threads，含 JEP 491 消除 `synchronized` Pinning）+ `BlockingQueue` 邮箱 + 同步阻塞 I/O** 构建的分布式 Actor 五子棋游戏服务端与完整配套生态。

[![Java](https://img.shields.io/badge/Java-25%20LTS-orange.svg)](https://openjdk.org/projects/jdk/25/)
[![Gradle](https://img.shields.io/badge/Gradle-9.2.0-02303A.svg)](https://gradle.org/)
[![Netty](https://img.shields.io/badge/Netty-4.1.112-green.svg)](https://netty.io/)
[![gRPC](https://img.shields.io/badge/gRPC--Java-1.68.1-244c5a.svg)](https://grpc.io/)
[![Vue 3](https://img.shields.io/badge/Vue-3.5-42b883.svg)](https://vuejs.org/)

`SimpleJavaActor` 旨在以零 Kotlin、零 Lombok、零预览特性的纯 Java 25 同步编程模型，1:1 对标 `SimpleKtActor`（Kotlin 协程 + `Channel` 分布式 Actor 框架）的五子棋业务与全部基础设施，直观呈现 **Java 25 虚拟线程** 在高并发有状态游戏服中的工程实践。

---

## 游戏效果预览

| 登录入口（RSA/AES 加密 WebSocket） | 游戏大厅（匹配 · 积分/豆子双榜 · 72h 回放） |
| :---: | :---: |
| ![登录界面](./docs/images/01-login.jpg) | ![大厅界面](./docs/images/02-lobby.jpg) |
| **15×15 经典五子棋对局（含房内实时聊天）** | **五子连珠终局结算（豆子/积分/战绩实时同步）** |
| ![五子棋对局界面](./docs/images/03-gomoku-room.jpg) | ![终局结算弹窗](./docs/images/04-settlement.jpg) |

### Docker 分布式全集群运行状态（10 容器：Nacos / MongoDB / Redis / Portal / Game×2 / Center / Room×2 / Insight）

![Docker 全集群运行截图](./docs/images/05-docker-cluster.jpg)

---

## 系统架构总览

```text
                ┌─────────────────────────┐
                │   Vue 3 五子棋客户端      │
                └─────┬─────────────┬─────┘
        HTTP /game    │             │  WSS /ws (RSA+AES + Protobuf)
                      ▼             ▼
               ┌────────────┐  ┌──────────────────────────────┐
               │   Portal   │  │     Game (多实例: game1/2)     │
               │ HTTP:20000 │  │ Session / Account / Player   │
               └────────────┘  └──────────┬───────────┬───────┘
                                          │ gRPC      │ gRPC
                                          ▼           ▼
                             ┌──────────────────┐ ┌────────────────────────┐
                             │  Center (单实例)  │ │   Room (多实例: room1/2) │
                             │ Match / RoomMgr  │ │    GomokuRoomActor     │
                             └──────────────────┘ └────────────────────────┘
                                          ▲
               ┌────────────────┐  gRPC   │ DaemonRpcService (全集群广播)
               │ Insight + Web  ├─────────┴──► 逻辑时钟 / 节点巡检 / Luban 热重载
               │  HTTP:20900    │
               └────────────────┘
                  底层依赖：Nacos 3.1.0 · MongoDB 5.0 · Redis 7.0
```

---

## 核心特性与技术栈

- **零 Kotlin、零 Lombok、零预览特性**：纯 Java 25 LTS + Gradle 9.2.0 多模块聚合构建，Docker 容器内编译与运行（宿主机无需安装 JDK）。
- **全虚拟线程 Actor 模型**：每个 Actor 独占 1 条虚拟线程 + `BlockingQueue` 邮箱 + `CompletableFuture` 回包；调度器与后台异步执行器同样全部基于虚拟线程（`VirtualExecutors`）；阻塞路径严禁 `synchronized`，默认开启 `-Djdk.tracePinnedThreads=short` 零载体钉住验证。
- **强类型 Handler 与零样板同步 RPC**：
  - Actor 三件套（`XxxActor` / `XxxActorId` / `XxxActorState`）+ `AbsActorHandler<ActorId, ActorState, XxxActor>`；
  - 客户端上行协议一对一强类型类处理器 `MsgXxxHandler extends AbsPlayerRequestHandler<Owner, Request>`（固定 2 参数 `(owner, request)`，`SingletonFactory` 自动依赖注入）；
  - gRPC 服务端通过 `RpcUnary.reply` 在虚拟线程中同步求值回包，消除 `StreamObserver` 样板。
- **完整五子棋分布式集群（5 类节点）**：
  - `portal`：HTTP 入口轮询选服与集群健康检查（`GET /game`、`GET /health`）
  - `game`（多实例）：Netty RSA/AES 加密 WebSocket、`Session`/`Account`/`Player` 三层 Actor、跨服互踢、5 分钟脏存盘、上海零点跨天调度、Redis 积分榜/豆子榜、五子棋代理与 72 小时回放查询
  - `center`（单实例）：五子棋 FIFO 匹配队列（`GomokuMatchActor`）、纯内存房间路由（`GomokuRoomMgrActor`）、在线索引与过期棋谱定时清理
  - `room`（多实例）：纯内存 15×15 无禁手五子棋对局（`GomokuRoomActor`）、落子/认输/求和/房间聊天、断线不判负与跨服重连恢复、终局棋谱归档与结算回调
  - `insight` + `server/insight_web`：分布式逻辑时间调整、全集群节点健康巡检、Luban 策划表全服热重载
- **配套客户端与压测工具**：
  - `client/`：Vue 3 + Vite + TypeScript + Pinia 五子棋客户端（静态导出 Protobuf + RSA/AES 加密 WebSocket + 棋盘对弈 + 房内聊天 + 双榜单 + 72 小时回放播放器）
  - `server/robot/`：独立加密 WebSocket 虚拟线程五子棋压测机器人 CLI

---

## Java 25 虚拟线程 vs Kotlin 协程 + Channel 对比

| 能力维度 | `SimpleKtActor`（Kotlin 协程） | `SimpleJavaActor`（Java 25 虚拟线程） |
|---|---|---|
| Actor 串行载体 | `Dispatcher.Actor.limitedParallelism(1)` 单并发协程 | 独占虚拟线程 `Thread.ofVirtual().name("actor-" + id)` |
| 邮箱队列 | `kotlinx.coroutines.channels.Channel` | `BlockingQueue`（无界 `LinkedBlockingQueue` / 有界 `ArrayBlockingQueue`） |
| 同步等待回包 | `CompletableDeferred` + `suspend fun callAwait()` | `CompletableFuture` + 阻塞 `callAwait()`（自动 unmount 载体线程，无函数染色） |
| 远程 RPC / DB / Redis | `grpc-kotlin` / `mongodb-kotlin-coroutine` / Lettuce Coroutines | `grpc-java` BlockingStub / `mongodb-driver-sync` / Lettuce 同步 `RedisCommands` |
| 上下文追踪 | `CallOriginContext`（`ThreadContextElement` 跨挂起恢复切换） | 普通 `ThreadLocal<CallOriginSnapshot>`（每 Actor 独占虚拟线程天然绑定） |
| 定时器与后台任务 | `CoroutineScope(Dispatcher.Scheduler)` | `VirtualExecutors`（虚拟线程任务执行器 + 虚拟线程单调度器） |

---

## 快速开始

### 1. 环境准备

- **Docker Desktop**（宿主机**无需下载安装 JDK 25**，编译、测试与 10 容器集群运行均在 `eclipse-temurin:25-jdk-noble` 容器内完成）
- **Node.js 20+**（运行前端客户端与运维台）
- **.NET 8 Runtime**（仅在修改 `excel/Excels/*.xlsx` 重新导出 Luban 配置时需要）

### 2. 一键启动全集群（Docker Compose）

首次启动前复制环境变量配置（或直接使用默认 `deploy/.env`）：

```powershell
copy deploy\.env.example deploy\.env
deploy\start.bat
```

脚本将自动在 **JDK 25 Docker 容器内**（持久化复用命名卷 `simplejavaactor-gradle-cache`）执行单元测试与 `:server:installDist` 打包，再按依赖顺序启动全集群：
`mongodb / redis / nacos -> center -> room1-2 / game1-2 -> portal / insight`

常用参数：`deploy\start.bat --skip-test`（跳过单测快速打包起服）、`deploy\start.bat --skip-build`（直接用已有产物起服）。

按依赖逆序优雅停服（仅发 `SIGTERM` 等待玩家主档落库后退出）：

```bat
deploy\stop.bat
```

默认服务地址（均由 `deploy/.env` 集中管理）：
- Portal 选服与健康检查：`http://127.0.0.1:20000/game` / `http://127.0.0.1:20000/health`
- Insight 运维接口：`http://127.0.0.1:20900/api/game-time`
- Nacos 控制台：`http://127.0.0.1:38080`

### 3. 启动五子棋客户端与运维前端

```powershell
# 启动五子棋玩家客户端（http://127.0.0.1:5180）
cd client
npm install
npm run dev

# 启动 Insight 运维控制台（http://127.0.0.1:5174）
cd server\insight_web
npm install
npm run dev
```

打开两个浏览器页签分别以不同昵称（如 `alice1` / `alice2`）登录即可体验跨 `game1`/`game2` 匹配、实时落子、房间聊天、断线重连、排行榜与 72 小时棋谱回放。

### 4. 运行测试与压测机器人

```powershell
# 在 JDK 25 容器内运行全模块 JUnit 5 测试（本地无需安装 JDK）
docker run --rm -e GRADLE_USER_HOME=/gradle-cache -v "${PWD}:/workspace" -v "simplejavaactor-gradle-cache:/gradle-cache" -w /workspace/server swr.cn-north-4.myhuaweicloud.com/ddn-k8s/docker.io/eclipse-temurin:25-jdk-noble sh -c "sh ./gradlew --no-daemon test"

# 运行虚拟线程加密 WebSocket 五子棋压测机器人
.\gradlew.bat :robot:run --args="--portal=http://127.0.0.1:20000 --robots=40 --duration=30 --ramp-up=2 --reconnect"
```

### 5. 导出策划配置表与客户端协议

- 修改 `excel/Excels/*.xlsx` 后运行：`excel\导出配置.bat`
- 修改 `protobuf/client/*.proto` 后运行：`protobuf\导出协议.bat`

---

## 项目目录与文档

- 架构与开发规范：[AGENTS.md](./AGENTS.md)
- 服务端框架专题指南（01~08 篇）：[server/doc/README.md](./server/doc/README.md)
