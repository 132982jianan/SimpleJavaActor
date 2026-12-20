package game.common.db;

import game.common.mongo.DbDocument;
import java.time.Instant;
import org.bson.codecs.pojo.annotations.BsonId;

/*
 功能：账号持久化文档（集合名：Account），用于 Game 跨服原子占位与互踢。
 */
public final class DbAccount implements DbDocument<String> {
    @BsonId
    private String id;
    private String loginName = "";
    private Integer gameId;
    private Instant loginInstant;
    private long playerId;
    private int sectorId;
    private Instant createdAt;

    public DbAccount() {
    }

    public DbAccount(
            String id,
            String loginName,
            Integer gameId,
            Instant loginInstant,
            long playerId,
            int sectorId,
            Instant createdAt
    ) {
        this.id = id;
        this.loginName = loginName;
        this.gameId = gameId;
        this.loginInstant = loginInstant;
        this.playerId = playerId;
        this.sectorId = sectorId;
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

    public long getPlayerId() {
        return playerId;
    }

    public void setPlayerId(long playerId) {
        this.playerId = playerId;
    }

    public int getSectorId() {
        return sectorId;
    }

    public void setSectorId(int sectorId) {
        this.sectorId = sectorId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
