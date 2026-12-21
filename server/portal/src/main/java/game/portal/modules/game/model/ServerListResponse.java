package game.portal.modules.game.model;

import java.util.List;

/*
 功能：Portal 1~10 服完整服务器列表响应模型。
 */
public record ServerListResponse(
        List<ServerItemResponse> servers,
        boolean crossReady
) {
}
