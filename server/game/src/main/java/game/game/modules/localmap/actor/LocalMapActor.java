package game.game.modules.localmap.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：本服大世界地图虚拟线程 Actor，每张常驻地图（比奇主城/盟重荒野）独占一条虚拟线程串行运行。
 */
public final class LocalMapActor extends Actor<LocalMapActorId, LocalMapActorState> {
    public LocalMapActor(
            LocalMapActorId actorId,
            ActorGroup<LocalMapActorId, LocalMapActorState, LocalMapActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
