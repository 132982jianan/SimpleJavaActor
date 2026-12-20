package game.center.modules.gomokuroommgr.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：五子棋房间路由管理强类型虚拟线程 Actor。
 */
public final class GomokuRoomMgrActor extends Actor<GomokuRoomMgrActorId, GomokuRoomMgrActorState> {
    public GomokuRoomMgrActor(
            GomokuRoomMgrActorId actorId,
            ActorGroup<GomokuRoomMgrActorId, GomokuRoomMgrActorState, GomokuRoomMgrActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
