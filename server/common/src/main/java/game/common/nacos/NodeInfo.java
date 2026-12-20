package game.common.nacos;

import com.alibaba.nacos.api.naming.pojo.Instance;
import game.common.config.NetConfig;
import java.util.HashMap;
import java.util.Map;

/*
 功能：注册到 Nacos 的进程级节点元数据信息。
 */
public record NodeInfo(
        NodeKind kind,
        NodeId nodeId,
        String privateIp,
        int privateRpcPort,
        String publicIp,
        int publicWsPort,
        int publicHttpPort,
        int portOffset,
        long startInstant,
        String processName
) {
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
        String privateIp = netConfig.resolvePrivateIp();
        String publicIp = netConfig.resolvePublicIp();
        int portOffset = netConfig.resolvePortOffset();
        int rpcPort = netConfig.rpcPort(kind, nodeId);
        int publicWsPort = netConfig.publicWsPort(kind, nodeId);
        int publicHttpPort = netConfig.publicHttpPort(kind, nodeId);
        long now = System.currentTimeMillis();
        return new NodeInfo(
                kind,
                nodeId,
                privateIp,
                rpcPort,
                publicIp,
                publicWsPort,
                publicHttpPort,
                portOffset,
                now,
                kind.name() + nodeId.id()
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
        String privateIp = meta.getOrDefault("privateIp", instance.getIp());
        int privateRpcPort = parseIntOrDefault(meta.get("privateRpcPort"), instance.getPort());
        String publicIp = meta.getOrDefault("publicIp", privateIp);
        int publicWsPort = parseIntOrDefault(meta.get("publicWsPort"), 0);
        int publicHttpPort = parseIntOrDefault(meta.get("publicHttpPort"), 0);
        int portOffset = parseIntOrDefault(meta.get("portOffset"), 0);
        long startInstant = parseLongOrDefault(meta.get("startInstant"), 0L);
        String processName = meta.getOrDefault("processName", kind.name() + nodeIdInt);
        return new NodeInfo(
                kind,
                new NodeId(nodeIdInt),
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
