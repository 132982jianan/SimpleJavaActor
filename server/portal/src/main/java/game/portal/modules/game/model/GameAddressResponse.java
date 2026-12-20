package game.portal.modules.game.model;

/*
 功能：Portal 返回给客户端的 Game WebSocket 接入地址模型（不可用时所有字段为空，序列化为 {}）。
 */
public record GameAddressResponse(
        String ip,
        Integer port
) {
    public static GameAddressResponse empty() {
        return new GameAddressResponse(null, null);
    }
}
