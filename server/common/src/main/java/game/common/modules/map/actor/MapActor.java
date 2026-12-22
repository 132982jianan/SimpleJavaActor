package game.common.modules.map.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：统一地图虚拟线程 Actor（本服 Game 节点与跨服 Map 节点共用，每张公共分线或动态副本独占一条虚拟线程串行驱动）。
 */
public final class MapActor extends Actor<MapActorId, MapActorState> {
    public MapActor(
            MapActorId actorId,
            ActorGroup<MapActorId, MapActorState, MapActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
