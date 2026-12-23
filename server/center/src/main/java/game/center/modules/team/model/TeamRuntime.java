package game.center.modules.team.model;

import game.proto.TeamInfo;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/*
 功能：跨服队伍内存模型（支持跨 1~10 服组队、换队长、踢人、队聊与整队跨服副本匹配）。
 */
@Getter
public final class TeamRuntime {
    private final long teamId;
    private final String teamName;
    private final int goalMapId;
    private final int maxMembers;
    @Setter
    private long leaderRoleId;
    private final List<TeamMemberRuntime> members = new ArrayList<>();

    public TeamRuntime(long teamId, String teamName, int goalMapId, int maxMembers, long leaderRoleId) {
        this.teamId = teamId;
        this.teamName = teamName;
        this.goalMapId = goalMapId;
        this.maxMembers = maxMembers;
        this.leaderRoleId = leaderRoleId;
    }

    public TeamMemberRuntime findMember(long roleId) {
        for (TeamMemberRuntime member : members) {
            if (member.getRoleId() == roleId) {
                return member;
            }
        }
        return null;
    }

    public TeamInfo toProto() {
        TeamInfo.Builder builder = TeamInfo.newBuilder()
                .setTeamId(teamId)
                .setTeamName(teamName)
                .setLeaderRoleId(leaderRoleId)
                .setGoalMapId(goalMapId)
                .setMaxMembers(maxMembers);
        for (TeamMemberRuntime member : members) {
            builder.addMembers(member.toProto());
        }
        return builder.build();
    }
}
