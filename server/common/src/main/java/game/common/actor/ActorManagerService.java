package game.common.actor;

import com.google.protobuf.MessageLite;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/*
 功能：全局虚拟线程 Actor 管理器，统一管理当前节点所有 ActorGroup 的注册、投递、阻塞调用、广播与优雅停机。
 */
public final class ActorManagerService implements IService {
    private final ConcurrentHashMap<Class<? extends ActorIdBase>, ActorGroup<?, ?, ?>> actorIdClass2ActorGroupMap =
            new ConcurrentHashMap<>();

    public static ActorManagerService getIns() {
        return SingletonFactory.getInst(ActorManagerService.class);
    }

    /*
     功能：使用默认 Actor 类型注册一组 Actor 消息处理器（默认无界邮箱）。
     */
    public <ActorId extends ActorIdBase, ActorState extends ActorStateBase<ActorId>>
    ActorGroup<ActorId, ActorState, Actor<ActorId, ActorState>> serve(
            Class<ActorId> idType,
            Consumer<ActorRegistryBuilder<ActorId, ActorState, Actor<ActorId, ActorState>>> block
    ) {
        return serve(idType, Actor::new, Actor.UNLIMITED_CAPACITY, BufferOverflow.SUSPEND, block);
    }

    /*
     功能：使用默认 Actor 类型与自定义邮箱策略注册一组 Actor 消息处理器。
     */
    public <ActorId extends ActorIdBase, ActorState extends ActorStateBase<ActorId>>
    ActorGroup<ActorId, ActorState, Actor<ActorId, ActorState>> serve(
            Class<ActorId> idType,
            int capacity,
            BufferOverflow onBufferOverflow,
            Consumer<ActorRegistryBuilder<ActorId, ActorState, Actor<ActorId, ActorState>>> block
    ) {
        return serve(idType, Actor::new, capacity, onBufferOverflow, block);
    }

    /*
     功能：使用强类型业务 Actor 子类工厂注册一组 Actor 消息处理器（默认无界邮箱）。
     */
    public <ActorId extends ActorIdBase, ActorState extends ActorStateBase<ActorId>, A extends Actor<ActorId, ActorState>>
    ActorGroup<ActorId, ActorState, A> serve(
            Class<ActorId> idType,
            IActorFactory<ActorId, ActorState, A> actorFactory,
            Consumer<ActorRegistryBuilder<ActorId, ActorState, A>> block
    ) {
        return serve(idType, actorFactory, Actor.UNLIMITED_CAPACITY, BufferOverflow.SUSPEND, block);
    }

    /*
     功能：使用强类型业务 Actor 子类工厂与自定义邮箱策略注册一组 Actor 消息处理器。
     */
    public <ActorId extends ActorIdBase, ActorState extends ActorStateBase<ActorId>, A extends Actor<ActorId, ActorState>>
    ActorGroup<ActorId, ActorState, A> serve(
            Class<ActorId> idType,
            IActorFactory<ActorId, ActorState, A> actorFactory,
            int capacity,
            BufferOverflow onBufferOverflow,
            Consumer<ActorRegistryBuilder<ActorId, ActorState, A>> block
    ) {
        ActorRegistryBuilder<ActorId, ActorState, A> builder = new ActorRegistryBuilder<>();
        block.accept(builder);
        ActorGroup<ActorId, ActorState, A> group = new ActorGroup<>(
                builder.build(),
                actorFactory,
                capacity,
                onBufferOverflow
        );
        registerGroup(idType, group);
        return group;
    }

    /*
     功能：登记指定 ActorId 类型的 ActorGroup，禁止重复注册覆盖旧分组。
     */
    public <ActorId extends ActorIdBase, ActorState extends ActorStateBase<ActorId>, A extends Actor<ActorId, ActorState>>
    void registerGroup(Class<ActorId> idType, ActorGroup<ActorId, ActorState, A> group) {
        ActorGroup<?, ?, ?> previous = actorIdClass2ActorGroupMap.putIfAbsent(idType, group);
        if (previous != null) {
            throw new IllegalArgumentException("ActorId 分组重复注册: " + idType.getName());
        }
    }

    @SuppressWarnings("unchecked")
    private <ActorId extends ActorIdBase, ActorState extends ActorStateBase<ActorId>>
    ActorGroup<ActorId, ActorState, Actor<ActorId, ActorState>> getGroup(Class<? extends ActorIdBase> idType) {
        return (ActorGroup<ActorId, ActorState, Actor<ActorId, ActorState>>) actorIdClass2ActorGroupMap.get(idType);
    }

    /*
     功能：使用 Protobuf 消息异步投递到目标 Actor（fire-and-forget）。
     */
    public <ActorId extends ActorIdBase, Ask extends MessageLite> boolean postProto(ActorId actorId, Ask proto) {
        return postProto(actorId, proto, null);
    }

    /*
     功能：使用 Protobuf 消息异步投递到目标 Actor，支持在 spawn 时附带本进程初始状态。
     */
    public <ActorId extends ActorIdBase, ActorState extends ActorStateBase<ActorId>, Ask extends MessageLite>
    boolean postProto(ActorId actorId, Ask proto, ActorState initialState) {
        ActorGroup<ActorId, ActorState, Actor<ActorId, ActorState>> group = getGroup(actorId.getClass());
        if (group == null) {
            return false;
        }
        return group.postProto(actorId, proto, initialState);
    }

    /*
     功能：使用 Protobuf 消息阻塞等待调用目标 Actor 并直接返回 Protobuf 响应（虚拟线程上自动 unmount）。
     */
    public <ActorId extends ActorIdBase, Ask extends MessageLite, Answer extends MessageLite>
    Answer callProto(ActorId actorId, Ask proto) {
        ActorGroup<ActorId, ActorStateBase<ActorId>, Actor<ActorId, ActorStateBase<ActorId>>> group =
                getGroup(actorId.getClass());
        if (group == null) {
            return null;
        }
        return group.callProto(actorId, proto);
    }

    /*
     功能：向指定 ActorId 分组的所有存活实例广播 Protobuf 请求消息。
     */
    public <ActorId extends ActorIdBase, Ask extends MessageLite> int broadcastProto(Class<ActorId> idType, Ask proto) {
        ActorGroup<ActorId, ActorStateBase<ActorId>, Actor<ActorId, ActorStateBase<ActorId>>> group = getGroup(idType);
        if (group == null) {
            return 0;
        }
        return group.broadcastProto(proto);
    }

    /*
     功能：停服前停止指定分组的新建请求、广播关闭消息并等待全部实例优雅退出。
     */
    public <ActorId extends ActorIdBase, Ask extends MessageLite> void finalizeProto(Class<ActorId> idType, Ask proto) {
        ActorGroup<ActorId, ActorStateBase<ActorId>, Actor<ActorId, ActorStateBase<ActorId>>> group = getGroup(idType);
        if (group == null) {
            return;
        }
        group.closeAccepting();
        group.broadcastProto(proto);
        group.join();
    }

    /*
     功能：停服时统一关闭并等待所有未主动 finalize 的 ActorGroup，防止关库/停线程池时仍有 Actor 运行。
     */
    @Override
    public void onShutdown() {
        List<ActorGroup<?, ?, ?>> groups = new ArrayList<>(actorIdClass2ActorGroupMap.values());
        for (ActorGroup<?, ?, ?> group : groups) {
            group.closeAccepting();
        }
        for (ActorGroup<?, ?, ?> group : groups) {
            group.shutdown();
        }
        actorIdClass2ActorGroupMap.clear();
    }
}
