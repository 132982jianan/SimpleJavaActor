package game.center.modules.team.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：跨服组队单例虚拟线程 Actor，串行处理 1~10 服建队、加入、退出、踢人、换队长、邀请与跨服队聊。
 */
public final class TeamActor extends Actor<TeamActorId, TeamActorState> {
    public TeamActor(
            TeamActorId actorId,
            ActorGroup<TeamActorId, TeamActorState, TeamActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
