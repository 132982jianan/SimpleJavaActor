package game.common.rpc;

/*
 功能：批量节点并发 RPC 调用的单节点结果封装（成功值或失败异常）。
 */
public record RpcResult<T>(T value, Throwable error) {
    /*
     功能：构造成功结果对象。
     */
    public static <T> RpcResult<T> success(T value) {
        return new RpcResult<>(value, null);
    }

    /*
     功能：构造携带异常信息的失败结果对象。
     */
    public static <T> RpcResult<T> failure(Throwable error) {
        return new RpcResult<>(null, error);
    }

    /*
     功能：判断本次节点 RPC 调用是否执行成功。
     */
    public boolean isSuccess() {
        return error == null;
    }

    /*
     功能：调用成功时返回结果值，失败时返回 null。
     */
    public T getOrNull() {
        return error == null ? value : null;
    }
}
