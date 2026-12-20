package game.game.modules.session.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：Game 客户端 WebSocket 会话强类型虚拟线程 Actor。
 */
public final class SessionActor extends Actor<SessionActorId, SessionActorState> {
    public SessionActor(
            SessionActorId actorId,
            ActorGroup<SessionActorId, SessionActorState, SessionActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
