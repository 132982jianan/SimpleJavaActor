package game.game.modules.account.actor;

import game.common.actor.ActorStateBase;
import game.common.db.DbAccount;

/*
 功能：AccountActor 独占运行时状态（保存 MongoDB 账号占位文档、当前会话 ID 与已选角玩家 ID）。
 */
public final class AccountActorState implements ActorStateBase<AccountActorId> {
    private DbAccount dbAccount;
    private long sessionId;
    private Long playerId;

    public AccountActorState(DbAccount dbAccount, long sessionId) {
        this.dbAccount = dbAccount;
        this.sessionId = sessionId;
    }

    public DbAccount getDbAccount() {
        return dbAccount;
    }

    public void setDbAccount(DbAccount dbAccount) {
        this.dbAccount = dbAccount;
    }

    public long getSessionId() {
        return sessionId;
    }

    public void setSessionId(long sessionId) {
        this.sessionId = sessionId;
    }

    public Long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(Long playerId) {
        this.playerId = playerId;
    }
}
