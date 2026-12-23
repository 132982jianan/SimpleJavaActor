package game.game.modules.player.model;

import game.common.db.DbRole;
import game.game.modules.map.engine.MapLineIdCodec;
import java.util.Objects;
import java.util.function.Predicate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

/*
 功能：Game 进程内由 PlayerActor 独占的传奇角色运行时聚合对象（含脏存盘快照、当前同进程地图路由、跨服代次与组队状态）。
 */
@Getter
@Setter
public final class Player {
    private DbRole dbRole;
    private long sessionId;
    private String loginName = "";
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private DbRole lastSavedProfile;

    private long currentMapIndex;
    private int currentLineId = MapLineIdCodec.LINE_START;
    private boolean currentCrossMap;
    private boolean crossServer;
    private long transferEpoch;
    private boolean transferredOut;
    private boolean enteredMap;
    @Setter(AccessLevel.NONE)
    private long pendingLineReservationToken;
    private long lastSwitchLineMillis;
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
        int initLine = Math.max(MapLineIdCodec.LINE_START, dbRole.getLineId());
        this.currentLineId = initLine;
        this.currentMapIndex = MapLineIdCodec.encodeStaticMapIndex(dbRole.getMapId(), initLine);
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

    public String getLoginName() {
        return loginName != null ? loginName : "";
    }

    public void setLoginName(String loginName) {
        this.loginName = loginName != null ? loginName : "";
    }

    public void setCurrentLineId(int currentLineId) {
        this.currentLineId = Math.max(0, currentLineId);
    }

    public long consumePendingLineReservationToken() {
        long token = this.pendingLineReservationToken;
        this.pendingLineReservationToken = 0L;
        return token;
    }

    public void bindLocalMap(int mapId, int x, int y) {
        int lineId = MapLineIdCodec.LINE_START;
        bindLocalMap(mapId, lineId, MapLineIdCodec.encodeStaticMapIndex(mapId, lineId), x, y, 0L);
    }

    public void bindLocalMap(int mapId, int lineId, long mapIndex, int x, int y, long reservationToken) {
        bindMapInCurrentProcess(mapId, lineId, mapIndex, false, x, y, reservationToken);
    }

    public void bindMapInCurrentProcess(
            int mapId,
            int lineId,
            long mapIndex,
            boolean isCrossMap,
            int x,
            int y,
            long reservationToken
    ) {
        this.dbRole.setMapId(mapId);
        if (lineId > 0) {
            this.dbRole.setLineId(lineId);
        }
        this.dbRole.setX(x);
        this.dbRole.setY(y);
        this.currentLineId = Math.max(0, lineId);
        this.currentMapIndex = mapIndex;
        this.currentCrossMap = isCrossMap;
        this.enteredMap = false;
        this.pendingLineReservationToken = reservationToken;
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
