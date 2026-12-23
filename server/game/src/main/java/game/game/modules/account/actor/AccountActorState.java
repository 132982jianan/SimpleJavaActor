package game.game.modules.account.actor;

import game.common.actor.ActorStateBase;
import game.common.db.DbAccount;
import lombok.Getter;
import lombok.Setter;

/*
 功能：AccountActor 独占运行时状态（保存账号文档、当前会话 ID、已选角玩家 ID 以及跨服临时账号标识）。
 */
@Getter
public final class AccountActorState implements ActorStateBase<AccountActorId> {
    @Setter
    private DbAccount dbAccount;
    @Setter
    private long sessionId;
    @Setter
    private Long playerId;
    private final boolean crossTempAccount;

    public AccountActorState(DbAccount dbAccount, long sessionId) {
        this(dbAccount, sessionId, false);
    }

    public AccountActorState(DbAccount dbAccount, long sessionId, boolean crossTempAccount) {
        this.dbAccount = dbAccount;
        this.sessionId = sessionId;
        this.crossTempAccount = crossTempAccount;
    }
}
