package game.common.rpc;

/*
 功能：批量节点并发 RPC 调用的单节点结果封装（成功值或失败异常）。
 */
public record RpcResult<T>(T value, Throwable error) {
    public static <T> RpcResult<T> success(T value) {
        return new RpcResult<>(value, null);
    }

    public static <T> RpcResult<T> failure(Throwable error) {
        return new RpcResult<>(null, error);
    }

    public boolean isSuccess() {
        return error == null;
    }

    public T getOrNull() {
        return error == null ? value : null;
    }
}
