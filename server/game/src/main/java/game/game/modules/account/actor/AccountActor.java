package game.game.modules.account.actor;

import game.common.actor.Actor;
import game.common.actor.ActorGroup;
import game.common.actor.BufferOverflow;

/*
 功能：Game 账号跨服占位与选服强类型虚拟线程 Actor。
 */
public final class AccountActor extends Actor<AccountActorId, AccountActorState> {
    public AccountActor(
            AccountActorId actorId,
            ActorGroup<AccountActorId, AccountActorState, AccountActor> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        super(actorId, actorGroup, capacity, onBufferOverflow);
    }
}
