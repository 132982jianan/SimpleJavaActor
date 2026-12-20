package game.common.db;

import game.common.db.model.GomokuPlayerStats;
import game.common.mongo.DbDocument;
import game.common.time.GameClock;
import game.proto.HeadProfile;
import game.proto.PlayerBrief;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import org.bson.codecs.pojo.annotations.BsonId;

/*
 功能：玩家主档案持久化文档（集合名：Player），由 Game PlayerActor 串行维护资产与五子棋战绩。
 */
public final class DbPlayer implements DbDocument<Long> {
    @BsonId
    private Long id;
    private String accountId = "";
    private int sectorId = 1;
    private String nickname = "";
    private int score = 1000;
    private long beans = 1000L;
    private GomokuPlayerStats gomokuStats = new GomokuPlayerStats();
    private int avatarId = 1;
    private int frameId = 1;
    private LocalDate lastModuleSyncDay;
    private Instant createdAt;
    private Instant lastLoginAt;

    public DbPlayer() {
    }

    public DbPlayer(
            Long id,
            String accountId,
            int sectorId,
            String nickname,
            int score,
            long beans,
            GomokuPlayerStats gomokuStats,
            int avatarId,
            int frameId,
            LocalDate lastModuleSyncDay,
            Instant createdAt,
            Instant lastLoginAt
    ) {
        this.id = id;
        this.accountId = accountId;
        this.sectorId = sectorId;
        this.nickname = nickname;
        this.score = score;
        this.beans = Math.max(0L, beans);
        this.gomokuStats = gomokuStats != null ? gomokuStats : new GomokuPlayerStats();
        this.avatarId = avatarId;
        this.frameId = frameId;
        this.lastModuleSyncDay = lastModuleSyncDay;
        this.createdAt = createdAt != null ? createdAt : GameClock.now();
        this.lastLoginAt = lastLoginAt != null ? lastLoginAt : GameClock.now();
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public int getSectorId() {
        return sectorId;
    }

    public void setSectorId(int sectorId) {
        this.sectorId = sectorId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = Math.max(0, score);
    }

    public long getBeans() {
        return beans;
    }

    public void setBeans(long beans) {
        this.beans = Math.max(0L, beans);
    }

    public GomokuPlayerStats getGomokuStats() {
        if (gomokuStats == null) {
            gomokuStats = new GomokuPlayerStats();
        }
        return gomokuStats;
    }

    public void setGomokuStats(GomokuPlayerStats gomokuStats) {
        this.gomokuStats = gomokuStats != null ? gomokuStats : new GomokuPlayerStats();
    }

    public int getAvatarId() {
        return avatarId;
    }

    public void setAvatarId(int avatarId) {
        this.avatarId = avatarId;
    }

    public int getFrameId() {
        return frameId;
    }

    public void setFrameId(int frameId) {
        this.frameId = frameId;
    }

    public LocalDate getLastModuleSyncDay() {
        return lastModuleSyncDay;
    }

    public void setLastModuleSyncDay(LocalDate lastModuleSyncDay) {
        this.lastModuleSyncDay = lastModuleSyncDay;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(Instant lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public DbPlayer copy() {
        return new DbPlayer(
                id,
                accountId,
                sectorId,
                nickname,
                score,
                beans,
                getGomokuStats().copy(),
                avatarId,
                frameId,
                lastModuleSyncDay,
                createdAt,
                lastLoginAt
        );
    }

    public PlayerBrief toBrief(boolean online) {
        return PlayerBrief.newBuilder()
                .setPlayerId(id != null ? id : 0L)
                .setNickname(nickname != null ? nickname : "")
                .setScore(score)
                .setBeans(beans)
                .setOnline(online)
                .setHead(HeadProfile.newBuilder()
                        .setAvatarId(avatarId)
                        .setFrameId(frameId)
                        .build())
                .setGomokuStats(getGomokuStats().toProto())
                .setSectorId(sectorId)
                .build();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof DbPlayer that)) {
            return false;
        }
        return sectorId == that.sectorId
                && score == that.score
                && beans == that.beans
                && avatarId == that.avatarId
                && frameId == that.frameId
                && Objects.equals(id, that.id)
                && Objects.equals(accountId, that.accountId)
                && Objects.equals(nickname, that.nickname)
                && Objects.equals(getGomokuStats(), that.getGomokuStats())
                && Objects.equals(lastModuleSyncDay, that.lastModuleSyncDay)
                && Objects.equals(createdAt, that.createdAt)
                && Objects.equals(lastLoginAt, that.lastLoginAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                id,
                accountId,
                sectorId,
                nickname,
                score,
                beans,
                getGomokuStats(),
                avatarId,
                frameId,
                lastModuleSyncDay,
                createdAt,
                lastLoginAt
        );
    }
}
