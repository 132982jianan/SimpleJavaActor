package game.common.rpc;

import game.common.concurrent.VirtualExecutors;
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
 功能：gRPC 服务端封装，集成独立虚拟线程执行器（vt-grpc-*）、DaemonRpcImpl、HealthStatusManager、ProtoReflectionService 与就绪开关。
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
        DaemonRpcImpl daemonRpcImpl = DaemonRpcImpl.getIns();

        ServerBuilder<?> serverBuilder = ServerBuilder.forPort(port)
                .executor(VirtualExecutors.grpcExecutor())
                .maxInboundMessageSize(maxInboundMessageSize)
                .intercept(new ServerInterceptor() {
                    @Override
                    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
                            ServerCall<ReqT, RespT> serverCall,
                            Metadata headers,
                            ServerCallHandler<ReqT, RespT> serverCallHandler
                    ) {
                        String serviceName = serverCall.getMethodDescriptor().getServiceName();
                        boolean isHealthOrReflection = serviceName != null
                                && (serviceName.startsWith("grpc.health") || serviceName.startsWith("grpc.reflection"));
                        if (!serverReady.get() && !isHealthOrReflection) {
                            serverCall.close(Status.UNAVAILABLE.withDescription("Node is not ready yet"), new Metadata());
                            return new ServerCall.Listener<>() {
                            };
                        }
                        return serverCallHandler.startCall(serverCall, headers);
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

    /*
     功能：获取 gRPC 服务端监听端口号。
     */
    public int getPort() {
        return port;
    }

    /*
     功能：启动 gRPC 服务端监听（初始标记健康状态为未就绪）。
     */
    public void start() {
        healthStatusManager.setStatus(
                HealthStatusManager.SERVICE_NAME_ALL_SERVICES,
                HealthCheckResponse.ServingStatus.NOT_SERVING
        );
        try {
            grpcServer.start();
        } catch (IOException ioException) {
            throw new IllegalStateException("启动 gRPC Server 失败，端口: " + port, ioException);
        }
        logger.info("gRPC Server 已启动监听端口: {}", port);
    }

    /*
     功能：标记节点已就绪，开放业务 RPC 流量并将健康检查切换为 SERVING。
     */
    public void markReady() {
        serverReady.set(true);
        healthStatusManager.setStatus(
                HealthStatusManager.SERVICE_NAME_ALL_SERVICES,
                HealthCheckResponse.ServingStatus.SERVING
        );
        logger.info("gRPC Server 已标记为 READY（端口 {}）", port);
    }

    /*
     功能：标记节点未就绪，拦截新业务 RPC 请求并将健康检查切换为 NOT_SERVING。
     */
    public void markNotReady() {
        serverReady.set(false);
        healthStatusManager.setStatus(
                HealthStatusManager.SERVICE_NAME_ALL_SERVICES,
                HealthCheckResponse.ServingStatus.NOT_SERVING
        );
    }

    /*
     功能：优雅关闭 gRPC 服务端并等待在途请求结束，超时后强制停止。
     */
    public void stop() {
        // 1. 标记节点未就绪并切换健康检查至终止状态，拦截新业务流量
        markNotReady();
        healthStatusManager.enterTerminalState();

        // 2. 触发 gRPC 服务端优雅停机，等待 5 秒超时后强制 shutdownNow
        grpcServer.shutdown();
        try {
            if (!grpcServer.awaitTermination(5, TimeUnit.SECONDS)) {
                grpcServer.shutdownNow();
            }
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            grpcServer.shutdownNow();
        }
        logger.info("gRPC Server 已停止（端口 {}）", port);
    }
}
