package game.game.modules.player.model;

import game.common.db.DbRole;
import java.util.Objects;
import java.util.function.Predicate;

/*
 功能：Game 进程内由 PlayerActor 独占的传奇角色运行时聚合对象（含脏存盘快照、当前所在本地/跨服地图路由与组队状态）。
 */
public final class Player {
    private DbRole dbRole;
    private long sessionId;
    private DbRole lastSavedProfile;

    private long currentMapIndex;
    private int currentMapNodeId;
    private boolean currentCrossMap;
    private boolean enteredMap;
    private int matchingCopyDoorId;
    private long teamId;
    private long lastChatMillis;
    private long lastMinuteHeartbeatMillis;

    public Player(DbRole dbRole, long sessionId) {
        this(dbRole, sessionId, null);
    }

    public Player(DbRole dbRole, long sessionId, DbRole lastSavedProfile) {
        this.dbRole = dbRole;
        this.sessionId = sessionId;
        this.lastSavedProfile = lastSavedProfile != null ? lastSavedProfile.copy() : null;
        this.currentMapIndex = dbRole.getMapId();
    }

    public long getPlayerId() {
        return dbRole.getId();
    }

    public String getAccountId() {
        return dbRole.getAccountId();
    }

    public int getSectorId() {
        return dbRole.getSectorId();
    }

    public DbRole getDbRole() {
        return dbRole;
    }

    public void setDbRole(DbRole dbRole) {
        this.dbRole = dbRole;
    }

    public long getSessionId() {
        return sessionId;
    }

    public void setSessionId(long sessionId) {
        this.sessionId = sessionId;
    }

    public long getCurrentMapIndex() {
        return currentMapIndex;
    }

    public void setCurrentMapIndex(long currentMapIndex) {
        this.currentMapIndex = currentMapIndex;
    }

    public int getCurrentMapNodeId() {
        return currentMapNodeId;
    }

    public void setCurrentMapNodeId(int currentMapNodeId) {
        this.currentMapNodeId = currentMapNodeId;
    }

    public boolean isCurrentCrossMap() {
        return currentCrossMap;
    }

    public void setCurrentCrossMap(boolean currentCrossMap) {
        this.currentCrossMap = currentCrossMap;
    }

    public boolean isEnteredMap() {
        return enteredMap;
    }

    public void setEnteredMap(boolean enteredMap) {
        this.enteredMap = enteredMap;
    }

    public int getMatchingCopyDoorId() {
        return matchingCopyDoorId;
    }

    public void setMatchingCopyDoorId(int matchingCopyDoorId) {
        this.matchingCopyDoorId = matchingCopyDoorId;
    }

    public long getTeamId() {
        return teamId;
    }

    public void setTeamId(long teamId) {
        this.teamId = teamId;
    }

    public long getLastChatMillis() {
        return lastChatMillis;
    }

    public void setLastChatMillis(long lastChatMillis) {
        this.lastChatMillis = lastChatMillis;
    }

    public long getLastMinuteHeartbeatMillis() {
        return lastMinuteHeartbeatMillis;
    }

    public void setLastMinuteHeartbeatMillis(long lastMinuteHeartbeatMillis) {
        this.lastMinuteHeartbeatMillis = lastMinuteHeartbeatMillis;
    }

    public void bindLocalMap(int mapId, int x, int y) {
        this.dbRole.setMapId(mapId);
        this.dbRole.setX(x);
        this.dbRole.setY(y);
        this.currentMapIndex = mapId;
        this.currentMapNodeId = 0;
        this.currentCrossMap = false;
        this.enteredMap = false;
    }

    public void bindCrossMap(int mapId, long mapIndex, int mapNodeId, int x, int y) {
        this.dbRole.setMapId(mapId);
        this.dbRole.setX(x);
        this.dbRole.setY(y);
        this.currentMapIndex = mapIndex;
        this.currentMapNodeId = mapNodeId;
        this.currentCrossMap = true;
        this.enteredMap = false;
    }

    public boolean saveIfChanged(Predicate<DbRole> persist) {
        if (Objects.equals(dbRole, lastSavedProfile)) {
            return false;
        }
        return saveProfile(persist);
    }

    public boolean saveProfile(Predicate<DbRole> persist) {
        DbRole snapshot = dbRole.copy();
        if (!persist.test(snapshot)) {
            throw new IllegalStateException("玩家主档写入未被确认: roleId=" + getPlayerId());
        }
        this.lastSavedProfile = snapshot;
        return true;
    }
}
