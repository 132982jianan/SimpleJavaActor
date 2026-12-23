package game.game.modules.session.actor;

import game.common.actor.ActorStateBase;
import io.netty.channel.Channel;
import lombok.Getter;
import lombok.Setter;

/*
 功能：SessionActor 独占运行时状态（保存 Netty Channel、当前绑定的账号与角色 ID、互踢标记）。
 */
@Getter
public final class SessionActorState implements ActorStateBase<SessionActorId> {
    private final Channel channel;
    @Setter
    private String accountId;
    @Setter
    private Long playerId;
    @Setter
    private boolean kicked;

    public SessionActorState(Channel channel) {
        this.channel = channel;
    }
}
