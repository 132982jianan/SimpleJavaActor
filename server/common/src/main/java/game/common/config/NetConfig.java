package game.common.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import game.common.nacos.GameServerType;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：节点网络与端口基准配置，按节点类型、serverType 与 --id 自增端口。
 */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class NetConfig {
    private String privateIpEnv = "RPC_CONFIG_PRIVATE_IP";
    private String publicIpEnv = "RPC_CONFIG_PUBLIC_IP";
    private String portOffsetEnv = "RPC_CONFIG_PORT_OFFSET";
    private int portalHttpBasePort = 20000;
    private int portalRpcBasePort = 21000;
    private int gameWsBasePort = 20100;
    private int gameRpcBasePort = 21200;
    private int crossGameWsBasePort = 20200;
    private int crossGameRpcBasePort = 21400;
    private int centerRpcBasePort = 21300;
    private int insightHttpBasePort = 20900;
    private int insightRpcBasePort = 21500;

    public String resolvePrivateIp() {
        String fromEnv = System.getenv(privateIpEnv);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        String detected = detectLocalIpv4();
        return detected != null ? detected : "127.0.0.1";
    }

    public String resolvePublicIp() {
        String fromEnv = System.getenv(publicIpEnv);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        return resolvePrivateIp();
    }

    public int resolvePortOffset() {
        String raw = System.getenv(portOffsetEnv);
        if (raw == null || raw.isBlank()) {
            return 0;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException numberFormatException) {
            return 0;
        }
    }

    public static int resolveCrossPortIndex(NodeId nodeId) {
        return nodeId.id() > 100 ? nodeId.id() - 101 : nodeId.id() - 1;
    }

    public int rpcPort(NodeKind nodeKind, NodeId nodeId) {
        return rpcPort(nodeKind, nodeId, nodeKind == NodeKind.game ? GameServerType.normal : null);
    }

    public int rpcPort(NodeKind nodeKind, NodeId nodeId, GameServerType serverType) {
        if (nodeKind == NodeKind.game && serverType == GameServerType.cross) {
            return crossGameRpcBasePort + resolveCrossPortIndex(nodeId);
        }
        int base = switch (nodeKind) {
            case portal -> portalRpcBasePort;
            case game -> gameRpcBasePort;
            case center -> centerRpcBasePort;
            case insight -> insightRpcBasePort;
        };
        return base + nodeId.id() - 1;
    }

    public int publicWsPort(NodeKind nodeKind, NodeId nodeId) {
        return publicWsPort(nodeKind, nodeId, nodeKind == NodeKind.game ? GameServerType.normal : null);
    }

    public int publicWsPort(NodeKind nodeKind, NodeId nodeId, GameServerType serverType) {
        int offset = resolvePortOffset();
        if (nodeKind == NodeKind.game) {
            if (serverType == GameServerType.cross) {
                return crossGameWsBasePort + offset + resolveCrossPortIndex(nodeId);
            }
            return gameWsBasePort + offset + nodeId.id() - 1;
        }
        return 0;
    }

    public int publicHttpPort(NodeKind nodeKind, NodeId nodeId) {
        int offset = resolvePortOffset();
        return switch (nodeKind) {
            case portal -> portalHttpBasePort + offset + nodeId.id() - 1;
            case insight -> insightHttpBasePort + offset + nodeId.id() - 1;
            default -> 0;
        };
    }

    public int listenWsPort(NodeId nodeId) {
        return listenWsPort(nodeId, GameServerType.normal);
    }

    public int listenWsPort(NodeId nodeId, GameServerType serverType) {
        if (serverType == GameServerType.cross) {
            return crossGameWsBasePort + resolveCrossPortIndex(nodeId);
        }
        return gameWsBasePort + nodeId.id() - 1;
    }

    public int listenHttpPort(NodeKind nodeKind, NodeId nodeId) {
        int base = switch (nodeKind) {
            case portal -> portalHttpBasePort;
            case insight -> insightHttpBasePort;
            default -> throw new IllegalArgumentException("节点类型 " + nodeKind + " 不监听 HTTP 端口");
        };
        return base + nodeId.id() - 1;
    }

    private static String detectLocalIpv4() {
        List<String> prefixes = List.of("172.", "192.", "10.");
        List<String> candidates = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return null;
            }
            while (interfaces.hasMoreElements()) {
                NetworkInterface networkInterface = interfaces.nextElement();
                if (!networkInterface.isUp() || networkInterface.isLoopback() || networkInterface.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()) {
                        candidates.add(address.getHostAddress());
                    }
                }
            }
        } catch (Exception exception) {
            return null;
        }
        for (String prefix : prefixes) {
            for (String candidate : candidates) {
                if (candidate.startsWith(prefix)) {
                    return candidate;
                }
            }
        }
        return candidates.isEmpty() ? null : candidates.getFirst();
    }
}
