package game.room.modules.gomoku.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：五子棋对局房间强类型虚拟线程 Actor。
 */
public final class GomokuRoomActor extends Actor<GomokuRoomActorId, GomokuRoomActorState> {
    public GomokuRoomActor(
            GomokuRoomActorId actorId,
            ActorGroup<GomokuRoomActorId, GomokuRoomActorState, GomokuRoomActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
