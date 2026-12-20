package game.game.modules.player.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：Game 玩家角色强类型虚拟线程 Actor。
 */
public final class PlayerActor extends Actor<PlayerActorId, PlayerActorState> {
    public PlayerActor(
            PlayerActorId actorId,
            ActorGroup<PlayerActorId, PlayerActorState, PlayerActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
