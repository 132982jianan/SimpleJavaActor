package game.common.rpc;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：grpc-java 一元同步 RPC 服务端统一回包辅助（在虚拟线程中同步求值并自动完成 onNext/onCompleted/onError）。
 */
public final class RpcUnary {
    private static final Logger logger = LoggerFactory.getLogger(RpcUnary.class);

    private RpcUnary() {
    }

    /*
     功能：同步执行服务端处理逻辑并自动向 StreamObserver 回包、完成或上报 gRPC 异常。
     */
    public static <Resp> void reply(StreamObserver<Resp> responseObserver, Supplier<Resp> action) {
        try {
            Resp response = action.get();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (StatusRuntimeException ex) {
            responseObserver.onError(ex);
        } catch (Throwable ex) {
            logger.error("gRPC 一元服务端处理异常", ex);
            String desc = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            responseObserver.onError(Status.INTERNAL.withDescription(desc).withCause(ex).asRuntimeException());
        }
    }
}
