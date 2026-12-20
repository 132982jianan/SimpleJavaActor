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
 功能：Nacos 服务发现管理器，监听各 NodeKind 的健康实例变化，提供健康实例轮询与变更订阅。
 */
public final class NacosServiceDiscovery {
    private static final Logger logger = LoggerFactory.getLogger(NacosServiceDiscovery.class);

    private static final ConcurrentHashMap<NodeKind, Map<NodeId, NodeInfo>> nodeKind2NodeInfoMap =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<NodeKind, CopyOnWriteArrayList<INodeChangeSubscriber>> nodeKind2SubscriberListMap =
            new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<NodeKind, AtomicInteger> nodeKind2RoundRobinCounterMap =
            new ConcurrentHashMap<>();

    private NacosServiceDiscovery() {
    }

    public static void start() {
        start(List.of(NodeKind.values()));
    }

    public static void start(List<NodeKind> kinds) {
        NamingService naming = NacosClient.getNamingService();
        if (naming == null) {
            throw new IllegalStateException("Nacos NamingService 未初始化");
        }
        String group = NacosClient.getConfig().getGroup();
        for (NodeKind kind : kinds) {
            List<Instance> initialInstances = NacosClient.awaitStartup(
                    "查询 " + kind + " 节点",
                    () -> naming.getAllInstances(kind.name(), group)
            );
            refreshInstances(kind, initialInstances);

            EventListener listener = event -> {
                if (event instanceof NamingEvent namingEvent) {
                    refreshInstances(kind, namingEvent.getInstances());
                }
            };
            NacosClient.awaitStartup("订阅 " + kind + " 节点", () -> {
                naming.subscribe(kind.name(), group, listener);
                return Boolean.TRUE;
            });
        }
        logger.info("Nacos 服务发现启动完成，监听类型: {}", kinds);
    }

    private static void refreshInstances(NodeKind kind, List<Instance> instances) {
        Map<NodeId, NodeInfo> nodeId2HealthyNodeInfoMap = new LinkedHashMap<>();
        if (instances != null) {
            for (Instance nacosInstance : instances) {
                if (!nacosInstance.isHealthy() || !nacosInstance.isEnabled() || nacosInstance.getWeight() <= 0.0) {
                    continue;
                }
                NodeInfo nodeInfo = NodeInfo.fromNacosInstance(kind, nacosInstance);
                if (nodeInfo != null) {
                    nodeId2HealthyNodeInfoMap.put(nodeInfo.nodeId(), nodeInfo);
                }
            }
        }
        nodeKind2NodeInfoMap.put(kind, Collections.unmodifiableMap(nodeId2HealthyNodeInfoMap));
        logger.debug(
                "Nacos 实例刷新: kind={}, healthyCount={}, ids={}",
                kind,
                nodeId2HealthyNodeInfoMap.size(),
                nodeId2HealthyNodeInfoMap.keySet()
        );
        CopyOnWriteArrayList<INodeChangeSubscriber> subscribers = nodeKind2SubscriberListMap.get(kind);
        if (subscribers != null) {
            for (INodeChangeSubscriber subscriber : subscribers) {
                try {
                    subscriber.onNodesChanged(kind);
                } catch (Throwable ex) {
                    logger.error(
                            "Nacos 节点变更回调异常: kind={}, subscriber={}",
                            kind,
                            subscriber.getClass().getName(),
                            ex
                    );
                }
            }
        }
    }

    public static void subscribe(NodeKind kind, INodeChangeSubscriber subscriber) {
        nodeKind2SubscriberListMap.computeIfAbsent(kind, ignored -> new CopyOnWriteArrayList<>()).add(subscriber);
    }

    public static Map<NodeId, NodeInfo> getNodes(NodeKind kind) {
        return nodeKind2NodeInfoMap.getOrDefault(kind, Map.of());
    }

    public static NodeInfo getNode(NodeKind kind, NodeId nodeId) {
        return getNodes(kind).get(nodeId);
    }

    public static NodeInfo chooseRoundRobin(NodeKind kind) {
        List<NodeInfo> healthyNodesById = new ArrayList<>(getNodes(kind).values());
        if (healthyNodesById.isEmpty()) {
            return null;
        }
        healthyNodesById.sort(Comparator.comparingInt(info -> info.nodeId().id()));
        AtomicInteger counter = nodeKind2RoundRobinCounterMap.computeIfAbsent(kind, ignored -> new AtomicInteger(0));
        int nextNodeIndex = (counter.getAndIncrement() & Integer.MAX_VALUE) % healthyNodesById.size();
        return healthyNodesById.get(nextNodeIndex);
    }

    public static NodeInfo chooseSingle(NodeKind kind) {
        return getNodes(kind).values().stream()
                .min(Comparator.comparingInt(info -> info.nodeId().id()))
                .orElse(null);
    }
}
