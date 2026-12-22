package game.common.nacos;

import com.alibaba.nacos.api.naming.NamingService;
import com.alibaba.nacos.api.naming.listener.EventListener;
import com.alibaba.nacos.api.naming.listener.NamingEvent;
import com.alibaba.nacos.api.naming.pojo.Instance;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Nacos 服务发现管理器，监听各 NodeKind 的健康实例变化，提供健康实例轮询、normal/cross 过滤与变更订阅。
 */
public final class NacosServiceDiscovery {
    private static final Logger logger = LoggerFactory.getLogger(NacosServiceDiscovery.class);

    private static final ConcurrentHashMap<NodeKind, Map<NodeId, NodeInfo>> nodeKind2NodeInfoMap =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<NodeKind, CopyOnWriteArrayList<INodeChangeSubscriber>> nodeKind2SubscriberListMap =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<NodeKind, AtomicInteger> nodeKind2RoundRobinCounterMap =
            new ConcurrentHashMap<>();
    private static final AtomicInteger normalGameRoundRobinCounter = new AtomicInteger(0);
    private static final AtomicInteger crossGameRoundRobinCounter = new AtomicInteger(0);

    private NacosServiceDiscovery() {
    }

    /*
     功能：启动 Nacos 服务发现并监听全部节点类型的健康实例变化。
     */
    public static void start() {
        start(List.of(NodeKind.values()));
    }

    /*
     功能：按指定节点类型列表拉取初始健康实例并注册 Nacos 变更订阅。
     */
    public static void start(List<NodeKind> nodeKinds) {
        NamingService namingService = NacosClient.getNamingService();
        if (namingService == null) {
            throw new IllegalStateException("Nacos NamingService 未初始化");
        }
        String group = NacosClient.getConfig().getGroup();
        for (NodeKind nodeKind : nodeKinds) {
            List<Instance> initialInstances = NacosClient.awaitStartup(
                    "查询 " + nodeKind + " 节点",
                    () -> namingService.getAllInstances(nodeKind.name(), group)
            );
            refreshInstances(nodeKind, initialInstances);

            EventListener listener = event -> {
                if (event instanceof NamingEvent namingEvent) {
                    refreshInstances(nodeKind, namingEvent.getInstances());
                }
            };
            NacosClient.awaitStartup("订阅 " + nodeKind + " 节点", () -> {
                namingService.subscribe(nodeKind.name(), group, listener);
                return Boolean.TRUE;
            });
        }
        logger.info("Nacos 服务发现启动完成，监听类型: {}", nodeKinds);
    }

    private static void refreshInstances(NodeKind nodeKind, List<Instance> instances) {
        Map<NodeId, NodeInfo> nodeId2HealthyNodeInfoMap = new LinkedHashMap<>();
        if (instances != null) {
            for (Instance nacosInstance : instances) {
                if (!nacosInstance.isHealthy() || !nacosInstance.isEnabled() || nacosInstance.getWeight() <= 0.0) {
                    continue;
                }
                NodeInfo nodeInfo = NodeInfo.fromNacosInstance(nodeKind, nacosInstance);
                if (nodeInfo != null) {
                    nodeId2HealthyNodeInfoMap.put(nodeInfo.nodeId(), nodeInfo);
                }
            }
        }
        nodeKind2NodeInfoMap.put(nodeKind, Collections.unmodifiableMap(nodeId2HealthyNodeInfoMap));
        logger.debug(
                "Nacos 实例刷新: kind={}, healthyCount={}, ids={}",
                nodeKind,
                nodeId2HealthyNodeInfoMap.size(),
                nodeId2HealthyNodeInfoMap.keySet()
        );
        CopyOnWriteArrayList<INodeChangeSubscriber> subscribers = nodeKind2SubscriberListMap.get(nodeKind);
        if (subscribers != null) {
            for (INodeChangeSubscriber subscriber : subscribers) {
                try {
                    subscriber.onNodesChanged(nodeKind);
                } catch (Throwable throwable) {
                    logger.error(
                            "Nacos 节点变更回调异常: kind={}, subscriber={}",
                            nodeKind,
                            subscriber.getClass().getName(),
                            throwable
                    );
                }
            }
        }
    }

    /*
     功能：为指定节点类型注册本地节点实例变更回调监听器。
     */
    public static void subscribe(NodeKind nodeKind, INodeChangeSubscriber subscriber) {
        nodeKind2SubscriberListMap.computeIfAbsent(nodeKind, ignored -> new CopyOnWriteArrayList<>()).add(subscriber);
    }

