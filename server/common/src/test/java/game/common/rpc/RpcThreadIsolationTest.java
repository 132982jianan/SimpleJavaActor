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
 功能：验证 gRPC 使用独立虚拟线程执行器（vt-grpc-*），与通用业务虚拟线程执行器（vt-worker-*）在实例与线程命名上保持清晰隔离。
 */
class RpcThreadIsolationTest {
    @Test
    void grpcExecutorIsDedicatedVirtualExecutorAndServesHealthChecks() throws Exception {
        Assertions.assertNotSame(VirtualExecutors.grpcExecutor(), VirtualExecutors.taskExecutor());

        String grpcThreadInfo = CompletableFuture.supplyAsync(
                () -> Thread.currentThread().getName() + "|virtual=" + Thread.currentThread().isVirtual(),
                VirtualExecutors.grpcExecutor()
        ).get(5, TimeUnit.SECONDS);
        String vtThreadInfo = CompletableFuture.supplyAsync(
                () -> Thread.currentThread().getName() + "|virtual=" + Thread.currentThread().isVirtual(),
                VirtualExecutors.taskExecutor()
        ).get(5, TimeUnit.SECONDS);

        Assertions.assertTrue(grpcThreadInfo.startsWith("vt-grpc-"), "Unexpected gRPC thread: " + grpcThreadInfo);
        Assertions.assertTrue(grpcThreadInfo.endsWith("|virtual=true"), "gRPC should use virtual threads: " + grpcThreadInfo);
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
