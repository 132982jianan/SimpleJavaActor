package game.common.log;

/*
 功能：单次调用来源快照（调用者标识与当前 RPC 服务前缀），在虚拟线程 ThreadLocal 中自然绑定与透传。
 */
public record CallOriginSnapshot(
        String origin,
        String rpcServicePrefix
) {
    public CallOriginSnapshot(String origin) {
        this(origin, null);
    }
}
