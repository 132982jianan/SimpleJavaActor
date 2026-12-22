package game.game.modules.account.actor;

import game.common.actor.ActorStateBase;
import game.common.db.DbAccount;

/*
 功能：AccountActor 独占运行时状态（保存账号文档、当前会话 ID、已选角玩家 ID 以及跨服临时账号标识）。
 */
public final class AccountActorState implements ActorStateBase<AccountActorId> {
    private DbAccount dbAccount;
    private long sessionId;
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

    public boolean isCrossTempAccount() {
        return crossTempAccount;
    }
}
