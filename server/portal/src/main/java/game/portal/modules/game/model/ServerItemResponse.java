package game.portal.modules.game.model;

/*
 功能：Portal 单区服节点状态与接入地址模型（1服~10服）。
 */
public record ServerItemResponse(
        int sectorId,
        String sectorName,
        int status,
        boolean online,
        String ip,
        int port
) {
}
