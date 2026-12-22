package game.common.rpc;

import game.common.concurrent.VirtualExecutors;
import game.common.log.CallOrigin;
import game.common.log.CallOriginSnapshot;
import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.nacos.NodeSubscriber;
import game.rpc.proto.CenterRpcServiceGrpc;
import game.rpc.proto.DaemonRpcServiceGrpc;
import game.rpc.proto.GameRpcServiceGrpc;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：集群跨进程 gRPC 通信统一门面（BlockingStub + 虚拟线程串行分片投递队列）：
 - call: 在当前虚拟线程上同步阻塞等待远端返回（自动 unmount 释放载体线程）
 - post: 按 (callerOrigin, kind, nodeId) 哈希分片投递至虚拟线程串行通道（保序、无队头阻塞）
 - callAllByNodeKind / postAllByNodeKind / callAllDaemon: 同类节点全量并发调用或广播
 */
public final class Cluster {
    private static final Logger logger = LoggerFactory.getLogger(Cluster.class);
    private static final long DEFAULT_TIMEOUT_SEC = 10L;
    private static final int POST_LANE_COUNT = 64;

    private record PostTask(String callerOrigin, Runnable action) {
    }

    private static final class PostLane {
        private static final PostTask STOP_SIGNAL = new PostTask("", () -> {
        });

        private final BlockingQueue<PostTask> queue = new LinkedBlockingQueue<>();
        private final AtomicBoolean closed = new AtomicBoolean(false);
        private final AtomicInteger pendingCount = new AtomicInteger(0);
        private final CompletableFuture<Void> completed = new CompletableFuture<>();
        private final Thread worker;

        private PostLane(int index) {
            this.worker = Thread.ofVirtual()
                    .name("cluster-post-lane-" + index)
                    .start(this::runLoop);
        }

        private void offer(PostTask task) {
            if (!closed.get()) {
                pendingCount.incrementAndGet();
                if (!queue.offer(task)) {
                    pendingCount.decrementAndGet();
                }
            }
        }

        /*
         功能：框架级因果屏障——若当前 (callerOrigin -> targetNode) 分片通道内仍有在途异步 post，
         则在发起同步 call 前等待这些先发的 post 全部执行完毕，杜绝后发 call 反超先发 post。
         */
        private void flushBarrier(long timeoutMillis) {
            if (closed.get() || pendingCount.get() <= 0 || Thread.currentThread() == worker) {
                return;
            }
            CompletableFuture<Void> barrier = new CompletableFuture<>();
            PostTask barrierTask = new PostTask("", () -> barrier.complete(null));
            pendingCount.incrementAndGet();
            if (!queue.offer(barrierTask)) {
                pendingCount.decrementAndGet();
                return;
            }
            try {
                barrier.get(Math.max(1L, timeoutMillis), TimeUnit.MILLISECONDS);
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
            } catch (Exception exception) {
                logger.warn("Cluster.flushBarrier 等待超时或中断", exception);
            }
        }

        private void close() {
            if (closed.compareAndSet(false, true)) {
                queue.offer(STOP_SIGNAL);
            }
        }

        private void awaitDrain(long timeoutMillis) {
            try {
                completed.get(Math.max(1L, timeoutMillis), TimeUnit.MILLISECONDS);
            } catch (Exception exception) {
                worker.interrupt();
            }
        }

        private void runLoop() {
            try {
                while (true) {
                    PostTask task = queue.take();
                    if (task == STOP_SIGNAL) {
                        break;
                    }
                    try {
                        if (task.callerOrigin().isEmpty()) {
                            task.action().run();
                        } else {
                            CallOrigin.runWithSnapshot(new CallOriginSnapshot(task.callerOrigin()), task.action());
                        }
                    } finally {
                        pendingCount.decrementAndGet();
                    }
                }
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
            } finally {
                completed.complete(null);
            }
        }
    }

    private static final ReentrantLock initLock = new ReentrantLock();
    private static volatile PostLane[] postLanes;
    private static volatile Map<NodeKind, NodeSubscriber> nodeKind2NodeSubscriberMap;

    private Cluster() {
    }

    private static PostLane[] ensurePostLanes() {
        PostLane[] lanes = postLanes;
        if (lanes != null) {
            return lanes;
        }
        initLock.lock();
        try {
            lanes = postLanes;
            if (lanes == null) {
                lanes = new PostLane[POST_LANE_COUNT];
                for (int i = 0; i < POST_LANE_COUNT; i++) {
                    lanes[i] = new PostLane(i);
                }
                postLanes = lanes;
            }
            return lanes;
        } finally {
            initLock.unlock();
        }
    }

