package game.common.mapengine;

import game.proto.MapLineInfo;
import game.proto.MapLineLoad;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/*
 功能：单条静态分线运行时槽位（由 SubLineRegistry 统一加锁维护，带过期预占令牌防止 preEnterCounter 泄漏）。
 */
public final class SubLineSlot {
    private final int mapId;
    private final int lineId;
    private final long mapIndex;

    private SubLineState state;
    private long createdAtMillis;
    private long emptySinceMillis;
    private int onlineCount;

    private boolean hasBoss;
    private boolean bossAlive;
    private String bossName = "";
    private long bossRespawnAtMillis;

    private final Map<Long, Long> token2ExpireMillisMap = new HashMap<>();

    public SubLineSlot(int mapId, int lineId, long mapIndex, long nowMillis) {
        this.mapId = mapId;
        this.lineId = lineId;
        this.mapIndex = mapIndex;
        this.state = SubLineState.ACTIVE;
        this.createdAtMillis = nowMillis;
        this.emptySinceMillis = nowMillis;
    }

    public int getMapId() {
        return mapId;
    }

    public int getLineId() {
        return lineId;
    }

    public long getMapIndex() {
        return mapIndex;
    }

    public SubLineState getState() {
        return state;
    }

    public void setState(SubLineState state) {
        this.state = state;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public void markActivated(long nowMillis) {
        this.state = SubLineState.ACTIVE;
        this.createdAtMillis = nowMillis;
        this.emptySinceMillis = nowMillis;
    }

    public long getEmptySinceMillis() {
        return emptySinceMillis;
    }

    public int getOnlineCount() {
        return onlineCount;
    }

    public void purgeExpiredReservations(long nowMillis) {
        if (token2ExpireMillisMap.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<Long, Long>> it = token2ExpireMillisMap.entrySet().iterator();
        while (it.hasNext()) {
            if (nowMillis >= it.next().getValue()) {
                it.remove();
            }
        }
        refreshEmptyTimestamp(nowMillis);
    }

    public void addReservation(long token, long expireAtMillis, long nowMillis) {
        purgeExpiredReservations(nowMillis);
        token2ExpireMillisMap.put(token, expireAtMillis);
        emptySinceMillis = 0L;
    }

    public boolean removeReservation(long token, long nowMillis) {
        boolean removed = token2ExpireMillisMap.remove(token) != null;
        refreshEmptyTimestamp(nowMillis);
        return removed;
    }

    public int getActiveReservationCount(long nowMillis) {
        purgeExpiredReservations(nowMillis);
        return token2ExpireMillisMap.size();
    }

    public int getEffectivePlayerCount(long nowMillis) {
        purgeExpiredReservations(nowMillis);
        return Math.max(0, onlineCount) + token2ExpireMillisMap.size();
    }

    public boolean isFull(int maxPlayers, long nowMillis) {
        return getEffectivePlayerCount(nowMillis) >= Math.max(1, maxPlayers);
    }

    public void updateRuntimeState(
            int onlineCount,
            boolean hasBoss,
            boolean bossAlive,
            String bossName,
            long bossRespawnAtMillis,
            long nowMillis
    ) {
        this.onlineCount = Math.max(0, onlineCount);
        this.hasBoss = hasBoss;
        this.bossAlive = bossAlive;
        this.bossName = bossName != null ? bossName : "";
        this.bossRespawnAtMillis = bossRespawnAtMillis;
        refreshEmptyTimestamp(nowMillis);
    }

    public void clearOnClosed() {
        this.state = SubLineState.INACTIVE;
        this.onlineCount = 0;
        this.emptySinceMillis = 0L;
        this.token2ExpireMillisMap.clear();
    }

    public MapLineInfo toProto(int maxPlayers, int heavyRatioPercent, long nowMillis) {
        int safeMax = Math.max(1, maxPlayers);
        int count = getEffectivePlayerCount(nowMillis);
        MapLineLoad load;
        if (count >= safeMax) {
            load = MapLineLoad.LineLoadFull;
        } else if (count * 100 >= safeMax * Math.max(1, Math.min(99, heavyRatioPercent))) {
            load = MapLineLoad.LineLoadHeavy;
        } else {
            load = MapLineLoad.LineLoadLight;
        }
        return MapLineInfo.newBuilder()
                .setLineId(lineId)
                .setPlayerCount(count)
                .setMaxPlayers(safeMax)
                .setLoad(load)
                .setHasBoss(hasBoss)
                .setBossAlive(bossAlive)
                .setBossName(bossName)
                .setBossRespawnAtMillis(bossAlive ? 0L : bossRespawnAtMillis)
                .build();
    }

    private void refreshEmptyTimestamp(long nowMillis) {
        if (onlineCount <= 0 && token2ExpireMillisMap.isEmpty()) {
            if (emptySinceMillis == 0L) {
                emptySinceMillis = nowMillis;
            }
        } else {
            emptySinceMillis = 0L;
        }
    }
}
