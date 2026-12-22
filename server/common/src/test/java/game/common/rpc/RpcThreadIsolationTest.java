package game.common.rpc;

import game.common.concurrent.VirtualExecutors;
import game.common.service.SingletonFactory;
import io.grpc.health.v1.HealthCheckRequest;
import io.grpc.health.v1.HealthCheckResponse;
import io.grpc.health.v1.HealthGrpc;
import java.net.ServerSocket;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/*
 功能：验证 gRPC 使用独立平台线程池（grpc-worker-*），与业务虚拟线程（vt-worker-* / actor-*）物理隔离。
 */
class RpcThreadIsolationTest {
    @Test
    void grpcExecutorIsIsolatedPlatformPoolAndServesHealthChecks() throws Exception {
        Assertions.assertNotSame(VirtualExecutors.grpcExecutor(), VirtualExecutors.taskExecutor());

        String grpcThreadInfo = CompletableFuture.supplyAsync(
                () -> Thread.currentThread().getName() + "|virtual=" + Thread.currentThread().isVirtual(),
                VirtualExecutors.grpcExecutor()
        ).get(5, TimeUnit.SECONDS);
        String vtThreadInfo = CompletableFuture.supplyAsync(
                () -> Thread.currentThread().getName() + "|virtual=" + Thread.currentThread().isVirtual(),
                VirtualExecutors.taskExecutor()
        ).get(5, TimeUnit.SECONDS);

        Assertions.assertTrue(grpcThreadInfo.startsWith("grpc-worker-"), "Unexpected gRPC thread: " + grpcThreadInfo);
        Assertions.assertTrue(grpcThreadInfo.endsWith("|virtual=false"), "gRPC should use platform threads: " + grpcThreadInfo);
        Assertions.assertTrue(vtThreadInfo.startsWith("vt-worker-"), "Unexpected business thread: " + vtThreadInfo);
        Assertions.assertTrue(vtThreadInfo.endsWith("|virtual=true"), "Business executor should use virtual threads: " + vtThreadInfo);

        SingletonFactory.register(List.of(new DaemonRpcImpl()));
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        RpcServer server = new RpcServer(port);
        server.start();
        server.markReady();
        RpcClient client = new RpcClient("127.0.0.1", port, "test-java-isolation");
        try {
            HealthCheckResponse response = HealthGrpc.newBlockingStub(client.getChannel())
                    .withDeadlineAfter(3, TimeUnit.SECONDS)
                    .check(HealthCheckRequest.getDefaultInstance());
            Assertions.assertEquals(HealthCheckResponse.ServingStatus.SERVING, response.getStatus());
        } finally {
            client.close();
            server.stop();
            SingletonFactory.clear();
        }
    }
}
