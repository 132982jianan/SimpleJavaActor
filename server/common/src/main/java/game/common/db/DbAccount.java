package game.common.db;

import game.common.mongo.DbDocument;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.bson.codecs.pojo.annotations.BsonId;

/*
 功能：全局账号持久化文档（集合名：Account，存放于 mmo_global），用于 1~10 服跨服原子占位与互踢。
 */
public final class DbAccount implements DbDocument<String> {
    @BsonId
    private String id;
    private String loginName = "";
    private Integer gameId;
    private Instant loginInstant;
    private int lastSectorId = 1;
    private Map<String, Long> sector2LastRoleIdMap = new HashMap<>();
    private Instant createdAt;

    public DbAccount() {
    }

    public DbAccount(
            String id,
            String loginName,
            Integer gameId,
            Instant loginInstant,
            int lastSectorId,
            Instant createdAt
    ) {
        this.id = id;
        this.loginName = loginName;
        this.gameId = gameId;
        this.loginInstant = loginInstant;
        this.lastSectorId = lastSectorId;
        this.createdAt = createdAt;
    }

    @Override
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLoginName() {
        return loginName;
    }

    public void setLoginName(String loginName) {
        this.loginName = loginName;
    }

    public Integer getGameId() {
        return gameId;
    }

    public void setGameId(Integer gameId) {
        this.gameId = gameId;
    }

    public Instant getLoginInstant() {
        return loginInstant;
    }

    public void setLoginInstant(Instant loginInstant) {
        this.loginInstant = loginInstant;
    }

    public int getLastSectorId() {
        return lastSectorId;
    }

    public void setLastSectorId(int lastSectorId) {
        this.lastSectorId = lastSectorId;
    }

    public Map<String, Long> getSector2LastRoleIdMap() {
        if (sector2LastRoleIdMap == null) {
            sector2LastRoleIdMap = new HashMap<>();
        }
        return sector2LastRoleIdMap;
    }

    public void setSector2LastRoleIdMap(Map<String, Long> sector2LastRoleIdMap) {
        this.sector2LastRoleIdMap = sector2LastRoleIdMap != null ? new HashMap<>(sector2LastRoleIdMap) : new HashMap<>();
    }

    public long getLastRoleId(int sectorId) {
        Long value = getSector2LastRoleIdMap().get(String.valueOf(sectorId));
        return value != null ? value : 0L;
    }

    public void putLastRoleId(int sectorId, long roleId) {
        getSector2LastRoleIdMap().put(String.valueOf(sectorId), roleId);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
