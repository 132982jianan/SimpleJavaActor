package game.game.modules.transfer.model;

/*
 功能：本服视角下角色的跨服写主权状态枚举。
 */
public enum RoleTransferState {
    LOCAL,
    TRANSFERRING_OUT,
    IN_CROSS,
    TRANSFERRING_BACK
}
