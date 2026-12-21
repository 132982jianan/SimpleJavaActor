package game.center.modules.crossmatch.model;

import java.util.List;

/*
 功能：跨服副本匹配队列条目（支持单人或整支跨服队伍作为一个匹配单元排队）。
 */
public record MatchEntry(
        int doorId,
        int targetMapId,
        long leaderRoleId,
        List<MatchedMember> members,
        long enqueuedAtMillis
) {
    public record MatchedMember(long roleId, int sectorId) {
    }
}
