# 02. Java 25 虚拟线程 Actor 并发模型

## 1. 核心架构：1 Actor = 1 虚拟线程 + 1 `BlockingQueue` 邮箱

每个 Actor 独占 1 条 Java 25 虚拟线程（`Thread.ofVirtual().name("actor-" + actorId)`）和 1 个 `BlockingQueue<ActorInvokeBase>` 邮箱：

- **无锁串行仲裁**：Actor 状态 `XxxActorState` 仅在该 Actor 虚拟线程内读写，业务代码无需加锁，也严禁使用 Redis 分布式锁替代串行化。
- **同步阻塞即自动挂起**：在 Actor 内执行 gRPC `BlockingStub`、MongoDB Sync Driver、Lettuce 同步命令或 `callProto` 时，虚拟线程自动 unmount 释放底层载体平台线程，写法完全同步且无 `suspend` 染色。
- **全系统虚拟线程化**：后台异步投递与定时器统一由 `VirtualExecutors`（`Executors.newVirtualThreadPerTaskExecutor()` 与虚拟线程工厂驱动的 `ScheduledExecutorService`）承载。

## 2. 强类型 Actor 三件套与 `AbsActorHandler`

每个业务 Actor 在 `modules/<领域>/actor/` 成套提供 3 个文件：
- `XxxActor extends Actor<XxxActorId, XxxActorState>`
- `XxxActorId implements ActorIdBase`（`record` 或单例 `enum`）
- `XxxActorState implements ActorStateBase<XxxActorId>`

对应的消息注册类位于 `modules/actorHandler/XxxActorHandler.java`，继承 `AbsActorHandler<XxxActorId, XxxActorState, XxxActor>`，从类签名一眼看清所操作的 Actor 类型：

```java
public final class GomokuRoomActorHandler
        extends AbsActorHandler<GomokuRoomActorId, GomokuRoomActorState, GomokuRoomActor> {
    // 处理五子棋房间建房、落子等全部邮箱业务逻辑
    private GomokuRoomService gomokuRoomService;

    @Override
    public void onInit() {
        gomokuRoomService = GomokuRoomService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<GomokuRoomActorId, GomokuRoomActorState, GomokuRoomActor> builder) {
        builder.protoSpawn(GomokuRoomCreateAsk.class, GomokuRoomCreateAnswer.class,
                (actor, ask) -> gomokuRoomService.handleGomokuRoomCreate(actor, ask));
        builder.protoRequest(GomokuRoomMoveAsk.class, GomokuRoomMoveAnswer.class,
                (actor, ask) -> {
                    GomokuMoveResp resp = gomokuRoomService.handleGomokuMove(actor, ask.getPlayerId(), ask.getRequest());
                    return GomokuRoomMoveAnswer.newBuilder().setResponse(resp).build();
                });
    }
}
```

## 3. 并发安全约束

1. **优先使用 `java.util.concurrent` 原语**：Java 25（JEP 491）已彻底消除 `synchronized` 引起的虚拟线程 Pinning 问题，但仍建议统一使用 `ReentrantLock`、`BlockingQueue`、`CompletableFuture`、`ConcurrentHashMap` 保持一致的并发风格。
2. **关闭窗口竞态防护**：当旧 Actor 正在执行 `onClose` 尚未从 `ActorGroup` 移除时，新到的 `protoSpawn` / `protoRequestSpawn` 自动等待旧实例 `join()` 后再创建。
3. **防僵尸与残余排空**：首条 `protoSpawn` 抛异常时自动关闭并清理 Actor；退出循环后 `drainRemaining()` 对所有待回包消息触发 `ActorNotFoundException`（`callProto` 返回 `null`），避免调用方永久挂起。
4. **单向调用防死锁**：跨层调用保持 `Game -> Center -> Room` 单向，反向推送一律使用异步 `postProto` / `Cluster.post`。
