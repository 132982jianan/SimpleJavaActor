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

    public static String resolveProcessName(NodeKind kind, NodeId nodeId, GameServerType serverType) {
        if (kind == NodeKind.game && serverType == GameServerType.cross) {
            int crossIndex = nodeId.id() > 100 ? nodeId.id() - 100 : nodeId.id();
            return "cross" + crossIndex;
        }
        return kind.name() + nodeId.id();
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

    public static NodeInfo createLocal(NodeKind kind, NodeId nodeId, NetConfig netConfig) {
        return createLocal(kind, nodeId, kind == NodeKind.game ? GameServerType.normal : null, netConfig);
    }

    public static NodeInfo createLocal(
            NodeKind kind,
            NodeId nodeId,
            GameServerType serverType,
            NetConfig netConfig
    ) {
        GameServerType effectiveType = kind == NodeKind.game
                ? (serverType != null ? serverType : GameServerType.normal)
                : null;
        String privateIp = netConfig.resolvePrivateIp();
        String publicIp = netConfig.resolvePublicIp();
        int portOffset = netConfig.resolvePortOffset();
        int rpcPort = netConfig.rpcPort(kind, nodeId, effectiveType);
        int publicWsPort = netConfig.publicWsPort(kind, nodeId, effectiveType);
        int publicHttpPort = netConfig.publicHttpPort(kind, nodeId);
        long now = System.currentTimeMillis();
        String processName = resolveProcessName(kind, nodeId, effectiveType);
        return new NodeInfo(
                kind,
                nodeId,
                effectiveType,
                privateIp,
                rpcPort,
                publicIp,
                publicWsPort,
                publicHttpPort,
                portOffset,
                now,
                processName
        );
    }

    public static NodeInfo fromNacosInstance(NodeKind kind, Instance instance) {
        Map<String, String> meta = instance.getMetadata();
        if (meta == null) {
            return null;
        }
        Integer nodeIdInt = parseInt(meta.get("nodeId"));
        if (nodeIdInt == null || nodeIdInt <= 0) {
            return null;
        }
        GameServerType serverType = parseServerType(kind, meta.get("serverType"));
        String privateIp = meta.getOrDefault("privateIp", instance.getIp());
        int privateRpcPort = parseIntOrDefault(meta.get("privateRpcPort"), instance.getPort());
        String publicIp = meta.getOrDefault("publicIp", privateIp);
        int publicWsPort = parseIntOrDefault(meta.get("publicWsPort"), 0);
        int publicHttpPort = parseIntOrDefault(meta.get("publicHttpPort"), 0);
        int portOffset = parseIntOrDefault(meta.get("portOffset"), 0);
        long startInstant = parseLongOrDefault(meta.get("startInstant"), 0L);
        NodeId nodeId = new NodeId(nodeIdInt);
        String processName = meta.getOrDefault("processName", resolveProcessName(kind, nodeId, serverType));
        return new NodeInfo(
                kind,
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

    private static GameServerType parseServerType(NodeKind kind, String raw) {
        if (kind != NodeKind.game) {
            return null;
        }
        if (raw == null || raw.isBlank()) {
            return GameServerType.normal;
        }
        try {
            return GameServerType.valueOf(raw.trim().toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return GameServerType.normal;
        }
    }

    private static Integer parseInt(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static int parseIntOrDefault(String raw, int fallback) {
        Integer parsed = parseInt(raw);
        return parsed != null ? parsed : fallback;
    }

    private static long parseLongOrDefault(String raw, long fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
