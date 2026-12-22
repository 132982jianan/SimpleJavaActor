package game.common.rpc;

import game.common.log.CallOrigin;
import game.common.log.MsgLog;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.ClientInterceptor;
import io.grpc.ForwardingClientCall;
import io.grpc.ForwardingClientCallListener;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.Status;
import org.slf4j.event.Level;

/*
 功能：gRPC 客户端日志拦截器，附加调用方完整来源（如 game1.PlayerActor(10001)）并记录 [RPC-SEND] / [RPC-RECV] / [RPC-ERR]。
 */
public final class RpcClientLoggingInterceptor implements ClientInterceptor {
    private final String targetNodeName;

    public RpcClientLoggingInterceptor(String targetNodeName) {
        this.targetNodeName = targetNodeName;
    }

    /*
     功能：拦截 gRPC 客户端调用，透传调用方来源 Header 并记录收发与异常耗时日志。
     */
    @Override
    public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
            MethodDescriptor<ReqT, RespT> method,
            CallOptions callOptions,
            Channel next
    ) {
        // 1. 跳过健康检查与反射等免日志系统方法
        String fullMethodName = method.getFullMethodName();
        if (RpcLogHeaders.isIgnoredMethod(fullMethodName)) {
            return next.newCall(method, callOptions);
        }

        // 2. 解析调用方来源、目标端点名称、日志级别并记录开始计时
        String sourceOrigin = CallOrigin.currentOrInfer();
        String shortMethodName = RpcLogHeaders.formatMethodName(fullMethodName);
        String targetEndpoint = RpcLogHeaders.formatEndpoint(targetNodeName, shortMethodName);
        Level logLevel = MsgLog.resolveRpcLogLevel(shortMethodName);
        long startNanos = System.nanoTime();

        // 3. 包装 ClientCall，附加来源 Header 并在发包/回包/关闭时输出结构化 RPC 日志
        ClientCall<ReqT, RespT> delegateCall = next.newCall(method, callOptions);
        return new ForwardingClientCall.SimpleForwardingClientCall<>(delegateCall) {
            @Override
            public void start(Listener<RespT> responseListener, Metadata headers) {
                headers.put(RpcLogHeaders.SOURCE_ORIGIN_KEY, sourceOrigin);
                Listener<RespT> loggingListener =
                        new ForwardingClientCallListener.SimpleForwardingClientCallListener<>(responseListener) {
                            private Object lastResponseMessage;

                            @Override
                            public void onMessage(RespT message) {
                                lastResponseMessage = message;
                                super.onMessage(message);
                            }

                            @Override
                            public void onClose(Status status, Metadata trailers) {
                                long costMillis = (System.nanoTime() - startNanos) / 1_000_000L;
                                if (status.isOk()) {
                                    MsgLog.logRpcRecv(logLevel, targetEndpoint, sourceOrigin, lastResponseMessage, costMillis);
                                } else {
                                    MsgLog.logRpcError(sourceOrigin, targetEndpoint, costMillis, status);
                                }
                                super.onClose(status, trailers);
                            }
                        };
                super.start(loggingListener, headers);
            }

            @Override
            public void sendMessage(ReqT message) {
                MsgLog.logRpcSend(logLevel, sourceOrigin, targetEndpoint, message, null);
                super.sendMessage(message);
            }
        };
    }
}
