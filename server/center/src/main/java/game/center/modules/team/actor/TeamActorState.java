package game.center.modules.team.actor;

import game.center.modules.team.model.TeamRuntime;
import game.common.actor.ActorStateBase;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/*
 功能：跨服组队单例 Actor 独占内存状态，维护全区服队伍映射与角色到队伍的反向索引。
 */
public final class TeamActorState implements ActorStateBase<TeamActorId> {
    private final Map<Long, TeamRuntime> teamId2TeamMap = new LinkedHashMap<>();
    private final Map<Long, Long> roleId2TeamIdMap = new HashMap<>();

    public Map<Long, TeamRuntime> getTeamId2TeamMap() {
        return teamId2TeamMap;
    }

    public Map<Long, Long> getRoleId2TeamIdMap() {
        return roleId2TeamIdMap;
    }
}
