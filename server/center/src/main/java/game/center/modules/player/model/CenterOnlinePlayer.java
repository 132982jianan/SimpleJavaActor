package game.center.modules.player.model;

/*
 功能：Center 维护的全区服在线玩家实时索引条目（区分归属区服 sectorId 与当前实际在线节点 currentNodeId）。
 */
public record CenterOnlinePlayer(
        long roleId,
        int sectorId,
        int currentNodeId,
        String nickname,
        int heroId,
        int level,
        int power,
        int mapId,
        int lineId
) {
    public int resolveTargetNodeId() {
        return currentNodeId > 0 ? currentNodeId : sectorId;
    }
}
