package game.center.modules.player.model;

/*
 功能：Center 维护的全区服在线玩家实时索引条目（跨服邀请、跨服组队与匹配状态查询用）。
 */
public record CenterOnlinePlayer(
        long roleId,
        int sectorId,
        String nickname,
        int heroId,
        int level,
        int power,
        int mapId,
        int lineId
) {
}
