package game.map.modules.crossmap.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：跨服地图虚拟线程 Actor 类型，每张跨服公共地图或动态副本独占一条虚拟线程串行驱动 200ms 战斗与 AOI。
 */
public final class CrossMapActor extends Actor<CrossMapActorId, CrossMapActorState> {
    public CrossMapActor(
            CrossMapActorId actorId,
            ActorGroup<CrossMapActorId, CrossMapActorState, CrossMapActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
