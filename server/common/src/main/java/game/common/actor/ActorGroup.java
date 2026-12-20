package game.common.actor;

import com.google.protobuf.MessageLite;
import game.common.concurrent.VirtualExecutors;
import game.common.log.CallOrigin;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：同类 ActorId 的运行时实例组，使用 ConcurrentHashMap + putIfAbsent 保证虚拟线程 Actor 原子创建，
 并完整防护关闭窗口竞态与有界邮箱溢出校验。
 */
public final class ActorGroup<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>
> {
    private static final Logger logger = LoggerFactory.getLogger(ActorGroup.class);

    private final ActorRegistry<ActorId, ActorState, A> registry;
    private final IActorFactory<ActorId, ActorState, A> actorFactory;
    private final int capacity;
    private final BufferOverflow onBufferOverflow;
    private final ConcurrentHashMap<ActorId, A> actorId2ActorMap = new ConcurrentHashMap<>();

    private volatile boolean acceptingSpawn = true;

    public ActorGroup(
            ActorRegistry<ActorId, ActorState, A> registry,
            IActorFactory<ActorId, ActorState, A> actorFactory,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        if (capacity != Actor.UNLIMITED_CAPACITY && onBufferOverflow == BufferOverflow.SUSPEND) {
            throw new IllegalArgumentException(
                    "有界 Actor 邮箱不支持 BufferOverflow.SUSPEND，请使用 Actor.UNLIMITED_CAPACITY 或显式丢弃策略"
            );
        }
        this.registry = registry;
        this.actorFactory = actorFactory;
        this.capacity = capacity;
        this.onBufferOverflow = onBufferOverflow;
    }

    public <Ask extends MessageLite> boolean postProto(ActorId actorId, Ask proto) {
        return postProto(actorId, proto, null);
    }

    public <Ask extends MessageLite> boolean postProto(ActorId actorId, Ask proto, ActorState initialState) {
        ActorTask<ActorId, ActorState, A, MessageLite, Ask> task = registry.getProtoTask(proto.getClass());
        if (task == null) {
            logger.warn("未找到 Protobuf 消息处理器: actorId={}, proto={}", actorId, proto.getClass().getSimpleName());
            return false;
        }
        if (initialState != null && !(task.spawn() && !task.request())) {
            throw new IllegalArgumentException("初始状态只能随创建 Actor 的消息传入");
        }
        ActorInvoke<ActorId, ActorState, A, MessageLite, Ask> invoke = new ActorInvoke<>(
                proto,
                task,
                CallOrigin.currentOrInfer(),
                CallOrigin.currentRpcServicePrefix()
        );
        return dispatchAsync(actorId, invoke, initialState);
    }

    public <Ask extends MessageLite, Answer extends MessageLite> Answer callProto(ActorId actorId, Ask proto) {
        ActorTask<ActorId, ActorState, A, Answer, Ask> task = registry.getProtoTask(proto.getClass());
        if (task == null) {
            logger.warn("未找到 Protobuf 消息处理器: actorId={}, proto={}", actorId, proto.getClass().getSimpleName());
            return null;
        }
        ActorInvoke<ActorId, ActorState, A, Answer, Ask> invoke = new ActorInvoke<>(
                proto,
                task,
                CallOrigin.currentOrInfer(),
                CallOrigin.currentRpcServicePrefix()
        );
        invoke.callPrepare();
        if (!dispatchSync(actorId, invoke, null)) {
            return null;
        }
        try {
            return invoke.callAwait();
        } catch (ActorNotFoundException ex) {
            return null;
        }
    }

    private boolean dispatchSync(
            ActorId actorId,
            ActorInvokeBase<ActorId, ActorState, A> invoke,
            ActorState initialState
    ) {
        while (true) {
            A existingActor = actorId2ActorMap.get(actorId);
            if (existingActor != null) {
                if (!existingActor.isClosed()) {
                    if (!invoke.canRequest()) {
                        return false;
                    }
                    if (existingActor.send(invoke)) {
                        return true;
                    }
                    if (!existingActor.isClosed()) {
                        return false;
                    }
                }
                if (!invoke.canSpawn() || !acceptingSpawn) {
                    return false;
                }
                // 关闭窗口竞态防护：等待旧实例退出清理完成后再重试创建新 Actor
                existingActor.join();
                continue;
            }

            if (!invoke.canSpawn() || !acceptingSpawn) {
                return false;
            }

            A candidateActor = actorFactory.create(actorId, this, capacity, onBufferOverflow);
            if (initialState != null) {
                candidateActor.setState(initialState);
            }
            A racedActor = actorId2ActorMap.putIfAbsent(actorId, candidateActor);
            if (racedActor == null) {
                candidateActor.start(invoke);
                return true;
            }
        }
    }

    private boolean dispatchAsync(
            ActorId actorId,
            ActorInvokeBase<ActorId, ActorState, A> invoke,
            ActorState initialState
    ) {
        while (true) {
            A existingActor = actorId2ActorMap.get(actorId);
            if (existingActor != null) {
                if (!existingActor.isClosed()) {
                    if (!invoke.canRequest()) {
                        return false;
                    }
                    if (existingActor.send(invoke)) {
                        return true;
                    }
                    if (!existingActor.isClosed()) {
                        return false;
                    }
                }
                if (!invoke.canSpawn() || !acceptingSpawn) {
                    return false;
                }
                // 异步投递同样防护关闭窗口竞态：派发虚拟线程等待旧实例退出后重试创建
                VirtualExecutors.execute(() -> {
                    existingActor.join();
                    dispatchSync(actorId, invoke, initialState);
                });
                return true;
            }

            if (!invoke.canSpawn() || !acceptingSpawn) {
                return false;
            }

            A candidateActor = actorFactory.create(actorId, this, capacity, onBufferOverflow);
            if (initialState != null) {
                candidateActor.setState(initialState);
            }
            A racedActor = actorId2ActorMap.putIfAbsent(actorId, candidateActor);
            if (racedActor == null) {
                candidateActor.start(invoke);
                return true;
            }
        }
    }

    public <Ask extends MessageLite> int broadcastProto(Ask proto) {
        ActorTask<ActorId, ActorState, A, MessageLite, Ask> task = registry.getProtoTask(proto.getClass());
        if (task == null) {
            return 0;
        }
        if (!task.request()) {
            logger.warn("忽略向已存在 Actor 广播纯 spawn 消息: proto={}", proto.getClass().getSimpleName());
            return 0;
        }
        String callerOrigin = CallOrigin.currentOrInfer();
        String rpcServicePrefix = CallOrigin.currentRpcServicePrefix();
        int count = 0;
        for (A actor : actorId2ActorMap.values()) {
            if (actor.send(new ActorInvoke<>(proto, task, callerOrigin, rpcServicePrefix))) {
                count++;
            }
        }
        return count;
    }

    void remove(ActorId actorId, Actor<ActorId, ActorState> actor) {
        actorId2ActorMap.remove(actorId, actor);
    }

    public void closeAccepting() {
        acceptingSpawn = false;
    }

    public void join() {
        List<A> actorSnapshot = new ArrayList<>(actorId2ActorMap.values());
        for (A actor : actorSnapshot) {
            actor.join();
        }
    }

    public void shutdown() {
        shutdown(5_000L);
    }

    public void shutdown(long gracefulTimeoutMillis) {
        acceptingSpawn = false;
        List<A> actorSnapshot = new ArrayList<>(actorId2ActorMap.values());
        for (A actor : actorSnapshot) {
            actor.close();
        }
        long deadlineNanos = System.nanoTime() + gracefulTimeoutMillis * 1_000_000L;
        for (A actor : actorSnapshot) {
            long remainMillis = Math.max(1L, (deadlineNanos - System.nanoTime()) / 1_000_000L);
            if (!actor.join(remainMillis)) {
                logger.warn("等待 Actor 优雅退出超时: actorId={}", actor.getActorId());
            }
        }
    }
}
