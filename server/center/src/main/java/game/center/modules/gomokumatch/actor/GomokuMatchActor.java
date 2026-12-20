package game.center.modules.gomokumatch.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：五子棋全局 FIFO 匹配强类型虚拟线程 Actor。
 */
public final class GomokuMatchActor extends Actor<GomokuMatchActorId, GomokuMatchActorState> {
    public GomokuMatchActor(
            GomokuMatchActorId actorId,
            ActorGroup<GomokuMatchActorId, GomokuMatchActorState, GomokuMatchActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
