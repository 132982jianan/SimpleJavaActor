package game.center.modules.team.model;

import game.proto.TeamInfo;
import java.util.ArrayList;
import java.util.List;

/*
 功能：跨服队伍内存模型（支持跨 1~10 服组队、换队长、踢人、队聊与整队跨服副本匹配）。
 */
public final class TeamRuntime {
    private final long teamId;
    private final String teamName;
    private final int goalMapId;
    private final int maxMembers;
    private long leaderRoleId;
    private final List<TeamMemberRuntime> members = new ArrayList<>();

    public TeamRuntime(long teamId, String teamName, int goalMapId, int maxMembers, long leaderRoleId) {
        this.teamId = teamId;
        this.teamName = teamName;
        this.goalMapId = goalMapId;
        this.maxMembers = maxMembers;
        this.leaderRoleId = leaderRoleId;
    }

    public long getTeamId() {
        return teamId;
    }

    public String getTeamName() {
        return teamName;
    }

    public int getGoalMapId() {
        return goalMapId;
    }

    public int getMaxMembers() {
        return maxMembers;
    }

    public long getLeaderRoleId() {
        return leaderRoleId;
    }

    public void setLeaderRoleId(long leaderRoleId) {
        this.leaderRoleId = leaderRoleId;
    }

    public List<TeamMemberRuntime> getMembers() {
        return members;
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
