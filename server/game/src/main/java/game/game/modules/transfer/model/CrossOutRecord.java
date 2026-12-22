package game.game.modules.transfer.model;

/*
 功能：本服（HomeGame）登记的角色跨服托管记录，用于防双写校验、定时快照同步校验、顶号强踢与跨服宕机解锁。
 */
public record CrossOutRecord(
        long roleId,
        String accountId,
        String loginName,
        int crossNodeId,
        long transferEpoch,
        long createdAtMillis
) {
}
