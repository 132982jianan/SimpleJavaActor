package game.common.rpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.io.Closeable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：gRPC 客户端通道封装，支持统一追踪与优雅停机关闭。
 */
public final class RpcClient implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(RpcClient.class);
    private static final Set<RpcClient> activeClients = ConcurrentHashMap.newKeySet();

    private final String host;
    private final int port;
    private final String targetNodeName;
    private final ManagedChannel channel;

    public RpcClient(String host, int port, String targetNodeName) {
        this.host = host;
        this.port = port;
        this.targetNodeName = targetNodeName;
        this.channel = ManagedChannelBuilder.forAddress(host, port)
                .usePlaintext()
                .maxInboundMessageSize(16 * 1024 * 1024)
                .keepAliveTime(30, TimeUnit.SECONDS)
                .keepAliveTimeout(10, TimeUnit.SECONDS)
                .keepAliveWithoutCalls(true)
                .intercept(new RpcClientLoggingInterceptor(targetNodeName))
                .build();
        activeClients.add(this);
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getTargetNodeName() {
        return targetNodeName;
    }

    public ManagedChannel getChannel() {
        return channel;
    }

    @Override
    public void close() {
        activeClients.remove(this);
        if (!channel.isShutdown()) {
            channel.shutdown();
        }
    }

    public static void closeAll() {
        List<RpcClient> snapshot = new ArrayList<>(activeClients);
        activeClients.clear();
        for (RpcClient client : snapshot) {
            client.channel.shutdown();
        }
        long deadline = System.currentTimeMillis() + 5_000L;
        while (System.currentTimeMillis() < deadline) {
            boolean allDone = true;
            for (RpcClient client : snapshot) {
                if (!client.channel.isTerminated()) {
                    allDone = false;
                    break;
                }
            }
            if (allDone) {
                return;
            }
            try {
                Thread.sleep(50L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        for (RpcClient client : snapshot) {
            if (!client.channel.isTerminated()) {
                logger.warn("强制关闭未结束 gRPC 通道: {}:{}", client.host, client.port);
                client.channel.shutdownNow();
            }
        }
    }
}
