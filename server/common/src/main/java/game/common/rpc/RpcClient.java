package game.common.rpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import java.io.Closeable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：gRPC 客户端通道封装，支持统一追踪与优雅停机关闭。
 */
public final class RpcClient implements Closeable {
    private static final Logger logger = LoggerFactory.getLogger(RpcClient.class);
    private static final Set<RpcClient> activeClients = ConcurrentHashMap.newKeySet();

    @Getter
    private final String host;
    @Getter
    private final int port;
    @Getter
    private final String targetNodeName;
    @Getter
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

    /*
     功能：关闭当前 gRPC 客户端通道并从活跃集合中注销。
     */
    @Override
    public void close() {
        activeClients.remove(this);
        if (!channel.isShutdown()) {
            channel.shutdown();
        }
    }

    /*
     功能：优雅关闭全部活跃 gRPC 客户端通道，超时后强制终止残余连接。
     */
    public static void closeAll() {
        // 1. 快照并清空全部活跃客户端集合，统一触发优雅 shutdown
        List<RpcClient> snapshot = new ArrayList<>(activeClients);
        activeClients.clear();
        for (RpcClient rpcClient : snapshot) {
            rpcClient.channel.shutdown();
        }

        // 2. 在 5 秒宽限窗口内轮询等待所有通道完全终止
        long deadline = System.currentTimeMillis() + 5_000L;
        while (System.currentTimeMillis() < deadline) {
            boolean allDone = true;
            for (RpcClient rpcClient : snapshot) {
                if (!rpcClient.channel.isTerminated()) {
                    allDone = false;
                    break;
                }
            }
            if (allDone) {
                return;
            }
            try {
                Thread.sleep(50L);
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        // 3. 对超时仍未结束的通道执行 shutdownNow 强制回收
        for (RpcClient rpcClient : snapshot) {
            if (!rpcClient.channel.isTerminated()) {
                logger.warn("强制关闭未结束 gRPC 通道: {}:{}", rpcClient.host, rpcClient.port);
                rpcClient.channel.shutdownNow();
            }
        }
    }
}