    /*
     功能：取消指定节点类型的本地变更回调监听器。
     */
    public static void unsubscribe(NodeKind nodeKind, INodeChangeSubscriber subscriber) {
        CopyOnWriteArrayList<INodeChangeSubscriber> subscribers = nodeKind2SubscriberListMap.get(nodeKind);
        if (subscribers != null) {
            subscribers.remove(subscriber);
        }
    }

    /*
     功能：获取指定节点类型当前缓存的全部健康节点映射。
     */
    public static Map<NodeId, NodeInfo> getNodes(NodeKind nodeKind) {
        return nodeKind2NodeInfoMap.getOrDefault(nodeKind, Map.of());
    }

    /*
     功能：按节点类型与节点 ID 查询单个健康节点信息。
     */
    public static NodeInfo getNode(NodeKind nodeKind, NodeId nodeId) {
        return getNodes(nodeKind).get(nodeId);
    }

    /*
     功能：获取全部健康普通区服（serverType=normal）的 Game 节点映射。
     */
    public static Map<NodeId, NodeInfo> getNormalGameNodes() {
        Map<NodeId, NodeInfo> nodeId2NormalMap = new LinkedHashMap<>();
        for (Map.Entry<NodeId, NodeInfo> entry : getNodes(NodeKind.game).entrySet()) {
            if (entry.getValue().isNormalGame()) {
                nodeId2NormalMap.put(entry.getKey(), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(nodeId2NormalMap);
    }

    /*
     功能：获取全部健康跨服（serverType=cross）的 Game 节点映射。
     */
    public static Map<NodeId, NodeInfo> getCrossGameNodes() {
        Map<NodeId, NodeInfo> nodeId2CrossMap = new LinkedHashMap<>();
        for (Map.Entry<NodeId, NodeInfo> entry : getNodes(NodeKind.game).entrySet()) {
            if (entry.getValue().isCrossGame()) {
                nodeId2CrossMap.put(entry.getKey(), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(nodeId2CrossMap);
    }

    /*
     功能：按节点 ID 升序轮询选取一个健康的普通区服 Game 节点。
     */
    public static NodeInfo chooseNormalGame() {
        List<NodeInfo> nodes = new ArrayList<>(getNormalGameNodes().values());
        if (nodes.isEmpty()) {
            return null;
        }
        nodes.sort(Comparator.comparingInt(nodeInfo -> nodeInfo.nodeId().id()));
        int index = (normalGameRoundRobinCounter.getAndIncrement() & Integer.MAX_VALUE) % nodes.size();
        return nodes.get(index);
    }

    /*
     功能：按节点 ID 升序轮询选取一个健康的跨服 Game 节点。
     */
    public static NodeInfo chooseCrossGame() {
        List<NodeInfo> nodes = new ArrayList<>(getCrossGameNodes().values());
        if (nodes.isEmpty()) {
            return null;
        }
        nodes.sort(Comparator.comparingInt(nodeInfo -> nodeInfo.nodeId().id()));
        int index = (crossGameRoundRobinCounter.getAndIncrement() & Integer.MAX_VALUE) % nodes.size();
        return nodes.get(index);
    }

    /*
     功能：选取节点 ID 最小的跨服 Game 节点（常驻跨服公共大地图默认路由）。
     */
    public static NodeInfo chooseSingleCrossGame() {
        return getCrossGameNodes().values().stream()
                .min(Comparator.comparingInt(nodeInfo -> nodeInfo.nodeId().id()))
                .orElse(null);
    }

    /*
     功能：按节点 ID 升序轮询选取指定类型的一个健康节点。
     */
    public static NodeInfo chooseRoundRobin(NodeKind nodeKind) {
        List<NodeInfo> healthyNodesById = new ArrayList<>(getNodes(nodeKind).values());
        if (healthyNodesById.isEmpty()) {
            return null;
        }
        healthyNodesById.sort(Comparator.comparingInt(nodeInfo -> nodeInfo.nodeId().id()));
        AtomicInteger counter = nodeKind2RoundRobinCounterMap.computeIfAbsent(nodeKind, ignored -> new AtomicInteger(0));
        int nextNodeIndex = (counter.getAndIncrement() & Integer.MAX_VALUE) % healthyNodesById.size();
        return healthyNodesById.get(nextNodeIndex);
    }

    /*
     功能：选取指定类型中节点 ID 最小的单例健康节点。
     */
    public static NodeInfo chooseSingle(NodeKind nodeKind) {
        return getNodes(nodeKind).values().stream()
                .min(Comparator.comparingInt(nodeInfo -> nodeInfo.nodeId().id()))
                .orElse(null);
    }
}
