package game.center.modules.team.model;

import game.proto.TeamMemberInfo;

/*
 功能：跨服队伍单成员内存模型。
 */
public final class TeamMemberRuntime {
    private final long roleId;
    private final int sectorId;
    private final String nickname;
    private final int heroId;
    private int level;
    private int power;
    private int mapId;
    private int lineId;
    private boolean online;

    public TeamMemberRuntime(
            long roleId,
            int sectorId,
            String nickname,
            int heroId,
            int level,
            int power,
            int mapId,
            int lineId,
            boolean online
    ) {
        this.roleId = roleId;
        this.sectorId = sectorId;
        this.nickname = nickname;
        this.heroId = heroId;
        this.level = level;
        this.power = power;
        this.mapId = mapId;
        this.lineId = lineId;
        this.online = online;
    }

    public long getRoleId() {
        return roleId;
    }

    public int getSectorId() {
        return sectorId;
    }

    public String getNickname() {
        return nickname;
    }

    public int getHeroId() {
        return heroId;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getPower() {
        return power;
    }

    public void setPower(int power) {
        this.power = power;
    }

    public int getMapId() {
        return mapId;
    }

    public void setMapId(int mapId) {
        this.mapId = mapId;
    }

    public int getLineId() {
        return lineId;
    }

    public void setLineId(int lineId) {
        this.lineId = lineId;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public TeamMemberInfo toProto() {
        return TeamMemberInfo.newBuilder()
                .setRoleId(roleId)
                .setSectorId(sectorId)
                .setNickname(nickname != null ? nickname : "")
                .setHeroId(heroId)
                .setLevel(level)
                .setPower(power)
                .setMapId(mapId)
                .setOnline(online)
                .setLineId(lineId)
                .build();
    }
}
