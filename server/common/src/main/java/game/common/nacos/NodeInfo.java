package game.common.nacos;

import com.alibaba.nacos.api.naming.pojo.Instance;
import game.common.config.NetConfig;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/*
 功能：注册到 Nacos 的进程级节点元数据信息（含 game 节点的 normal/cross 模式标识）。
 */
public record NodeInfo(
        NodeKind kind,
        NodeId nodeId,
        GameServerType serverType,
        String privateIp,
        int privateRpcPort,
        String publicIp,
        int publicWsPort,
        int publicHttpPort,
        int portOffset,
        long startInstant,
        String processName
) {
    public boolean isNormalGame() {
        return kind == NodeKind.game && serverType != GameServerType.cross;
    }

    public boolean isCrossGame() {
        return kind == NodeKind.game && serverType == GameServerType.cross;
    }

    public String publicWsUrl() {
        if (publicWsPort <= 0 || publicIp == null || publicIp.isBlank()) {
            return "";
        }
        return "ws://" + publicIp + ":" + publicWsPort + "/ws";
    }

    public static String resolveProcessName(NodeKind nodeKind, NodeId nodeId, GameServerType serverType) {
        if (nodeKind == NodeKind.game && serverType == GameServerType.cross) {
            int crossIndex = nodeId.id() > 100 ? nodeId.id() - 100 : nodeId.id();
            return "cross" + crossIndex;
        }
        return nodeKind.name() + nodeId.id();
    }

    public Instance toNacosInstance() {
        Instance instance = new Instance();
        instance.setIp(privateIp);
        instance.setPort(privateRpcPort);
        instance.setEphemeral(true);
        instance.setHealthy(true);
        instance.setEnabled(true);
        instance.setWeight(1.0);
        Map<String, String> metadata = new HashMap<>();
        metadata.put("kind", kind.name());
        metadata.put("nodeId", String.valueOf(nodeId.id()));
        if (serverType != null) {
            metadata.put("serverType", serverType.name());
        }
        metadata.put("privateIp", privateIp);
        metadata.put("privateRpcPort", String.valueOf(privateRpcPort));
        metadata.put("publicIp", publicIp);
        metadata.put("publicWsPort", String.valueOf(publicWsPort));
        metadata.put("publicHttpPort", String.valueOf(publicHttpPort));
        metadata.put("portOffset", String.valueOf(portOffset));
        metadata.put("startInstant", String.valueOf(startInstant));
        metadata.put("processName", processName);
        instance.setMetadata(metadata);
        return instance;
    }

    public static NodeInfo createLocal(NodeKind nodeKind, NodeId nodeId, NetConfig netConfig) {
        return createLocal(nodeKind, nodeId, nodeKind == NodeKind.game ? GameServerType.normal : null, netConfig);
    }

    public static NodeInfo createLocal(
            NodeKind nodeKind,
            NodeId nodeId,
            GameServerType serverType,
            NetConfig netConfig
    ) {
        GameServerType effectiveType = nodeKind == NodeKind.game
                ? (serverType != null ? serverType : GameServerType.normal)
                : null;
        String privateIp = netConfig.resolvePrivateIp();
        String publicIp = netConfig.resolvePublicIp();
        int portOffset = netConfig.resolvePortOffset();
        int privateRpcPort = netConfig.rpcPort(nodeKind, nodeId, effectiveType);
        int publicWsPort = netConfig.publicWsPort(nodeKind, nodeId, effectiveType);
        int publicHttpPort = netConfig.publicHttpPort(nodeKind, nodeId);
        long startInstant = System.currentTimeMillis();
        String processName = resolveProcessName(nodeKind, nodeId, effectiveType);
        return new NodeInfo(
                nodeKind,
                nodeId,
                effectiveType,
                privateIp,
                privateRpcPort,
                publicIp,
                publicWsPort,
                publicHttpPort,
                portOffset,
                startInstant,
                processName
        );
    }

    public static NodeInfo fromNacosInstance(NodeKind nodeKind, Instance instance) {
        Map<String, String> metadata = instance.getMetadata();
        if (metadata == null) {
            return null;
        }
        Integer parsedNodeId = parseInt(metadata.get("nodeId"));
        if (parsedNodeId == null || parsedNodeId <= 0) {
            return null;
        }
        GameServerType serverType = parseServerType(nodeKind, metadata.get("serverType"));
        String privateIp = metadata.getOrDefault("privateIp", instance.getIp());
        int privateRpcPort = parseIntOrDefault(metadata.get("privateRpcPort"), instance.getPort());
        String publicIp = metadata.getOrDefault("publicIp", privateIp);
        int publicWsPort = parseIntOrDefault(metadata.get("publicWsPort"), 0);
        int publicHttpPort = parseIntOrDefault(metadata.get("publicHttpPort"), 0);
        int portOffset = parseIntOrDefault(metadata.get("portOffset"), 0);
        long startInstant = parseLongOrDefault(metadata.get("startInstant"), 0L);
        NodeId nodeId = new NodeId(parsedNodeId);
        String processName = metadata.getOrDefault("processName", resolveProcessName(nodeKind, nodeId, serverType));
        return new NodeInfo(
                nodeKind,
                nodeId,
                serverType,
                privateIp,
                privateRpcPort,
                publicIp,
                publicWsPort,
                publicHttpPort,
                portOffset,
                startInstant,
                processName
        );
    }

    private static GameServerType parseServerType(NodeKind nodeKind, String rawServerType) {
        if (nodeKind != NodeKind.game) {
            return null;
        }
        if (rawServerType == null || rawServerType.isBlank()) {
            return GameServerType.normal;
        }
        try {
            return GameServerType.valueOf(rawServerType.trim().toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return GameServerType.normal;
        }
    }

    private static Integer parseInt(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(rawValue.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static int parseIntOrDefault(String rawValue, int fallback) {
        Integer parsed = parseInt(rawValue);
        return parsed != null ? parsed : fallback;
    }

    private static long parseLongOrDefault(String rawValue, long fallback) {
        if (rawValue == null || rawValue.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(rawValue.trim());
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }
}
