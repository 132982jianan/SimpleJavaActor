package game.center.modules.gomokuroommgr.actor;

import game.common.actor.ActorIdBase;

/*
 功能：五子棋房间路由管理器单例 Actor 唯一标识。
 */
public enum GomokuRoomMgrActorId implements ActorIdBase {
    INSTANCE;

    @Override
    public String toString() {
        return "GomokuRoomMgrActorId";
    }
}
