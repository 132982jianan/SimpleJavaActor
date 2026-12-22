package game.game.modules.transfer.model;

/*
 功能：目标服签发的一次性直连切服凭证与完整角色迁移上下文（默认 30 秒 TTL，消费即删）。
 */
public record PendingTransfer(
        String transferToken,
        long roleId,
        String accountId,
        String loginName,
        int homeSectorId,
        long transferEpoch,
        byte[] roleSnapshotJson,
        long teamId,
        int targetMapId,
        long targetMapIndex,
        int targetLineId,
        int spawnX,
        int spawnY,
        long reservationToken,
        boolean isCrossTarget,
        long expireAtMillis
) {
    public boolean isExpired(long nowMillis) {
        return nowMillis >= expireAtMillis;
    }
}
