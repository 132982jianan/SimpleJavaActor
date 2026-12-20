package game.common.rpc;

import game.common.concurrent.VirtualExecutors;
import game.common.service.SingletonFactory;
import io.grpc.BindableService;
import io.grpc.Metadata;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import io.grpc.health.v1.HealthCheckResponse;
import io.grpc.protobuf.services.HealthStatusManager;
import io.grpc.protobuf.services.ProtoReflectionService;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：gRPC 服务端封装，集成虚拟线程执行器、DaemonRpcImpl、HealthStatusManager、ProtoReflectionService 与就绪开关。
 */
public final class RpcServer {
    private static final Logger logger = LoggerFactory.getLogger(RpcServer.class);

    private final int port;
    private final AtomicBoolean serverReady = new AtomicBoolean(false);
    private final HealthStatusManager healthStatusManager = new HealthStatusManager();
    private final Server grpcServer;

    public RpcServer(int port, BindableService... services) {
        this(port, 16 * 1024 * 1024, services);
    }

    @SuppressWarnings("deprecation")
    public RpcServer(int port, int maxInboundMessageSize, BindableService... services) {
        this.port = port;
        DaemonRpcImpl daemonRpcImpl = SingletonFactory.getInst(DaemonRpcImpl.class);

        ServerBuilder<?> serverBuilder = ServerBuilder.forPort(port)
                .executor(VirtualExecutors.taskExecutor())
                .maxInboundMessageSize(maxInboundMessageSize)
                .intercept(new ServerInterceptor() {
                    @Override
                    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
                            ServerCall<ReqT, RespT> call,
                            Metadata headers,
                            ServerCallHandler<ReqT, RespT> next
                    ) {
                        String serviceName = call.getMethodDescriptor().getServiceName();
                        boolean isHealthOrReflection = serviceName != null
                                && (serviceName.startsWith("grpc.health") || serviceName.startsWith("grpc.reflection"));
                        if (!serverReady.get() && !isHealthOrReflection) {
                            call.close(Status.UNAVAILABLE.withDescription("Node is not ready yet"), new Metadata());
                            return new ServerCall.Listener<>() {
                            };
                        }
                        return next.startCall(call, headers);
                    }
                })
                .intercept(new RpcServerLoggingInterceptor())
                .addService(healthStatusManager.getHealthService())
                .addService(ProtoReflectionService.newInstance())
                .addService(daemonRpcImpl);

        for (BindableService service : services) {
            if (service != null) {
                serverBuilder.addService(service);
            }
        }
        this.grpcServer = serverBuilder.build();
    }

    public int getPort() {
        return port;
    }

    public void start() {
        healthStatusManager.setStatus(
                HealthStatusManager.SERVICE_NAME_ALL_SERVICES,
                HealthCheckResponse.ServingStatus.NOT_SERVING
        );
        try {
            grpcServer.start();
        } catch (IOException ex) {
            throw new IllegalStateException("启动 gRPC Server 失败，端口: " + port, ex);
        }
        logger.info("gRPC Server 已启动监听端口: {}", port);
    }

    public void markReady() {
        serverReady.set(true);
        healthStatusManager.setStatus(
                HealthStatusManager.SERVICE_NAME_ALL_SERVICES,
                HealthCheckResponse.ServingStatus.SERVING
        );
        logger.info("gRPC Server 已标记为 READY（端口 {}）", port);
    }

    public void markNotReady() {
        serverReady.set(false);
        healthStatusManager.setStatus(
                HealthStatusManager.SERVICE_NAME_ALL_SERVICES,
                HealthCheckResponse.ServingStatus.NOT_SERVING
        );
    }

    public void stop() {
        markNotReady();
        healthStatusManager.enterTerminalState();
        grpcServer.shutdown();
        try {
            if (!grpcServer.awaitTermination(5, TimeUnit.SECONDS)) {
                grpcServer.shutdownNow();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            grpcServer.shutdownNow();
        }
        logger.info("gRPC Server 已停止（端口 {}）", port);
    }
}
