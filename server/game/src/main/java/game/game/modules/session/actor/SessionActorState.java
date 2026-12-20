package game.game.modules.session.actor;

import game.common.actor.ActorStateBase;
import io.netty.channel.Channel;

/*
 功能：SessionActor 独占运行时状态（保存 Netty Channel、当前绑定的账号与角色 ID、互踢标记）。
 */
public final class SessionActorState implements ActorStateBase<SessionActorId> {
    private final Channel channel;
    private String accountId;
    private Long playerId;
    private boolean kicked;

    public SessionActorState(Channel channel) {
        this.channel = channel;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }

    public boolean isKicked() {
        return kicked;
    }

    public void setKicked(boolean kicked) {
        this.kicked = kicked;
    }
}