    private static Map<NodeKind, NodeSubscriber> ensureSubscribers() {
        Map<NodeKind, NodeSubscriber> subscriberMap = nodeKind2NodeSubscriberMap;
        if (subscriberMap != null) {
            return subscriberMap;
        }
        initLock.lock();
        try {
            subscriberMap = nodeKind2NodeSubscriberMap;
            if (subscriberMap == null) {
                Map<NodeKind, NodeSubscriber> created = new EnumMap<>(NodeKind.class);
                for (NodeKind nodeKind : NodeKind.values()) {
                    created.put(nodeKind, new NodeSubscriber(nodeKind));
                }
                nodeKind2NodeSubscriberMap = created;
                subscriberMap = created;
            }
            return subscriberMap;
        } finally {
            initLock.unlock();
        }
    }

    public static NodeSubscriber getNodeSubscriber(NodeKind nodeKind) {
        return ensureSubscribers().get(nodeKind);
    }

    private static PostLane resolveLane(String callerOrigin, NodeKind nodeKind, NodeId nodeId) {
        PostLane[] lanes = ensurePostLanes();
        int hash = ((callerOrigin.hashCode() * 31 + nodeKind.ordinal()) * 31 + nodeId.id()) & Integer.MAX_VALUE;
        return lanes[hash % POST_LANE_COUNT];
    }

    private static void enqueuePost(String callerOrigin, NodeKind nodeKind, NodeId nodeId, Runnable action) {
        resolveLane(callerOrigin, nodeKind, nodeId).offer(new PostTask(callerOrigin, action));
    }

    /*
     功能：供框架内部或单元测试显式提交同通道异步任务并配合 flushPostLane 验证因果屏障。
     */
    static void enqueuePostForTest(String callerOrigin, NodeKind nodeKind, NodeId nodeId, Runnable action) {
        enqueuePost(callerOrigin, nodeKind, nodeId, action);
    }

    /*
     功能：等待当前调用源发往目标节点的所有在途异步 post 执行完毕，保证 post -> call 严格因果有序。
     */
    public static void flushPostLane(NodeKind nodeKind, NodeId nodeId) {
        PostLane[] lanes = postLanes;
        if (lanes == null) {
            return;
        }
        String callerOrigin = CallOrigin.currentOrInfer();
        int hash = ((callerOrigin.hashCode() * 31 + nodeKind.ordinal()) * 31 + nodeId.id()) & Integer.MAX_VALUE;
        lanes[hash % POST_LANE_COUNT].flushBarrier(DEFAULT_TIMEOUT_SEC * 1_000L);
    }

    public static void shutdown() {
        shutdown(3_000L);
    }

    public static void shutdown(long drainTimeoutMillis) {
        PostLane[] lanes = postLanes;
        if (lanes == null) {
            return;
        }
        for (PostLane lane : lanes) {
            lane.close();
        }
        long deadlineNanos = System.nanoTime() + drainTimeoutMillis * 1_000_000L;
        for (PostLane lane : lanes) {
            long remainingMillis = Math.max(1L, (deadlineNanos - System.nanoTime()) / 1_000_000L);
            lane.awaitDrain(remainingMillis);
        }
        postLanes = null;
    }

    public static <S, R> R call(
            NodeKind nodeKind,
            NodeId nodeId,
            Function<RpcClient, S> stubFactory,
            Function<S, R> block
    ) {
        RpcClient rpcClient = getNodeSubscriber(nodeKind).getRpcClient(nodeId);
        if (rpcClient == null) {
            return null;
        }
        flushPostLane(nodeKind, nodeId);
        try {
            return block.apply(stubFactory.apply(rpcClient));
        } catch (Exception exception) {
            logger.warn("Cluster.call 失败: kind={}, nodeId={}", nodeKind, nodeId, exception);
            return null;
        }
    }

    public static <S> void post(
            NodeKind nodeKind,
            NodeId nodeId,
            Function<RpcClient, S> stubFactory,
            Consumer<S> block
    ) {
        RpcClient rpcClient = getNodeSubscriber(nodeKind).getRpcClient(nodeId);
        if (rpcClient == null) {
            return;
        }
        String callerOrigin = CallOrigin.currentOrInfer();
        enqueuePost(callerOrigin, nodeKind, nodeId, () -> {
            try {
                block.accept(stubFactory.apply(rpcClient));
            } catch (Exception exception) {
                logger.warn("Cluster.post 失败: kind={}, nodeId={}", nodeKind, nodeId, exception);
            }
        });
    }

