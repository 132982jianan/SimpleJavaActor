package game.center.modules.team.model;

import game.proto.TeamMemberInfo;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/*
 功能：跨服队伍单成员内存模型。
 */
@Getter
@AllArgsConstructor
public final class TeamMemberRuntime {
    private final long roleId;
    private final int sectorId;
    private final String nickname;
    private final int heroId;
    @Setter
    private int level;
    @Setter
    private int power;
    @Setter
    private int mapId;
    @Setter
    private int lineId;
    @Setter
    private boolean online;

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
