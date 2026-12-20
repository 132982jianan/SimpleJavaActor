package game.game.modules.player.model;

import game.common.db.DbPlayer;
import game.common.nacos.NodeId;
import game.proto.GameType;
import java.util.Objects;
import java.util.function.Predicate;

/*
 功能：Game 进程内由 PlayerActor 独占的玩家运行时聚合对象（含脏存盘快照、当前匹配与房间路由状态）。
 */
public final class Player {
    private DbPlayer dbPlayer;
    private long sessionId;
    private DbPlayer lastSavedProfile;
    private Long roomId;
    private NodeId roomNodeId;
    private GameType activeGameType = GameType.GameUnknown;
    private GameType matchingGameType = GameType.GameUnknown;
    private long lastMinuteHeartbeatMillis;

    public Player(DbPlayer dbPlayer, long sessionId) {
        this(dbPlayer, sessionId, null);
    }

    public Player(DbPlayer dbPlayer, long sessionId, DbPlayer lastSavedProfile) {
        this.dbPlayer = dbPlayer;
        this.sessionId = sessionId;
        this.lastSavedProfile = lastSavedProfile != null ? lastSavedProfile.copy() : null;
    }

    public long getPlayerId() {
        return dbPlayer.getId();
    }

    public String getAccountId() {
        return dbPlayer.getAccountId();
    }

    public DbPlayer getDbPlayer() {
        return dbPlayer;
    }

    public void setDbPlayer(DbPlayer dbPlayer) {
        this.dbPlayer = dbPlayer;
    }

    public long getSessionId() {
        return sessionId;
    }

    public void setSessionId(long sessionId) {
        this.sessionId = sessionId;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public NodeId getRoomNodeId() {
        return roomNodeId;
    }

    public void setRoomNodeId(NodeId roomNodeId) {
        this.roomNodeId = roomNodeId;
    }

    public GameType getActiveGameType() {
        return activeGameType;
    }

    public void setActiveGameType(GameType activeGameType) {
        this.activeGameType = activeGameType;
    }

    public GameType getMatchingGameType() {
        return matchingGameType;
    }

    public void setMatchingGameType(GameType matchingGameType) {
        this.matchingGameType = matchingGameType;
    }

    public boolean isInAnyMatchQueue() {
        return matchingGameType != GameType.GameUnknown;
    }

    public long getLastMinuteHeartbeatMillis() {
        return lastMinuteHeartbeatMillis;
    }

    public void setLastMinuteHeartbeatMillis(long lastMinuteHeartbeatMillis) {
        this.lastMinuteHeartbeatMillis = lastMinuteHeartbeatMillis;
    }

    /*
     功能：仅当主档与上次成功存盘快照不同时才写入持久化存储；写入成功后更新快照。
     */
    public boolean saveIfChanged(Predicate<DbPlayer> persist) {
        if (Objects.equals(dbPlayer, lastSavedProfile)) {
            return false;
        }
        return saveProfile(persist);
    }

    /*
     功能：强制写入当前主档并刷新已存盘快照；写入未被持久化层确认时抛出异常触发重试。
     */
    public boolean saveProfile(Predicate<DbPlayer> persist) {
        DbPlayer snapshot = dbPlayer.copy();
        if (!persist.test(snapshot)) {
            throw new IllegalStateException("玩家主档写入未被确认: playerId=" + getPlayerId());
        }
        this.lastSavedProfile = snapshot;
        return true;
    }
}
