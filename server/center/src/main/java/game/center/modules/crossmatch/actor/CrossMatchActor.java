package game.center.modules.crossmatch.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：Center 跨服副本匹配单例虚拟线程 Actor。
 */
public final class CrossMatchActor extends Actor<CrossMatchActorId, CrossMatchActorState> {
    public CrossMatchActor(
            CrossMatchActorId actorId,
            ActorGroup<CrossMatchActorId, CrossMatchActorState, CrossMatchActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