    public static <S, R> Map<NodeId, RpcResult<R>> callAllByNodeKind(
            NodeKind nodeKind,
            Function<RpcClient, S> stubFactory,
            Function<S, R> block
    ) {
        Map<NodeId, RpcClient> nodeId2RpcClientMap = getNodeSubscriber(nodeKind).getAllClients();
        String callerOrigin = CallOrigin.currentOrInfer();
        Map<NodeId, CompletableFuture<RpcResult<R>>> nodeId2FutureMap = new LinkedHashMap<>();
        for (Map.Entry<NodeId, RpcClient> entry : nodeId2RpcClientMap.entrySet()) {
            NodeId nodeId = entry.getKey();
            RpcClient rpcClient = entry.getValue();
            CompletableFuture<RpcResult<R>> future = CompletableFuture.supplyAsync(() -> CallOrigin.withSnapshot(
                    new CallOriginSnapshot(callerOrigin),
                    () -> {
                        try {
                            return RpcResult.success(block.apply(stubFactory.apply(rpcClient)));
                        } catch (Throwable throwable) {
                            return RpcResult.failure(throwable);
                        }
                    }
            ), VirtualExecutors.grpcExecutor());
            nodeId2FutureMap.put(nodeId, future);
        }
        Map<NodeId, RpcResult<R>> nodeId2ResultMap = new LinkedHashMap<>();
        for (Map.Entry<NodeId, CompletableFuture<RpcResult<R>>> entry : nodeId2FutureMap.entrySet()) {
            try {
                nodeId2ResultMap.put(entry.getKey(), entry.getValue().join());
            } catch (Throwable throwable) {
                nodeId2ResultMap.put(entry.getKey(), RpcResult.failure(throwable));
            }
        }
        return nodeId2ResultMap;
    }

    public static <S> void postAllByNodeKind(
            NodeKind nodeKind,
            Function<RpcClient, S> stubFactory,
            Consumer<S> block
    ) {
        Map<NodeId, RpcClient> nodeId2RpcClientMap = getNodeSubscriber(nodeKind).getAllClients();
        String callerOrigin = CallOrigin.currentOrInfer();
        for (Map.Entry<NodeId, RpcClient> entry : nodeId2RpcClientMap.entrySet()) {
            NodeId nodeId = entry.getKey();
            RpcClient rpcClient = entry.getValue();
            enqueuePost(callerOrigin, nodeKind, nodeId, () -> {
                try {
                    block.accept(stubFactory.apply(rpcClient));
                } catch (Exception exception) {
                    logger.warn("Cluster.postAllByNodeKind 失败: kind={}, nodeId={}", nodeKind, nodeId, exception);
                }
            });
        }
    }

    // ==================== 强类型 BlockingStub 便捷方法 ====================

    private static GameRpcServiceGrpc.GameRpcServiceBlockingStub gameStub(RpcClient rpcClient) {
        return GameRpcServiceGrpc.newBlockingStub(rpcClient.getChannel())
                .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS);
    }

    private static CenterRpcServiceGrpc.CenterRpcServiceBlockingStub centerStub(RpcClient rpcClient) {
        return CenterRpcServiceGrpc.newBlockingStub(rpcClient.getChannel())
                .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS);
    }

    private static DaemonRpcServiceGrpc.DaemonRpcServiceBlockingStub daemonStub(RpcClient rpcClient) {
        return DaemonRpcServiceGrpc.newBlockingStub(rpcClient.getChannel())
                .withDeadlineAfter(DEFAULT_TIMEOUT_SEC, TimeUnit.SECONDS);
    }

    public static <R> R callGame(NodeId gameNodeId, Function<GameRpcServiceGrpc.GameRpcServiceBlockingStub, R> block) {
        return call(NodeKind.game, gameNodeId, Cluster::gameStub, block);
    }

    public static void postGame(NodeId gameNodeId, Consumer<GameRpcServiceGrpc.GameRpcServiceBlockingStub> block) {
        post(NodeKind.game, gameNodeId, Cluster::gameStub, block);
    }

    public static void postAllGame(Consumer<GameRpcServiceGrpc.GameRpcServiceBlockingStub> block) {
        postAllByNodeKind(NodeKind.game, Cluster::gameStub, block);
    }

    public static void postAllNormalGame(Consumer<GameRpcServiceGrpc.GameRpcServiceBlockingStub> block) {
        for (NodeId nodeId : NacosServiceDiscovery.getNormalGameNodes().keySet()) {
            postGame(nodeId, block);
        }
    }

    public static void postAllCrossGame(Consumer<GameRpcServiceGrpc.GameRpcServiceBlockingStub> block) {
        for (NodeId nodeId : NacosServiceDiscovery.getCrossGameNodes().keySet()) {
            postGame(nodeId, block);
        }
    }

    public static <R> R callCenter(Function<CenterRpcServiceGrpc.CenterRpcServiceBlockingStub, R> block) {
        NodeInfo centerNode = NacosServiceDiscovery.chooseSingle(NodeKind.center);
        if (centerNode == null) {
            return null;
        }
        return call(NodeKind.center, centerNode.nodeId(), Cluster::centerStub, block);
    }

    public static void postCenter(Consumer<CenterRpcServiceGrpc.CenterRpcServiceBlockingStub> block) {
        NodeInfo centerNode = NacosServiceDiscovery.chooseSingle(NodeKind.center);
        if (centerNode == null) {
            return;
        }
        post(NodeKind.center, centerNode.nodeId(), Cluster::centerStub, block);
    }

    public static <R> Map<NodeId, RpcResult<R>> callAllDaemon(
            NodeKind nodeKind,
            Function<DaemonRpcServiceGrpc.DaemonRpcServiceBlockingStub, R> block
    ) {
        return callAllByNodeKind(nodeKind, Cluster::daemonStub, block);
    }
}
