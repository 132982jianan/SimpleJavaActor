package game.common.rpc;

import game.common.log.CallOrigin;
import game.common.log.CallOriginSnapshot;
import game.common.log.MsgLog;
import io.grpc.ForwardingServerCall;
import io.grpc.ForwardingServerCallListener;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import org.slf4j.event.Level;

/*
 功能：gRPC 服务端日志与来源透传拦截器，绑定 CallOriginSnapshot 并记录 [RPC-RECV] / [RPC-SEND] / [RPC-ERR]。
 */
public final class RpcServerLoggingInterceptor implements ServerInterceptor {
    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next
    ) {
        String fullMethodName = call.getMethodDescriptor().getFullMethodName();
        if (RpcLogHeaders.isIgnoredMethod(fullMethodName)) {
            return next.startCall(call, headers);
        }

        String rawOrigin = headers.get(RpcLogHeaders.SOURCE_ORIGIN_KEY);
        String sourceOrigin = (rawOrigin != null && !rawOrigin.isBlank()) ? rawOrigin : "-";
        String servicePrefix = RpcLogHeaders.extractServicePrefix(fullMethodName);
        CallOriginSnapshot originSnapshot = (rawOrigin != null && !rawOrigin.isBlank())
                ? new CallOriginSnapshot(rawOrigin, servicePrefix)
                : null;
        String shortMethodName = RpcLogHeaders.formatMethodName(fullMethodName);
        String selfEndpoint = RpcLogHeaders.formatEndpoint(RpcLogHeaders.currentNodeName(), shortMethodName);
        Level logLevel = MsgLog.resolveRpcLogLevel(shortMethodName);
        long startNanos = System.nanoTime();

        ServerCall<ReqT, RespT> wrappedCall = new ForwardingServerCall.SimpleForwardingServerCall<>(call) {
            private Object lastResponseMessage;

            @Override
            public void sendMessage(RespT message) {
                lastResponseMessage = message;
                super.sendMessage(message);
            }

            @Override
            public void close(Status status, Metadata trailers) {
                long costMillis = (System.nanoTime() - startNanos) / 1_000_000L;
                if (status.isOk()) {
                    MsgLog.logRpcSend(logLevel, selfEndpoint, sourceOrigin, lastResponseMessage, costMillis);
                } else {
                    MsgLog.logRpcError(selfEndpoint, sourceOrigin, costMillis, status);
                }
                super.close(status, trailers);
            }
        };

        ServerCall.Listener<ReqT> delegateListener = next.startCall(wrappedCall, headers);
        return new ForwardingServerCallListener.SimpleForwardingServerCallListener<>(delegateListener) {
            @Override
            public void onMessage(ReqT message) {
                MsgLog.logRpcRecv(logLevel, sourceOrigin, selfEndpoint, message, null);
                if (originSnapshot != null) {
                    CallOrigin.runWithSnapshot(originSnapshot, () -> super.onMessage(message));
                } else {
                    super.onMessage(message);
                }
            }

            @Override
            public void onHalfClose() {
                if (originSnapshot != null) {
                    CallOrigin.runWithSnapshot(originSnapshot, super::onHalfClose);
                } else {
                    super.onHalfClose();
                }
            }
        };
    }
}
