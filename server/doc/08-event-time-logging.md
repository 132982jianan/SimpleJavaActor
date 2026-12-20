# 08. 领域事件、分布式逻辑时钟与全链路流向日志

## 1. 通用领域事件总线（`EventService`）

- 业务模块在 `onInit()` 中调用 `eventService.register(EventClass, subscriber, handler)` 注册订阅（同一事件+同一订阅者重复注册直接 fail-fast）。
- `sendEventData` 按注册顺序串行执行，支持登录强一致（异常向上抛出阻断登录）与在线跨天/心跳故障隔离（自定义 `onListenerFailure` 回调）两种模式。

## 2. 上海时区分布式逻辑时钟（`GameClock` + `GameTimeService`）

- 全服业务日期统一使用 `Asia/Shanghai` 时区；逻辑时间偏移量使用 `AtomicLong` CAS 单调推进（仅 `forceReset=true` 允许回退至系统时间），并持久化至 Redis。
- 通过 Insight 调整或重置时间时，所有节点的 `DaemonRpcImpl.updateGameTime` 同步更新 `GameClock` 并通知全部 `IGameTimeListener`：
  - `SessionService` 立即向所有在线会话广播 `MsgGameTimeSyncPush`；
  - `PlayerDailyResetManager` 的跨天虚拟线程立即被唤醒，在业务日变更时向所有在线 `PlayerActor` 广播 `PlayerCheckDayAsk`，依次触发三阶段事件并下发 `MsgPlayerDayChangedPush` + `MsgPlayerInfoPush`。

## 3. 虚拟线程 `CallOrigin` 与全链路结构化日志（`MsgLog`）

相比 Kotlin 协程需要实现 `ThreadContextElement` 在每次挂起/恢复时切换 `ThreadLocal`，Java 21 每个 Actor 独占一条虚拟线程，普通 `ThreadLocal<CallOriginSnapshot>` 即可在整个阻塞调用链上自动保持：

- 客户端收发：`[RECV][accountId][playerId] MsgId size=... msg=...` / `[SEND]...`
- HTTP 接口：`[HTTP] METHOD /path status=200 cost=Xms req=... resp=...` / `[HTTP-ERR]...`
- 跨节点 gRPC：`[RPC-SEND][caller -> target] ...` / `[RPC-RECV]...` / `[RPC-ERR]...`（通过 `RpcLogHeaders` 在 gRPC Metadata 自动透传调用源）
- 节点内 Actor：`[ACTOR-RECV][caller -> node.TargetActor(id)] ...` / `[ACTOR-SEND]... cost=Xms`
- 心跳与外壳透传协议自动降级至 `TRACE`，节点巡检降级至 `DEBUG`，关键业务保持 `INFO`。
